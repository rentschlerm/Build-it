package com.rentschler.buildbook;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Buildbook shell.
 * The app itself is web/index.html in the GitHub repo. A copy ships inside the APK,
 * and on every launch (and when you come back to the app) the newest version is
 * downloaded from the repo and saved, so updates arrive without reinstalling the APK.
 */
public class MainActivity extends Activity {

    private static final String UPDATE_URL =
            "https://raw.githubusercontent.com/rentschlerm/Build-it/main/web/index.html";
    private static final String BASE_URL = "https://buildbook.app/";
    private static final String CACHE_FILE = "index.html";
    private static final long CHECK_EVERY_MS = 2 * 60 * 1000;

    private WebView web;
    private String current = "";
    private String pending = null;
    private long lastCheck = 0;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setTextZoom(100);

        web.addJavascriptInterface(new Bridge(), "BuildbookApp");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                if (u.toString().startsWith(BASE_URL)) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) { }
                return true;
            }
        });

        current = readSaved();
        if (current == null) current = readAsset();
        show(current);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (SystemClock.elapsedRealtime() - lastCheck > CHECK_EVERY_MS || lastCheck == 0) checkForUpdate();
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("(window.bbBack&&window.bbBack())?1:0", r -> {
            if (!"1".equals(r)) MainActivity.super.onBackPressed();
        });
    }

    private void show(String html) {
        web.loadDataWithBaseURL(BASE_URL, html, "text/html", "utf-8", null);
    }

    /** Downloads the latest web/index.html; saves it and tells the page an update is ready. */
    private void checkForUpdate() {
        lastCheck = SystemClock.elapsedRealtime();
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection)
                        new URL(UPDATE_URL + "?t=" + System.currentTimeMillis()).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(15000);
                c.setUseCaches(false);
                c.setRequestProperty("Cache-Control", "no-cache");
                if (c.getResponseCode() != 200) return;
                String html = readAll(c.getInputStream());
                c.disconnect();
                if (html.length() < 2000 || !html.contains("<!DOCTYPE html") || !html.contains("</html>")) return;
                if (html.equals(current)) return;
                save(html);
                pending = html;
                runOnUiThread(() -> web.evaluateJavascript("window.bbUpdateReady&&window.bbUpdateReady()", null));
            } catch (Exception ignored) {
                // Offline or GitHub unreachable: keep using the saved copy.
            }
        }).start();
    }

    private class Bridge {
        @JavascriptInterface
        public void reload() {
            runOnUiThread(() -> {
                if (pending != null) { current = pending; pending = null; }
                show(current);
            });
        }

        @JavascriptInterface
        public String version() {
            try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
            catch (Exception e) { return ""; }
        }
    }

    private String readSaved() {
        File f = new File(getFilesDir(), CACHE_FILE);
        if (!f.exists()) return null;
        try (InputStream in = new FileInputStream(f)) { return readAll(in); } catch (Exception e) { return null; }
    }

    private String readAsset() {
        try (InputStream in = getAssets().open("index.html")) { return readAll(in); }
        catch (Exception e) { return "<!DOCTYPE html><html><body><p>Could not load Buildbook.</p></body></html>"; }
    }

    private void save(String html) {
        File tmp = new File(getFilesDir(), CACHE_FILE + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(html.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) { return; }
        tmp.renameTo(new File(getFilesDir(), CACHE_FILE));
    }

    private static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        return b.toString("UTF-8");
    }
}
