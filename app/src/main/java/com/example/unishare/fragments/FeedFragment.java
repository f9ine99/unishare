package com.example.unishare.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityOptionsCompat;
import androidx.core.util.Pair;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.unishare.MainActivity;
import com.example.unishare.R;
import com.example.unishare.activities.CommentsActivity;
import com.example.unishare.activities.PostDetailActivity;
import com.example.unishare.adapters.FeedPagerAdapter;
import com.example.unishare.databinding.FragmentFeedBinding;
import com.example.unishare.models.Like;
import com.example.unishare.models.Post;
import com.example.unishare.models.SavedPost;
import com.example.unishare.network.LikeService;
import com.example.unishare.network.PostService;
import com.example.unishare.network.RetrofitClient;
import com.example.unishare.network.SaveService;
import com.example.unishare.utils.PostCategory;
import com.example.unishare.utils.PostOptionsHelper;
import com.example.unishare.utils.SessionManager;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FeedFragment extends Fragment {

    private FragmentFeedBinding binding;
    private SessionManager sessionManager;
    private FeedPagerAdapter pagerAdapter;
    private PostService postService;
    private LikeService likeService;
    private SaveService saveService;

    private List<Post> allPostsList = new ArrayList<>();
    private String scopeFilter = "all";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFeedBinding.inflate(inflater, container, false);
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
        setupHeaderProfile();
        setupCategoryPager();
        setupFilters();

        binding.swipeRefresh.setColorSchemeResources(R.color.primary);
        binding.swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.surface);
        binding.swipeRefresh.setOnRefreshListener(this::fetchPosts);

        binding.btnHeaderProfile.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(R.id.nav_profile);
            }
        });

        fetchPosts();
    }

    private void setupStatusBarInset() {
        final int extraTopPadding = getResources().getDimensionPixelSize(
                R.dimen.feed_header_status_bar_extra_padding);
        ViewCompat.setOnApplyWindowInsetsListener(binding.feedHeaderBrand, (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(v.getPaddingLeft(), topInset + extraTopPadding, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
        ViewCompat.requestApplyInsets(binding.feedHeaderBrand);
    }

    private void setupHeaderProfile() {
        String fullName = sessionManager.getUserName();
        if (fullName != null && !fullName.isEmpty()) {
            String firstName = fullName.trim().split("\\s+")[0];
            binding.tvHeaderInitial.setText(firstName.substring(0, 1).toUpperCase());
            binding.tvHeaderGreeting.setText(getString(R.string.greeting_user, truncateName(firstName)));
        } else {
            binding.tvHeaderInitial.setText(getString(R.string.logo_initial));
            binding.tvHeaderGreeting.setText(
                    getString(R.string.greeting_user, getString(R.string.logo_initial)));
        }
    }

    private static String truncateName(String name) {
        if (name == null || name.isEmpty()) {
            return "";
        }
        if (name.length() > 8) {
            return name.substring(0, 8) + "...";
        }
        return name;
    }

    private void setupCategoryPager() {
        pagerAdapter = new FeedPagerAdapter(this);
        pagerAdapter.setCurrentUserId(sessionManager.getUserId());
        binding.viewPagerCategory.setAdapter(pagerAdapter);
        binding.viewPagerCategory.setOffscreenPageLimit(2);

        pagerAdapter.setPostCallbacks(new CategoryFeedFragment.PostCallbacks() {
            @Override
            public void onPostClick(Post post, View cardView, View titleView) {
                Intent intent = new Intent(requireContext(), PostDetailActivity.class);
                intent.putExtra("post_json", new Gson().toJson(post));

                Pair<View, String> p1 = Pair.create(cardView, "post_card_container");
                Pair<View, String> p2 = Pair.create(titleView, "post_title_text");

                ActivityOptionsCompat options = ActivityOptionsCompat.makeSceneTransitionAnimation(
                        requireActivity(), p1, p2);
                startActivity(intent, options.toBundle());
            }

            @Override
            public void onLikeClick(Post post) {
                handleLikeToggle(post);
            }

            @Override
            public void onCommentClick(Post post) {
                openComments(post);
            }

            @Override
            public void onSaveClick(Post post) {
                handleSaveToggle(post);
            }

            @Override
            public void onShareClick(Post post) {
                sharePost(post);
            }

            @Override
            public void onOptionsClick(Post post, View anchor) {
                PostOptionsHelper.showOwnerMenu(requireContext(), post, anchor);
            }
        });

        new TabLayoutMediator(binding.tabLayoutCategory, binding.viewPagerCategory, (tab, position) -> {
            if (position == 0) {
                tab.setText(R.string.tab_academic);
                tab.setIcon(R.drawable.ic_academic);
            } else {
                tab.setText(R.string.tab_campus);
                tab.setIcon(R.drawable.ic_campus);
            }
        }).attach();

        binding.viewPagerCategory.registerOnPageChangeCallback(
                new androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
                    @Override
                    public void onPageSelected(int position) {
                        pagerAdapter.attachCallbacksToFragments();
                    }
                });
    }

    private void fetchPosts() {
        showLoading(true);
        String token = "Bearer " + sessionManager.getToken();

        postService.getPosts(token).enqueue(new Callback<List<Post>>() {
            @Override
            public void onResponse(@NonNull Call<List<Post>> call, @NonNull Response<List<Post>> response) {
                showLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    allPostsList = response.body();
                    for (Post p : allPostsList) {
                        p.calculateLikeState(sessionManager.getUserId());
                    }
                    applyFilters();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Post>> call, @NonNull Throwable t) {
                showLoading(false);
                showError(getString(R.string.error_network));
            }
        });
    }

    private void handleLikeToggle(Post post) {
        String token = "Bearer " + sessionManager.getToken();
        String userId = sessionManager.getUserId();

        if (post.isLiked()) {
            likeService.likePost(token, new Like(userId, post.getId())).enqueue(new Callback<Void>() {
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
            });
        } else {
            likeService.unlikePost(token, "eq." + userId, "eq." + post.getId()).enqueue(new Callback<Void>() {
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
            });
        }
    }

    private void rollbackLike(Post post) {
        post.setLiked(!post.isLiked());
        post.setLikesCount(post.isLiked() ? post.getLikesCount() + 1 : Math.max(0, post.getLikesCount() - 1));
        applyFilters();
        showError(getString(R.string.error_like_failed));
    }

    private void handleSaveToggle(Post post) {
        String token = "Bearer " + sessionManager.getToken();
        String userId = sessionManager.getUserId();

        if (post.getId() == null) {
            rollbackSave(post);
            return;
        }

        if (post.isSaved()) {
            saveService.savePost(token, new SavedPost(userId, post.getId()))
                    .enqueue(saveCallback(post));
        } else {
            saveService.unsavePost(token, "eq." + userId, "eq." + post.getId())
                    .enqueue(saveCallback(post));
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
        applyFilters();
        showError(getString(R.string.error_save_failed));
    }

    private void openComments(Post post) {
        if (post.getId() == null) {
            return;
        }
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

    private List<Post> filterByScope(List<Post> source) {
        List<Post> result = new ArrayList<>(source);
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
        return result;
    }

    private void applyFilters() {
        List<Post> scoped = filterByScope(allPostsList);

        List<Post> academic = scoped.stream()
                .filter(p -> PostCategory.isAcademic(p.getCategory()))
                .collect(Collectors.toList());

        List<Post> campus = scoped.stream()
                .filter(p -> PostCategory.isCampus(p.getCategory()))
                .collect(Collectors.toList());

        pagerAdapter.updatePosts(academic, campus);
        pagerAdapter.attachCallbacksToFragments();
    }

    private void setupFilters() {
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
            applyFilters();
        });
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            if (!binding.swipeRefresh.isRefreshing()) {
                binding.shimmerView.setVisibility(View.VISIBLE);
                binding.shimmerView.startShimmer();
                binding.viewPagerCategory.setVisibility(View.GONE);
            }
        } else {
            binding.shimmerView.stopShimmer();
            binding.shimmerView.setVisibility(View.GONE);
            binding.viewPagerCategory.setVisibility(View.VISIBLE);
            binding.swipeRefresh.setRefreshing(false);
        }
    }

    private void showError(String message) {
        if (getView() != null) {
            Snackbar.make(getView(), message, Snackbar.LENGTH_LONG).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        fetchPosts();
    }

    /** 0 = Academic, 1 = Campus Life */
    public int getCurrentCategoryTabIndex() {
        if (binding == null) {
            return 0;
        }
        return binding.viewPagerCategory.getCurrentItem();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
