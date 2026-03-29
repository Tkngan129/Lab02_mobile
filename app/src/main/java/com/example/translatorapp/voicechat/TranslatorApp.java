package com.example.translatorapp.voicechat;

import android.app.Application;
import android.util.Log;

public class TranslatorApp extends Application {

    private static final String TAG = "TranslatorApp";

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "TranslatorApp started.");
    }
}
