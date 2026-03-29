package com.example.translatorapp.voicechat.model;

/**
 * ChatMessage.java
 *
 * Data model đại diện cho một tin nhắn trong cuộc hội thoại.
 * Hỗ trợ 2 loại sender: USER và BOT.
 * Hỗ trợ 2 loại nội dung: TEXT và AUDIO.
 */
public class ChatMessage {

    // ── Enums ──────────────────────────────────────────────────────

    public enum Sender { USER, BOT }
    public enum Type   { TEXT, AUDIO }

    // ── Fields ─────────────────────────────────────────────────────

    private final Sender sender;
    private final Type   type;

    /** Nội dung gốc người dùng nhập / kết quả nhận dạng giọng nói */
    private final String originalText;

    /** Kết quả dịch (chỉ có ở tin nhắn BOT) */
    private String translatedText;

    /** Ngôn ngữ nguồn và đích (hiển thị label) */
    private final String sourceLang;
    private final String targetLang;

    /** Timestamp dạng "HH:mm" */
    private final String timestamp;

    /** Trạng thái: SENDING, SUCCESS, ERROR */
    private Status status;

    public enum Status { SENDING, SUCCESS, ERROR }

    // ── Constructor: USER message ──────────────────────────────────

    public ChatMessage(String originalText, String sourceLang,
                       String targetLang, String timestamp, Type type) {
        this.sender         = Sender.USER;
        this.type           = type;
        this.originalText   = originalText;
        this.sourceLang     = sourceLang;
        this.targetLang     = targetLang;
        this.timestamp      = timestamp;
        this.status         = Status.SENDING;
    }

    // ── Constructor: BOT message ───────────────────────────────────

    public ChatMessage(String originalText, String translatedText,
                       String sourceLang, String targetLang,
                       String timestamp) {
        this.sender         = Sender.BOT;
        this.type           = Type.TEXT;
        this.originalText   = originalText;
        this.translatedText = translatedText;
        this.sourceLang     = sourceLang;
        this.targetLang     = targetLang;
        this.timestamp      = timestamp;
        this.status         = Status.SUCCESS;
    }

    // ── Getters ────────────────────────────────────────────────────

    public Sender getSender()         { return sender; }
    public Type   getType()           { return type; }
    public String getOriginalText()   { return originalText; }
    public String getTranslatedText() { return translatedText; }
    public String getSourceLang()     { return sourceLang; }
    public String getTargetLang()     { return targetLang; }
    public String getTimestamp()      { return timestamp; }
    public Status getStatus()         { return status; }

    // ── Setters ────────────────────────────────────────────────────

    public void setTranslatedText(String translatedText) {
        this.translatedText = translatedText;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    // ── Helpers ────────────────────────────────────────────────────

    public boolean isUser() { return sender == Sender.USER; }
    public boolean isBot()  { return sender == Sender.BOT; }

    public String getLangLabel() {
        return sourceLang.toUpperCase() + " → " + targetLang.toUpperCase();
    }
}
