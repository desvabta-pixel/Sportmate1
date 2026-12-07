package com.example.sportmate;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;

import java.util.ArrayList;
import java.util.List;

/** Satu Room = satu pertandingan. Disimpan di koleksi "rooms" Firestore. */
public class Room {
    @DocumentId
    public String id;

    public String title;
    public String sport;      // Futsal / Basketball / MiniSoccer
    public String place;
    public String host;       // nama pembuat room
    public String hostUid;
    public String date;
    public String time;
    public String level;      // Pemula / Have Fun / Mahir / Ahli
    public String desc;
    public int max;           // jumlah pemain maksimal
    public long createdAt;

    // Dua list ini sejajar: indeks 0 = Admin (pembuat room)
    public List<String> memberUids = new ArrayList<>();
    public List<String> memberNames = new ArrayList<>();

    public Room() { } // diperlukan Firestore

    @Exclude
    public int getFilled() {
        return memberUids == null ? 0 : memberUids.size();
    }

    @Exclude
    public boolean isFull() {
        return getFilled() >= max;
    }

    @Exclude
    public boolean isMember(String uid) {
        return uid != null && memberUids != null && memberUids.contains(uid);
    }

    @Exclude
    public String getEmoji() {
        String s = sport == null ? "" : sport;
        switch (s) {
            case "Basketball": return "🏀";
            case "Futsal": return "⚽";
            default: return "🥅";
        }
    }

    @Exclude
    public String getColorHex() {
        String s = sport == null ? "" : sport;
        switch (s) {
            case "Basketball": return "#FCE3CC";
            case "Futsal": return "#D8F0E2";
            default: return "#DCEBFA";
        }
    }
}
