package com.example.translatorapp.voicechat.repository;

import android.content.Context;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.translatorapp.voicechat.network.ApiClient;
import com.example.translatorapp.voicechat.network.LanguageItem;
import com.example.translatorapp.voicechat.network.TranslateApiService;
import com.example.translatorapp.voicechat.network.TranslateResponse;
import com.example.translatorapp.voicechat.util.PreferenceManager;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * TranslateRepository.java
 *
 * Lớp trung gian giữa ViewModel và API.
 * Thực hiện request dịch văn bản đến LibreTranslate server.
 *
 * Curl tương đương:
 *   curl -X POST http://localhost:5000/translate \
 *        -d q="Hello" -d source=en -d target=es
 */
public class TranslateRepository {

    private static final String TAG = "TranslateRepository";

    private final TranslateApiService apiService;
    private final PreferenceManager   prefs;

    // ── Result wrapper ─────────────────────────────────────────────

    public static class TranslateResult {
        public final boolean success;
        public final String  translatedText;
        public final String  detectedSourceLang; // null nếu source != "auto"
        public final String  errorMessage;

        private TranslateResult(boolean success, String translatedText,
                                String detectedSourceLang, String errorMessage) {
            this.success            = success;
            this.translatedText     = translatedText;
            this.detectedSourceLang = detectedSourceLang;
            this.errorMessage       = errorMessage;
        }

        public static TranslateResult success(String text, String detectedLang) {
            return new TranslateResult(true, text, detectedLang, null);
        }

        public static TranslateResult error(String message) {
            return new TranslateResult(false, null, null, message);
        }
    }

    // ── Constructor ───────────────────────────────────────────────

    public TranslateRepository(Context context) {
        this.prefs = new PreferenceManager(context);
        String serverUrl = prefs.getServerUrl();
        this.apiService  = ApiClient.getInstance(serverUrl).getTranslateService();
    }

    // ── Public API ─────────────────────────────────────────────────

    /**
     * Dịch văn bản bất đồng bộ, kết quả trả về qua LiveData.
     *
     * @param text       Văn bản cần dịch
     * @param sourceLang Mã ngôn ngữ nguồn ("en", "vi", "auto", …)
     * @param targetLang Mã ngôn ngữ đích   ("es", "fr", …)
     */
    public LiveData<TranslateResult> translate(String text,
                                               String sourceLang,
                                               String targetLang) {
        MutableLiveData<TranslateResult> resultLiveData = new MutableLiveData<>();

        // Validate input
        if (text == null || text.trim().isEmpty()) {
            resultLiveData.setValue(TranslateResult.error("Văn bản trống."));
            return resultLiveData;
        }

        Log.d(TAG, "Translating: [" + sourceLang + "→" + targetLang + "] " + text);

        // ── Gọi API ──────────────────────────────────────────────────
        // Tương đương: curl -X POST .../translate -d q="..." -d source=... -d target=...
        Call<TranslateResponse> call = apiService.translate(
                text.trim(), sourceLang, targetLang);

        call.enqueue(new Callback<TranslateResponse>() {

            @Override
            public void onResponse(Call<TranslateResponse> call,
                                   Response<TranslateResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    TranslateResponse body = response.body();
                    String translated = body.getTranslatedText();

                    // Lấy ngôn ngữ được nhận dạng (chỉ khi source="auto")
                    String detectedLang = null;
                    if (body.getDetectedLanguage() != null) {
                        detectedLang = body.getDetectedLanguage().getLanguage();
                    }

                    Log.d(TAG, "Success: " + translated);
                    resultLiveData.postValue(
                            TranslateResult.success(translated, detectedLang));
                } else {
                    String errMsg = parseHttpError(response);
                    Log.e(TAG, "HTTP Error: " + errMsg);
                    resultLiveData.postValue(TranslateResult.error(errMsg));
                }
            }

            @Override
            public void onFailure(Call<TranslateResponse> call, Throwable t) {
                Log.e(TAG, "Network failure", t);
                String errMsg = buildNetworkErrorMessage(t);
                resultLiveData.postValue(TranslateResult.error(errMsg));
            }
        });

        return resultLiveData;
    }

    /**
     * Kiểm tra kết nối đến server (ping /languages endpoint).
     */

    public LiveData<Boolean> testConnection() {
        MutableLiveData<Boolean> result = new MutableLiveData<>();

        apiService.getSupportedLanguages().enqueue(
            new Callback<List<TranslateResponse>>() {
                @Override
                public void onResponse(Call<List<TranslateResponse>> call,
                                       Response<List<TranslateResponse>> response) {

                }

                @Override
                public void onFailure(Call<List<TranslateResponse>> call, Throwable t) {

                }
            }
        );

        return result;
    }

    // ── Error helpers ──────────────────────────────────────────────

    private String parseHttpError(Response<?> response) {
        switch (response.code()) {
            case 400: return "Yêu cầu không hợp lệ (400). Kiểm tra tham số.";
            case 403: return "Không có quyền truy cập (403).";
            case 429: return "Quá nhiều yêu cầu (429). Thử lại sau.";
            case 500: return "Lỗi server (500).";
            default:  return "Lỗi HTTP " + response.code();
        }
    }

    private String buildNetworkErrorMessage(Throwable t) {
        String msg = t.getMessage();
        if (msg == null) return "Lỗi kết nối không xác định.";
        if (msg.contains("Unable to resolve host"))
            return "Không tìm thấy server. Kiểm tra URL trong Cài đặt.";
        if (msg.contains("Connection refused"))
            return "Server từ chối kết nối. Đảm bảo LibreTranslate đang chạy.";
        if (msg.contains("timeout"))
            return "Hết thời gian chờ. Server có thể đang bận.";
        return "Lỗi mạng: " + msg;
    }
}
