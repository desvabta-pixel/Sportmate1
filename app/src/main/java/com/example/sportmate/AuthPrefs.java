package com.example.sportmate;

import android.content.Context;
import android.content.SharedPreferences;

/** Menyimpan email terakhir supaya kolom login bisa terisi otomatis. */
public final class AuthPrefs {
    private static final String PREFS = "auth_prefs";
    private static final String KEY_EMAIL = "saved_email";
    private static final String KEY_REMEMBER = "remember";

    private AuthPrefs() { }

    public static boolean isRemember(Context context) {
        return prefs(context).getBoolean(KEY_REMEMBER, true);
    }

    public static String savedEmail(Context context) {
        return prefs(context).getString(KEY_EMAIL, "");
    }

    public static void save(Context context, String email, boolean remember) {
        SharedPreferences.Editor editor = prefs(context).edit();
        if (remember) {
            editor.putString(KEY_EMAIL, email).putBoolean(KEY_REMEMBER, true);
        } else {
            editor.remove(KEY_EMAIL).putBoolean(KEY_REMEMBER, false);
        }
        editor.apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
