package com.example.sportmate;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.ArrayList;
import java.util.List;

/** Operasi join / keluar room. Memakai transaksi supaya jumlah pemain tidak bisa melebihi batas. */
public final class RoomRepo {

    public interface Callback {
        /** error == null artinya berhasil. */
        void done(String error);
    }

    private RoomRepo() { }

    public static void join(String roomId, Callback cb) {
        final String uid = Session.uid();
        final String name = Session.name();
        if (uid == null) { cb.done("Belum login"); return; }

        FirebaseFirestore db = FirebaseManager.getDb();
        DocumentReference ref = db.collection("rooms").document(roomId);

        db.runTransaction(tr -> {
            DocumentSnapshot snap = tr.get(ref);
            Room r = snap.toObject(Room.class);
            if (r == null) {
                throw new FirebaseFirestoreException("Room tidak ditemukan",
                        FirebaseFirestoreException.Code.NOT_FOUND);
            }
            if (r.isMember(uid)) return null;
            if (r.isFull()) {
                throw new FirebaseFirestoreException("Room sudah penuh",
                        FirebaseFirestoreException.Code.ABORTED);
            }
            List<String> uids = new ArrayList<>(r.memberUids);
            List<String> names = new ArrayList<>(r.memberNames);
            uids.add(uid);
            names.add(name);
            tr.update(ref, "memberUids", uids, "memberNames", names);
            return null;
        }).addOnSuccessListener(v -> cb.done(null))
          .addOnFailureListener(e -> cb.done(e.getMessage()));
    }

    /** Hapus room. Hanya pembuat room (hostUid) yang boleh memanggil ini. */
    public static void delete(String roomId, Callback cb) {
        final String uid = Session.uid();
        if (uid == null) { cb.done("Belum login"); return; }

        FirebaseFirestore db = FirebaseManager.getDb();
        DocumentReference ref = db.collection("rooms").document(roomId);

        db.runTransaction(tr -> {
            DocumentSnapshot snap = tr.get(ref);
            Room r = snap.toObject(Room.class);
            if (r == null) return null;
            if (r.hostUid == null || !r.hostUid.equals(uid)) {
                throw new FirebaseFirestoreException("Hanya pembuat room yang bisa menghapus",
                        FirebaseFirestoreException.Code.PERMISSION_DENIED);
            }
            tr.delete(ref);
            return null;
        }).addOnSuccessListener(v -> cb.done(null))
          .addOnFailureListener(e -> cb.done(e.getMessage()));
    }

    public static void leave(String roomId, Callback cb) {
        final String uid = Session.uid();
        if (uid == null) { cb.done("Belum login"); return; }

        FirebaseFirestore db = FirebaseManager.getDb();
        DocumentReference ref = db.collection("rooms").document(roomId);

        db.runTransaction(tr -> {
            DocumentSnapshot snap = tr.get(ref);
            Room r = snap.toObject(Room.class);
            if (r == null) return null;
            int idx = r.memberUids.indexOf(uid);
            if (idx < 0) return null;

            List<String> uids = new ArrayList<>(r.memberUids);
            List<String> names = new ArrayList<>(r.memberNames);
            uids.remove(idx);
            if (idx < names.size()) names.remove(idx);

            if (uids.isEmpty()) {
                tr.delete(ref);   // anggota terakhir keluar -> room dihapus
            } else {
                tr.update(ref, "memberUids", uids, "memberNames", names);
            }
            return null;
        }).addOnSuccessListener(v -> cb.done(null))
          .addOnFailureListener(e -> cb.done(e.getMessage()));
    }
}
