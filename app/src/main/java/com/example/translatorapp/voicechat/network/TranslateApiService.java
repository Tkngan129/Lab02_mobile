package com.example.translatorapp.voicechat.network;

import retrofit2.Call;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.POST;

/**
 * TranslateApiService.java
 *
 * Retrofit interface cho LibreTranslate API.
 *
 * Tương đương với lệnh curl:
 *   curl -X POST http://localhost:5001/translate \
 *        -d q="Hello" \
 *        -d source=en \
 *        -d target=es
 *
 * Dùng @FormUrlEncoded + @Field để gửi dữ liệu dạng
 * application/x-www-form-urlencoded (giống -d của curl).
 */
public interface TranslateApiService {

    /**
     * Dịch văn bản.
     *
     * @param text       Văn bản cần dịch  (tham số "q")
     * @param sourceLang Mã ngôn ngữ nguồn (vd: "en", "vi", "auto")
     * @param targetLang Mã ngôn ngữ đích  (vd: "es", "fr", "ja")
     * @return           {@link TranslateResponse} chứa kết quả dịch
     */
    @FormUrlEncoded
    @POST("translate")
    Call<TranslateResponse> translate(
            @Field("q")       String text,
            @Field("source")  String sourceLang,
            @Field("target")  String targetLang
    );

    /**
     * Lấy danh sách ngôn ngữ được hỗ trợ bởi server.
     * Dùng để kiểm tra kết nối và populate spinner nếu cần.
     */
    @GET("languages")
    Call<java.util.List<com.example.translatorapp.voicechat.network.TranslateResponse>> getSupportedLanguages();
}
