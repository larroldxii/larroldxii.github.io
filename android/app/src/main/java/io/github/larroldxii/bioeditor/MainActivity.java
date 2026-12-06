package io.github.larroldxii.bioeditor;

import android.app.Activity;
import android.content.ClipData;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Window;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.ArrayList;
import java.util.List;

/**
 * Bio Editor: opens the site editor (https://bio.l4rxivault.xyz/edit/, also reachable at
 * https://larroldxii.github.io/edit/) full screen.
 * The editor itself is the web page, so changes to it show up here without a new APK.
 */
public class MainActivity extends Activity {
    // Opens the github.io address; GitHub forwards it to the site's current custom domain.
    private static final String HOME = "https://larroldxii.github.io/edit/";
    // The editor may live on github.io or on any address under these domains.
    private static final String GITHUB_HOST = "larroldxii.github.io";
    private static final String[] DOMAINS = { "l4rxivault.xyz", "l4rxilabs.xyz" };
    private static final int PICK_FILE = 1001;
    private static final int BG = Color.parseColor("#0b0b10");

    private WebView web;
    private ValueCallback<Uri[]> pendingPick;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Window w = getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);

        web = new WebView(this);
        web.setBackgroundColor(BG);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);          // keeps the access key between launches
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setUserAgentString(s.getUserAgentString() + " BioEditorApp/1.0");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                if (!req.isForMainFrame()) return false;
                Uri u = req.getUrl();
                String path = u.getPath() == null ? "" : u.getPath();
                if (isSiteHost(u.getHost()) && path.startsWith("/edit")) return false;
                openExternal(u);                // site, GitHub, etc. open in the browser
                return true;
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError err) {
                if (req.isForMainFrame()) showOffline();
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (pendingPick != null) pendingPick.onReceiveValue(null);
                pendingPick = callback;

                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.addCategory(Intent.CATEGORY_OPENABLE);
                pick.setType("*/*");
                List<String> mimes = new ArrayList<>();
                boolean hasExtensions = false;
                for (String accept : params.getAcceptTypes()) {
                    if (accept == null) continue;
                    for (String t : accept.split(",")) {
                        t = t.trim();
                        if (t.startsWith(".")) hasExtensions = true;
                        else if (t.contains("/")) mimes.add(t);
                    }
                }
                // Only narrow the picker when the page listed plain MIME types; some phones
                // report FLAC and other files with odd types, so lists with extensions stay open.
                if (!hasExtensions && !mimes.isEmpty()) {
                    pick.putExtra(Intent.EXTRA_MIME_TYPES, mimes.toArray(new String[0]));
                }
                // Lets you select several pictures at once where the page allows it (ThemeVault).
                if (params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) {
                    pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                }
                try {
                    startActivityForResult(Intent.createChooser(pick, "Choose a file"), PICK_FILE);
                } catch (ActivityNotFoundException e) {
                    pendingPick = null;
                    return false;
                }
                return true;
            }
        });

        if (state != null) web.restoreState(state);
        else web.loadUrl(HOME);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == PICK_FILE) {
            if (pendingPick != null) {
                pendingPick.onReceiveValue(pickedFiles(resultCode, data));
                pendingPick = null;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        // Let the editor close its preview first; otherwise go back or leave the app.
        web.evaluateJavascript("(window.bioBack && window.bioBack()) ? 1 : 0", value -> {
            if ("1".equals(value)) return;
            if (web.canGoBack()) web.goBack();
            else finish();
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    // One file comes back in getData(); several come back in getClipData().
    private static Uri[] pickedFiles(int resultCode, Intent data) {
        if (resultCode != RESULT_OK || data == null) return null;
        ClipData clip = data.getClipData();
        if (clip != null && clip.getItemCount() > 0) {
            List<Uri> uris = new ArrayList<>();
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri u = clip.getItemAt(i).getUri();
                if (u != null) uris.add(u);
            }
            if (!uris.isEmpty()) return uris.toArray(new Uri[0]);
        }
        Uri one = data.getData();
        return one != null ? new Uri[] { one } : null;
    }

    private static boolean isSiteHost(String host) {
        if (host == null) return false;
        String h = host.toLowerCase(java.util.Locale.ROOT);
        if (h.equals(GITHUB_HOST)) return true;
        for (String d : DOMAINS) if (h.equals(d) || h.endsWith("." + d)) return true;
        return false;
    }

    private void openExternal(Uri u) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (ActivityNotFoundException ignored) {
        }
    }

    private void showOffline() {
        String html = "<html><head><meta name='viewport' content='width=device-width,initial-scale=1'></head>"
                + "<body style='background:#0b0b10;color:#f2f2f6;font-family:sans-serif;margin:0;height:100vh;"
                + "display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;padding:24px;box-sizing:border-box'>"
                + "<p style='font-size:18px;margin:0 0 8px'>Can't reach your site</p>"
                + "<p style='color:#9a9aab;font-size:14px;margin:0 0 20px'>Check your internet connection and try again.</p>"
                + "<a href='" + HOME + "' style='padding:12px 22px;border-radius:10px;background:#7c5cff;color:#fff;"
                + "text-decoration:none;font-weight:600'>Try again</a></body></html>";
        web.loadDataWithBaseURL(HOME, html, "text/html", "utf-8", null);
    }
}
