package com.example.sportmate;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends BaseActivity {

    private EditText etEmail;
    private EditText etPassword;
    private ImageView ivTogglePassword;
    private SwitchMaterial swRemember;
    private TextView tvError;
    private MaterialButton btnLogin;

    private FirebaseAuth auth;
    private boolean passwordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        auth = FirebaseManager.getAuth();

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        ivTogglePassword = findViewById(R.id.ivTogglePassword);
        swRemember = findViewById(R.id.swRemember);
        tvError = findViewById(R.id.tvError);
        btnLogin = findViewById(R.id.btnLogin);

        // Kalau sesi Firebase masih aktif, langsung masuk ke Home.
        if (auth.getCurrentUser() != null) {
            openHome();
            return;
        }

        boolean remember = AuthPrefs.isRemember(this);
        swRemember.setChecked(remember);
        if (remember) {
            etEmail.setText(AuthPrefs.savedEmail(this));
            etEmail.setSelection(etEmail.getText().length());
        }

        ivTogglePassword.setOnClickListener(v -> togglePassword());
        swRemember.setOnCheckedChangeListener((button, checked) -> {
            if (!checked) AuthPrefs.save(this, "", false);
        });

        btnLogin.setOnClickListener(v -> login());
        findViewById(R.id.tvGoRegister).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        findViewById(R.id.tvForgotPassword).setOnClickListener(v -> sendResetEmail());

        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                login();
                return true;
            }
            return false;
        });
    }

    private void togglePassword() {
        passwordVisible = !passwordVisible;
        int selection = etPassword.getSelectionEnd();

        if (passwordVisible) {
            etPassword.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            ivTogglePassword.setImageResource(R.drawable.ic_eye_off);
            ivTogglePassword.setContentDescription("Sembunyikan password");
        } else {
            etPassword.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            ivTogglePassword.setImageResource(R.drawable.ic_eye);
            ivTogglePassword.setContentDescription("Tampilkan password");
        }

        if (selection >= 0 && selection <= etPassword.getText().length()) {
            etPassword.setSelection(selection);
        }
    }

    private void login() {
        tvError.setText("");

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tvError.setText("Masukkan alamat email yang valid.");
            etEmail.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            tvError.setText("Password wajib diisi.");
            etPassword.requestFocus();
            return;
        }

        setLoading(true);

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    setLoading(false);

                    if (!task.isSuccessful()) {
                        tvError.setText(errorMessage(task.getException()));
                        return;
                    }

                    FirebaseUser user = auth.getCurrentUser();
                    if (user == null) {
                        tvError.setText("Login berhasil, tetapi sesi tidak ditemukan. Coba lagi.");
                        return;
                    }

                    AuthPrefs.save(this, email, swRemember.isChecked());
                    Session.setName(nameFromEmail(email));

                    // Profil diambil/dibuat di latar belakang. Login tetap berhasil
                    // walaupun Firestore sedang offline atau rules belum dipasang.
                    ensureProfileInBackground(user, email);

                    openHome();
                });
    }

    private void sendResetEmail() {
        tvError.setText("");
        String email = etEmail.getText().toString().trim();

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tvError.setText("Isi alamat email terlebih dahulu.");
            etEmail.requestFocus();
            return;
        }

        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(v ->
                        toast("Tautan reset password dikirim ke " + email))
                .addOnFailureListener(e -> tvError.setText(errorMessage(e)));
    }

    private void ensureProfileInBackground(FirebaseUser user, String email) {
        String uid = user.getUid();
        String profileEmail = TextUtils.isEmpty(email) && user.getEmail() != null
                ? user.getEmail() : email;
        FirebaseFirestore db = FirebaseManager.getDb();

        db.collection("users").document(uid).get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) {
                        db.collection("users").document(uid).set(
                                new User(uid, nameFromEmail(profileEmail),
                                        profileEmail, System.currentTimeMillis()));
                        return;
                    }
                    String savedName = snapshot.getString("name");
                    if (!TextUtils.isEmpty(savedName)) {
                        Session.setName(savedName);
                    }
                });
    }

    private void setLoading(boolean loading) {
        btnLogin.setEnabled(!loading);
        btnLogin.setText(loading ? "Memproses..." : "Masuk");
        etEmail.setEnabled(!loading);
        etPassword.setEnabled(!loading);
    }

    private String nameFromEmail(String email) {
        if (email == null) return "Pemain";
        int at = email.indexOf('@');
        String base = (at > 0 ? email.substring(0, at) : email)
                .replace('.', ' ')
                .replace('_', ' ')
                .trim();
        if (base.isEmpty()) return "Pemain";
        return base.substring(0, 1).toUpperCase() + base.substring(1);
    }

    private String errorMessage(Exception exception) {
        if (exception == null) return "Terjadi kesalahan. Silakan coba lagi.";
        if (exception instanceof FirebaseAuthInvalidUserException) {
            return "Akun tidak ditemukan. Silakan daftar terlebih dahulu.";
        }
        if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            return "Email atau password salah.";
        }
        if (exception instanceof FirebaseNetworkException) {
            return "Tidak ada koneksi internet. Periksa jaringan lalu coba lagi.";
        }
        if (exception instanceof FirebaseTooManyRequestsException) {
            return "Terlalu banyak percobaan. Coba lagi beberapa saat lagi.";
        }

        String message = exception.getLocalizedMessage();
        if (message == null) return "Login gagal. Silakan coba lagi.";
        String lower = message.toLowerCase();
        if (lower.contains("network error")) {
            return "Tidak ada koneksi internet. Periksa jaringan lalu coba lagi.";
        }
        if (lower.contains("password is invalid") || lower.contains("invalid_login_credentials")) {
            return "Email atau password salah.";
        }
        if (lower.contains("no user record") || lower.contains("user-not-found")) {
            return "Akun tidak ditemukan. Silakan daftar terlebih dahulu.";
        }
        return message;
    }

    private void openHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
