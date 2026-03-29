package com.example.translatorapp.voicechat.model;

public class ChatMessage {

    public enum Sender { USER, BOT }
    public enum Type   { TEXT, AUDIO }


    private final Sender sender;
    private final Type   type;

    private final String originalText;

    private String translatedText;

    private final String sourceLang;
    private final String targetLang;

    private final String timestamp;

    private Status status;

    public enum Status { SENDING, SUCCESS, ERROR }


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

    public Sender getSender()         { return sender; }
    public Type   getType()           { return type; }
    public String getOriginalText()   { return originalText; }
    public String getTranslatedText() { return translatedText; }
    public String getSourceLang()     { return sourceLang; }
    public String getTargetLang()     { return targetLang; }
    public String getTimestamp()      { return timestamp; }
    public Status getStatus()         { return status; }

    public void setTranslatedText(String translatedText) {
        this.translatedText = translatedText;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public boolean isUser() { return sender == Sender.USER; }
    public boolean isBot()  { return sender == Sender.BOT; }

    public String getLangLabel() {
        return sourceLang.toUpperCase() + " → " + targetLang.toUpperCase();
    }
}
