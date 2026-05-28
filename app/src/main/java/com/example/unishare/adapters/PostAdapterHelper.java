package com.example.unishare.adapters;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

public final class PostAdapterHelper {

    private PostAdapterHelper() {}

    public static GradientDrawable getInitialGradient(Context context, char initial) {
        int index = Math.abs((int) initial - 'A') % 5;
        int[][] colors = {
                {Color.parseColor("#FF512F"), Color.parseColor("#DD2476")},
                {Color.parseColor("#4776E6"), Color.parseColor("#8E54E9")},
                {Color.parseColor("#00B4DB"), Color.parseColor("#0083B0")},
                {Color.parseColor("#11998e"), Color.parseColor("#38ef7d")},
                {Color.parseColor("#F3904F"), Color.parseColor("#3B4371")}
        };
        int[] selected = colors[index];
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, selected);
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(42f);
        return gd;
    }
}
