package com.example.unishare.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityOptionsCompat;
import androidx.core.util.Pair;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.unishare.R;
import com.example.unishare.adapters.PostAdapter;
import com.example.unishare.databinding.ActivitySavedPostsBinding;
import com.example.unishare.models.Like;
import com.example.unishare.models.Post;
import com.example.unishare.models.SavedPost;
import com.example.unishare.network.LikeService;
import com.example.unishare.network.PostService;
import com.example.unishare.network.RetrofitClient;
import com.example.unishare.network.SaveService;
import com.example.unishare.utils.PostOptionsHelper;
import com.example.unishare.utils.SessionManager;
import com.example.unishare.utils.UIUtils;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SavedPostsActivity extends AppCompatActivity {

    private ActivitySavedPostsBinding binding;
    private SessionManager sessionManager;
    private PostService postService;
    private LikeService likeService;
    private SaveService saveService;
    private PostAdapter adapter;
    private List<Post> savedPosts = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySavedPostsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        postService = RetrofitClient.getClient().create(PostService.class);
        likeService = RetrofitClient.getClient().create(LikeService.class);
        saveService = RetrofitClient.getClient().create(SaveService.class);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(getString(R.string.saved_posts));
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        adapter = new PostAdapter();
        adapter.setCurrentUserId(sessionManager.getUserId());
        binding.rvSavedPosts.setLayoutManager(new LinearLayoutManager(this));
        binding.rvSavedPosts.setAdapter(adapter);

        adapter.setOnItemClickListener((post, cardView, titleView) -> {
            Intent intent = new Intent(this, PostDetailActivity.class);
            intent.putExtra("post_json", new Gson().toJson(post));
            ActivityOptionsCompat options = ActivityOptionsCompat.makeSceneTransitionAnimation(
                    this, Pair.create(cardView, "post_card_container"),
                    Pair.create(titleView, "post_title_text"));
            startActivity(intent, options.toBundle());
        });
        adapter.setOnLikeClickListener((post, position) -> handleLikeToggle(post));
        adapter.setOnCommentClickListener((post, position) -> openComments(post));
        adapter.setOnSaveClickListener((post, position) -> handleSaveToggle(post));
        adapter.setOnShareClickListener((post, position) -> sharePost(post));
        adapter.setOnOptionsClickListener((post, anchor) ->
                PostOptionsHelper.showOwnerMenu(this, post, anchor));

        fetchSavedPosts();
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchSavedPosts();
    }

    private void fetchSavedPosts() {
        String token = "Bearer " + sessionManager.getToken();
        postService.getSavedPosts(token, "eq." + sessionManager.getUserId())
                .enqueue(new Callback<List<Post>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<Post>> call, @NonNull Response<List<Post>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            savedPosts = response.body();
                            for (Post p : savedPosts) {
                                p.calculateLikeState(sessionManager.getUserId());
                            }
                            adapter.setPosts(savedPosts);
                            updateEmptyState(savedPosts.isEmpty());
                        } else {
                            UIUtils.showErrorToast(SavedPostsActivity.this, getString(R.string.error_network));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<Post>> call, @NonNull Throwable t) {
                        UIUtils.showErrorToast(SavedPostsActivity.this, getString(R.string.error_network));
                    }
                });
    }

    private void updateEmptyState(boolean empty) {
        binding.layoutSavedEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvSavedPosts.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void handleLikeToggle(Post post) {
        String token = "Bearer " + sessionManager.getToken();
        String userId = sessionManager.getUserId();
        if (post.isLiked()) {
            likeService.likePost(token, new Like(userId, post.getId())).enqueue(likeCallback(post));
        } else {
            likeService.unlikePost(token, "eq." + userId, "eq." + post.getId()).enqueue(likeCallback(post));
        }
    }

    private Callback<Void> likeCallback(Post post) {
        return new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (!response.isSuccessful()) rollbackLike(post);
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                rollbackLike(post);
            }
        };
    }

    private void rollbackLike(Post post) {
        post.setLiked(!post.isLiked());
        post.setLikesCount(post.isLiked() ? post.getLikesCount() + 1 : Math.max(0, post.getLikesCount() - 1));
        adapter.notifyDataSetChanged();
    }

    private void handleSaveToggle(Post post) {
        String token = "Bearer " + sessionManager.getToken();
        String userId = sessionManager.getUserId();
        if (post.getId() == null) {
            rollbackSave(post);
            return;
        }
        if (post.isSaved()) {
            saveService.savePost(token, new SavedPost(userId, post.getId())).enqueue(saveCallback(post));
        } else {
            saveService.unsavePost(token, "eq." + userId, "eq." + post.getId()).enqueue(saveCallback(post));
        }
    }

    private Callback<Void> saveCallback(Post post) {
        return new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (!response.isSuccessful()) {
                    rollbackSave(post);
                    return;
                }
                fetchSavedPosts();
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                rollbackSave(post);
            }
        };
    }

    private void rollbackSave(Post post) {
        post.setSaved(!post.isSaved());
        adapter.notifyDataSetChanged();
        UIUtils.showErrorToast(this, getString(R.string.error_save_failed));
    }

    private void openComments(Post post) {
        if (post.getId() == null) return;
        Intent intent = new Intent(this, CommentsActivity.class);
        intent.putExtra(CommentsActivity.EXTRA_POST_ID, post.getId());
        startActivity(intent);
    }

    private void sharePost(Post post) {
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, post.getTitle() + "\n\n" + post.getContent());
        sendIntent.setType("text/plain");
        startActivity(Intent.createChooser(sendIntent, getString(R.string.share_via)));
    }
}
