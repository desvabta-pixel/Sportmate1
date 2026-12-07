package com.example.sportmate;

import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/** Satu pesan. Disimpan di rooms/{roomId}/messages. */
public class Chat {
    public static final String TYPE_TEXT = "text";
    public static final String TYPE_IMAGE = "image";
    public static final String TYPE_VIDEO = "video";

    public String senderUid;
    public String senderName;
    public String text;

    /** "text", "image", atau "video". Pesan lama bisa null dan dianggap teks. */
    public String type;

    /** URL publik Cloudinary untuk pesan foto / video. */
    public String mediaUrl;

    @ServerTimestamp
    public Date createdAt;   // diisi server Firestore saat pesan dikirim

    public Chat() { } // diperlukan Firestore

    public Chat(String senderUid, String senderName, String text) {
        this.senderUid = senderUid;
        this.senderName = senderName;
        this.text = text;
        this.type = TYPE_TEXT;
    }

    public Chat(String senderUid, String senderName, String text, String type, String mediaUrl) {
        this.senderUid = senderUid;
        this.senderName = senderName;
        this.text = text;
        this.type = type;
        this.mediaUrl = mediaUrl;
    }

    public boolean hasMedia() {
        return (TYPE_IMAGE.equals(type) || TYPE_VIDEO.equals(type)) && mediaUrl != null;
    }
}
