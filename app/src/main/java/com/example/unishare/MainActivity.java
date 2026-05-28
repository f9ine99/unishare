package com.example.unishare;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.example.unishare.activities.CreatePostActivity;
import com.example.unishare.activities.LoginActivity;
import com.example.unishare.activities.SearchActivity;
import com.example.unishare.databinding.ActivityMainBinding;
import com.example.unishare.databinding.ViewBottomNavBinding;
import com.example.unishare.fragments.FeedFragment;
import com.example.unishare.fragments.ProfileFragment;
import com.example.unishare.utils.PostCategory;
import com.example.unishare.utils.SessionManager;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private ViewBottomNavBinding navBinding;
    private SessionManager sessionManager;
    private int selectedNavId = R.id.nav_feed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);

        if (!sessionManager.isLoggedIn()) {
            redirectToLogin();
            return;
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        navBinding = ViewBottomNavBinding.bind(binding.bottomNav.getRoot());

        applyBrandedStatusBar();
        setupWindowInsets();

        if (savedInstanceState == null) {
            loadFragment(new FeedFragment(), false);
            updateNavSelection(R.id.nav_feed);
        } else {
            Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
            updateNavSelection(current instanceof ProfileFragment ? R.id.nav_profile : R.id.nav_feed);
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (selectedNavId == R.id.nav_profile) {
                    selectTab(R.id.nav_feed);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        navBinding.navFeed.setOnClickListener(v -> {
            if (selectedNavId != R.id.nav_feed) {
                loadFragment(new FeedFragment(), true);
                updateNavSelection(R.id.nav_feed);
            }
        });

        navBinding.navProfile.setOnClickListener(v -> {
            if (selectedNavId != R.id.nav_profile) {
                loadFragment(new ProfileFragment(), true);
                updateNavSelection(R.id.nav_profile);
            }
        });

        navBinding.navSearch.setOnClickListener(v ->
                startActivity(new Intent(this, SearchActivity.class)));

        navBinding.btnCreatePost.setOnClickListener(v -> launchCreatePost());
    }

    private void launchCreatePost() {
        Intent intent = new Intent(this, CreatePostActivity.class);
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
        if (current instanceof FeedFragment) {
            int tab = ((FeedFragment) current).getCurrentCategoryTabIndex();
            intent.putExtra("preset_category",
                    tab == 0 ? PostCategory.ACADEMIC : PostCategory.CAMPUS);
        }
        startActivity(intent);
    }

    private void setupWindowInsets() {
        final int baseNavBottomMargin =
                getResources().getDimensionPixelSize(R.dimen.bottom_nav_margin_b);

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;

            android.view.ViewGroup.MarginLayoutParams navLp =
                    (android.view.ViewGroup.MarginLayoutParams) binding.bottomNav.getRoot().getLayoutParams();
            navLp.bottomMargin = baseNavBottomMargin + bottomInset;
            binding.bottomNav.getRoot().setLayoutParams(navLp);

            return insets;
        });
        ViewCompat.requestApplyInsets(binding.getRoot());
    }

    public void selectTab(int menuItemId) {
        if (menuItemId == R.id.nav_feed) {
            loadFragment(new FeedFragment(), true);
            updateNavSelection(R.id.nav_feed);
        } else if (menuItemId == R.id.nav_profile) {
            loadFragment(new ProfileFragment(), true);
            updateNavSelection(R.id.nav_profile);
        }
    }

    private void updateNavSelection(int navId) {
        selectedNavId = navId;
        boolean feedSelected = navId == R.id.nav_feed;
        boolean profileSelected = navId == R.id.nav_profile;

        setBottomNavVisible(!profileSelected);

        int activeColor = ContextCompat.getColor(this, R.color.primary);
        int inactiveColor = ContextCompat.getColor(this, R.color.text_tertiary);

        styleNavTab(navBinding.ivNavFeed, navBinding.tvNavFeed, feedSelected, activeColor, inactiveColor);
        styleNavTab(navBinding.ivNavProfile, navBinding.tvNavProfile, profileSelected, activeColor, inactiveColor);
    }

    private void setBottomNavVisible(boolean visible) {
        View navRoot = binding.bottomNav.getRoot();
        navRoot.animate().cancel();

        float slideDistance = getResources().getDimensionPixelSize(R.dimen.main_content_bottom_inset);

        if (visible) {
            navRoot.setVisibility(View.VISIBLE);
            navRoot.setAlpha(0f);
            navRoot.setTranslationY(slideDistance);
            navRoot.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(200)
                    .start();
        } else if (navRoot.getVisibility() == View.VISIBLE) {
            navRoot.animate()
                    .alpha(0f)
                    .translationY(slideDistance)
                    .setDuration(200)
                    .withEndAction(() -> {
                        navRoot.setVisibility(View.GONE);
                        navRoot.setTranslationY(0f);
                    })
                    .start();
        } else {
            navRoot.setVisibility(View.GONE);
        }

        int bottomMargin = visible
                ? getResources().getDimensionPixelSize(R.dimen.main_content_bottom_inset)
                : 0;
        android.view.ViewGroup.MarginLayoutParams lp =
                (android.view.ViewGroup.MarginLayoutParams) binding.fragmentContainer.getLayoutParams();
        if (lp.bottomMargin != bottomMargin) {
            lp.bottomMargin = bottomMargin;
            binding.fragmentContainer.setLayoutParams(lp);
        }
    }

    private void styleNavTab(ImageView icon, TextView label, boolean selected,
                             int activeColor, int inactiveColor) {
        int color = selected ? activeColor : inactiveColor;
        icon.setColorFilter(color);
        label.setTextColor(color);
        label.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
    }

    private void loadFragment(Fragment fragment, boolean animate) {
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        if (animate) {
            transaction.setCustomAnimations(
                    android.R.anim.fade_in,
                    android.R.anim.fade_out
            );
        }
        transaction.replace(R.id.fragmentContainer, fragment);
        transaction.commit();
        applyBrandedStatusBar();
    }

    private void applyBrandedStatusBar() {
        getWindow().setStatusBarColor(ContextCompat.getColor(this, R.color.primary));
        WindowInsetsControllerCompat insetsController =
                ViewCompat.getWindowInsetsController(getWindow().getDecorView());
        if (insetsController != null) {
            insetsController.setAppearanceLightStatusBars(false);
        }
    }

    private void redirectToLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
