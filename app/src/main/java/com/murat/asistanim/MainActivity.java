package com.murat.asistanim;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;
import java.util.Set;

/**
 * Asistanım v2 – Premium WebView host.
 * Secure bridge for Turkish TTS + device info.
 */
public class MainActivity extends Activity {

    private static final int REQ_AUDIO = 1001;
    private WebView webView;
    private TextToSpeech tts;
    private volatile boolean ttsReady = false;
    private String pendingSpeakText = null;
    private String pendingVoiceName = null;
    private float pendingRate = 0.9f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        configureWebView(webView);
        setContentView(webView);

        initTts();
        webView.loadUrl("file:///android_asset/index.html");
    }

    private void configureWebView(WebView web) {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            s.setSafeBrowsingEnabled(true);
        }

        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> {
                    if (request != null && request.getResources() != null) {
                        for (String r : request.getResources()) {
                            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(r)) {
                                ensureAudioPermission();
                                request.grant(request.getResources());
                                return;
                            }
                        }
                    }
                    if (request != null) request.deny();
                });
            }
        });

        web.addJavascriptInterface(new AsistanBridge(), "AndroidTTS");
        web.setBackgroundColor(0xFF0B1220);
    }

    private void initTts() {
        tts = new TextToSpeech(this, status -> {
            ttsReady = (status == TextToSpeech.SUCCESS);
            if (ttsReady) {
                int result = tts.setLanguage(new Locale("tr", "TR"));
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(Locale.getDefault());
                }
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String utteranceId) {}
                    @Override public void onDone(String utteranceId) {
                        runOnUiThread(() -> evaluateJs("window.__onTtsDone && window.__onTtsDone()"));
                    }
                    @Override public void onError(String utteranceId) {
                        runOnUiThread(() -> evaluateJs("window.__onTtsError && window.__onTtsError()"));
                    }
                });
                if (pendingSpeakText != null) {
                    speakInternal(pendingSpeakText, pendingVoiceName, pendingRate);
                    pendingSpeakText = null;
                }
            }
        });
    }

    private void ensureAudioPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_AUDIO);
            }
        }
    }

    private void speakInternal(String text, String voiceName, float rate) {
        if (!ttsReady || tts == null || text == null || text.trim().isEmpty()) return;
        try {
            if (voiceName != null && !voiceName.isEmpty()) {
                Set<Voice> voices = tts.getVoices();
                if (voices != null) {
                    for (Voice v : voices) {
                        if (voiceName.equals(v.getName())) {
                            tts.setVoice(v);
                            break;
                        }
                    }
                }
            } else {
                tts.setLanguage(new Locale("tr", "TR"));
                Set<Voice> voices = tts.getVoices();
                if (voices != null) {
                    for (Voice v : voices) {
                        if (v.getLocale() != null
                                && "tr".equalsIgnoreCase(v.getLocale().getLanguage())) {
                            String n = v.getName().toLowerCase(Locale.ROOT);
                            if (n.contains("female") || n.contains("woman")
                                    || n.contains("kadın") || n.contains("kadin")
                                    || n.contains("f ")) {
                                tts.setVoice(v);
                                break;
                            }
                        }
                    }
                }
            }
            float safeRate = Math.max(0.6f, Math.min(1.4f, rate));
            tts.setSpeechRate(safeRate);
            Bundle params = new Bundle();
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "asistanim-tts");
        } catch (Exception ignored) {}
    }

    private void evaluateJs(String script) {
        if (webView != null) {
            webView.evaluateJavascript(script, null);
        }
    }

    private class AsistanBridge {

        @JavascriptInterface
        public String getTurkishVoices() {
            JSONArray arr = new JSONArray();
            if (!ttsReady || tts == null) return arr.toString();
            try {
                Set<Voice> voices = tts.getVoices();
                if (voices != null) {
                    for (Voice v : voices) {
                        if (v.getLocale() != null
                                && "tr".equalsIgnoreCase(v.getLocale().getLanguage())) {
                            JSONObject o = new JSONObject();
                            o.put("name", v.getName());
                            o.put("quality", v.getQuality());
                            o.put("latency", v.getLatency());
                            o.put("network", v.isNetworkConnectionRequired());
                            arr.put(o);
                        }
                    }
                }
            } catch (Exception ignored) {}
            return arr.toString();
        }

        @JavascriptInterface
        public void speak(String text, String voiceName, float rate) {
            runOnUiThread(() -> {
                if (!ttsReady) {
                    pendingSpeakText = text;
                    pendingVoiceName = voiceName;
                    pendingRate = rate;
                    return;
                }
                speakInternal(text, voiceName, rate);
            });
        }

        @JavascriptInterface
        public void stop() {
            runOnUiThread(() -> {
                if (tts != null) tts.stop();
            });
        }

        @JavascriptInterface
        public boolean isReady() {
            return ttsReady;
        }

        @JavascriptInterface
        public String getDeviceInfo() {
            try {
                JSONObject o = new JSONObject();
                o.put("manufacturer", Build.MANUFACTURER);
                o.put("model", Build.MODEL);
                o.put("sdk", Build.VERSION.SDK_INT);
                o.put("release", Build.VERSION.RELEASE);
                return o.toString();
            } catch (Exception e) {
                return "{}";
            }
        }

        @JavascriptInterface
        public void showToast(String message) {
            runOnUiThread(() ->
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show());
        }
    }

    @Override
    public void onBackPressed() {
        evaluateJs("window.__onAndroidBack && window.__onAndroidBack()");
        // JS will call goHome() if needed; we still allow system back as fallback after short delay
        // For simplicity keep super behaviour but prefer JS first
        if (webView != null) {
            // Let JS decide – if it doesn't prevent, fall through
        }
        super.onBackPressed();
    }

    @Override
    protected void onPause() {
        if (tts != null) tts.stop();
        if (webView != null) webView.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
