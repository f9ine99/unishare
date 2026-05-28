package com.example.unishare.activities;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.unishare.R;
import com.example.unishare.adapters.CommentAdapter;
import com.example.unishare.databinding.ActivityCommentsBinding;
import com.example.unishare.models.Comment;
import com.example.unishare.network.CommentService;
import com.example.unishare.network.RetrofitClient;
import com.example.unishare.utils.SessionManager;
import com.example.unishare.utils.UIUtils;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CommentsActivity extends AppCompatActivity {

    public static final String EXTRA_POST_ID = "post_id";

    private ActivityCommentsBinding binding;
    private SessionManager sessionManager;
    private CommentService commentService;
    private CommentAdapter adapter;
    private String postId;
    private List<Comment> comments = new ArrayList<>();
    private boolean wasKeyboardVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCommentsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        postId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (postId == null || postId.isEmpty()) {
            finish();
            return;
        }

        sessionManager = new SessionManager(this);
        commentService = RetrofitClient.getClient().create(CommentService.class);
        adapter = new CommentAdapter();
        binding.rvComments.setLayoutManager(new LinearLayoutManager(this));
        binding.rvComments.setAdapter(adapter);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(getString(R.string.comments));
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        setupComposerInsets();
        binding.btnSendComment.setOnClickListener(v -> sendComment());
        fetchComments();
    }

    private void setupComposerInsets() {
        final int composerBaseBottom = binding.commentComposer.getPaddingBottom();
        final int listBaseBottom = binding.rvComments.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            int imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            int navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            int extraBottom = Math.max(imeBottom, navBottom);
            boolean keyboardVisible = imeBottom > navBottom;

            binding.commentComposer.setPadding(
                    binding.commentComposer.getPaddingLeft(),
                    binding.commentComposer.getPaddingTop(),
                    binding.commentComposer.getPaddingRight(),
                    composerBaseBottom + extraBottom
            );

            binding.rvComments.setPadding(
                    binding.rvComments.getPaddingLeft(),
                    binding.rvComments.getPaddingTop(),
                    binding.rvComments.getPaddingRight(),
                    listBaseBottom + extraBottom
            );
            if (keyboardVisible && !wasKeyboardVisible) {
                scrollToLatestComment();
            }
            wasKeyboardVisible = keyboardVisible;
            return insets;
        });
        ViewCompat.requestApplyInsets(binding.getRoot());
    }

    private void fetchComments() {
        String token = "Bearer " + sessionManager.getToken();
        commentService.getComments(token, "eq." + postId).enqueue(new Callback<List<Comment>>() {
            @Override
            public void onResponse(@NonNull Call<List<Comment>> call, @NonNull Response<List<Comment>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    comments = response.body();
                    adapter.setComments(comments);
                    updateEmptyState();
                    scrollToLatestComment();
                    return;
                }
                UIUtils.showErrorToast(CommentsActivity.this, getString(R.string.error_network));
            }

            @Override
            public void onFailure(@NonNull Call<List<Comment>> call, @NonNull Throwable t) {
                UIUtils.showErrorToast(CommentsActivity.this, getString(R.string.error_network));
            }
        });
    }

    private void sendComment() {
        String content = binding.etComment.getText() != null
                ? binding.etComment.getText().toString().trim() : "";
        if (content.length() < 2) {
            UIUtils.showErrorToast(this, getString(R.string.comment_too_short));
            return;
        }
        binding.btnSendComment.setEnabled(false);
        String token = "Bearer " + sessionManager.getToken();
        Comment payload = new Comment(postId, sessionManager.getUserId(), content);
        commentService.addComment(token, payload).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                binding.btnSendComment.setEnabled(true);
                if (response.isSuccessful()) {
                    binding.etComment.setText("");
                    fetchComments();
                    setResult(RESULT_OK);
                } else {
                    UIUtils.showErrorToast(CommentsActivity.this, getString(R.string.comment_send_failed));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                binding.btnSendComment.setEnabled(true);
                UIUtils.showErrorToast(CommentsActivity.this, getString(R.string.error_network));
            }
        });
    }

    private void updateEmptyState() {
        boolean empty = comments == null || comments.isEmpty();
        binding.tvCommentsEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvComments.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void scrollToLatestComment() {
        int count = adapter.getItemCount();
        if (count > 0) {
            binding.rvComments.post(() -> binding.rvComments.scrollToPosition(count - 1));
        }
    }
}
