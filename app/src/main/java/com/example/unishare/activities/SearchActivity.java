package com.example.unishare.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityOptionsCompat;
import androidx.core.content.ContextCompat;
import androidx.core.util.Pair;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.unishare.R;
import com.example.unishare.adapters.PostAdapter;
import com.example.unishare.databinding.ActivitySearchBinding;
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
import java.util.stream.Collectors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SearchActivity extends AppCompatActivity {

    private ActivitySearchBinding binding;
    private SessionManager sessionManager;
    private PostService postService;
    private LikeService likeService;
    private SaveService saveService;
    private PostAdapter adapter;

    private List<Post> allPosts = new ArrayList<>();
    private String scopeFilter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySearchBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        sessionManager = new SessionManager(this);
        postService = RetrofitClient.getClient().create(PostService.class);
        likeService = RetrofitClient.getClient().create(LikeService.class);
        saveService = RetrofitClient.getClient().create(SaveService.class);

        applyBrandedStatusBar();
        setupStatusBarInset();

        adapter = new PostAdapter();
        adapter.setCurrentUserId(sessionManager.getUserId());
        binding.rvSearchResults.setLayoutManager(new LinearLayoutManager(this));
        binding.rvSearchResults.setAdapter(adapter);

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

        setupSearchField();
        setupScopeFilters();
        fetchPosts();
    }

    private void setupSearchField() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                binding.etSearch.clearFocus();
                android.view.inputmethod.InputMethodManager imm =
                        (android.view.inputmethod.InputMethodManager)
                                getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(binding.etSearch.getWindowToken(), 0);
                }
                return true;
            }
            return false;
        });
    }

    private void setupScopeFilters() {
        binding.chipGroupScope.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipMyUni) {
                scopeFilter = "uni";
            } else if (id == R.id.chipMyDept) {
                scopeFilter = "dept";
            } else {
                scopeFilter = "all";
            }
            applyFilters(binding.etSearch.getText().toString().trim());
        });
    }

    private void fetchPosts() {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.rvSearchResults.setVisibility(View.GONE);
        binding.layoutSearchEmpty.setVisibility(View.GONE);

        String token = "Bearer " + sessionManager.getToken();
        postService.getPosts(token).enqueue(new Callback<List<Post>>() {
            @Override
            public void onResponse(@NonNull Call<List<Post>> call, @NonNull Response<List<Post>> response) {
                binding.progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    allPosts = response.body();
                    for (Post p : allPosts) {
                        p.calculateLikeState(sessionManager.getUserId());
                    }
                    applyFilters(binding.etSearch.getText() != null
                            ? binding.etSearch.getText().toString().trim() : "");
                } else {
                    showEmpty(getString(R.string.error_network));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Post>> call, @NonNull Throwable t) {
                binding.progressBar.setVisibility(View.GONE);
                showEmpty(getString(R.string.error_network));
            }
        });
    }

    private void applyFilters(String query) {
        List<Post> results = filterPosts(query);
        adapter.setPosts(results);
        updateEmptyState(query, results.isEmpty());
    }

    private List<Post> filterPosts(String query) {
        List<Post> result = new ArrayList<>(allPosts);
        String myUni = sessionManager.getUserUni();
        String myDept = sessionManager.getUserDept();

        if ("uni".equals(scopeFilter) && myUni != null && !myUni.isEmpty()) {
            result = result.stream()
                    .filter(p -> p.getUniversity() != null
                            && p.getUniversity().equalsIgnoreCase(myUni))
                    .collect(Collectors.toList());
        } else if ("dept".equals(scopeFilter) && myDept != null && !myDept.isEmpty()) {
            result = result.stream()
                    .filter(p -> p.getDepartment() != null
                            && p.getDepartment().equalsIgnoreCase(myDept))
                    .collect(Collectors.toList());
        }

        if (!query.isEmpty()) {
            String q = query.toLowerCase();
            result = result.stream()
                    .filter(p -> containsIgnoreCase(p.getTitle(), q)
                            || containsIgnoreCase(p.getContent(), q)
                            || containsIgnoreCase(p.getCourse(), q)
                            || containsIgnoreCase(p.getUniversity(), q)
                            || containsIgnoreCase(p.getDepartment(), q))
                    .collect(Collectors.toList());
        }
        return result;
    }

    private boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }

    private void updateEmptyState(String query, boolean noResults) {
        if (noResults) {
            binding.rvSearchResults.setVisibility(View.GONE);
            binding.layoutSearchEmpty.setVisibility(View.VISIBLE);
            if (!query.isEmpty()) {
                binding.tvSearchEmpty.setText(R.string.search_no_results);
            } else if ("uni".equals(scopeFilter) || "dept".equals(scopeFilter)) {
                binding.tvSearchEmpty.setText(R.string.search_empty_scope);
            } else {
                binding.tvSearchEmpty.setText(R.string.search_empty_hint);
            }
        } else {
            binding.rvSearchResults.setVisibility(View.VISIBLE);
            binding.layoutSearchEmpty.setVisibility(View.GONE);
        }
    }

    private void showEmpty(String message) {
        binding.rvSearchResults.setVisibility(View.GONE);
        binding.layoutSearchEmpty.setVisibility(View.VISIBLE);
        binding.tvSearchEmpty.setText(message);
    }

    private void handleLikeToggle(Post post) {
        String token = "Bearer " + sessionManager.getToken();
        String userId = sessionManager.getUserId();

        if (post.isLiked()) {
            likeService.likePost(token, new Like(userId, post.getId())).enqueue(emptyCallback(post));
        } else {
            likeService.unlikePost(token, "eq." + userId, "eq." + post.getId()).enqueue(emptyCallback(post));
        }
    }

    private Callback<Void> emptyCallback(Post post) {
        return new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (!response.isSuccessful()) {
                    rollbackLike(post);
                }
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
        applyFilters(binding.etSearch.getText().toString().trim());
        UIUtils.showErrorToast(this, getString(R.string.error_like_failed));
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
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                rollbackSave(post);
            }
        };
    }

    private void rollbackSave(Post post) {
        post.setSaved(!post.isSaved());
        applyFilters(binding.etSearch.getText().toString().trim());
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
        ViewCompat.setOnApplyWindowInsetsListener(binding.searchHeader, (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(v.getPaddingLeft(), topInset + extraTop, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
        ViewCompat.requestApplyInsets(binding.searchHeader);
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
