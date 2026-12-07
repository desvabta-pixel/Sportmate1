package com.example.sportmate;

/** Model profil pengguna yang disimpan di koleksi users Firestore. */
public class User {
    public String uid;
    public String name;
    public String email;
    public long createdAt;

    public User() { } // diperlukan Firestore saat membaca dokumen

    public User(String uid, String name, String email, long createdAt) {
        this.uid = uid;
        this.name = name;
        this.email = email;
        this.createdAt = createdAt;
    }
}
