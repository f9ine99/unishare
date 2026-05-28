package com.example.unishare.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import com.example.unishare.utils.CategoryUiUtils;
import com.example.unishare.utils.TimeUtils;

import com.example.unishare.R;
import com.example.unishare.databinding.ActivityPostDetailBinding;
import com.example.unishare.models.Like;
import com.example.unishare.models.Post;
import com.example.unishare.network.LikeService;
import com.example.unishare.network.RetrofitClient;
import com.example.unishare.network.StorageService;
import com.example.unishare.utils.SessionManager;
import com.google.android.material.snackbar.Snackbar;
import com.google.gson.Gson;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PostDetailActivity extends AppCompatActivity {

    private ActivityPostDetailBinding binding;
    private Post post;
    private SessionManager sessionManager;
    private LikeService likeService;
    private StorageService storageService;
    private ExecutorService executor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPostDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        likeService = RetrofitClient.getClient().create(LikeService.class);
        storageService = new StorageService();
        executor = Executors.newSingleThreadExecutor();

        String postJson = getIntent().getStringExtra("post_json");
        if (postJson != null) {
            post = new Gson().fromJson(postJson, Post.class);
            setupUI();
        } else {
            finish();
        }

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("");
        }
        binding.toolbar.setNavigationOnClickListener(v -> supportFinishAfterTransition());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (isPostOwner()) {
            getMenuInflater().inflate(R.menu.menu_post_detail, menu);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_edit_post) {
            Intent intent = new Intent(this, CreatePostActivity.class);
            intent.putExtra(CreatePostActivity.EXTRA_EDIT_POST_JSON, new Gson().toJson(post));
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private boolean isPostOwner() {
        return post != null
                && post.getUserId() != null
                && post.getUserId().equals(sessionManager.getUserId());
    }

    private void setupUI() {
        CategoryUiUtils.bindCategoryBadge(binding.tvDetailCategory, post.getCategory());
        binding.tvDetailTitle.setText(post.getTitle());
        binding.tvDetailContent.setText(post.getContent());
        
        String authorName = (post.getAuthorProfile() != null) ? post.getAuthorProfile().getFullName() : "UniShare User";
        binding.tvDetailAuthor.setText(authorName);
        String initialChar = authorName.isEmpty() ? "U" : authorName.substring(0, 1).toUpperCase();
        binding.tvDetailInitial.setText(initialChar);
        binding.tvDetailInitial.setBackground(getInitialGradient(initialChar.charAt(0)));
        
        String timeAgo = TimeUtils.getTimeAgo(post.getCreatedAt());
        String readingTime = getReadingTime(post.getContent());
        String uni = post.getUniversity() != null ? post.getUniversity() : "";
        String dept = post.getDepartment() != null ? post.getDepartment() : "";
        String meta = uni + " • " + dept + " • " + timeAgo + " • " + readingTime;
        binding.tvDetailMeta.setText(meta);

        if (post.getCourse() != null && !post.getCourse().isEmpty()) {
            binding.tvDetailCourse.setVisibility(View.VISIBLE);
            binding.tvDetailCourse.setText(post.getCourse().toUpperCase());
        }

        if (post.hasResource()) {
            binding.btnOpenResource.setVisibility(View.VISIBLE);
            binding.btnOpenResource.setText(getString(R.string.open_resource) + ": " + post.getResourceName());
            binding.btnOpenResource.setOnClickListener(v -> openAttachedResource());
        } else {
            binding.btnOpenResource.setVisibility(View.GONE);
        }

        updateLikeUI(false);

        binding.btnDetailLike.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            handleLikeToggle();
        });
        
        binding.btnDetailShare.setOnClickListener(v -> sharePost());
    }

    private void handleLikeToggle() {
        boolean newState = !post.isLiked();
        post.setLiked(newState);
        post.setLikesCount(newState ? post.getLikesCount() + 1 : Math.max(0, post.getLikesCount() - 1));
        
        updateLikeUI(true);

        String token = "Bearer " + sessionManager.getToken();
        String userId = sessionManager.getUserId();

        if (newState) {
            likeService.likePost(token, new Like(userId, post.getId())).enqueue(new Callback<Void>() {
                @Override
                public void onResponse(Call<Void> call, Response<Void> response) {
                    if (!response.isSuccessful()) rollbackLike();
                }
                @Override public void onFailure(Call<Void> call, Throwable t) { rollbackLike(); }
            });
        } else {
            likeService.unlikePost(token, "eq." + userId, "eq." + post.getId()).enqueue(new Callback<Void>() {
                @Override
                public void onResponse(Call<Void> call, Response<Void> response) {
                    if (!response.isSuccessful()) rollbackLike();
                }
                @Override public void onFailure(Call<Void> call, Throwable t) { rollbackLike(); }
            });
        }
    }

    private void rollbackLike() {
        post.setLiked(!post.isLiked());
        post.setLikesCount(post.isLiked() ? post.getLikesCount() + 1 : Math.max(0, post.getLikesCount() - 1));
        updateLikeUI(false);
        Snackbar.make(binding.getRoot(), R.string.error_like_failed, Snackbar.LENGTH_SHORT).show();
    }

    private void updateLikeUI(boolean animate) {
        if (post.isLiked()) {
            binding.ivDetailLikeIcon.setImageResource(R.drawable.ic_heart_filled);
            binding.ivDetailLikeIcon.setColorFilter(null);
            binding.tvDetailLikeCount.setTextColor(ContextCompat.getColor(this, R.color.primary));
            
            if (animate) {
                Animation anim = AnimationUtils.loadAnimation(this, R.anim.scale_up);
                binding.ivDetailLikeIcon.startAnimation(anim);
            }
        } else {
            binding.ivDetailLikeIcon.setImageResource(R.drawable.ic_heart);
            binding.ivDetailLikeIcon.setColorFilter(ContextCompat.getColor(this, R.color.text_secondary));
            binding.tvDetailLikeCount.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }
        binding.tvDetailLikeCount.setText(String.valueOf(post.getLikesCount()));
    }

    private void sharePost() {
        Intent sendIntent = new Intent();
        sendIntent.setAction(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, post.getTitle() + "\n\n" + post.getContent());
        sendIntent.setType("text/plain");
        startActivity(Intent.createChooser(sendIntent, getString(R.string.share_via)));
    }

    private void openAttachedResource() {
        binding.btnOpenResource.setEnabled(false);
        Snackbar.make(binding.getRoot(), R.string.opening_resource, Snackbar.LENGTH_SHORT).show();

        File cacheDir = new File(getCacheDir(), "resources");
        if (!cacheDir.exists()) {
            cacheDir.mkdirs();
        }

        executor.execute(() -> {
            try {
                File file = storageService.downloadAcademicResource(
                        sessionManager.getToken(),
                        post.getResourcePath(),
                        cacheDir,
                        post.getResourceName()
                );
                String mime = post.getResourceMime() != null ? post.getResourceMime() : "*/*";
                Uri uri = FileProvider.getUriForFile(
                        this,
                        getPackageName() + ".fileprovider",
                        file
                );
                runOnUiThread(() -> {
                    binding.btnOpenResource.setEnabled(true);
                    Intent viewIntent = new Intent(Intent.ACTION_VIEW);
                    viewIntent.setDataAndType(uri, mime);
                    viewIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(viewIntent, post.getResourceName()));
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    binding.btnOpenResource.setEnabled(true);
                    Snackbar.make(binding.getRoot(), R.string.resource_open_failed, Snackbar.LENGTH_LONG).show();
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null) {
            executor.shutdown();
        }
    }

    private GradientDrawable getInitialGradient(char initial) {
        int index = Math.abs((int) initial - 'A') % 5;
        int[][] colors = {
            {Color.parseColor("#FF512F"), Color.parseColor("#DD2476")}, // Sunset Orange
            {Color.parseColor("#4776E6"), Color.parseColor("#8E54E9")}, // Royal Purple
            {Color.parseColor("#00B4DB"), Color.parseColor("#0083B0")}, // Ocean Breeze
            {Color.parseColor("#11998e"), Color.parseColor("#38ef7d")}, // Fresh Emerald
            {Color.parseColor("#F3904F"), Color.parseColor("#3B4371")}  // Warm Horizon
        };
        int[] selectedColors = colors[index];
        GradientDrawable gd = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            selectedColors
        );
        gd.setShape(GradientDrawable.RECTANGLE);
        return gd;
    }

    private String getReadingTime(String content) {
        if (content == null || content.trim().isEmpty()) {
            return "1 min read";
        }
        int wordCount = content.trim().split("\\s+").length;
        int minutes = Math.max(1, wordCount / 200);
        return minutes + " min read";
    }
}
