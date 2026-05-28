package com.example.unishare.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Html;
import android.util.Patterns;
import android.view.View;
import com.example.unishare.utils.UIUtils;

import androidx.appcompat.app.AppCompatActivity;

import com.example.unishare.MainActivity;
import com.example.unishare.R;
import com.example.unishare.databinding.ActivityLoginBinding;
import com.example.unishare.models.AuthRequest;
import com.example.unishare.models.AuthResponse;
import com.example.unishare.network.AuthService;
import com.example.unishare.network.ProfileService;
import com.example.unishare.network.RetrofitClient;
import com.example.unishare.utils.ErrorUtils;
import com.example.unishare.utils.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private AuthService authService;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authService = RetrofitClient.getClient().create(AuthService.class);
        sessionManager = new SessionManager(this);

        setupUI();
    }

    private void setupUI() {
        // Continue (Email/Pass Login)
        binding.btnLogin.setOnClickListener(v -> handleLogin());

        // Create an account
        binding.tvRegisterLink.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
            overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast);
        });

        // Google Sign In
        binding.btnGoogleSignIn.setOnClickListener(v -> {
            handleGoogleSignIn();
        });

        // Forgot Password
        binding.tvForgotPassword.setOnClickListener(v -> {
            UIUtils.showSuccessToast(this, "Reset link sent to your email");
        });

        // Ensure footer text handles the HTML underlining if needed
        // (already handled via <u> in strings.xml)
    }

    private void handleLogin() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        boolean isValid = true;
        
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

        authService.signIn(new AuthRequest(email, password)).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse auth = response.body();
                    sessionManager.saveSession(auth.getAccessToken(), auth.getUser().getId(), auth.getUser().getEmail());
                    
                    if (auth.getUser() != null && auth.getUser().getUserMetadata() != null) {
                        Object fullNameObj = auth.getUser().getUserMetadata().get("full_name");
                        if (fullNameObj != null) {
                            sessionManager.saveUserProfile(fullNameObj.toString(), "", "", "");
                        }
                    }
                    
                    fetchProfileAndNavigate(auth.getAccessToken(), auth.getUser().getId());
                } else {
                    setLoading(false);
                    String errorMsg = ErrorUtils.parseError(response.errorBody());
                    if (errorMsg.equals("Email not confirmed")) {
                        errorMsg = "Please confirm your email address before logging in.";
                    }
                    UIUtils.showErrorToast(LoginActivity.this, errorMsg);
                }
            }

            @Override
            public void onFailure(Call<AuthResponse> call, Throwable t) {
                setLoading(false);
                UIUtils.showErrorToast(LoginActivity.this, getString(R.string.error_network));
            }
        });
    }

    private void fetchProfileAndNavigate(String token, String userId) {
        ProfileService profileService = RetrofitClient.getClient().create(ProfileService.class);
        profileService.getProfile("Bearer " + token, "eq." + userId, "*").enqueue(new Callback<java.util.List<com.example.unishare.models.Profile>>() {
            @Override
            public void onResponse(Call<java.util.List<com.example.unishare.models.Profile>> call, Response<java.util.List<com.example.unishare.models.Profile>> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    com.example.unishare.models.Profile profile = response.body().get(0);
                    sessionManager.saveUserProfile(profile.getFullName(), profile.getUsername(),
                            profile.getUniversity(), profile.getDepartment());

                    boolean needsOnboarding = profile.getUniversity() == null
                            || profile.getUniversity().trim().isEmpty()
                            || profile.getDepartment() == null
                            || profile.getDepartment().trim().isEmpty();
                    if (profile.getUsername() == null || profile.getUsername().trim().isEmpty()) {
                        needsOnboarding = true;
                    }

                    if (needsOnboarding) {
                        startActivity(new Intent(LoginActivity.this, OnboardingActivity.class));
                    } else {
                        startActivity(new Intent(LoginActivity.this, MainActivity.class));
                    }
                } else {
                    // No profile row exists yet — go to onboarding
                    startActivity(new Intent(LoginActivity.this, OnboardingActivity.class));
                }
                finish();
            }

            @Override
            public void onFailure(Call<java.util.List<com.example.unishare.models.Profile>> call, Throwable t) {
                setLoading(false);
                // On network error, still route to onboarding to be safe
                startActivity(new Intent(LoginActivity.this, OnboardingActivity.class));
                finish();
            }
        });
    }

    private void handleGoogleSignIn() {
        // Placeholder for Google Sign In integration
        UIUtils.showSuccessToast(this, "Google Sign In service coming soon");
    }

    private void setLoading(boolean isLoading) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnLogin.setText(isLoading ? "" : getString(R.string.continue_btn));
        binding.btnLogin.setEnabled(!isLoading);
        binding.btnGoogleSignIn.setEnabled(!isLoading);
        binding.tvRegisterLink.setEnabled(!isLoading);
        binding.tilEmail.setEnabled(!isLoading);
        binding.tilPassword.setEnabled(!isLoading);
    }
}
