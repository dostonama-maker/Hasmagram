package org.telegram.hasma;

import android.content.Context;

import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public final class SupabaseClient {
    private static final String URL_BASE = "https://ynewnjnycyafsfcwwxmp.supabase.co";
    private static final String KEY = "sb_publishable_JV_xsgPsnyruA6OfsXj6Yg_S88xxDRl";

    // Blocking: call from a background thread. Returns true if signed in.
    public static boolean auth(boolean signUp, String email, String password) throws Exception {
        JSONObject body = new JSONObject();
        body.put("email", email);
        body.put("password", password);
        String path = signUp ? "/auth/v1/signup" : "/auth/v1/token?grant_type=password";
        String digits = email.replaceAll("[^0-9]", "");
        if (!email.contains("@") && digits.startsWith("999")) {
            body = new JSONObject();
            body.put("type", "email");
            body.put("email", digits + "@users.hasmagram.invalid");
            body.put("token", password.trim());
            path = "/auth/v1/verify";
        }

        HttpURLConnection c = (HttpURLConnection) new URL(URL_BASE + path).openConnection();
        try {
            c.setRequestMethod("POST");
            c.setConnectTimeout(15000);
            c.setReadTimeout(15000);
            c.setRequestProperty("apikey", KEY);
            c.setRequestProperty("Content-Type", "application/json");
            c.setDoOutput(true);
            try (OutputStream out = c.getOutputStream()) {
                out.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
            int code = c.getResponseCode();
            String text = read(code < 400 ? c.getInputStream() : c.getErrorStream());
            JSONObject json = new JSONObject(text);
            if (code >= 400) {
                String msg = json.optString("msg", json.optString("error_description", json.optString("message")));
                throw new IOException(msg.isEmpty() ? "HTTP " + code : msg);
            }
            String token = json.optString("access_token");
            if (token.isEmpty()) return false;
            ApplicationLoader.applicationContext
                    .getSharedPreferences("hasma_session", Context.MODE_PRIVATE).edit()
                    .putString("access_token", token)
                    .putString("refresh_token", json.optString("refresh_token"))
                    .apply();
            return true;
        } finally {
            c.disconnect();
        }
    }

    // Asks the bot to send a code to the owner of this number.
    public static void requestCode(String digits) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(URL_BASE + "/rest/v1/rpc/request_code").openConnection();
        try {
            c.setRequestMethod("POST");
            c.setConnectTimeout(15000);
            c.setReadTimeout(15000);
            c.setRequestProperty("apikey", KEY);
            c.setRequestProperty("Content-Type", "application/json");
            c.setDoOutput(true);
            try (OutputStream out = c.getOutputStream()) {
                out.write(new JSONObject().put("p_number", Long.parseLong(digits)).toString().getBytes(StandardCharsets.UTF_8));
            }
            int code = c.getResponseCode();
            if (code >= 400) throw new IOException("HTTP " + code);
        } finally {
            c.disconnect();
        }
    }

    private static String read(InputStream in) throws IOException {
        if (in == null) return "{}";
        try (Scanner s = new Scanner(in, "UTF-8").useDelimiter("\\A")) {
            return s.hasNext() ? s.next() : "{}";
        }
    }
}
