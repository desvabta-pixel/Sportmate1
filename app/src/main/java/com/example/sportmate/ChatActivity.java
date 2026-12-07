package com.example.sportmate;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Group chat realtime: pesan disimpan di rooms/{roomId}/messages. */
public class ChatActivity extends BaseActivity {

    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;  // 10 MB
    private static final long MAX_VIDEO_BYTES = 30L * 1024 * 1024;  // 30 MB

    private String roomId;
    private Room room;
    private LinearLayout llMessages;
    private LinearLayout llInput;
    private LinearLayout llUpload;
    private ScrollView scrollChat;
    private EditText etMessage;
    private TextView tvInfo;
    private TextView tvUpload;
    private ProgressBar pbUpload;
    private ImageView btnAttach;

    private final List<Chat> messages = new ArrayList<>();
    private ListenerRegistration roomReg;
    private ListenerRegistration msgReg;

    private Uri pendingCameraUri;
    private File pendingCameraFile;
    private ActivityResultLauncher<Uri> takePicture;
    private ActivityResultLauncher<Uri> takeVideo;
    private ActivityResultLauncher<String> pickMedia;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        roomId = roomId();
        if (roomId == null) {
            finish();
            return;
        }

        llMessages = findViewById(R.id.llMessages);
        llInput = findViewById(R.id.llInput);
        llUpload = findViewById(R.id.llUpload);
        scrollChat = findViewById(R.id.scrollChat);
        etMessage = findViewById(R.id.etMessage);
        tvInfo = findViewById(R.id.tvInfo);
        tvUpload = findViewById(R.id.tvUpload);
        pbUpload = findViewById(R.id.pbUpload);
        btnAttach = findViewById(R.id.btnAttach);

        takePicture = registerForActivityResult(new ActivityResultContracts.TakePicture(), saved -> {
            if (pendingCameraUri != null && hasCameraFile()) uploadMedia(pendingCameraUri);
        });
        takeVideo = registerForActivityResult(new ActivityResultContracts.TakeVideo(), thumb -> {
            if (pendingCameraUri != null && hasCameraFile()) uploadMedia(pendingCameraUri);
        });
        pickMedia = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) uploadMedia(uri);
        });

        findViewById(R.id.tvBack).setOnClickListener(v -> finish());
        findViewById(R.id.tvVideo).setOnClickListener(v -> toast("Video call belum tersedia"));
        findViewById(R.id.tvCall).setOnClickListener(v -> toast("Telepon belum tersedia"));
        findViewById(R.id.tvMenu).setOnClickListener(v -> openMembers());
        findViewById(R.id.llTitle).setOnClickListener(v -> openMembers());
        findViewById(R.id.btnSend).setOnClickListener(v -> sendMessage());
        btnAttach.setOnClickListener(v -> showAttachSheet());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (roomId == null) return;

        roomReg = FirebaseManager.getDb().collection("rooms").document(roomId)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) return;
                    if (!snap.exists()) { finish(); return; }
                    room = snap.toObject(Room.class);
                    if (room == null) return;

                    ((TextView) findViewById(R.id.tvTitle)).setText(room.title);
                    ((TextView) findViewById(R.id.tvDate)).setText(room.date);

                    // Kolom ketik hanya muncul untuk anggota room
                    boolean member = room.isMember(Session.uid());
                    llInput.setVisibility(member ? View.VISIBLE : View.GONE);
                    tvInfo.setVisibility(member ? View.GONE : View.VISIBLE);
                });

        msgReg = FirebaseManager.getDb().collection("rooms").document(roomId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .addSnapshotListener((qs, e) -> {
                    if (qs == null) return;
                    messages.clear();
                    for (DocumentSnapshot d : qs.getDocuments()) {
                        Chat c = d.toObject(Chat.class,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
                        if (c != null) messages.add(c);
                    }
                    showMessages();
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (roomReg != null) { roomReg.remove(); roomReg = null; }
        if (msgReg != null) { msgReg.remove(); msgReg = null; }
    }

    private void openMembers() {
        Intent i = new Intent(this, MembersActivity.class);
        i.putExtra("roomId", roomId);
        startActivity(i);
    }

    private void sendMessage() {
        String text = etMessage.getText().toString().trim();
        if (text.isEmpty()) return;
        String uid = Session.uid();
        if (uid == null) return;

        Chat chat = new Chat(uid, Session.name(), text);
        FirebaseManager.getDb().collection("rooms").document(roomId)
                .collection("messages").add(chat)
                .addOnFailureListener(e -> toast("Pesan gagal terkirim: " + e.getLocalizedMessage()));
        etMessage.setText("");
    }

    // ---------- Pilih / ambil media ----------

    private void showAttachSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View v = getLayoutInflater().inflate(R.layout.sheet_media, null);
        sheet.setContentView(v);

        v.findViewById(R.id.rowCameraPhoto).setOnClickListener(x -> {
            sheet.dismiss();
            takePhoto();
        });
        v.findViewById(R.id.rowCameraVideo).setOnClickListener(x -> {
            sheet.dismiss();
            recordVideo();
        });
        v.findViewById(R.id.rowGalleryPhoto).setOnClickListener(x -> {
            sheet.dismiss();
            pickMedia.launch("image/*");
        });
        v.findViewById(R.id.rowGalleryVideo).setOnClickListener(x -> {
            sheet.dismiss();
            pickMedia.launch("video/*");
        });

        sheet.show();
        View bottomSheet = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (bottomSheet != null) bottomSheet.setBackgroundColor(Color.TRANSPARENT);
    }

    private File newCameraFile(String name) {
        File dir = new File(getCacheDir(), "chat");
        if (!dir.exists() && !dir.mkdirs()) return null;
        return new File(dir, name);
    }

    private boolean hasCameraFile() {
        return pendingCameraFile != null
                && pendingCameraFile.exists()
                && pendingCameraFile.length() > 0;
    }

    private void takePhoto() {
        try {
            pendingCameraFile = newCameraFile("photo_" + System.currentTimeMillis() + ".jpg");
            if (pendingCameraFile == null) { toast("Folder media tidak bisa dibuat"); return; }
            pendingCameraUri = FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", pendingCameraFile);
            takePicture.launch(pendingCameraUri);
        } catch (Exception e) {
            toast("Kamera tidak tersedia: " + e.getLocalizedMessage());
        }
    }

    private void recordVideo() {
        try {
            pendingCameraFile = newCameraFile("video_" + System.currentTimeMillis() + ".mp4");
            if (pendingCameraFile == null) { toast("Folder media tidak bisa dibuat"); return; }
            pendingCameraUri = FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", pendingCameraFile);
            takeVideo.launch(pendingCameraUri);
        } catch (Exception e) {
            toast("Kamera tidak tersedia: " + e.getLocalizedMessage());
        }
    }

    // ---------- Unggah ke Cloudinary ----------

    private void uploadMedia(Uri uri) {
        String uid = Session.uid();
        if (uid == null) return;

        String mime = getContentResolver().getType(uri);
        if (mime == null) mime = "application/octet-stream";
        boolean isVideo = mime.startsWith("video/");

        long size = fileSize(uri);
        if (size <= 0 && pendingCameraFile != null && uri.equals(pendingCameraUri)) {
            size = pendingCameraFile.length();
        }

        if (isVideo && size > MAX_VIDEO_BYTES) {
            toast("Ukuran video maksimal 30 MB");
            return;
        }
        if (!isVideo && size > MAX_IMAGE_BYTES) {
            toast("Ukuran foto maksimal 10 MB");
            return;
        }

        final long uploadSize = size;
        setUploading(true, 0);
        CloudinaryUploader.upload(this, uri, mime, uploadSize, new CloudinaryUploader.UploadCallback() {
            @Override
            public void onProgress(int percent) {
                setUploading(true, percent);
            }

            @Override
            public void onSuccess(String secureUrl, boolean video) {
                Chat chat = new Chat(uid, Session.name(), "",
                        video ? Chat.TYPE_VIDEO : Chat.TYPE_IMAGE, secureUrl);

                FirebaseManager.getDb().collection("rooms").document(roomId)
                        .collection("messages").add(chat)
                        .addOnSuccessListener(doc -> setUploading(false, 100))
                        .addOnFailureListener(e -> {
                            setUploading(false, 0);
                            toast("Media gagal dikirim: " + e.getLocalizedMessage());
                        });
            }

            @Override
            public void onError(String message) {
                setUploading(false, 0);
                toast("Gagal mengunggah media: " + message);
            }
        });
    }

    private long fileSize(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.SIZE);
                if (idx >= 0 && !c.isNull(idx)) return c.getLong(idx);
            }
        } catch (Exception ignored) { }
        return -1;
    }

    private void setUploading(boolean uploading, int percent) {
        llUpload.setVisibility(uploading ? View.VISIBLE : View.GONE);
        btnAttach.setEnabled(!uploading);
        btnAttach.setAlpha(uploading ? 0.4f : 1f);
        if (uploading) {
            pbUpload.setProgress(percent);
            tvUpload.setText("Mengunggah mediaâ€¦ " + percent + "%");
        }
    }

    // ---------- Tampilan pesan ----------

    private void showMessages() {
        llMessages.removeAllViews();

        if (messages.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Belum ada pesan. Mulai percakapan!");
            empty.setTextColor(getColor(R.color.auth_sub));
            llMessages.addView(empty);
        }

        String uid = Session.uid();
        for (Chat c : messages) {
            boolean mine = uid != null && uid.equals(c.senderUid);

            // Pesan kita pakai layout hitam (kanan), pesan orang lain abu-abu (kiri)
            View item = getLayoutInflater().inflate(
                    mine ? R.layout.item_msg_mine : R.layout.item_msg_other, llMessages, false);

            if (!mine) {
                ((TextView) item.findViewById(R.id.tvSender)).setText(c.senderName);
            }

            if (c.hasMedia()) {
                bindMedia(item, c);
            } else {
                ((TextView) item.findViewById(R.id.tvText))
                        .setText(c.text == null ? "" : c.text);
            }
            llMessages.addView(item);
        }

        scrollChat.post(() -> scrollChat.fullScroll(View.FOCUS_DOWN));
    }

    private void bindMedia(View item, Chat c) {
        TextView tvText = item.findViewById(R.id.tvText);
        FrameLayout flMedia = item.findViewById(R.id.flMedia);
        ImageView ivMedia = item.findViewById(R.id.ivMedia);

        tvText.setVisibility(View.GONE);
        flMedia.setVisibility(View.VISIBLE);

        if (Chat.TYPE_IMAGE.equals(c.type)) {
            Glide.with(this)
                    .load(c.mediaUrl)
                    .centerCrop()
                    .into(ivMedia);
            flMedia.setOnClickListener(v -> openImage(c.mediaUrl));
        } else {
            ivMedia.setImageDrawable(null);
            ivMedia.setBackgroundColor(getColor(R.color.navy));
            item.findViewById(R.id.vScrim).setVisibility(View.VISIBLE);
            item.findViewById(R.id.ivPlay).setVisibility(View.VISIBLE);
            item.findViewById(R.id.tvMediaLabel).setVisibility(View.VISIBLE);
            flMedia.setOnClickListener(v -> openVideo(c.mediaUrl));
        }
    }

    private void openImage(String url) {
        android.app.Dialog dialog =
                new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(image, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        addCloseButton(root, dialog);
        Glide.with(this).load(url).into(image);
        image.setOnClickListener(v -> dialog.dismiss());

        dialog.setContentView(root);
        dialog.show();
    }

    private void openVideo(String url) {
        android.app.Dialog dialog =
                new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        VideoView video = new VideoView(this);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        root.addView(video, lp);

        MediaController controller = new MediaController(this);
        controller.setAnchorView(video);
        video.setMediaController(controller);
        video.setVideoURI(Uri.parse(url));
        video.setOnPreparedListener(mp -> video.start());
        video.setOnCompletionListener(mp -> dialog.dismiss());
        video.setOnErrorListener((mp, what, extra) -> {
            toast("Video tidak bisa diputar");
            dialog.dismiss();
            return true;
        });

        addCloseButton(root, dialog);
        dialog.setOnDismissListener(d -> video.stopPlayback());

        dialog.setContentView(root);
        dialog.show();
    }

    private void addCloseButton(FrameLayout root, android.app.Dialog dialog) {
        int size = (int) (44 * getResources().getDisplayMetrics().density);
        int pad = (int) (11 * getResources().getDisplayMetrics().density);

        ImageView close = new ImageView(this);
        close.setImageResource(R.drawable.ic_close);
        close.setBackgroundResource(R.drawable.bg_icon_button);
        close.setPadding(pad, pad, pad, pad);
        close.setContentDescription("Tutup");
        close.setOnClickListener(v -> dialog.dismiss());

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size, Gravity.TOP | Gravity.END);
        int margin = (int) (18 * getResources().getDisplayMetrics().density);
        int top = (int) (34 * getResources().getDisplayMetrics().density);
        lp.setMargins(0, top, margin, 0);
        root.addView(close, lp);
    }
}
