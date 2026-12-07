package com.example.sportmate;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.firebase.firestore.ListenerRegistration;

public class DetailActivity extends BaseActivity {

    private String roomId;
    private Room room;
    private TextView tvCount;
    private Button btnAction;
    private Button btnDelete;
    private ListenerRegistration reg;
    private boolean busy = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        roomId = roomId();
        if (roomId == null) {
            finish();
            return;
        }

        tvCount = findViewById(R.id.tvCount);
        btnAction = findViewById(R.id.btnAction);
        btnDelete = findViewById(R.id.btnDelete);

        findViewById(R.id.tvBack).setOnClickListener(v -> finish());

        // Tombol lokasi: buka Google Maps
        findViewById(R.id.tvMap).setOnClickListener(v -> {
            if (room == null) return;
            try {
                Uri uri = Uri.parse("geo:0,0?q=" + Uri.encode(room.place));
                startActivity(new Intent(Intent.ACTION_VIEW, uri));
            } catch (Exception e) {
                toast("Aplikasi peta tidak ditemukan");
            }
        });

        btnAction.setOnClickListener(v -> onActionClick());
        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (roomId == null) return;
        reg = FirebaseManager.getDb().collection("rooms").document(roomId)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) return;
                    if (!snap.exists()) { finish(); return; }
                    room = snap.toObject(Room.class);
                    if (room != null) bind();
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (reg != null) { reg.remove(); reg = null; }
    }

    private void bind() {
        TextView tvImage = findViewById(R.id.tvImage);
        tvImage.setText(room.getEmoji());
        tvImage.setBackgroundColor(Color.parseColor(room.getColorHex()));

        ((TextView) findViewById(R.id.tvTitle)).setText(room.title);
        ((TextView) findViewById(R.id.tvPlace)).setText(room.place);
        ((TextView) findViewById(R.id.tvHost)).setText(room.host);
        ((TextView) findViewById(R.id.tvDateTime)).setText(room.date + ". " + room.time);
        ((TextView) findViewById(R.id.tvLevel)).setText("Level " + room.level);
        ((TextView) findViewById(R.id.tvDesc)).setText(room.desc);
        refreshButton();
    }

    // Tombol berubah sesuai kondisi: Join / Room Full / Buka Chat
    private void refreshButton() {
        tvCount.setText(room.getFilled() + "/" + room.max);

        boolean isHost = room.hostUid != null && room.hostUid.equals(Session.uid());
        btnDelete.setVisibility(isHost ? View.VISIBLE : View.GONE);

        if (room.isMember(Session.uid())) {
            setButton("Buka Chat", R.color.navy, R.color.white);
        } else if (room.isFull()) {
            setButton("Room Full", R.color.auth_field, R.color.auth_sub);
        } else {
            setButton("Join", R.color.navy, R.color.white);
        }
    }

    private void setButton(String text, int bgColor, int textColor) {
        btnAction.setText(text);
        btnAction.setBackgroundTintList(ColorStateList.valueOf(getColor(bgColor)));
        btnAction.setTextColor(getColor(textColor));
    }

    private void onActionClick() {
        if (room == null || busy) return;

        if (room.isMember(Session.uid())) {
            openChat();
        } else if (room.isFull()) {
            toast("Room sudah penuh");
        } else {
            busy = true;
            RoomRepo.join(roomId, error -> {
                busy = false;
                if (error == null) {
                    toast("Berhasil bergabung");
                    openChat();
                } else {
                    toast(error);
                }
            });
        }
    }

    private void openChat() {
        Intent i = new Intent(this, ChatActivity.class);
        i.putExtra("roomId", roomId);
        startActivity(i);
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Hapus room?")
                .setMessage("Room ini akan dihapus untuk semua pemain dan tidak bisa dikembalikan.")
                .setPositiveButton("Hapus", (dialog, which) -> {
                    btnDelete.setEnabled(false);
                    RoomRepo.delete(roomId, error -> {
                        btnDelete.setEnabled(true);
                        if (error != null) {
                            toast("Gagal menghapus: " + error);
                            return;
                        }
                        toast("Room dihapus");
                        finish();
                    });
                })
                .setNegativeButton("Batal", null)
                .show();
    }
}
