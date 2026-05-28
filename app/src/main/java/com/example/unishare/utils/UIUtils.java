package com.example.unishare.utils;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import com.example.unishare.R;
import com.google.android.material.snackbar.Snackbar;

public class UIUtils {

    public static void showErrorSnackbar(View view, String message) {
        showSnackbar(view, message, true);
    }

    public static void showSuccessSnackbar(View view, String message) {
        showSnackbar(view, message, false);
    }

    private static void showSnackbar(View view, String message, boolean isError) {
        if (view == null) return;
        
        Snackbar snackbar = Snackbar.make(view, message, Snackbar.LENGTH_LONG);
        View snackbarView = snackbar.getView();
        
        Context context = view.getContext();
        int backgroundColor = isError ? ContextCompat.getColor(context, R.color.error) : ContextCompat.getColor(context, R.color.primary);
        int textColor = isError ? ContextCompat.getColor(context, R.color.on_error) : ContextCompat.getColor(context, R.color.on_primary);
        
        snackbarView.setBackgroundColor(backgroundColor);
        
        TextView textView = snackbarView.findViewById(com.google.android.material.R.id.snackbar_text);
        if (textView != null) {
            textView.setTextColor(textColor);
            textView.setMaxLines(3);
        }
        
        snackbar.show();
    }

    public static void showSuccessToast(Context context, String message) {
        showToast(context, message, false);
    }

    public static void showErrorToast(Context context, String message) {
        showToast(context, message, true);
    }

    private static void showToast(Context context, String message, boolean isError) {
        if (context == null) return;
        try {
            // Inflate custom layout
            View layout = LayoutInflater.from(context).inflate(R.layout.layout_custom_toast, null);
            
            // Set message
            TextView tvMessage = layout.findViewById(R.id.tvToastMessage);
            tvMessage.setText(message);
            
            // Set icon and colors based on type
            com.google.android.material.card.MaterialCardView cvIconContainer = layout.findViewById(R.id.cvToastIconContainer);
            ImageView ivIcon = layout.findViewById(R.id.ivToastIcon);
            
            if (isError) {
                cvIconContainer.setCardBackgroundColor(ContextCompat.getColor(context, R.color.error));
                ivIcon.setImageResource(R.drawable.ic_toast_warning);
            } else {
                cvIconContainer.setCardBackgroundColor(ContextCompat.getColor(context, R.color.primary));
                ivIcon.setImageResource(R.drawable.ic_toast_check);
            }
            
            // Create and show Toast
            Toast toast = new Toast(context.getApplicationContext());
            toast.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, 150);
            toast.setDuration(isError ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT);
            toast.setView(layout);
            toast.show();
        } catch (Exception e) {
            // Fallback to standard Toast on any failure (e.g. system custom Toast restrictions)
            Toast.makeText(context, message, isError ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT).show();
        }
    }
}
