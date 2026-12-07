package com.example.sportmate;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class CreateActivity extends BaseActivity {

    private EditText etTitle;
    private EditText etPlace;
    private EditText etTime;
    private EditText etMax;
    private EditText etDesc;
    private Spinner spSport;
    private Button btnDate;

    private String selectedDate = "";

    private final String[] months = {"Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create);

        etTitle = findViewById(R.id.etTitle);
        etPlace = findViewById(R.id.etPlace);
        etTime = findViewById(R.id.etTime);
        etMax = findViewById(R.id.etMax);
        etDesc = findViewById(R.id.etDesc);
        spSport = findViewById(R.id.spSport);
        btnDate = findViewById(R.id.btnDate);

        // Isi pilihan olahraga
        String[] sports = {"Basketball", "Futsal", "MiniSoccer"};
        spSport.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, sports));

        findViewById(R.id.tvClose).setOnClickListener(v -> finish());
        btnDate.setOnClickListener(v -> showDatePicker());
        findViewById(R.id.btnCreate).setOnClickListener(v -> createRoom());
    }

    private void showDatePicker() {
        Calendar c = Calendar.getInstance();

        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, year, month, day) -> {
                    selectedDate = day + " " + months[month] + " " + year;
                    btnDate.setText(selectedDate + " ▾");
                },
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private void createRoom() {
        String title = etTitle.getText().toString().trim();
        String place = etPlace.getText().toString().trim();
        String time = etTime.getText().toString().trim();
        String desc = etDesc.getText().toString().trim();
        String sport = spSport.getSelectedItem().toString();

        int max = 0;
        try {
            max = Integer.parseInt(etMax.getText().toString().trim());
        } catch (NumberFormatException e) {
            max = 0;
        }

        // Cek isian
        if (title.isEmpty()) {
            toast("Judul wajib diisi");
            return;
        }
        if (selectedDate.isEmpty()) {
            toast("Pilih tanggal dulu");
            return;
        }
        if (max < 2) {
            toast("Jumlah pemain minimal 2");
            return;
        }

        String uid = Session.uid();
        if (uid == null) {
            toast("Sesi login habis. Silakan login ulang");
            return;
        }

        // Buat room baru, kita otomatis jadi Admin (anggota pertama)
        Map<String, Object> data = new HashMap<>();
        data.put("title", title);
        data.put("sport", sport);
        data.put("place", place.isEmpty() ? "Lokasi belum diisi" : place);
        data.put("host", Session.name());
        data.put("hostUid", uid);
        data.put("date", selectedDate);
        data.put("time", time);
        data.put("level", "Have Fun");
        data.put("desc", desc);
        data.put("max", max);
        data.put("createdAt", System.currentTimeMillis());
        data.put("memberUids", new ArrayList<>(Collections.singletonList(uid)));
        data.put("memberNames", new ArrayList<>(Collections.singletonList(Session.name())));

        Button btn = findViewById(R.id.btnCreate);
        btn.setEnabled(false);

        FirebaseManager.getDb().collection("rooms").add(data)
                .addOnSuccessListener(ref -> {
                    toast("Room dibuat");
                    Intent i = new Intent(this, ChatActivity.class);
                    i.putExtra("roomId", ref.getId());
                    startActivity(i);
                    finish();
                })
                .addOnFailureListener(e -> {
                    btn.setEnabled(true);
                    toast("Gagal membuat room: " + e.getLocalizedMessage());
                });
    }
}
