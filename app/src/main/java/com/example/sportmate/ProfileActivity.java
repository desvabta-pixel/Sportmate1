package com.example.sportmate;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

public class ProfileActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        String name = getIntent().getStringExtra("name");
        String uid = getIntent().getStringExtra("uid");
        if (name == null) name = "Pemain";

        TextView tvName = findViewById(R.id.tvName);
        TextView tvClub = findViewById(R.id.tvClub);
        TextView tvFokus = findViewById(R.id.tvFokus);
        TextView tvKesibukan = findViewById(R.id.tvKesibukan);
        TextView tvDeskripsi = findViewById(R.id.tvDeskripsi);
        TextView tvLogout = findViewById(R.id.tvLogout);

        tvName.setText(name.toUpperCase());
        tvFokus.setText("Fokus : -");
        tvKesibukan.setText("Kesibukan : -");
        tvDeskripsi.setText("Deskripsi : Belum ada deskripsi.");

        boolean isMe = uid != null && uid.equals(Session.uid());
        if (isMe) {
            tvClub.setText(Session.email());
            tvLogout.setVisibility(View.VISIBLE);
            tvLogout.setOnClickListener(v -> logout());
        } else {
            tvClub.setText("Pemain Sportmate");
        }

        findViewById(R.id.tvBack).setOnClickListener(v -> finish());
    }

    private void logout() {
        FirebaseManager.getAuth().signOut();
        Session.clear();
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
