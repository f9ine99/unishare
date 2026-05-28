package com.example.unishare.utils;

import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.unishare.R;

public final class CategoryUiUtils {

    private CategoryUiUtils() {}

    public static void bindCategoryBadge(TextView badge, String category) {
        if (PostCategory.isAcademic(category)) {
            badge.setText(R.string.category_academic);
            badge.setBackgroundResource(R.drawable.bg_badge_academic);
            badge.setTextColor(ContextCompat.getColor(badge.getContext(), R.color.badge_academic_text));
        } else {
            badge.setText(R.string.category_campus);
            badge.setBackgroundResource(R.drawable.bg_badge_campus);
            badge.setTextColor(ContextCompat.getColor(badge.getContext(), R.color.badge_campus_text));
        }
        badge.setVisibility(android.view.View.VISIBLE);
    }
}
