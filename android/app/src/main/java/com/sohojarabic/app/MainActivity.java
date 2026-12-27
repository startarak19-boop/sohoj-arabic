package com.sohojarabic.app;

import android.app.Activity;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.widget.Toast;
import android.net.Uri;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Collections;

public class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private static final String HOME = "https://" + HOST + "/assets/index.html";
    private WebView web;
    private TextToSpeech tts;
    private boolean ttsReady = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        setContentView(web);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if (!isLocal(u)) return denied();
                String path = u.getPath();
                String name = path == null ? "" : path.substring("/assets/".length());
                String mime;
                switch (name) {
                    case "index.html": mime = "text/html"; break;
                    case "vocabulary.json":
                    case "saudi-phrases.json": mime = "application/json"; break;
                    case "manifest.webmanifest": mime = "application/manifest+json"; break;
                    default: return denied();
                }
                try {
                    InputStream input = getAssets().open(name);
                    return new WebResourceResponse(mime, "UTF-8", input);
                } catch (IOException e) { return denied(); }
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !"GET".equals(request.getMethod()) || !isLocal(request.getUrl());
            }
        });
        web.addJavascriptInterface(new SpeechBridge(), "AndroidTTS");
        // The bundled website needs neither Internet permission nor access to local files.
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS && tts != null) {
                int result = tts.setLanguage(new Locale("ar", "SA"));
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED)
                    result = tts.setLanguage(new Locale("ar"));
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED;
                if (ttsReady) tts.setSpeechRate(0.82f);
            }
        });
        web.loadUrl(HOME);
    }
    private static boolean isLocal(Uri u) {
        String path = u.getPath();
        return "https".equals(u.getScheme()) && HOST.equals(u.getHost()) && path != null && path.startsWith("/assets/");
    }
    private WebResourceResponse denied() {
        return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found",
            Collections.singletonMap("Cache-Control", "no-store"), new ByteArrayInputStream(new byte[0]));
    }
    private class SpeechBridge {
        @JavascriptInterface public void speak(String text) {
            runOnUiThread(() -> {
                if (!ttsReady || tts == null) {
                    Toast.makeText(MainActivity.this, "ফোনের Text-to-Speech সেটিংসে আরবি ভাষা যোগ করুন।", Toast.LENGTH_LONG).show();
                    return;
                }
                if (text != null && !text.trim().isEmpty() && text.length() <= 1200) {
                    int result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "arabic");
                    if (result == TextToSpeech.ERROR) Toast.makeText(MainActivity.this, "আরবি অডিও চালু হয়নি।", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
    @Override protected void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
        if (web != null) {
            web.removeJavascriptInterface("AndroidTTS");
            web.stopLoading();
            web.destroy();
        }
        super.onDestroy();
    }
}
