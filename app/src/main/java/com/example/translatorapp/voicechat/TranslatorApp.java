package com.example.translatorapp.voicechat;

import android.app.Application;
import android.util.Log;

/**
 * TranslatorApp.java
 * Application class — khởi tạo global state nếu cần.
 */
public class TranslatorApp extends Application {

    private static final String TAG = "TranslatorApp";

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "TranslatorApp started.");
    }
}
