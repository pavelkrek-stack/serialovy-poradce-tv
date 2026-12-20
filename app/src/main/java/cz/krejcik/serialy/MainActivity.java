package cz.krejcik.serialy;

import android.app.Activity;
import android.app.SearchManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

/**
 * Seriálový poradce pro Android TV.
 * Otevře stránku poradce přímo v aplikaci (WebView) v TV režimu,
 * bez prohlížeče a bez aplikace Claude.
 */
public class MainActivity extends Activity {

    static final String START_URL = "https://claude.ai/artifact/5u3icUEEi129c5m8DTzHg7#tv";

    /** Přesune fokus do rámečku se stránkou poradce, aby šipky ovládaly ji, ne okolí. */
    static final String FOCUS_JS =
        "(function(){var fs=[].slice.call(document.querySelectorAll('iframe'));" +
        "if(!fs.length)return 0;" +
        "fs.sort(function(a,b){return b.clientWidth*b.clientHeight-a.clientWidth*a.clientHeight});" +
        "if(document.activeElement!==fs[0]){fs[0].focus();return 1}return 2})()";

    private WebView web;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastBack = 0;
    private long lastToast = 0;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#1b1422"));
        web.setFocusable(true);
        web.setFocusableInTouchMode(true);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportMultipleWindows(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri yt = youtubeUri(req.getUrl());
                if (yt != null && openYoutube(yt)) return true;
                String scheme = req.getUrl().getScheme();
                // Webové odkazy (i ČSFD, přehraj.to) zůstávají v aplikaci; jiné (intent:, mailto:) ignorujeme.
                return !("https".equals(scheme) || "http".equals(scheme));
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                focusPage(600);
                focusPage(2500);
                focusPage(6000);
            }
        });

        setContentView(web);
        if (state != null) web.restoreState(state);
        else web.loadUrl(START_URL);
        web.requestFocus(View.FOCUS_DOWN);
    }

    static final String YT_TV = "com.google.android.youtube.tv";
    static final String YT_MOBILE = "com.google.android.youtube";

    /** Vrátí odkaz na YouTube – i když je zabalený v přesměrování (…?url=https://youtube.com/…). */
    static Uri youtubeUri(Uri u) {
        if (u == null) return null;
        String host = u.getHost() == null ? "" : u.getHost().toLowerCase();
        if (host.endsWith("youtube.com") || host.endsWith("youtu.be")) return u;
        try {
            for (String name : u.getQueryParameterNames()) {
                String v = u.getQueryParameter(name);
                if (v != null && v.startsWith("http")) {
                    Uri inner = Uri.parse(v);
                    String ih = inner.getHost() == null ? "" : inner.getHost().toLowerCase();
                    if (ih.endsWith("youtube.com") || ih.endsWith("youtu.be")) return inner;
                }
            }
        } catch (Exception ignored) { }
        return null;
    }

    /** Otevře trailer v aplikaci YouTube na televizi; když to nejde, vrátí false a stránka se otevře uvnitř. */
    private boolean openYoutube(Uri u) {
        String q = null;
        try { q = u.getQueryParameter("search_query"); } catch (Exception ignored) { }
        if (q != null && !q.isEmpty()) {
            Intent s = new Intent(Intent.ACTION_SEARCH);
            s.setPackage(YT_TV);
            s.putExtra(SearchManager.QUERY, q);
            s.putExtra("query", q);
            if (tryStart(s)) return true;
        }
        Intent v = new Intent(Intent.ACTION_VIEW, u);
        v.setPackage(YT_TV);
        if (tryStart(v)) return true;
        v = new Intent(Intent.ACTION_VIEW, u);
        v.setPackage(YT_MOBILE);
        if (tryStart(v)) return true;
        return false;
    }

    private boolean tryStart(Intent i) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    private void focusPage(long delay) {
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                if (web != null) web.evaluateJavascript(FOCUS_JS, null);
            }
        }, delay);
    }

    private void sendKey(int code) {
        long t = SystemClock.uptimeMillis();
        web.dispatchKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0));
        web.dispatchKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0));
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
            switch (k) {
                case KeyEvent.KEYCODE_DPAD_UP:
                case KeyEvent.KEYCODE_DPAD_DOWN:
                case KeyEvent.KEYCODE_DPAD_LEFT:
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    // Kdyby fokus utekl mimo stránku poradce, vrátí se zpět.
                    web.evaluateJavascript(FOCUS_JS, null);
                    break;
                case KeyEvent.KEYCODE_BACK:
                    long now = SystemClock.uptimeMillis();
                    if (now - lastBack < 1200) {
                        if (web.canGoBack()) web.goBack(); else finish();
                        lastBack = 0;
                    } else {
                        // Zpět = zavřít detail seriálu (stránka reaguje na Escape).
                        sendKey(KeyEvent.KEYCODE_ESCAPE);
                        lastBack = now;
                        if (now - lastToast > 20000) {
                            Toast.makeText(this, "Pro odchod stiskni Zpět 2× rychle za sebou", Toast.LENGTH_SHORT).show();
                            lastToast = now;
                        }
                    }
                    return true;
                default:
                    break;
            }
        }
        if (k == KeyEvent.KEYCODE_BACK) return true;
        return super.dispatchKeyEvent(e);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        focusPage(400);
    }

    @Override
    protected void onPause() {
        CookieManager.getInstance().flush();
        web.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (web != null) { web.destroy(); web = null; }
        super.onDestroy();
    }
}
