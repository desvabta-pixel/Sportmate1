package com.example.sportmate;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;

public class RegisterActivity extends BaseActivity {

    private EditText etName;
    private EditText etEmail;
    private EditText etPassword;
    private ImageView ivTogglePassword;
    private CheckBox cbAgree;
    private TextView tvError;
    private MaterialButton btnRegister;

    private FirebaseAuth auth;
    private boolean passwordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        auth = FirebaseManager.getAuth();

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        ivTogglePassword = findViewById(R.id.ivTogglePassword);
        cbAgree = findViewById(R.id.cbAgree);
        tvError = findViewById(R.id.tvError);
        btnRegister = findViewById(R.id.btnRegister);

        if (auth.getCurrentUser() != null) {
            openHome();
            return;
        }

        String savedEmail = AuthPrefs.savedEmail(this);
        if (AuthPrefs.isRemember(this) && !savedEmail.isEmpty()) {
            etEmail.setText(savedEmail);
        }

        ivTogglePassword.setOnClickListener(v -> togglePassword());
        btnRegister.setOnClickListener(v -> register());
        findViewById(R.id.tvGoLogin).setOnClickListener(v -> finish());

        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                register();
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

    private void register() {
        tvError.setText("");

        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (TextUtils.isEmpty(name)) {
            tvError.setText("Nama wajib diisi.");
            etName.requestFocus();
            return;
        }
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tvError.setText("Masukkan alamat email yang valid.");
            etEmail.requestFocus();
            return;
        }
        if (password.length() < 6) {
            tvError.setText("Password minimal 6 karakter.");
            etPassword.requestFocus();
            return;
        }
        if (!cbAgree.isChecked()) {
            tvError.setText("Centang persetujuan terlebih dahulu.");
            return;
        }

        setLoading(true);

        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    setLoading(false);

                    if (!task.isSuccessful()) {
                        tvError.setText(errorMessage(task.getException()));
                        return;
                    }

                    FirebaseUser user = auth.getCurrentUser();
                    if (user == null) {
                        tvError.setText("Akun berhasil dibuat, tetapi sesi tidak ditemukan.");
                        return;
                    }

                    AuthPrefs.save(this, email, true);
                    Session.setName(name);

                    // Simpan profil di latar belakang supaya pengguna langsung masuk.
                    FirebaseManager.getDb().collection("users").document(user.getUid())
                            .set(new User(user.getUid(), name, email, System.currentTimeMillis()))
                            .addOnFailureListener(e ->
                                    toast("Profil akan disinkronkan saat koneksi tersedia."));

                    openHome();
                });
    }

    private void setLoading(boolean loading) {
        btnRegister.setEnabled(!loading);
        btnRegister.setText(loading ? "Memproses..." : "Daftar");
        etName.setEnabled(!loading);
        etEmail.setEnabled(!loading);
        etPassword.setEnabled(!loading);
    }

    private String errorMessage(Exception exception) {
        if (exception == null) return "Terjadi kesalahan. Silakan coba lagi.";
        if (exception instanceof FirebaseAuthUserCollisionException) {
            return "Email sudah terdaftar. Silakan masuk.";
        }
        if (exception instanceof FirebaseAuthWeakPasswordException) {
            return "Password terlalu lemah. Gunakan minimal 6 karakter.";
        }
        if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            return "Format email tidak valid.";
        }
        if (exception instanceof FirebaseNetworkException) {
            return "Tidak ada koneksi internet. Periksa jaringan lalu coba lagi.";
        }
        if (exception instanceof FirebaseTooManyRequestsException) {
            return "Terlalu banyak percobaan. Coba lagi beberapa saat lagi.";
        }

        String message = exception.getLocalizedMessage();
        if (message == null) return "Pendaftaran gagal. Silakan coba lagi.";
        String lower = message.toLowerCase();
        if (lower.contains("email address is already in use")) {
            return "Email sudah terdaftar. Silakan masuk.";
        }
        if (lower.contains("network error")) {
            return "Tidak ada koneksi internet. Periksa jaringan lalu coba lagi.";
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
