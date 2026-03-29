package com.example.translatorapp.voicechat.network;

import com.google.gson.annotations.SerializedName;

/**
 * TranslateResponse.java
 *
 * Model phản hồi từ LibreTranslate API.
 * JSON mẫu: { "translatedText": "Hola" }
 */
public class TranslateResponse {

    @SerializedName("translatedText")
    private String translatedText;

    @SerializedName("detectedLanguage")
    private DetectedLanguage detectedLanguage;

    public String getTranslatedText() {
        return translatedText;
    }

    public DetectedLanguage getDetectedLanguage() {
        return detectedLanguage;
    }

    public static class DetectedLanguage {
        @SerializedName("confidence")
        private float confidence;

        @SerializedName("language")
        private String language;

        public float getConfidence() { return confidence; }
        public String getLanguage()  { return language; }
    }
}
