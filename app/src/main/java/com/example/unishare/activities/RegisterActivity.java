package com.example.unishare.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.unishare.MainActivity;
import com.example.unishare.R;
import com.example.unishare.databinding.ActivityRegisterBinding;
import com.example.unishare.models.AuthRequest;
import com.example.unishare.models.AuthResponse;
import com.example.unishare.models.Profile;
import com.example.unishare.network.AuthService;
import com.example.unishare.network.ProfileService;
import com.example.unishare.network.RetrofitClient;
import com.example.unishare.utils.ErrorUtils;
import com.example.unishare.utils.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import com.example.unishare.utils.UIUtils;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private AuthService authService;
    private ProfileService profileService;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authService = RetrofitClient.getClient().create(AuthService.class);
        profileService = RetrofitClient.getClient().create(ProfileService.class);
        sessionManager = new SessionManager(this);

        binding.btnRegister.setOnClickListener(v -> handleRegistration());
        binding.tvLoginLink.setOnClickListener(v -> {
            finish();
            overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast);
        });
    }

    private void handleRegistration() {
        String fullName = binding.etFullName.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        // Validation
        boolean isValid = true;

        if (fullName.isEmpty()) {
            binding.tilFullName.setError("Full name is required");
            isValid = false;
        } else {
            binding.tilFullName.setError(null);
        }

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError("Enter a valid email address");
            isValid = false;
        } else {
            binding.tilEmail.setError(null);
        }

        if (password.length() < 6) {
            binding.tilPassword.setError("Password must be at least 6 characters");
            isValid = false;
        } else {
            binding.tilPassword.setError(null);
        }

        if (!isValid) return;

        setLoading(true);

        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("full_name", fullName);

        authService.signUp(new AuthRequest(email, password, data)).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse auth = response.body();

                    if (auth.getAccessToken() == null || auth.getAccessToken().isEmpty()) {
                        // No token: either email confirmation needed, or duplicate email.
                        // Supabase returns an empty identities array for duplicate emails.
                        boolean isDuplicate = false;
                        if (auth.getUser() != null) {
                            java.util.List<Object> identities = auth.getUser().getIdentities();
                            isDuplicate = (identities == null || identities.isEmpty());
                        }

                        if (isDuplicate) {
                            UIUtils.showErrorSnackbar(binding.getRoot(), "An account with this email already exists. Please sign in instead.");
                        } else {
                            // Genuine new user, email confirmation is required by Supabase
                            UIUtils.showSuccessSnackbar(binding.getRoot(), "Registration successful! Please check your email to confirm your account.");
                            binding.getRoot().postDelayed(() -> {
                                startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
                                finish();
                            }, 2000);
                        }
                    } else {
                        // Email confirmation is not required, proceed to create profile
                        createProfile(auth, fullName);
                    }
                } else {
                    String errorMsg = ErrorUtils.parseError(response.errorBody());
                    UIUtils.showErrorSnackbar(binding.getRoot(), errorMsg);
                }
            }

            @Override
            public void onFailure(Call<AuthResponse> call, Throwable t) {
                setLoading(false);
                UIUtils.showErrorSnackbar(binding.getRoot(), getString(R.string.error_network));
            }
        });
    }

    private void createProfile(AuthResponse authResponse, String name) {
        String token = "Bearer " + authResponse.getAccessToken();
        Profile profile = new Profile(authResponse.getUser().getId(), name, null, "", "");

        profileService.createProfile(token, profile).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                setLoading(false);
                if (response.isSuccessful()) {
                    sessionManager.saveSession(authResponse.getAccessToken(), authResponse.getUser().getId(), authResponse.getUser().getEmail());
                    sessionManager.saveUserProfile(name, "", "", "");
                    
                    Intent intent = new Intent(RegisterActivity.this, OnboardingActivity.class);
                    startActivity(intent);
                    finishAffinity();
                } else {
                    UIUtils.showErrorSnackbar(binding.getRoot(), "Profile setup failed");
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                setLoading(false);
                UIUtils.showErrorSnackbar(binding.getRoot(), "Profile setup failed: Network error");
            }
        });
    }

    private void setLoading(boolean isLoading) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnRegister.setVisibility(isLoading ? View.INVISIBLE : View.VISIBLE);
        binding.tilFullName.setEnabled(!isLoading);
        binding.tilEmail.setEnabled(!isLoading);
        binding.tilPassword.setEnabled(!isLoading);
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast);
    }
}
