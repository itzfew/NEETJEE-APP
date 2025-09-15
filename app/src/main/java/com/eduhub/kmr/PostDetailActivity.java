package com.eduhub.kmr;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;

public class PostDetailActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.post_detail);

        WebView webView = findViewById(R.id.post_webview);
        String title = getIntent().getStringExtra("title");
        String desc = getIntent().getStringExtra("desc");
        setTitle(title);
        webView.loadDataWithBaseURL(null, desc, "text/html", "UTF-8", null);
    }
}
