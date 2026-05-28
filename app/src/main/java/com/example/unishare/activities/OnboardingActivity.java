package com.example.unishare.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.unishare.MainActivity;
import com.example.unishare.R;
import com.example.unishare.databinding.ActivityOnboardingBinding;
import com.example.unishare.models.Profile;
import com.example.unishare.network.ProfileService;
import com.example.unishare.network.RetrofitClient;
import com.example.unishare.utils.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OnboardingActivity extends AppCompatActivity {

    private ActivityOnboardingBinding binding;
    private ProfileService profileService;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        profileService = RetrofitClient.getClient().create(ProfileService.class);
        sessionManager = new SessionManager(this);

        binding.btnComplete.setOnClickListener(v -> saveProfile());
    }

    private void saveProfile() {
        String username = binding.etUsername.getText().toString().trim().toLowerCase();
        String university = binding.etUniversity.getText().toString().trim();
        String department = binding.etDepartment.getText().toString().trim();

        if (username.isEmpty()) {
            binding.tilUsername.setError(getString(R.string.username_required));
            return;
        } else if (!username.matches("^[a-z0-9._]{3,20}$")) {
            binding.tilUsername.setError(getString(R.string.username_invalid));
            return;
        } else {
            binding.tilUsername.setError(null);
        }

        if (university.isEmpty()) {
            binding.tilUniversity.setError("University is required");
            return;
        } else {
            binding.tilUniversity.setError(null);
        }

        if (department.isEmpty()) {
            binding.tilDepartment.setError("Department is required");
            return;
        } else {
            binding.tilDepartment.setError(null);
        }

        setLoading(true);

        String token = "Bearer " + sessionManager.getToken();
        String userId = sessionManager.getUserId();
        String userName = sessionManager.getUserName();
        
        Profile profile = new Profile(userId, userName, username, university, department);

        profileService.upsertProfile(token, "resolution=merge-duplicates", profile).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                setLoading(false);
                if (response.isSuccessful()) {
                    sessionManager.saveUserProfile(userName, username, university, department);
                    startActivity(new Intent(OnboardingActivity.this, MainActivity.class));
                    finishAffinity();
                } else {
                    String error = com.example.unishare.utils.ErrorUtils.parseError(response.errorBody());
                    if (error != null && error.toLowerCase().contains("duplicate key")) {
                        binding.tilUsername.setError(getString(R.string.username_taken));
                    } else {
                        com.example.unishare.utils.UIUtils.showErrorSnackbar(binding.getRoot(), "Failed to save profile. Please try again.");
                    }
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                setLoading(false);
                com.example.unishare.utils.UIUtils.showErrorSnackbar(binding.getRoot(), "Network error. Please check your connection.");
            }
        });
    }

    private void setLoading(boolean isLoading) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnComplete.setVisibility(isLoading ? View.INVISIBLE : View.VISIBLE);
        binding.tilUsername.setEnabled(!isLoading);
        binding.tilUniversity.setEnabled(!isLoading);
        binding.tilDepartment.setEnabled(!isLoading);
    }
}
