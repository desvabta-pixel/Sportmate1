package com.example.sportmate;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

/** Satu pintu akses ke layanan Firebase yang dipakai aplikasi. */
public final class FirebaseManager {
    private static FirebaseAuth auth;
    private static FirebaseFirestore db;

    private FirebaseManager() { }

    public static FirebaseAuth getAuth() {
        if (auth == null) auth = FirebaseAuth.getInstance();
        return auth;
    }

    public static FirebaseFirestore getDb() {
        if (db == null) db = FirebaseFirestore.getInstance();
        return db;
    }
}
