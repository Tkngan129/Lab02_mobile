package com.example.translatorapp.voicechat.network;

import android.util.Log;

import com.example.translatorapp.BuildConfig;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    private static final String TAG = "ApiClient";

    private static ApiClient instance;
    private Retrofit retrofit;
    private String currentBaseUrl;

    private ApiClient(String baseUrl) {
        this.currentBaseUrl = normalizeUrl(baseUrl);
        buildRetrofit(this.currentBaseUrl);
    }

    public static synchronized ApiClient getInstance(String baseUrl) {
        String normalized = normalizeUrl(baseUrl);
        if (instance == null || !normalized.equals(instance.currentBaseUrl)) {
            Log.d(TAG, "Creating ApiClient with base URL: " + normalized);
            instance = new ApiClient(normalized);
        }
        return instance;
    }

    public static synchronized void reset() {
        instance = null;
    }

    private void buildRetrofit(String baseUrl) {
        // Logging interceptor (chỉ enable ở DEBUG)
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor(message ->
                Log.d(TAG, message));
        logging.setLevel(BuildConfig.DEBUG
                ? HttpLoggingInterceptor.Level.BODY
                : HttpLoggingInterceptor.Level.NONE);

        OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .addInterceptor(logging)
                .connectTimeout(10, TimeUnit.SECONDS)  // timeout kết nối
                .readTimeout(30,    TimeUnit.SECONDS)  // timeout đọc (dịch có thể chậm)
                .writeTimeout(15,   TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();

        retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
    }

    public TranslateApiService getTranslateService() {
        return retrofit.create(TranslateApiService.class);
    }

    private static String normalizeUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return BuildConfig.DEFAULT_SERVER_URL + "/";
        }
        url = url.trim();
        if (!url.endsWith("/")) {
            url += "/";
        }
        return url;
    }

    public String getCurrentBaseUrl() {
        return currentBaseUrl;
    }
}
