package com.example.unishare.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.example.unishare.R;
import com.example.unishare.databinding.ActivityCreatePostBinding;
import com.example.unishare.models.Post;
import com.example.unishare.models.PostCreateRequest;
import com.example.unishare.models.PostUpdateRequest;
import com.example.unishare.models.Profile;
import com.google.gson.Gson;
import com.example.unishare.network.PostService;
import com.example.unishare.network.ProfileService;
import com.example.unishare.network.RetrofitClient;
import com.example.unishare.network.StorageService;
import com.example.unishare.utils.PostCategory;
import com.example.unishare.utils.ResourceFileUtils;
import com.example.unishare.utils.SessionManager;
import com.example.unishare.utils.UIUtils;
import com.google.android.material.snackbar.Snackbar;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CreatePostActivity extends AppCompatActivity {

    public static final String EXTRA_EDIT_POST_JSON = "edit_post_json";

    private ActivityCreatePostBinding binding;
    private PostService postService;
    private ProfileService profileService;
    private StorageService storageService;
    private SessionManager sessionManager;
    private ExecutorService executor;

    private String selectedCategory;
    private String editingPostId;
    private String existingResourcePath;
    private String existingResourceName;
    private String existingResourceMime;
    private ResourceFileUtils.PickedFile pickedFile;

    private final ActivityResultLauncher<String[]> pickFileLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::onFilePicked);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreatePostBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        applyBrandedStatusBar();
        setupStatusBarInset();
        setupWindowInsets();

        postService = RetrofitClient.getClient().create(PostService.class);
        profileService = RetrofitClient.getClient().create(ProfileService.class);
        storageService = new StorageService();
        sessionManager = new SessionManager(this);
        executor = Executors.newSingleThreadExecutor();

        String editJson = getIntent().getStringExtra(EXTRA_EDIT_POST_JSON);
        if (editJson != null) {
            setupEditMode(editJson);
        } else {
            binding.etUniversity.setText(sessionManager.getUserUni());
            binding.etDepartment.setText(sessionManager.getUserDept());
            String presetCategory = getIntent().getStringExtra("preset_category");
            String initialCategory = PostCategory.CAMPUS.equals(presetCategory)
                    ? PostCategory.CAMPUS
                    : PostCategory.ACADEMIC;
            binding.toggleCategory.post(() -> applyCategorySelection(initialCategory));
        }

        binding.toggleCategory.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btnCategoryAcademic) {
                selectedCategory = PostCategory.ACADEMIC;
            } else if (checkedId == R.id.btnCategoryCampus) {
                selectedCategory = PostCategory.CAMPUS;
                clearPickedFile();
            }
            updateResourceSectionVisibility();
        });

        binding.btnAttachResource.setOnClickListener(v -> pickFileLauncher.launch(new String[]{
                "application/pdf",
                "application/msword",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "text/plain"
        }));

        binding.btnRemoveResource.setOnClickListener(v -> clearPickedFile());
        binding.btnPost.setOnClickListener(v -> handleSubmitPost());
    }

    private void setupEditMode(String editJson) {
        Post post = new Gson().fromJson(editJson, Post.class);
        if (post == null || post.getId() == null) {
            finish();
            return;
        }
        editingPostId = post.getId();
        binding.tvCreatePostHeaderTitle.setText(R.string.edit_post);
        binding.tvCreatePostHeaderSubtitle.setText(R.string.edit_post_subtitle);
        binding.btnPost.setText(R.string.save_changes);

        binding.etTitle.setText(post.getTitle());
        binding.etContent.setText(post.getContent());
        binding.etUniversity.setText(post.getUniversity() != null ? post.getUniversity() : "");
        binding.etDepartment.setText(post.getDepartment() != null ? post.getDepartment() : "");
        binding.etCourse.setText(post.getCourse() != null ? post.getCourse() : "");

        binding.toggleCategory.post(() -> applyCategorySelection(post.getCategory()));

        if (post.hasResource()) {
            existingResourcePath = post.getResourcePath();
            existingResourceName = post.getResourceName();
            existingResourceMime = post.getResourceMime();
            binding.cardSelectedResource.setVisibility(View.VISIBLE);
            binding.tvSelectedFileName.setText(existingResourceName);
        }
    }

    private void onFilePicked(Uri uri) {
        if (uri == null) return;
        try {
            final int takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
            getContentResolver().takePersistableUriPermission(uri, takeFlags);
        } catch (SecurityException ignored) {
            // Some providers do not support persistable permissions
        }

        setLoading(true, getString(R.string.uploading_resource));
        executor.execute(() -> {
            try {
                ResourceFileUtils.PickedFile file = ResourceFileUtils.readPickedFile(this, uri);
                runOnUiThread(() -> {
                    pickedFile = file;
                    binding.cardSelectedResource.setVisibility(View.VISIBLE);
                    binding.tvSelectedFileName.setText(file.displayName);
                    setLoading(false, null);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    setLoading(false, null);
                    Snackbar.make(binding.getRoot(), e.getMessage(), Snackbar.LENGTH_LONG).show();
                });
            }
        });
    }

    private void clearPickedFile() {
        pickedFile = null;
        binding.cardSelectedResource.setVisibility(View.GONE);
        binding.tvSelectedFileName.setText("");
    }

    private void applyCategorySelection(String category) {
        selectedCategory = PostCategory.normalize(category);
        int buttonId = PostCategory.isAcademic(selectedCategory)
                ? R.id.btnCategoryAcademic
                : R.id.btnCategoryCampus;
        if (binding.toggleCategory.getCheckedButtonId() != buttonId) {
            binding.toggleCategory.check(buttonId);
        }
        updateResourceSectionVisibility();
    }

    private void updateResourceSectionVisibility() {
        boolean academic = PostCategory.isAcademic(selectedCategory);
        binding.layoutAcademicResource.setVisibility(academic ? View.VISIBLE : View.GONE);
        binding.tilCourse.setVisibility(academic ? View.VISIBLE : View.GONE);
        binding.tilCourse.setHint(getString(academic ? R.string.course_required : R.string.course_optional));
        binding.tilTitle.setHint(getString(academic ? R.string.academic_title_hint : R.string.campus_title_hint));
        binding.tilContent.setHint(getString(academic ? R.string.academic_content_hint : R.string.campus_content_hint));
        binding.tvRequiredFields.setText(getString(
                academic ? R.string.required_fields_academic : R.string.required_fields_campus
        ));

        if (!academic) {
            clearPickedFile();
            binding.etCourse.setText("");
            binding.tilCourse.setError(null);
        }
    }

    private void handleSubmitPost() {
        String title = binding.etTitle.getText().toString().trim();
        String university = binding.etUniversity.getText().toString().trim();
        String department = binding.etDepartment.getText().toString().trim();
        String course = binding.etCourse.getText().toString().trim();
        String content = binding.etContent.getText().toString().trim();

        if (!validateForm(title, university, department, course, content)) {
            return;
        }

        boolean willUpload = PostCategory.ACADEMIC.equals(selectedCategory) && pickedFile != null;
        setLoading(true, willUpload ? getString(R.string.uploading_resource) : null);

        executor.execute(() -> {
            StorageService.UploadResult uploadResult = null;
            try {
                if (willUpload) {
                    String token = sessionManager.getToken();
                    uploadResult = storageService.uploadAcademicResource(
                            token,
                            sessionManager.getUserId(),
                            pickedFile.bytes,
                            pickedFile.displayName,
                            pickedFile.mimeType
                    );
                }
                StorageService.UploadResult finalUpload = uploadResult;
                runOnUiThread(() -> submitPost(title, university, department, course, content, finalUpload));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    setLoading(false, null);
                    UIUtils.showErrorToast(CreatePostActivity.this, getString(R.string.resource_upload_failed));
                });
            }
        });
    }

    private void submitPost(String title, String university, String department, String course,
                            String content, StorageService.UploadResult uploadResult) {
        if (editingPostId != null) {
            updatePost(title, university, department, course, content, uploadResult);
            return;
        }

        String token = "Bearer " + sessionManager.getToken();
        PostCreateRequest post = new PostCreateRequest(
                sessionManager.getUserId(),
                selectedCategory,
                title,
                content,
                university,
                department,
                course.isEmpty() ? null : course
        );

        if (uploadResult != null) {
            post.setResource(uploadResult.storagePath, uploadResult.fileName, uploadResult.mimeType);
        }

        Profile profile = new Profile(
                sessionManager.getUserId(),
                sessionManager.getUserName(),
                sessionManager.getUserUsername(),
                university,
                department
        );

        profileService.upsertProfile(token, "resolution=merge-duplicates,return=minimal", profile)
                .enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    createPostRequest(token, post);
                } else {
                    setLoading(false, null);
                    UIUtils.showErrorToast(CreatePostActivity.this, getString(R.string.profile_sync_failed));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                setLoading(false, null);
                UIUtils.showErrorToast(CreatePostActivity.this, getString(R.string.error_network));
            }
        });
    }

    private void updatePost(String title, String university, String department, String course,
                          String content, StorageService.UploadResult uploadResult) {
        String token = "Bearer " + sessionManager.getToken();
        PostUpdateRequest update = new PostUpdateRequest(
                selectedCategory,
                title,
                content,
                university,
                department,
                course.isEmpty() ? null : course
        );
        if (uploadResult != null) {
            update.setResource(uploadResult.storagePath, uploadResult.fileName, uploadResult.mimeType);
        }

        postService.updatePost(token, "eq." + editingPostId, "return=minimal", update)
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        setLoading(false, null);
                        if (response.isSuccessful()) {
                            UIUtils.showSuccessToast(CreatePostActivity.this,
                                    getString(R.string.post_updated_success));
                            finish();
                            return;
                        }
                        String serverError = extractServerError(response);
                        UIUtils.showErrorToast(CreatePostActivity.this,
                                serverError != null ? serverError : getString(R.string.post_failed_generic));
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        setLoading(false, null);
                        UIUtils.showErrorToast(CreatePostActivity.this, getString(R.string.error_network));
                    }
                });
    }

    private void createPostRequest(String token, PostCreateRequest post) {
        postService.createPost(token, "return=minimal", post).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                setLoading(false, null);
                if (response.isSuccessful()) {
                    UIUtils.showSuccessToast(CreatePostActivity.this, getString(R.string.post_success));
                    finish();
                    return;
                }
                String serverError = extractServerError(response);
                UIUtils.showErrorToast(CreatePostActivity.this,
                        serverError != null ? serverError : getString(R.string.post_failed_generic));
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                setLoading(false, null);
                UIUtils.showErrorToast(CreatePostActivity.this, getString(R.string.error_network));
            }
        });
    }

    private String extractServerError(Response<?> response) {
        try {
            if (response.errorBody() == null) return null;
            String raw = response.errorBody().string();
            if (raw == null || raw.trim().isEmpty()) return null;
            org.json.JSONObject json = new org.json.JSONObject(raw);
            if (json.has("message")) return json.getString("message");
            if (json.has("hint")) return json.getString("hint");
            if (json.has("details")) return json.getString("details");
            return raw;
        } catch (Exception ignored) {
            return null;
        }
    }

    private boolean validateForm(String title, String university, String department,
                                 String course, String content) {
        boolean isValid = true;
        boolean academic = PostCategory.isAcademic(selectedCategory);

        if (selectedCategory == null) {
            Snackbar.make(binding.getRoot(), R.string.post_category_required, Snackbar.LENGTH_LONG).show();
            isValid = false;
        }

        if (title.isEmpty()) {
            binding.tilTitle.setError(getString(R.string.title_required_error));
            isValid = false;
        } else {
            binding.tilTitle.setError(null);
        }

        if (academic && course.isEmpty()) {
            binding.tilCourse.setError(getString(R.string.course_required_error));
            isValid = false;
        } else {
            binding.tilCourse.setError(null);
        }

        if (university.isEmpty()) {
            binding.tilUniversity.setError(getString(R.string.university_required_error));
            isValid = false;
        } else {
            binding.tilUniversity.setError(null);
        }

        if (department.isEmpty()) {
            binding.tilDepartment.setError(getString(R.string.department_required_error));
            isValid = false;
        } else {
            binding.tilDepartment.setError(null);
        }

        if (content.length() < 10) {
            binding.tilContent.setError(getString(R.string.content_required_error));
            isValid = false;
        } else {
            binding.tilContent.setError(null);
        }

        return isValid;
    }

    private void applyBrandedStatusBar() {
        getWindow().setStatusBarColor(ContextCompat.getColor(this, R.color.primary));
        WindowInsetsControllerCompat controller =
                ViewCompat.getWindowInsetsController(getWindow().getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(false);
        }
    }

    private void setupStatusBarInset() {
        final int extraTop = getResources().getDimensionPixelSize(
                R.dimen.feed_header_status_bar_extra_padding);
        ViewCompat.setOnApplyWindowInsetsListener(binding.createPostHeader, (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(v.getPaddingLeft(), topInset + extraTop, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
        ViewCompat.requestApplyInsets(binding.createPostHeader);
    }

    private void setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            ConstraintLayout.LayoutParams lp =
                    (ConstraintLayout.LayoutParams) binding.publishBar.getLayoutParams();
            lp.bottomMargin = bottomInset;
            binding.publishBar.setLayoutParams(lp);
            return insets;
        });
        ViewCompat.requestApplyInsets(binding.getRoot());
    }

    private void setLoading(boolean isLoading, String loadingMessage) {
        binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnPost.setEnabled(!isLoading);
        if (loadingMessage != null && isLoading) {
            binding.btnPost.setText(loadingMessage);
        } else {
            binding.btnPost.setText(editingPostId != null
                    ? R.string.save_changes
                    : R.string.post_experience);
        }
        binding.toggleCategory.setEnabled(!isLoading);
        binding.btnAttachResource.setEnabled(!isLoading);
        binding.etTitle.setEnabled(!isLoading);
        binding.etContent.setEnabled(!isLoading);
        binding.etUniversity.setEnabled(!isLoading);
        binding.etDepartment.setEnabled(!isLoading);
        binding.etCourse.setEnabled(!isLoading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null) {
            executor.shutdown();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
