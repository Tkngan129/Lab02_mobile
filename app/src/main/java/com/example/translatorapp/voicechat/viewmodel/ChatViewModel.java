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

public class ChatViewModel extends AndroidViewModel {

    private static final String TAG = "ChatViewModel";

    private final MutableLiveData<List<ChatMessage>> messages      = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean>           isTranslating = new MutableLiveData<>(false);
    private final MutableLiveData<String>            errorEvent    = new MutableLiveData<>();
    private final MutableLiveData<String>            sourceLang    = new MutableLiveData<>();
    private final MutableLiveData<String>            targetLang    = new MutableLiveData<>();


    private final TranslateRepository repository;
    private final PreferenceManager   prefs;


    public ChatViewModel(@NonNull Application application) {
        super(application);
        repository = new TranslateRepository(application);
        prefs      = new PreferenceManager(application);

        sourceLang.setValue(prefs.getSourceLang());
        targetLang.setValue(prefs.getTargetLang());
    }

    public LiveData<List<ChatMessage>> getMessages()      { return messages; }
    public LiveData<Boolean>           getIsTranslating() { return isTranslating; }
    public LiveData<String>            getErrorEvent()    { return errorEvent; }
    public LiveData<String>            getSourceLang()    { return sourceLang; }
    public LiveData<String>            getTargetLang()    { return targetLang; }

    public void sendTextMessage(String text) {
        String src = sourceLang.getValue() != null ? sourceLang.getValue() : "auto";
        String tgt = targetLang.getValue() != null ? targetLang.getValue() : "en";

        if (text == null || text.trim().isEmpty()) return;

        ChatMessage userMsg = new ChatMessage(
                text.trim(), src, tgt, getCurrentTime(), ChatMessage.Type.TEXT);
        appendMessage(userMsg);

        isTranslating.setValue(true);

        repository.translate(text.trim(), src, tgt)
                  .observeForever(result -> {
                      isTranslating.setValue(false);
                      if (result.success) {
                          userMsg.setStatus(ChatMessage.Status.SUCCESS);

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

    public void setSourceLang(String lang) {
        sourceLang.setValue(lang);
        prefs.setSourceLang(lang);
    }

    public void setTargetLang(String lang) {
        targetLang.setValue(lang);
        prefs.setTargetLang(lang);
    }

    public void clearMessages() {
        messages.setValue(new ArrayList<>());
    }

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
