package com.example.sportmate;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.GridLayout;
import android.widget.TextView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends BaseActivity {

    private GridLayout gridRooms;
    private TextView tvEmpty;
    private TextView tvFutsal;
    private TextView tvBasketball;
    private TextView tvMiniSoccer;

    private String filter = "";   // "" artinya tampilkan semua olahraga
    private final List<Room> rooms = new ArrayList<>();
    private ListenerRegistration reg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        gridRooms = findViewById(R.id.gridRooms);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvFutsal = findViewById(R.id.tvFutsal);
        tvBasketball = findViewById(R.id.tvBasketball);
        tvMiniSoccer = findViewById(R.id.tvMiniSoccer);

        tvFutsal.setOnClickListener(v -> chooseFilter("Futsal"));
        tvBasketball.setOnClickListener(v -> chooseFilter("Basketball"));
        tvMiniSoccer.setOnClickListener(v -> chooseFilter("MiniSoccer"));

        // Klik logo = buka profil sendiri
        findViewById(R.id.tvLogo).setOnClickListener(v -> {
            Intent i = new Intent(this, ProfileActivity.class);
            i.putExtra("uid", Session.uid());
            i.putExtra("name", Session.name());
            startActivity(i);
        });

        Session.refresh();
        setupBottomBar("home");
    }

    // Daftar room diperbarui otomatis (realtime) selama layar ini tampil
    @Override
    protected void onStart() {
        super.onStart();
        reg = FirebaseManager.getDb().collection("rooms")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((qs, e) -> {
                    if (qs == null) {
                        if (e != null) toast("Gagal memuat room: " + e.getLocalizedMessage());
                        return;
                    }
                    rooms.clear();
                    for (DocumentSnapshot d : qs.getDocuments()) {
                        Room r = d.toObject(Room.class);
                        if (r != null) rooms.add(r);
                    }
                    showRooms();
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (reg != null) { reg.remove(); reg = null; }
    }

    private void chooseFilter(String sport) {
        filter = filter.equals(sport) ? "" : sport;   // klik lagi = matikan filter
        showRooms();
    }

    private void showRooms() {
        setChip(tvFutsal, filter.equals("Futsal"));
        setChip(tvBasketball, filter.equals("Basketball"));
        setChip(tvMiniSoccer, filter.equals("MiniSoccer"));

        gridRooms.removeAllViews();
        int count = 0;

        for (Room r : rooms) {
            if (!filter.isEmpty() && !filter.equals(r.sport)) continue;
            count++;

            View card = getLayoutInflater().inflate(R.layout.item_room_card, gridRooms, false);

            TextView tvImage = card.findViewById(R.id.tvImage);
            tvImage.setText(r.getEmoji());
            tvImage.setBackgroundColor(Color.parseColor(r.getColorHex()));

            ((TextView) card.findViewById(R.id.tvTitle)).setText(r.title);
            ((TextView) card.findViewById(R.id.tvPlace)).setText(r.place);
            ((TextView) card.findViewById(R.id.tvDate)).setText(r.date + " " + r.time);
            ((TextView) card.findViewById(R.id.tvLevel)).setText("Level " + r.level);
            ((TextView) card.findViewById(R.id.tvCount)).setText(r.getFilled() + "/" + r.max);

            View dot = card.findViewById(R.id.viewDot);
            dot.setBackgroundResource(r.isFull() ? R.drawable.bg_dot_red : R.drawable.bg_dot_green);

            card.setOnClickListener(v -> {
                Intent i = new Intent(this, DetailActivity.class);
                i.putExtra("roomId", r.id);
                startActivity(i);
            });

            gridRooms.addView(card);
        }

        // Kalau jumlah kartu ganjil, tambah ruang kosong agar kartu terakhir tidak melebar penuh
        if (count % 2 == 1) {
            View spacer = new View(this);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = 1;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            spacer.setLayoutParams(lp);
            gridRooms.addView(spacer);
        }

        tvEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }

    private void setChip(TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
        chip.setTextColor(getColor(selected ? R.color.white : R.color.auth_text));
    }
}
