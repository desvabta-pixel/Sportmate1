package com.example.sportmate;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.webkit.MimeTypeMap;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okio.BufferedSink;

/** Mengunggah foto / video ke Cloudinary (unsigned upload preset). */
public final class CloudinaryUploader {

    public interface UploadCallback {
        void onProgress(int percent);
        void onSuccess(String secureUrl, boolean isVideo);
        void onError(String message);
    }

    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.MINUTES)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static void upload(Context context, Uri uri, String mime, long size, UploadCallback cb) {
        if (!CloudinaryConfig.isConfigured()) {
            cb.onError("Cloudinary belum dikonfigurasi. Isi CLOUD_NAME di CloudinaryConfig.java.");
            return;
        }

        String endpoint = "https://api.cloudinary.com/v1_1/"
                + CloudinaryConfig.CLOUD_NAME + "/auto/upload";

        String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
        String fileName = "media_" + System.currentTimeMillis() + "." + (ext == null ? "bin" : ext);

        RequestBody fileBody = new RequestBody() {
            @Override
            public MediaType contentType() {
                return MediaType.parse(mime);
            }

            @Override
            public long contentLength() {
                return size;
            }

            @Override
            public void writeTo(BufferedSink sink) throws IOException {
                try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                    if (in == null) throw new IOException("Tidak bisa membaca file media");

                    byte[] buffer = new byte[8192];
                    long written = 0;
                    int lastPercent = -1;
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        sink.write(buffer, 0, read);
                        written += read;
                        if (size > 0) {
                            int percent = (int) (100 * written / size);
                            if (percent != lastPercent) {
                                lastPercent = percent;
                                postProgress(cb, percent);
                            }
                        }
                    }
                }
            }
        };

        RequestBody body = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("upload_preset", CloudinaryConfig.UPLOAD_PRESET)
                .addFormDataPart("file", fileName, fileBody)
                .build();

        Request request = new Request.Builder()
                .url(endpoint)
                .post(body)
                .build();

        CLIENT.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                postError(cb, e.getLocalizedMessage());
            }

            @Override
            public void onResponse(Call call, Response response) {
                String responseBody = "";
                try {
                    if (response.body() != null) responseBody = response.body().string();
                } catch (IOException ignored) { }

                if (!response.isSuccessful()) {
                    postError(cb, parseError(responseBody, response.code()));
                    return;
                }

                try {
                    JSONObject json = new JSONObject(responseBody);
                    String url = json.optString("secure_url", "");
                    String resourceType = json.optString("resource_type", "");
                    if (url.isEmpty()) {
                        postError(cb, "Cloudinary tidak mengembalikan URL media");
                        return;
                    }
                    boolean isVideo = "video".equals(resourceType) || mime.startsWith("video/");
                    postSuccess(cb, url, isVideo);
                } catch (JSONException e) {
                    postError(cb, "Respons Cloudinary tidak valid");
                }
            }
        });
    }

    private static String parseError(String body, int code) {
        try {
            JSONObject json = new JSONObject(body);
            JSONObject error = json.optJSONObject("error");
            if (error != null) {
                String message = error.optString("message", "");
                if (!message.isEmpty()) return message;
            }
        } catch (JSONException ignored) { }
        return "HTTP " + code;
    }

    private static void postProgress(UploadCallback cb, int percent) {
        MAIN.post(() -> cb.onProgress(percent));
    }

    private static void postSuccess(UploadCallback cb, String url, boolean isVideo) {
        MAIN.post(() -> cb.onSuccess(url, isVideo));
    }

    private static void postError(UploadCallback cb, String message) {
        MAIN.post(() -> cb.onError(message == null ? "Gagal mengunggah media" : message));
    }

    private CloudinaryUploader() { }
}
