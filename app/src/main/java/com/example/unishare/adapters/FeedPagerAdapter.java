package com.example.unishare.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.unishare.fragments.CategoryFeedFragment;
import com.example.unishare.models.Post;
import com.example.unishare.utils.PostCategory;

import java.util.ArrayList;
import java.util.List;

public class FeedPagerAdapter extends FragmentStateAdapter {

    private CategoryFeedFragment academicFragment;
    private CategoryFeedFragment campusFragment;

    private List<Post> pendingAcademic = new ArrayList<>();
    private List<Post> pendingCampus = new ArrayList<>();

    public FeedPagerAdapter(@NonNull Fragment fragment) {
        super(fragment);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        CategoryFeedFragment categoryFragment;
        if (position == 0) {
            academicFragment = CategoryFeedFragment.newInstance(PostCategory.ACADEMIC);
            categoryFragment = academicFragment;
            categoryFragment.submitPosts(pendingAcademic);
        } else {
            campusFragment = CategoryFeedFragment.newInstance(PostCategory.CAMPUS);
            categoryFragment = campusFragment;
            categoryFragment.submitPosts(pendingCampus);
        }
        wireCallbacks(categoryFragment);
        return categoryFragment;
    }

    @Override
    public int getItemCount() {
        return 2;
    }

    public void updatePosts(List<Post> academic, List<Post> campus) {
        pendingAcademic = academic != null ? academic : new ArrayList<>();
        pendingCampus = campus != null ? campus : new ArrayList<>();

        if (academicFragment != null) {
            academicFragment.submitPosts(pendingAcademic);
        }
        if (campusFragment != null) {
            campusFragment.submitPosts(pendingCampus);
        }
    }

    private CategoryFeedFragment.PostCallbacks pendingCallbacks;
    private String currentUserId;

    public void setPostCallbacks(CategoryFeedFragment.PostCallbacks callbacks) {
        pendingCallbacks = callbacks;
        attachCallbacksToFragments();
    }

    public void attachCallbacksToFragments() {
        if (pendingCallbacks == null) {
            return;
        }
        if (academicFragment != null) {
            academicFragment.setPostCallbacks(pendingCallbacks);
        }
        if (campusFragment != null) {
            campusFragment.setPostCallbacks(pendingCallbacks);
        }
    }

    public void setCurrentUserId(String userId) {
        currentUserId = userId;
        if (academicFragment != null) {
            academicFragment.setCurrentUserId(userId);
        }
        if (campusFragment != null) {
            campusFragment.setCurrentUserId(userId);
        }
    }

    private void wireCallbacks(CategoryFeedFragment fragment) {
        if (pendingCallbacks != null) {
            fragment.setPostCallbacks(pendingCallbacks);
        }
        if (currentUserId != null) {
            fragment.setCurrentUserId(currentUserId);
        }
    }
}
