package com.example.unishare.utils;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class ResourceFileUtils {

    private ResourceFileUtils() {}

    public static class PickedFile {
        public final byte[] bytes;
        public final String displayName;
        public final String mimeType;

        public PickedFile(byte[] bytes, String displayName, String mimeType) {
            this.bytes = bytes;
            this.displayName = displayName;
            this.mimeType = mimeType;
        }
    }

    public static PickedFile readPickedFile(Context context, Uri uri) throws IOException {
        ContentResolver resolver = context.getContentResolver();
        String displayName = queryDisplayName(resolver, uri);
        if (displayName == null || displayName.isEmpty()) {
            displayName = "resource";
        }

        String mimeType = resolver.getType(uri);
        if (mimeType == null || mimeType.isEmpty()) {
            String ext = MimeTypeMap.getFileExtensionFromUrl(displayName);
            mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        }
        if (mimeType == null || mimeType.isEmpty()) {
            mimeType = "application/octet-stream";
        }

        if (!isAllowedMime(mimeType)) {
            throw new IOException("File type not allowed. Use PDF, Word, PowerPoint, Excel, or TXT.");
        }

        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) {
                throw new IOException("Could not read file");
            }
            byte[] bytes = readWithLimit(in, Constants.MAX_RESOURCE_BYTES);
            return new PickedFile(bytes, displayName, mimeType);
        }
    }

    private static boolean isAllowedMime(String mimeType) {
        return mimeType.equals("application/pdf")
                || mimeType.equals("application/msword")
                || mimeType.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                || mimeType.equals("application/vnd.openxmlformats-officedocument.presentationml.presentation")
                || mimeType.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                || mimeType.equals("text/plain");
    }

    private static byte[] readWithLimit(InputStream in, long maxBytes) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        long total = 0;
        int read;
        while ((read = in.read(chunk)) != -1) {
            total += read;
            if (total > maxBytes) {
                throw new IOException("File is too large (max 20 MB)");
            }
            buffer.write(chunk, 0, read);
        }
        return buffer.toByteArray();
    }

    private static String queryDisplayName(ContentResolver resolver, Uri uri) {
        try (Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    return cursor.getString(index);
                }
            }
        }
        return null;
    }
}
