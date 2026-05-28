package com.example.unishare.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.unishare.R;
import com.example.unishare.adapters.CategoryHeaderAdapter;
import com.example.unishare.adapters.PostAdapter;
import com.example.unishare.databinding.FragmentCategoryFeedBinding;
import com.example.unishare.models.Post;
import com.example.unishare.utils.PostCategory;

import java.util.ArrayList;
import java.util.List;

public class CategoryFeedFragment extends Fragment {

    private static final String ARG_CATEGORY = "category";

    private FragmentCategoryFeedBinding binding;
    private String category;
    private PostAdapter postAdapter;
    private PostCallbacks postCallbacks;
    private String currentUserId;

    public interface PostCallbacks {
        void onPostClick(Post post, View cardView, View titleView);

        void onLikeClick(Post post);
        void onCommentClick(Post post);

        void onSaveClick(Post post);
        void onShareClick(Post post);

        void onOptionsClick(Post post, View anchor);
    }

    public static CategoryFeedFragment newInstance(String category) {
        CategoryFeedFragment fragment = new CategoryFeedFragment();
        Bundle args = new Bundle();
        args.putString(ARG_CATEGORY, category);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            category = PostCategory.normalize(getArguments().getString(ARG_CATEGORY));
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCategoryFeedBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        postAdapter = new PostAdapter();
        postAdapter.setCurrentUserId(currentUserId);
        CategoryHeaderAdapter headerAdapter = new CategoryHeaderAdapter(category);
        ConcatAdapter concatAdapter = new ConcatAdapter(headerAdapter, postAdapter);

        binding.rvCategoryPosts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCategoryPosts.setAdapter(concatAdapter);

        postAdapter.setOnItemClickListener((post, cardView, titleView) -> {
            if (postCallbacks != null) {
                postCallbacks.onPostClick(post, cardView, titleView);
            }
        });

        postAdapter.setOnLikeClickListener((post, position) -> {
            if (postCallbacks != null) {
                postCallbacks.onLikeClick(post);
            }
        });
        postAdapter.setOnCommentClickListener((post, position) -> {
            if (postCallbacks != null) {
                postCallbacks.onCommentClick(post);
            }
        });

        postAdapter.setOnSaveClickListener((post, position) -> {
            if (postCallbacks != null) {
                postCallbacks.onSaveClick(post);
            }
        });
        postAdapter.setOnShareClickListener((post, position) -> {
            if (postCallbacks != null) {
                postCallbacks.onShareClick(post);
            }
        });

        postAdapter.setOnOptionsClickListener((post, anchor) -> {
            if (postCallbacks != null) {
                postCallbacks.onOptionsClick(post, anchor);
            }
        });

        setupEmptyState();
    }

    public void setPostCallbacks(PostCallbacks callbacks) {
        this.postCallbacks = callbacks;
    }

    public void setCurrentUserId(String userId) {
        currentUserId = userId;
        if (postAdapter != null) {
            postAdapter.setCurrentUserId(userId);
        }
    }

    public void submitPosts(List<Post> posts) {
        if (postAdapter == null) {
            return;
        }
        postAdapter.setPosts(posts != null ? posts : new ArrayList<>());
        boolean empty = posts == null || posts.isEmpty();
        binding.layoutCategoryEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvCategoryPosts.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void setupEmptyState() {
        if (PostCategory.isAcademic(category)) {
            binding.ivEmptyIcon.setImageResource(R.drawable.ic_academic);
            binding.tvEmptyTitle.setText(R.string.empty_academic_title);
            binding.tvEmptySubtitle.setText(R.string.empty_academic_subtitle);
        } else {
            binding.ivEmptyIcon.setImageResource(R.drawable.ic_campus);
            binding.tvEmptyTitle.setText(R.string.empty_campus_title);
            binding.tvEmptySubtitle.setText(R.string.empty_campus_subtitle);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
