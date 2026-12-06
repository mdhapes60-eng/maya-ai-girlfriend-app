package com.nayem.mayaai;
import android.Manifest; import android.app.Activity; import android.content.*; import android.content.pm.*;
import android.database.Cursor; import android.hardware.camera2.CameraManager; import android.net.Uri; import android.os.Bundle;
import android.provider.*; import android.speech.*; import android.speech.tts.TextToSpeech;
import android.webkit.*; import android.widget.Toast; import java.util.*;

public class MainActivity extends Activity {
    private WebView webView; private ValueCallback<Uri[]> filePathCallback; private TextToSpeech tts; private SpeechRecognizer sr;
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tts = new TextToSpeech(this, s -> {
            if (s == TextToSpeech.SUCCESS) { tts.setLanguage(new Locale("bn", "BD")); tts.setPitch(1.25f); tts.setSpeechRate(1.02f); }
        });
        sr = SpeechRecognizer.createSpeechRecognizer(this);
        sr.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle b) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float v) {}
            @Override public void onBufferReceived(byte[] b) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onPartialResults(Bundle b) {}
            @Override public void onEvent(int t, Bundle b) {}
            @Override public void onError(int e) { runOnUiThread(() -> webView.evaluateJavascript("window.onMayaVoiceResult && window.onMayaVoiceResult('')", null)); }
            @Override public void onResults(Bundle r) {
                ArrayList<String> m = r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (m != null && !m.isEmpty()) {
                    String safe = m.get(0).replace("\\", "\\\\").replace("'", "\\'");
                    runOnUiThread(() -> webView.evaluateJavascript("window.onMayaVoiceResult && window.onMayaVoiceResult('" + safe + "')", null));
                }
            }
        });
        webView = new WebView(this); WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true); ws.setDomStorageEnabled(true); ws.setMediaPlaybackRequiresUserGesture(false); ws.setAllowFileAccess(true);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(final PermissionRequest r) { runOnUiThread(() -> r.grant(r.getResources())); }
            @Override public boolean onShowFileChooser(WebView wv, ValueCallback<Uri[]> cb, FileChooserParams p) { filePathCallback = cb; startActivityForResult(p.createIntent(), 303); return true; }
        });
        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge"); setContentView(webView);
        requestAllPerms(); webView.loadUrl("file:///android_asset/index.html");
    }
    private void requestAllPerms() {
        ArrayList<String> list = new ArrayList<>();
        String[] wanted = { Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA, Manifest.permission.READ_CONTACTS, Manifest.permission.READ_SMS, Manifest.permission.SEND_SMS };
        for (String p : wanted) if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) list.add(p);
        if (!list.isEmpty()) requestPermissions(list.toArray(new String[0]), 101);
    }
    private String findPhone(String name) {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return null;
        Cursor cur = getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            new String[]{ ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER }, null, null, null);
        if (cur == null) return null;
        while (cur.moveToNext()) {
            String dn = cur.getString(0), num = cur.getString(1);
            if (dn != null && dn.toLowerCase().contains(name.toLowerCase())) { cur.close(); return num; }
        }
        cur.close(); return null;
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 303 && filePathCallback != null) { filePathCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data)); filePathCallback = null; }
    }
    @Override protected void onDestroy() { super.onDestroy(); if (sr != null) sr.destroy(); if (tts != null) tts.shutdown(); }
    public class AndroidBridge {
        @JavascriptInterface public void speakFemale(String txt) { if (tts != null) { tts.setPitch(1.25f); tts.speak(txt, TextToSpeech.QUEUE_FLUSH, null, "maya1"); } }
        @JavascriptInterface public void stopSpeak() { if (tts != null) tts.stop(); }
        @JavascriptInterface public void startVoiceInput(String lang) {
            runOnUiThread(() -> {
                Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang != null ? lang : "bn-BD"); sr.startListening(i);
            });
        }
        @JavascriptInterface public void callContact(String name) {
            String num = findPhone(name);
            if (num != null) startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + num)));
            else runOnUiThread(() -> Toast.makeText(MainActivity.this, "Contact not found: " + name, Toast.LENGTH_SHORT).show());
        }
        @JavascriptInterface public void whatsappContact(String name, String msg) {
            String num = findPhone(name); if (num == null) num = name;
            num = num.replaceAll("[^0-9+]", "");
            if (num.startsWith("01")) num = "88" + num;
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=" + num + "&text=" + Uri.encode(msg))));
        }
        @JavascriptInterface public void smsContact(String name, String msg) {
            String num = findPhone(name); if (num == null) num = name;
            Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + num));
            i.putExtra("sms_body", msg); startActivity(i);
        }
        @JavascriptInterface public void copyText(String txt) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("MayaCopy", txt));
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Copied!", Toast.LENGTH_SHORT).show());
        }
        @JavascriptInterface public void shareContent(String txt) {
            Intent s = new Intent(Intent.ACTION_SEND); s.setType("text/plain"); s.putExtra(Intent.EXTRA_TEXT, txt);
            startActivity(Intent.createChooser(s, "Share via"));
        }
        @JavascriptInterface public void openWebsite(String url) { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        @JavascriptInterface public String getInstalledApps() {
            PackageManager pm = getPackageManager(); List<ApplicationInfo> apps = pm.getInstalledApplications(0);
            StringBuilder sb = new StringBuilder("Total: " + apps.size() + " apps. Examples: ");
            int count = 0;
            for (ApplicationInfo info : apps) {
                if ((info.flags & ApplicationInfo.FLAG_SYSTEM) == 0) { sb.append(pm.getApplicationLabel(info)).append(", "); if (++count > 25) break; }
            }
            return sb.toString();
        }
        @JavascriptInterface public void launchAppByName(String appName) {
            PackageManager pm = getPackageManager();
            for (ApplicationInfo info : pm.getInstalledApplications(0)) {
                if (pm.getApplicationLabel(info).toString().toLowerCase().contains(appName.toLowerCase())) {
                    Intent l = pm.getLaunchIntentForPackage(info.packageName); if (l != null) { startActivity(l); return; }
                }
            }
        }
        @JavascriptInterface public void uninstallApp(String appName) {
            PackageManager pm = getPackageManager();
            for (ApplicationInfo info : pm.getInstalledApplications(0)) {
                if (pm.getApplicationLabel(info).toString().toLowerCase().contains(appName.toLowerCase())) {
                    startActivity(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + info.packageName))); return;
                }
            }
        }
        @JavascriptInterface public void toggleFlashlight(boolean on) {
            try { CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE); cm.setTorchMode(cm.getCameraIdList()[0], on); } catch (Exception ignored) {}
        }
        @JavascriptInterface public void startBubble() {
            if (!Settings.canDrawOverlays(MainActivity.this)) startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            else startService(new Intent(MainActivity.this, FloatingBubbleService.class));
        }
        @JavascriptInterface public void doGlobalAction(int code) {
            if (MayaAccessibilityService.instance != null) MayaAccessibilityService.instance.runGlobal(code);
            else startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        }
        @JavascriptInterface public String getScreenText() {
            if (MayaAccessibilityService.instance != null) return MayaAccessibilityService.instance.readScreen();
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); return "Enable Maya Accessibility Service.";
        }
    }
}