package com.example.sportmate;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

// Layar "Room Saya": daftar room yang sudah kita ikuti
public class MineActivity extends BaseActivity {

    private LinearLayout llRooms;
    private ListenerRegistration reg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mine);

        llRooms = findViewById(R.id.llRooms);
        setupBottomBar("mine");
    }

    @Override
    protected void onStart() {
        super.onStart();
        String uid = Session.uid();
        if (uid == null) return;

        reg = FirebaseManager.getDb().collection("rooms")
                .whereArrayContains("memberUids", uid)
                .addSnapshotListener((qs, e) -> {
                    if (qs == null) {
                        if (e != null) toast("Gagal memuat: " + e.getLocalizedMessage());
                        return;
                    }
                    List<Room> mine = new ArrayList<>();
                    for (DocumentSnapshot d : qs.getDocuments()) {
                        Room r = d.toObject(Room.class);
                        if (r != null) mine.add(r);
                    }
                    mine.sort((a, b) -> Long.compare(b.createdAt, a.createdAt));
                    showMyRooms(mine);
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (reg != null) { reg.remove(); reg = null; }
    }

    private void showMyRooms(List<Room> mine) {
        llRooms.removeAllViews();

        for (Room r : mine) {
            View row = getLayoutInflater().inflate(R.layout.item_room_row, llRooms, false);
            ((TextView) row.findViewById(R.id.tvTitle)).setText("[" + r.sport + "] " + r.title);
            ((TextView) row.findViewById(R.id.tvDetail)).setText(
                    r.place + "\n"
                            + "Tanggal : " + r.date + "\n"
                            + "Kedatangan : " + r.time + "\n"
                            + "Pemain : " + r.getFilled() + "/" + r.max);

            row.setOnClickListener(v -> {
                Intent i = new Intent(this, ChatActivity.class);
                i.putExtra("roomId", r.id);
                startActivity(i);
            });
            llRooms.addView(row);
        }

        if (mine.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Kamu belum bergabung di room manapun.");
            empty.setTextColor(getColor(R.color.auth_sub));
            llRooms.addView(empty);
        }
    }
}
