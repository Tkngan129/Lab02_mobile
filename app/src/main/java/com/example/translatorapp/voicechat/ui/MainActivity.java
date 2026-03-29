package com.example.translatorapp.voicechat.ui;

import android.Manifest;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.translatorapp.R;
import com.example.translatorapp.databinding.ActivityMainBinding;
import com.example.translatorapp.voicechat.adapter.ChatAdapter;
import com.example.translatorapp.voicechat.audio.AudioRecorderManager;
import com.example.translatorapp.voicechat.viewmodel.ChatViewModel;

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding screen;
    private ChatViewModel model;
    private ChatAdapter listAdapter;
    private AudioRecorderManager audioManager;
    private SpeechRecognizer voiceEngine;
    private boolean isListening = false;
    private String[] names, codes;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<String> micPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), ok -> {
                if (ok) beginVoiceTask();
                else showMsg(getString(R.string.error_permission));
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        screen = ActivityMainBinding.inflate(getLayoutInflater());
        model = new ViewModelProvider(this).get(ChatViewModel.class);
        setContentView(screen.getRoot());

        prepareData();
        configureToolbar();
        configureChatList();
        configureSelectors();
        configureInputControls();
        configureMicTrigger();
        linkViewModel();
        setupVoiceEngine();

        audioManager = new AudioRecorderManager(this);
    }

    private void prepareData() {
        names = getResources().getStringArray(R.array.language_names);
        codes = getResources().getStringArray(R.array.language_codes);
    }

    private void configureToolbar() {
        setSupportActionBar(screen.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayShowTitleEnabled(false);
        screen.btnSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
    }

    private void configureChatList() {
        listAdapter = new ChatAdapter();
        LinearLayoutManager layout = new LinearLayoutManager(this);
        layout.setStackFromEnd(true);
        screen.recyclerMessages.setLayoutManager(layout);
        screen.recyclerMessages.setAdapter(listAdapter);
    }

    private void setupVoiceEngine() {
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            voiceEngine = SpeechRecognizer.createSpeechRecognizer(this);
            voiceEngine.setRecognitionListener(new VoiceCallback());
        }
    }

    private void configureSelectors() {
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        screen.spinnerSourceLang.setAdapter(spinnerAdapter);
        screen.spinnerTargetLang.setAdapter(spinnerAdapter);

        screen.spinnerSourceLang.setSelection(findPos(model.getSourceLang().getValue()));
        screen.spinnerTargetLang.setSelection(findPos(model.getTargetLang().getValue()));

        screen.spinnerSourceLang.setOnItemSelectedListener(new SimpleSelected() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                model.setSourceLang(codes[pos]);
            }
        });

        screen.spinnerTargetLang.setOnItemSelectedListener(new SimpleSelected() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                model.setTargetLang(codes[pos]);
            }
        });
    }

    private int findPos(String c) {
        if (c == null) return 0;
        for (int i = 0; i < codes.length; i++) if (codes[i].equals(c)) return i;
        return 0;
    }

    private void configureInputControls() {
        screen.btnSend.setOnClickListener(v -> handleSend());
        screen.etMessage.setOnEditorActionListener((v, id, e) -> { handleSend(); return true; });
        screen.etMessage.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                screen.btnSend.setAlpha(s != null && s.length() > 0 ? 1f : 0.5f);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void handleSend() {
        String msg = screen.etMessage.getText() != null ? screen.etMessage.getText().toString().trim() : "";
        if (!msg.isEmpty()) {
            model.sendTextMessage(msg);
            screen.etMessage.setText("");
        }
    }

    private void configureMicTrigger() {
        screen.btnRecord.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) tryMic();
            else if (ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_CANCEL) endMic();
            return true;
        });
    }

    private void tryMic() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) beginVoiceTask();
        else micPermission.launch(Manifest.permission.RECORD_AUDIO);
    }

    private void beginVoiceTask() {
        if (voiceEngine != null && SpeechRecognizer.isRecognitionAvailable(this)) startLiveVoice();
        else startFileVoice();
    }

    private void endMic() {
        if (isListening) { voiceEngine.stopListening(); isListening = false; }
        else if (audioManager.isRecording()) audioManager.stopRecording();
        refreshMicUI(false);
    }

    private void startLiveVoice() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        String src = model.getSourceLang().getValue();
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, (src == null || src.equals("auto")) ? Locale.getDefault().toString() : src);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        voiceEngine.startListening(intent);
        isListening = true;
        refreshMicUI(true);
    }

    private void startFileVoice() {
        audioManager.startRecording(new AudioRecorderManager.RecordingCallback() {
            @Override public void onTimerTick(int sec) {
                runOnUiThread(() -> screen.tvRecordingTimer.setText(String.format(Locale.getDefault(), "%d:%02d", sec / 60, sec % 60)));
            }
            @Override public void onRecordingStopped(java.io.File file) {
                runOnUiThread(() -> { refreshMicUI(false); showMsg("Saved: " + file.getName()); });
            }
            @Override public void onRecordingError(String err) {
                runOnUiThread(() -> { refreshMicUI(false); showMsg(err); });
            }
        });
        refreshMicUI(true);
    }

    private void refreshMicUI(boolean active) {
        screen.recordingStatusBar.setVisibility(active ? View.VISIBLE : View.GONE);
        screen.btnRecord.setBackgroundTintList(ContextCompat.getColorStateList(this, active ? R.color.rec_active : R.color.bg_secondary));
        float scale = active ? 1.25f : 1.0f;
        screen.btnRecord.animate().scaleX(scale).scaleY(scale).setDuration(120).start();
        if (active) startPulse();
        else uiHandler.removeCallbacksAndMessages(null);
    }

    private void startPulse() {
        uiHandler.post(new Runnable() {
            @Override public void run() {
                if (screen.pulseDot.getVisibility() == View.VISIBLE) {
                    screen.pulseDot.animate().alpha(0.3f).setDuration(400).withEndAction(() -> 
                        screen.pulseDot.animate().alpha(1f).setDuration(400).start()).start();
                    uiHandler.postDelayed(this, 1000);
                }
            }
        });
    }

    private void linkViewModel() {
        model.getMessages().observe(this, items -> {
            listAdapter.submitList(items);
            if (items != null && !items.isEmpty()) screen.recyclerMessages.smoothScrollToPosition(items.size() - 1);
        });
        model.getIsTranslating().observe(this, busy -> {
            if (busy) runDots(); else stopDots();
            screen.etMessage.setEnabled(!busy);
            screen.btnSend.setEnabled(!busy);
        });
        model.getErrorEvent().observe(this, e -> { if (e != null) showMsg(e); });
    }

    private void runDots() {
        screen.typingIndicator.setVisibility(View.VISIBLE);
        jump(screen.dot1, 0); jump(screen.dot2, 150); jump(screen.dot3, 300);
    }

    private void jump(View v, long d) {
        ObjectAnimator a = ObjectAnimator.ofFloat(v, "translationY", 0, -10, 0);
        a.setDuration(500).setStartDelay(d);
        a.setRepeatCount(-1);
        a.start();
    }

    private void stopDots() {
        screen.typingIndicator.setVisibility(View.GONE);
        screen.dot1.clearAnimation(); screen.dot2.clearAnimation(); screen.dot3.clearAnimation();
    }

    private void showMsg(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private class VoiceCallback implements RecognitionListener {
        @Override public void onReadyForSpeech(Bundle p) { refreshMicUI(true); }
        @Override public void onResults(Bundle r) {
            isListening = false; refreshMicUI(false);
            ArrayList<String> data = r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (data != null && !data.isEmpty()) model.sendAudioTranscription(data.get(0));
        }
        @Override public void onPartialResults(Bundle p) {
            ArrayList<String> data = p.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (data != null && !data.isEmpty()) screen.etMessage.setHint("... " + data.get(0));
        }
        @Override public void onError(int e) { isListening = false; refreshMicUI(false); showMsg("Mic Error: " + e); }
        @Override public void onBeginningOfSpeech() {}
        @Override public void onRmsChanged(float r) {}
        @Override public void onBufferReceived(byte[] b) {}
        @Override public void onEndOfSpeech() {}
        @Override public void onEvent(int t, Bundle p) {}
    }

    private abstract static class SimpleSelected implements AdapterView.OnItemSelectedListener {
        @Override public void onNothingSelected(AdapterView<?> p) {}
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (voiceEngine != null) voiceEngine.destroy();
        audioManager.cancelRecording();
    }
}