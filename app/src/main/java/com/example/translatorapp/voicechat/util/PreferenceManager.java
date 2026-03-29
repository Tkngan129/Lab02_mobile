package com.example.translatorapp.voicechat.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.translatorapp.BuildConfig;

/**
 * PreferenceManager.java
 *
 * Wrapper đơn giản cho SharedPreferences.
 * Lưu trữ: URL server, ngôn ngữ nguồn/đích.
 */
public class PreferenceManager {

    private static final String PREF_FILE     = "translator_prefs";
    private static final String KEY_SERVER    = "server_url";
    private static final String KEY_SRC_LANG  = "source_lang";
    private static final String KEY_TGT_LANG  = "target_lang";

    private final SharedPreferences prefs;

    public PreferenceManager(Context context) {
        prefs = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
    }

    // ── Server URL ────────────────────────────────────────────────
    public String getServerUrl() {
        return prefs.getString(KEY_SERVER, BuildConfig.DEFAULT_SERVER_URL);
    }
    public void setServerUrl(String url) {
        prefs.edit().putString(KEY_SERVER, url).apply();
    }

    // ── Source Language ───────────────────────────────────────────
    public String getSourceLang() {
        return prefs.getString(KEY_SRC_LANG, "auto");
    }
    public void setSourceLang(String lang) {
        prefs.edit().putString(KEY_SRC_LANG, lang).apply();
    }

    // ── Target Language ───────────────────────────────────────────
    public String getTargetLang() {
        return prefs.getString(KEY_TGT_LANG, "en");
    }
    public void setTargetLang(String lang) {
        prefs.edit().putString(KEY_TGT_LANG, lang).apply();
    }
}
