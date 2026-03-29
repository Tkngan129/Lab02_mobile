package com.example.translatorapp.voicechat.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.translatorapp.voicechat.model.ChatMessage;
import com.example.translatorapp.voicechat.repository.TranslateRepository;
import com.example.translatorapp.voicechat.util.PreferenceManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * ChatViewModel.java
 *
 * ViewModel cho MainActivity.
 * Quản lý:
 *  - Danh sách tin nhắn (messages)
 *  - Trạng thái đang dịch (isTranslating)
 *  - Gửi text để dịch
 *  - Nhận kết quả dịch và thêm vào danh sách
 */
public class ChatViewModel extends AndroidViewModel {

    private static final String TAG = "ChatViewModel";

    // ── LiveData ───────────────────────────────────────────────────

    private final MutableLiveData<List<ChatMessage>> messages      = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean>           isTranslating = new MutableLiveData<>(false);
    private final MutableLiveData<String>            errorEvent    = new MutableLiveData<>();
    private final MutableLiveData<String>            sourceLang    = new MutableLiveData<>();
    private final MutableLiveData<String>            targetLang    = new MutableLiveData<>();

    // ── Dependencies ───────────────────────────────────────────────

    private final TranslateRepository repository;
    private final PreferenceManager   prefs;

    // ── Constructor ───────────────────────────────────────────────

    public ChatViewModel(@NonNull Application application) {
        super(application);
        repository = new TranslateRepository(application);
        prefs      = new PreferenceManager(application);

        // Load ngôn ngữ mặc định từ Settings
        sourceLang.setValue(prefs.getSourceLang());
        targetLang.setValue(prefs.getTargetLang());
    }

    // ── LiveData Getters ───────────────────────────────────────────

    public LiveData<List<ChatMessage>> getMessages()      { return messages; }
    public LiveData<Boolean>           getIsTranslating() { return isTranslating; }
    public LiveData<String>            getErrorEvent()    { return errorEvent; }
    public LiveData<String>            getSourceLang()    { return sourceLang; }
    public LiveData<String>            getTargetLang()    { return targetLang; }

    // ── Public Actions ─────────────────────────────────────────────

    /**
     * Gửi văn bản người dùng nhập để dịch.
     * Luồng: USER message → API call → BOT message
     */
    public void sendTextMessage(String text) {
        String src = sourceLang.getValue() != null ? sourceLang.getValue() : "auto";
        String tgt = targetLang.getValue() != null ? targetLang.getValue() : "en";

        if (text == null || text.trim().isEmpty()) return;

        // 1. Thêm tin nhắn USER vào danh sách ngay lập tức
        ChatMessage userMsg = new ChatMessage(
                text.trim(), src, tgt, getCurrentTime(), ChatMessage.Type.TEXT);
        appendMessage(userMsg);

        // 2. Hiển thị typing indicator
        isTranslating.setValue(true);

        // 3. Gọi API dịch
        repository.translate(text.trim(), src, tgt)
                  .observeForever(result -> {
                      isTranslating.setValue(false);
                      if (result.success) {
                          // Cập nhật status USER message → SUCCESS
                          userMsg.setStatus(ChatMessage.Status.SUCCESS);

                          // 4. Thêm tin nhắn BOT với kết quả dịch
                          String detectedSrc = result.detectedSourceLang != null
                                  ? result.detectedSourceLang : src;
                          ChatMessage botMsg = new ChatMessage(
                                  text.trim(),
                                  result.translatedText,
                                  detectedSrc, tgt,
                                  getCurrentTime());
                          appendMessage(botMsg);
                      } else {
                          userMsg.setStatus(ChatMessage.Status.ERROR);
                          errorEvent.setValue(result.errorMessage);
                          notifyMessagesChanged();
                      }
                  });
    }

    /**
     * Gửi văn bản từ kết quả nhận dạng giọng nói (STT).
     * Logic giống sendTextMessage nhưng type = AUDIO.
     */
    public void sendAudioTranscription(String transcribedText) {
        String src = sourceLang.getValue() != null ? sourceLang.getValue() : "auto";
        String tgt = targetLang.getValue() != null ? targetLang.getValue() : "en";

        ChatMessage userMsg = new ChatMessage(
                "🎤 " + transcribedText, src, tgt,
                getCurrentTime(), ChatMessage.Type.AUDIO);
        appendMessage(userMsg);

        isTranslating.setValue(true);

        repository.translate(transcribedText, src, tgt)
                  .observeForever(result -> {
                      isTranslating.setValue(false);
                      if (result.success) {
                          userMsg.setStatus(ChatMessage.Status.SUCCESS);
                          String detectedSrc = result.detectedSourceLang != null
                                  ? result.detectedSourceLang : src;
                          ChatMessage botMsg = new ChatMessage(
                                  transcribedText, result.translatedText,
                                  detectedSrc, tgt, getCurrentTime());
                          appendMessage(botMsg);
                      } else {
                          userMsg.setStatus(ChatMessage.Status.ERROR);
                          errorEvent.setValue(result.errorMessage);
                          notifyMessagesChanged();
                      }
                  });
    }

    /**
     * Cập nhật ngôn ngữ nguồn (từ Spinner).
     */
    public void setSourceLang(String lang) {
        sourceLang.setValue(lang);
        prefs.setSourceLang(lang);
    }

    /**
     * Cập nhật ngôn ngữ đích (từ Spinner).
     */
    public void setTargetLang(String lang) {
        targetLang.setValue(lang);
        prefs.setTargetLang(lang);
    }

    /**
     * Xóa toàn bộ lịch sử chat.
     */
    public void clearMessages() {
        messages.setValue(new ArrayList<>());
    }

    // ── Helpers ────────────────────────────────────────────────────

    private void appendMessage(ChatMessage msg) {
        List<ChatMessage> current = messages.getValue();
        if (current == null) current = new ArrayList<>();
        current.add(msg);
        messages.setValue(current);
    }

    private void notifyMessagesChanged() {
        messages.setValue(messages.getValue());
    }

    private String getCurrentTime() {
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
    }
}
