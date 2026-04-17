package com.flotilla.app.utils;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ApiClient {

    private static final String TAG = "ApiClient";
    private static final String BASE_URL = "https://zxo.vwa.mybluehost.me/FlotillaAPI/";
    private static final ExecutorService executor = Executors.newFixedThreadPool(3);
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface ApiCallback {
        void onSuccess(JSONObject response);
        void onError(String errorMessage);
    }

    public static void post(String endpoint, JSONObject body, ApiCallback callback) {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(BASE_URL + endpoint);
                Log.d(TAG, "POST " + url);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setDoOutput(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                OutputStream os = conn.getOutputStream();
                os.write(body.toString().getBytes("UTF-8"));
                os.close();

                int code = conn.getResponseCode();
                String response = readStream(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
                Log.d(TAG, "POST response (" + code + "): " + response);

                JSONObject json = new JSONObject(response);
                final int finalCode = code;
                mainHandler.post(() -> {
                    if (finalCode >= 200 && finalCode < 300) callback.onSuccess(json);
                    else callback.onError(json.optString("message", "Error " + finalCode));
                });
            } catch (Exception e) {
                Log.e(TAG, "POST error: " + e.getMessage(), e);
                mainHandler.post(() -> callback.onError("Error de conexión: " + e.getMessage()));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    public static void get(String endpoint, ApiCallback callback) {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(BASE_URL + endpoint);
                Log.d(TAG, "GET " + url);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                int code = conn.getResponseCode();
                String response = readStream(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
                Log.d(TAG, "GET response (" + code + "): " + response);

                JSONObject json = new JSONObject(response);
                final int finalCode = code;
                mainHandler.post(() -> {
                    if (finalCode >= 200 && finalCode < 300) callback.onSuccess(json);
                    else callback.onError(json.optString("message", "Error " + finalCode));
                });
            } catch (Exception e) {
                Log.e(TAG, "GET error: " + e.getMessage(), e);
                mainHandler.post(() -> callback.onError("Error de conexión: " + e.getMessage()));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    public static void uploadMultipart(String endpoint, Map<String, String> fields, File photoFile, ApiCallback callback) {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            String boundary = "----Flotilla" + System.currentTimeMillis();
            String crlf = "\r\n";

            try {
                URL url = new URL(BASE_URL + endpoint);
                Log.d(TAG, "UPLOAD " + url + " file=" + (photoFile != null ? photoFile.length() + " bytes" : "null"));

                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                conn.setDoOutput(true);
                conn.setDoInput(true);
                conn.setUseCaches(false);
                conn.setConnectTimeout(30000);
                conn.setReadTimeout(90000); // 90s para Claude Vision

                DataOutputStream out = new DataOutputStream(conn.getOutputStream());

                // Campos de texto
                if (fields != null) {
                    for (Map.Entry<String, String> entry : fields.entrySet()) {
                        out.writeBytes("--" + boundary + crlf);
                        out.writeBytes("Content-Disposition: form-data; name=\"" + entry.getKey() + "\"" + crlf);
                        out.writeBytes(crlf);
                        out.write(entry.getValue().getBytes("UTF-8"));
                        out.writeBytes(crlf);
                    }
                }

                // Archivo
                if (photoFile != null && photoFile.exists()) {
                    out.writeBytes("--" + boundary + crlf);
                    out.writeBytes("Content-Disposition: form-data; name=\"photo\"; filename=\"" + photoFile.getName() + "\"" + crlf);
                    out.writeBytes("Content-Type: image/jpeg" + crlf);
                    out.writeBytes(crlf);

                    FileInputStream fis = new FileInputStream(photoFile);
                    byte[] buf = new byte[8192];
                    int len;
                    long total = 0;
                    while ((len = fis.read(buf)) != -1) {
                        out.write(buf, 0, len);
                        total += len;
                    }
                    fis.close();
                    out.writeBytes(crlf);
                    Log.d(TAG, "Foto enviada: " + total + " bytes");
                }

                out.writeBytes("--" + boundary + "--" + crlf);
                out.flush();
                out.close();

                // Leer respuesta
                int code = conn.getResponseCode();
                Log.d(TAG, "UPLOAD response code: " + code);

                InputStream is;
                try {
                    is = conn.getInputStream();
                } catch (Exception e) {
                    is = conn.getErrorStream();
                }

                String response = readStream(is);
                Log.d(TAG, "UPLOAD response body: " + response);

                if (response == null || response.isEmpty()) {
                    response = "{\"success\":false,\"message\":\"Respuesta vacía del servidor\"}";
                }

                JSONObject json = new JSONObject(response);
                final int finalCode = code;
                mainHandler.post(() -> {
                    if (finalCode >= 200 && finalCode < 300 && json.optBoolean("success", false)) {
                        callback.onSuccess(json);
                    } else {
                        callback.onError(json.optString("message", "Error HTTP " + finalCode));
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "UPLOAD error: " + e.getClass().getSimpleName() + " - " + e.getMessage(), e);
                mainHandler.post(() -> callback.onError("Error de conexión: " + e.getMessage()));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static String readStream(InputStream is) {
        if (is == null) return "";
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            reader.close();
            return sb.toString();
        } catch (Exception e) {
            Log.e(TAG, "readStream error: " + e.getMessage());
            return "";
        }
    }
}
