package com.example.sportmate;

import com.google.firebase.auth.FirebaseUser;

/** Info pengguna yang sedang login (pengganti DataStore.me). */
public final class Session {
    private static String name;

    private Session() { }

    public static String uid() {
        FirebaseUser u = FirebaseManager.getAuth().getCurrentUser();
        return u == null ? null : u.getUid();
    }

    public static String email() {
        FirebaseUser u = FirebaseManager.getAuth().getCurrentUser();
        return u == null || u.getEmail() == null ? "" : u.getEmail();
    }

    /** Nama tampilan. Kalau belum termuat, dipakai nama dari bagian depan email. */
    public static String name() {
        if (name != null && !name.isEmpty()) return name;
        String email = email();
        int at = email.indexOf('@');
        return at > 0 ? email.substring(0, at) : "Pemain";
    }

    /** Simpan nama sementara supaya layar berikutnya langsung menampilkan nama yang benar. */
    public static void setName(String value) {
        if (value != null && !value.trim().isEmpty()) name = value.trim();
    }

    /** Ambil nama terbaru dari Firestore (dipanggil saat Home dibuka). */
    public static void refresh() {
        String uid = uid();
        if (uid == null) return;
        FirebaseManager.getDb().collection("users").document(uid).get()
                .addOnSuccessListener(s -> {
                    String n = s.getString("name");
                    if (n != null && !n.isEmpty()) name = n;
                });
    }

    public static void clear() {
        name = null;
    }
}
