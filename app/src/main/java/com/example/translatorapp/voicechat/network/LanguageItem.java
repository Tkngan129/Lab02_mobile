package com.example.translatorapp.voicechat.network;

import com.google.gson.annotations.SerializedName;

/**
 * LanguageItem.java
 * JSON: { "code": "en", "name": "English" }
 */
public class LanguageItem {

    @SerializedName("code")
    private String code;

    @SerializedName("name")
    private String name;

    public String getCode() { return code; }
    public String getName() { return name; }

    @Override
    public String toString() { return name + " (" + code + ")"; }
}
