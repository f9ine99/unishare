package com.example.unishare.network;

import com.example.unishare.utils.Constants;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class StorageService {

    public static class UploadResult {
        public final String storagePath;
        public final String fileName;
        public final String mimeType;

        public UploadResult(String storagePath, String fileName, String mimeType) {
            this.storagePath = storagePath;
            this.fileName = fileName;
            this.mimeType = mimeType;
        }
    }

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .build();

    public UploadResult uploadAcademicResource(String accessToken, String userId,
                                               byte[] fileBytes, String originalFileName,
                                               String mimeType) throws IOException {
        String safeName = sanitizeFileName(originalFileName);
        String storagePath = userId + "/" + UUID.randomUUID() + "_" + safeName;

        String encodedPath = encodeStoragePath(storagePath);
        String url = Constants.SUPABASE_URL + "storage/v1/object/"
                + Constants.ACADEMIC_RESOURCES_BUCKET + "/" + encodedPath;

        String contentType = (mimeType == null || mimeType.isEmpty())
                ? "application/octet-stream" : mimeType;

        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", Constants.SUPABASE_API_KEY)
                .addHeader("Authorization", "Bearer " + accessToken)
                .addHeader("x-upsert", "false")
                .post(RequestBody.create(fileBytes, MediaType.parse(contentType)))
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String err = response.body() != null ? response.body().string() : "Upload failed";
                throw new IOException(err);
            }
        }

        return new UploadResult(storagePath, originalFileName, contentType);
    }

    public File downloadAcademicResource(String accessToken, String storagePath,
                                         File cacheDir, String fileName) throws IOException {
        String encodedPath = encodeStoragePath(storagePath);
        String url = Constants.SUPABASE_URL + "storage/v1/object/authenticated/"
                + Constants.ACADEMIC_RESOURCES_BUCKET + "/" + encodedPath;

        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", Constants.SUPABASE_API_KEY)
                .addHeader("Authorization", "Bearer " + accessToken)
                .get()
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IOException("Could not download resource");
            }
            File outFile = new File(cacheDir, sanitizeFileName(fileName));
            try (InputStream in = response.body().byteStream();
                 FileOutputStream out = new FileOutputStream(outFile)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
            }
            return outFile;
        }
    }

    public static String encodeStoragePath(String path) {
        String[] segments = path.split("/");
        StringBuilder encoded = new StringBuilder();
        for (int i = 0; i < segments.length; i++) {
            if (i > 0) {
                encoded.append("/");
            }
            encoded.append(URLEncoder.encode(segments[i], StandardCharsets.UTF_8).replace("+", "%20"));
        }
        return encoded.toString();
    }

    public static String sanitizeFileName(String name) {
        if (name == null || name.isEmpty()) {
            return "resource";
        }
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
