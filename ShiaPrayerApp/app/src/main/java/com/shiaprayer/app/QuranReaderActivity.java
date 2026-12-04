package com.shiaprayer.app;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.view.ViewGroup;

public class QuranReaderActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        WebView web=new WebView(this);
        web.setLayoutParams(new ViewGroup.LayoutParams(-1,-1));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient());
        web.loadUrl("https://quran.com");
        setContentView(web);
    }
    @Override public void onBackPressed() {
        WebView web=(WebView)((ViewGroup)findViewById(android.R.id.content)).getChildAt(0);
        if(web!=null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
