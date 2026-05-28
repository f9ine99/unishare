package com.example.unishare.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private final SharedPreferences pref;
    private final SharedPreferences.Editor editor;

    public static final String KEY_USER_NAME = "user_name";
    public static final String KEY_USER_USERNAME = "user_username";
    public static final String KEY_USER_UNI = "user_university";
    public static final String KEY_USER_DEPT = "user_department";

    public SessionManager(Context context) {
        pref = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        editor = pref.edit();
    }

    public void saveSession(String token, String userId, String email) {
        editor.putString(Constants.KEY_TOKEN, token);
        editor.putString(Constants.KEY_USER_ID, userId);
        editor.putString(Constants.KEY_USER_EMAIL, email);
        editor.apply();
    }

    public void saveUserProfile(String name, String username, String uni, String dept) {
        editor.putString(KEY_USER_NAME, name);
        editor.putString(KEY_USER_USERNAME, username);
        editor.putString(KEY_USER_UNI, uni);
        editor.putString(KEY_USER_DEPT, dept);
        editor.apply();
    }

    public String getToken() {
        return pref.getString(Constants.KEY_TOKEN, null);
    }

    public String getUserId() {
        return pref.getString(Constants.KEY_USER_ID, null);
    }

    public String getUserEmail() {
        return pref.getString(Constants.KEY_USER_EMAIL, null);
    }

    public String getUserName() {
        return pref.getString(KEY_USER_NAME, "User");
    }

    public String getUserUsername() {
        return pref.getString(KEY_USER_USERNAME, "");
    }

    public String getUserUni() {
        return pref.getString(KEY_USER_UNI, "");
    }

    public String getUserDept() {
        return pref.getString(KEY_USER_DEPT, "");
    }

    public boolean isLoggedIn() {
        return getToken() != null;
    }

    public void logout() {
        editor.clear();
        editor.apply();
    }
}
