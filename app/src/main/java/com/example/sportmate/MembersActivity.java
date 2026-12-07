package com.example.sportmate;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import android.widget.LinearLayout;

import androidx.appcompat.app.AlertDialog;

import com.google.firebase.firestore.ListenerRegistration;

public class MembersActivity extends BaseActivity {

    private String roomId;
    private Room room;
    private LinearLayout llMembers;
    private TextView tvAnggota;
    private TextView tvLeave;
    private TextView tvDelete;
    private ListenerRegistration reg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_members);

        roomId = roomId();
        if (roomId == null) {
            finish();
            return;
        }

        llMembers = findViewById(R.id.llMembers);
        tvAnggota = findViewById(R.id.tvAnggota);
        tvLeave = findViewById(R.id.tvLeave);
        tvDelete = findViewById(R.id.tvDelete);

        findViewById(R.id.tvBack).setOnClickListener(v -> finish());
        findViewById(R.id.tvActVideo).setOnClickListener(v -> toast("Video call belum tersedia"));
        findViewById(R.id.tvActCall).setOnClickListener(v -> toast("Telepon belum tersedia"));
        findViewById(R.id.tvActAdd).setOnClickListener(v ->
                toast("Pemain lain bergabung sendiri lewat tombol Join di detail room"));
        findViewById(R.id.tvReport).setOnClickListener(v -> reportClicked());
        tvLeave.setOnClickListener(v -> leaveClicked());
        tvDelete.setOnClickListener(v -> deleteClicked());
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
                    if (room != null) showMembers();
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (reg != null) { reg.remove(); reg = null; }
    }

    private void showMembers() {
        ((TextView) findViewById(R.id.tvRoomTitle)).setText(room.title);
        tvAnggota.setText("Anggota (" + room.getFilled() + "/" + room.max + ")");

        String me = Session.uid();
        tvLeave.setVisibility(room.isMember(me) ? View.VISIBLE : View.GONE);

        boolean isHost = room.hostUid != null && room.hostUid.equals(me);
        tvDelete.setVisibility(isHost ? View.VISIBLE : View.GONE);

        llMembers.removeAllViews();
        for (int i = 0; i < room.memberUids.size(); i++) {
            String uid = room.memberUids.get(i);
            String name = i < room.memberNames.size() ? room.memberNames.get(i) : "Pemain";

            View row = getLayoutInflater().inflate(R.layout.item_member, llMembers, false);

            TextView tvName = row.findViewById(R.id.tvName);
            tvName.setText(uid.equals(me) ? name + " (Kamu)" : name);

            // Anggota pertama adalah Admin
            if (i == 0) {
                row.findViewById(R.id.tvAdmin).setVisibility(View.VISIBLE);
            }

            row.setOnClickListener(v -> {
                Intent intent = new Intent(this, ProfileActivity.class);
                intent.putExtra("uid", uid);
                intent.putExtra("name", name);
                startActivity(intent);
            });

            llMembers.addView(row);
        }
    }

    private void reportClicked() {
        new AlertDialog.Builder(this)
                .setTitle("Laporkan grup?")
                .setMessage("Laporan akan dikirim ke tim Sportmate untuk ditinjau.")
                .setPositiveButton("Laporkan", (dialog, which) -> toast("Laporan terkirim"))
                .setNegativeButton("Batal", null)
                .show();
    }

    private void leaveClicked() {
        new AlertDialog.Builder(this)
                .setMessage("Anda yakin untuk meninggalkan room?")
                .setPositiveButton("Ya", (dialog, which) ->
                        RoomRepo.leave(roomId, error -> {
                            if (error != null) {
                                toast("Gagal keluar: " + error);
                                return;
                            }
                            toast("Kamu keluar dari room");
                            Intent i = new Intent(this, HomeActivity.class);
                            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                            startActivity(i);
                        }))
                .setNegativeButton("Batal", null)
                .show();
    }

    private void deleteClicked() {
        new AlertDialog.Builder(this)
                .setTitle("Hapus room?")
                .setMessage("Room ini akan dihapus untuk semua pemain dan tidak bisa dikembalikan.")
                .setPositiveButton("Hapus", (dialog, which) ->
                        RoomRepo.delete(roomId, error -> {
                            if (error != null) {
                                toast("Gagal menghapus: " + error);
                                return;
                            }
                            toast("Room dihapus");
                            Intent i = new Intent(this, HomeActivity.class);
                            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                            startActivity(i);
                        }))
                .setNegativeButton("Batal", null)
                .show();
    }
}
