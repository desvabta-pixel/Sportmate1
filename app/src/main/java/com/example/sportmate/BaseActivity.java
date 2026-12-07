package com.example.sportmate;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

// Semua Activity mewarisi class ini supaya kodenya tidak diulang-ulang.
public class BaseActivity extends AppCompatActivity {

    // Supaya tampilan tidak tertutup status bar, navigasi bawah, dan keyboard
    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);

        View content = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    protected void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    // Ambil id room (dokumen Firestore) yang dikirim lewat Intent
    protected String roomId() {
        return getIntent().getStringExtra("roomId");
    }

    // Menu bawah: tambah (+), home, dan room saya (jam pasir)
    protected void setupBottomBar(String current) {
        TextView navCreate = findViewById(R.id.tvNavCreate);
        TextView navHome = findViewById(R.id.tvNavHome);
        TextView navMine = findViewById(R.id.tvNavMine);

        if (current.equals("home")) {
            navHome.setBackgroundResource(R.drawable.bg_nav_selected);
        } else if (current.equals("mine")) {
            navMine.setBackgroundResource(R.drawable.bg_nav_selected);
        }

        tintNav(navCreate, false);
        tintNav(navHome, current.equals("home"));
        tintNav(navMine, current.equals("mine"));

        navCreate.setOnClickListener(v ->
                startActivity(new Intent(this, CreateActivity.class)));

        navHome.setOnClickListener(v -> {
            if (!current.equals("home")) {
                Intent i = new Intent(this, HomeActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(i);
            }
        });

        navMine.setOnClickListener(v -> {
            if (!current.equals("mine")) {
                startActivity(new Intent(this, MineActivity.class));
            }
        });
    }

    private void tintNav(TextView nav, boolean selected) {
        int color = getColor(selected ? R.color.navy : R.color.auth_sub);
        nav.setTextColor(color);
        nav.setCompoundDrawableTintList(ColorStateList.valueOf(color));
    }
}
