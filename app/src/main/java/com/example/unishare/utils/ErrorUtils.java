package com.example.unishare.utils;

import com.example.unishare.models.ApiError;
import com.google.gson.Gson;
import java.io.IOException;
import okhttp3.ResponseBody;

public class ErrorUtils {
    public static String parseError(ResponseBody errorBody) {
        if (errorBody == null) {
            return "An unknown error occurred";
        }
        try {
            String errorJson = errorBody.string();
            Gson gson = new Gson();
            ApiError apiError = gson.fromJson(errorJson, ApiError.class);
            if (apiError != null) {
                return apiError.getDisplayMessage();
            }
        } catch (IOException | com.google.gson.JsonSyntaxException e) {
            e.printStackTrace();
        }
        return "An unknown error occurred";
    }
}
