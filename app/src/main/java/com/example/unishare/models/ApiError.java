package com.example.unishare.models;

import com.google.gson.annotations.SerializedName;

public class ApiError {
    @SerializedName("error")
    private String error;

    @SerializedName("error_description")
    private String errorDescription;

    @SerializedName("message")
    private String message;

    @SerializedName("msg")
    private String msg;

    public String getError() {
        return error;
    }

    public String getErrorDescription() {
        return errorDescription;
    }

    public String getMessage() {
        return message;
    }

    public String getMsg() {
        return msg;
    }

    public String getDisplayMessage() {
        if (errorDescription != null && !errorDescription.isEmpty()) {
            return errorDescription;
        }
        if (message != null && !message.isEmpty()) {
            return message;
        }
        if (msg != null && !msg.isEmpty()) {
            return msg;
        }
        if (error != null && !error.isEmpty()) {
            return error;
        }
        return "An unknown error occurred";
    }
}
