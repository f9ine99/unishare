package com.example.unishare.fragments;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.unishare.MainActivity;
import com.example.unishare.R;
import com.example.unishare.activities.CommentsActivity;
import com.example.unishare.activities.LoginActivity;
import com.example.unishare.activities.OnboardingActivity;
import com.example.unishare.activities.PostDetailActivity;
import com.example.unishare.activities.SavedPostsActivity;
import com.example.unishare.adapters.PostAdapter;
import com.example.unishare.databinding.FragmentProfileBinding;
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

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private SessionManager sessionManager;
    private PostAdapter adapter;
    private PostService postService;
    private LikeService likeService;
    private SaveService saveService;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sessionManager = new SessionManager(requireContext());
        postService = RetrofitClient.getClient().create(PostService.class);
        likeService = RetrofitClient.getClient().create(LikeService.class);
        saveService = RetrofitClient.getClient().create(SaveService.class);

        setupStatusBarInset();
        setupBottomInset();
        setupProfileUI();
        setupRecyclerView();
        fetchMyPosts();

        binding.btnLogout.setOnClickListener(v -> {
            sessionManager.logout();
            startActivity(new Intent(requireContext(), LoginActivity.class));
            requireActivity().finish();
        });

        binding.btnEditProfile.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), OnboardingActivity.class)));
        binding.btnSavedPosts.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SavedPostsActivity.class)));

        binding.btnBackToFeed.setOnClickListener(v -> {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).selectTab(R.id.nav_feed);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        setupProfileUI();
        fetchMyPosts();
    }

    private void setupStatusBarInset() {
        final int extraTop = getResources().getDimensionPixelSize(
                R.dimen.feed_header_status_bar_extra_padding);
        ViewCompat.setOnApplyWindowInsetsListener(binding.profileHeaderBrand, (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(v.getPaddingLeft(), topInset + extraTop, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
        ViewCompat.requestApplyInsets(binding.profileHeaderBrand);
    }

    private void setupBottomInset() {
        final int baseBottom = getResources().getDimensionPixelSize(R.dimen.profile_list_bottom_padding);
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            int navBarInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            int bottom = baseBottom + navBarInset;
            binding.rvMyPosts.setPadding(
                    binding.rvMyPosts.getPaddingLeft(),
                    binding.rvMyPosts.getPaddingTop(),
                    binding.rvMyPosts.getPaddingRight(),
                    bottom);
            binding.layoutProfileEmpty.setPadding(
                    binding.layoutProfileEmpty.getPaddingLeft(),
                    binding.layoutProfileEmpty.getPaddingTop(),
                    binding.layoutProfileEmpty.getPaddingRight(),
                    bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(binding.getRoot());
    }

    private void setupProfileUI() {
        String name = sessionManager.getUserName();
        String username = sessionManager.getUserUsername();
        binding.tvProfileName.setText(name != null && !name.isEmpty() ? name : getString(R.string.nav_profile));
        String email = sessionManager.getUserEmail();
        if (username != null && !username.trim().isEmpty()) {
            binding.tvProfileEmail.setText("@" + username + " • " + email);
        } else {
            binding.tvProfileEmail.setText(email);
        }

        String uni = sessionManager.getUserUni();
        String dept = sessionManager.getUserDept();
        binding.tvProfileUni.setText(uni != null && !uni.isEmpty() ? uni : getString(R.string.university));
        binding.tvProfileDept.setText(dept != null && !dept.isEmpty() ? dept : getString(R.string.department));

        if (name != null && !name.isEmpty()) {
            binding.tvProfileInitial.setText(name.substring(0, 1).toUpperCase());
        } else {
            binding.tvProfileInitial.setText(getString(R.string.logo_initial));
        }
        binding.tvProfileInitial.setBackground(getBrandAvatarBackground());
    }

    private GradientDrawable getBrandAvatarBackground() {
        int start = ContextCompat.getColor(requireContext(), R.color.primary);
        int end = ContextCompat.getColor(requireContext(), R.color.primary_variant);
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{start, end}
        );
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(36f * getResources().getDisplayMetrics().density);
        return drawable;
    }

    private void setupRecyclerView() {
        adapter = new PostAdapter();
        adapter.setCurrentUserId(sessionManager.getUserId());
        binding.rvMyPosts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMyPosts.setAdapter(adapter);

        adapter.setOnItemClickListener((post, cardView, titleView) -> {
            Intent intent = new Intent(requireContext(), PostDetailActivity.class);
            intent.putExtra("post_json", new Gson().toJson(post));
            startActivity(intent);
        });

        adapter.setOnLikeClickListener((post, position) -> handleLikeToggle(post));
        adapter.setOnCommentClickListener((post, position) -> openComments(post));
        adapter.setOnSaveClickListener((post, position) -> handleSaveToggle(post));
        adapter.setOnShareClickListener((post, position) -> sharePost(post));
        adapter.setOnOptionsClickListener((post, anchor) ->
                PostOptionsHelper.showOwnerMenu(requireContext(), post, anchor));
    }

    private void fetchMyPosts() {
        String token = "Bearer " + sessionManager.getToken();
        String userIdFilter = "eq." + sessionManager.getUserId();

        postService.getMyPosts(token, userIdFilter).enqueue(new Callback<List<Post>>() {
            @Override
            public void onResponse(@NonNull Call<List<Post>> call, @NonNull Response<List<Post>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Post> myPosts = response.body();
                    int totalLikes = 0;
                    for (Post p : myPosts) {
                        p.calculateLikeState(sessionManager.getUserId());
                        totalLikes += p.getLikesCount();
                    }
                    adapter.setPosts(myPosts);
                    binding.tvStatsPosts.setText(String.valueOf(myPosts.size()));
                    binding.tvStatsLikes.setText(String.valueOf(totalLikes));
                    updateEmptyState(myPosts.isEmpty());
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Post>> call, @NonNull Throwable t) {
                updateEmptyState(adapter.getItemCount() == 0);
            }
        });
    }

    private void updateEmptyState(boolean empty) {
        binding.layoutProfileEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvMyPosts.setVisibility(empty ? View.GONE : View.VISIBLE);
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
        adapter.notifyDataSetChanged();
        UIUtils.showErrorToast(requireContext(), getString(R.string.error_save_failed));
    }

    private void openComments(Post post) {
        if (post.getId() == null) return;
        Intent intent = new Intent(requireContext(), CommentsActivity.class);
        intent.putExtra(CommentsActivity.EXTRA_POST_ID, post.getId());
        startActivity(intent);
    }

    private void sharePost(Post post) {
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, post.getTitle() + "\n\n" + post.getContent());
        sendIntent.setType("text/plain");
        startActivity(Intent.createChooser(sendIntent, getString(R.string.share_via)));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
