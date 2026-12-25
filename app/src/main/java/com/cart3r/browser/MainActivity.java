package com.cart3r.browser;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.URLUtil;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final String HOME = "https://duckduckgo.com";
    private WebView web;
    private EditText address;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setFitsSystemWindows(true);

        address = new EditText(this);
        address.setSingleLine();
        address.setHint("Search or enter address");
        address.setTextColor(Color.WHITE);
        address.setHintTextColor(Color.GRAY);
        address.setInputType(InputType.TYPE_TEXT_VARIATION_URI | InputType.TYPE_CLASS_TEXT);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setSelectAllOnFocus(true);
        address.setOnEditorActionListener((view, actionId, event) -> {
            go(view.getText().toString());
            return true;
        });
        root.addView(address);

        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void doUpdateVisitedHistory(WebView view, String url, boolean reload) {
                address.setText(url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String scheme = request.getUrl().getScheme();
                if ("http".equals(scheme) || "https".equals(scheme)) {
                    return false;
                }
                if ("mailto".equals(scheme) || "tel".equals(scheme)) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, request.getUrl()));
                    } catch (ActivityNotFoundException exception) {
                        toast("No app can open this");
                    }
                }
                return true;
            }
        });
        web.setDownloadListener((url, agent, disposition, mime, length) -> {
            if (!url.startsWith("http")) {
                toast("This download type isn't supported");
                return;
            }
            String name = URLUtil.guessFileName(url, disposition, mime);
            DownloadManager.Request request =
                    new DownloadManager.Request(Uri.parse(url));
            String cookie = CookieManager.getInstance().getCookie(url);
            if (cookie != null) {
                request.addRequestHeader("Cookie", cookie);
            }
            request.addRequestHeader("User-Agent", agent);
            request.setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS, name);
            new AlertDialog.Builder(this)
                    .setMessage("Download " + name + "?")
                    .setPositiveButton("Download",
                            (dialog, which) ->
                                    getSystemService(DownloadManager.class).enqueue(request))
                    .setNegativeButton("Cancel", null)
                    .show();
        });
        root.addView(web, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bar = new LinearLayout(this);
        button(bar, "←", () -> {
            if (web.canGoBack()) web.goBack();
        });
        button(bar, "→", () -> {
            if (web.canGoForward()) web.goForward();
        });
        button(bar, "⟳", web::reload);
        button(bar, "⌂", () -> web.loadUrl(HOME));
        button(bar, "☆", this::save);
        button(bar, "☰", this::bookmarks);
        root.addView(bar);

        setContentView(root);
        web.loadUrl(HOME);
    }

    private void button(LinearLayout bar, String label, Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(Color.rgb(255, 53, 80));
        button.setBackgroundColor(Color.BLACK);
        button.setOnClickListener(view -> action.run());
        bar.addView(button, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
    }

    private void go(String input) {
        String text = input.trim();
        String url;
        if (text.startsWith("http://") || text.startsWith("https://")) {
            url = text;
        } else if (!text.contains(" ") && text.contains(".")) {
            url = "https://" + text;
        } else {
            url = HOME + "/?q=" + Uri.encode(text);
        }
        web.loadUrl(url);
        web.requestFocus();
        getSystemService(InputMethodManager.class)
                .hideSoftInputFromWindow(address.getWindowToken(), 0);
    }

    private SharedPreferences marks() {
        return getSharedPreferences("marks", MODE_PRIVATE);
    }

    private void save() {
        if (web.getUrl() == null) return;
        marks().edit().putString(web.getUrl(), web.getTitle()).apply();
        toast("Bookmarked");
    }

    private void bookmarks() {
        List<String> urls = new ArrayList<>(marks().getAll().keySet());
        if (urls.isEmpty()) {
            toast("No bookmarks yet");
            return;
        }
        String[] names = new String[urls.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = marks().getString(urls.get(i), urls.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle("Bookmarks")
                .setItems(names, (dialog, index) -> web.loadUrl(urls.get(index)))
                .show();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
