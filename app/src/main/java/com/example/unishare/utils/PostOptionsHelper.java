package com.example.unishare.utils;

import android.content.Context;
import android.content.Intent;
import android.view.View;

import androidx.appcompat.widget.PopupMenu;

import com.example.unishare.R;
import com.example.unishare.activities.CreatePostActivity;
import com.example.unishare.models.Post;
import com.google.gson.Gson;

public final class PostOptionsHelper {

    private static final int MENU_EDIT_POST = 1;

    private PostOptionsHelper() {}

    public static void showOwnerMenu(Context context, Post post, View anchor) {
        PopupMenu menu = new PopupMenu(context, anchor);
        menu.getMenu().add(0, MENU_EDIT_POST, 0, R.string.edit_post);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == MENU_EDIT_POST) {
                Intent intent = new Intent(context, CreatePostActivity.class);
                intent.putExtra(CreatePostActivity.EXTRA_EDIT_POST_JSON, new Gson().toJson(post));
                context.startActivity(intent);
                return true;
            }
            return false;
        });
        menu.show();
    }
}
