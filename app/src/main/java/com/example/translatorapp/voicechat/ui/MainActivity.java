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

    private ActivityMainBinding binding;
    private ChatViewModel        viewModel;

    private ChatAdapter          chatAdapter;

    private AudioRecorderManager recorderManager;
    private SpeechRecognizer     speechRecognizer;
    private boolean              isRecognizing = false;

    private String[] langNames;
    private String[] langCodes;

    private final Handler  timerHandler  = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (granted) {
                            startVoiceInput();
                        } else {
                            Toast.makeText(this,
                                    getString(R.string.error_permission),
                                    Toast.LENGTH_LONG).show();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding   = ActivityMainBinding.inflate(getLayoutInflater());
        viewModel = new ViewModelProvider(this).get(ChatViewModel.class);
        setContentView(binding.getRoot());

        initLanguageArrays();
        setupToolbar();
        setupRecyclerView();
        setupLanguageSpinners();
        setupInputBar();
        setupRecordButton();
        observeViewModel();
        initSpeechRecognizer();

        recorderManager = new AudioRecorderManager(this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (speechRecognizer != null) speechRecognizer.destroy();
        recorderManager.cancelRecording();
    }
    private void initLanguageArrays() {
        langNames = getResources().getStringArray(R.array.language_names);
        langCodes = getResources().getStringArray(R.array.language_codes);
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        binding.btnSettings.setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
    }

    private void setupRecyclerView() {
        chatAdapter = new ChatAdapter();
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        binding.recyclerMessages.setLayoutManager(layoutManager);
        binding.recyclerMessages.setAdapter(chatAdapter);
        binding.recyclerMessages.setHasFixedSize(false);
    }

    private void initSpeechRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
            speechRecognizer.setRecognitionListener(buildRecognitionListener());
        }
    }

    private void setupLanguageSpinners() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                langNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        binding.spinnerSourceLang.setAdapter(adapter);
        binding.spinnerTargetLang.setAdapter(adapter);

        int savedSrc = getIndexForCode(
                viewModel.getSourceLang().getValue());
        int savedTgt = getIndexForCode(
                viewModel.getTargetLang().getValue());
        binding.spinnerSourceLang.setSelection(savedSrc);
        binding.spinnerTargetLang.setSelection(savedTgt);

        binding.spinnerSourceLang.setOnItemSelectedListener(
                new SimpleItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent,
                                               View view, int position, long id) {
                        viewModel.setSourceLang(langCodes[position]);
                    }
                });

        binding.spinnerTargetLang.setOnItemSelectedListener(
                new SimpleItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent,
                                               View view, int position, long id) {
                        viewModel.setTargetLang(langCodes[position]);
                    }
                });
    }

    private int getIndexForCode(String code) {
        if (code == null) return 0;
        for (int i = 0; i < langCodes.length; i++) {
            if (langCodes[i].equals(code)) return i;
        }
        return 0;
    }

    private void setupInputBar() {
        binding.btnSend.setOnClickListener(v -> sendCurrentText());

        binding.etMessage.setOnEditorActionListener((textView, actionId, event) -> {
            sendCurrentText();
            return true;
        });

        binding.etMessage.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {
                boolean hasText = s != null && s.toString().trim().length() > 0;
                binding.btnSend.setAlpha(hasText ? 1f : 0.5f);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void sendCurrentText() {
        String text = binding.etMessage.getText() != null
                ? binding.etMessage.getText().toString().trim()
                : "";
        if (text.isEmpty()) return;

        viewModel.sendTextMessage(text);
        binding.etMessage.setText("");
    }
    private void setupRecordButton() {
        binding.btnRecord.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    checkPermissionAndRecord();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    stopRecordingAndProcess();
                    return true;
            }
            return false;
        });
    }

    private void checkPermissionAndRecord() {
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            startVoiceInput();
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void startVoiceInput() {
        if (speechRecognizer != null && SpeechRecognizer.isRecognitionAvailable(this)) {
            startSpeechRecognition();
        } else {
            startAudioFileRecording();
        }
    }

    private void stopRecordingAndProcess() {
        if (isRecognizing) {
            speechRecognizer.stopListening();
            isRecognizing = false;
        } else if (recorderManager.isRecording()) {
            recorderManager.stopRecording();
        }
        hideRecordingUI();
    }

    private void startSpeechRecognition() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);

        String srcCode = viewModel.getSourceLang().getValue();
        String locale  = (srcCode == null || srcCode.equals("auto"))
                ? Locale.getDefault().toString()
                : srcCode;
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);

        speechRecognizer.startListening(intent);
        isRecognizing = true;
        showRecordingUI();
    }

    private RecognitionListener buildRecognitionListener() {
        return new RecognitionListener() {

            @Override
            public void onReadyForSpeech(Bundle params) {
                showRecordingUI();
            }

            @Override
            public void onResults(Bundle results) {
                isRecognizing = false;
                hideRecordingUI();
                ArrayList<String> matches = results.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    String recognized = matches.get(0);
                    if (!recognized.trim().isEmpty()) {
                        viewModel.sendAudioTranscription(recognized);
                    }
                }
            }

            @Override
            public void onPartialResults(Bundle partial) {
                ArrayList<String> partials = partial.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION);
                if (partials != null && !partials.isEmpty()) {
                    binding.etMessage.setHint("🎤 " + partials.get(0));
                }
            }

            @Override
            public void onError(int error) {
                isRecognizing = false;
                hideRecordingUI();
                binding.etMessage.setHint(getString(R.string.hint_message));
                String msg = getSpeechErrorMessage(error);
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();
            }

            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() { hideRecordingUI(); }
            @Override public void onEvent(int eventType, Bundle params) {}
        };
    }

    private void startAudioFileRecording() {
        recorderManager.startRecording(new AudioRecorderManager.RecordingCallback() {

            @Override
            public void onTimerTick(int secondsElapsed) {
                runOnUiThread(() -> {
                    String time = String.format(Locale.getDefault(),
                            "%d:%02d", secondsElapsed / 60, secondsElapsed % 60);
                    binding.tvRecordingTimer.setText(time);
                });
            }

            @Override
            public void onRecordingStopped(java.io.File audioFile) {
                runOnUiThread(() -> {
                    hideRecordingUI();
                    // TODO: Gửi audioFile đến Whisper hoặc STT server
                    Toast.makeText(MainActivity.this,
                            "Recorded: " + audioFile.getName(),
                            Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onRecordingError(String errorMessage) {
                runOnUiThread(() -> {
                    hideRecordingUI();
                    Toast.makeText(MainActivity.this,
                            errorMessage, Toast.LENGTH_LONG).show();
                });
            }
        });
        showRecordingUI();
    }

    private void showRecordingUI() {
        binding.recordingStatusBar.setVisibility(View.VISIBLE);
        binding.btnRecord.setBackgroundTintList(
                ContextCompat.getColorStateList(this, R.color.rec_active));
        animateButton(binding.btnRecord, 1.2f);
        startPulseAnimation();
    }

    private void hideRecordingUI() {
        binding.recordingStatusBar.setVisibility(View.GONE);
        binding.etMessage.setHint(getString(R.string.hint_message));
        binding.btnRecord.setBackgroundTintList(
                ContextCompat.getColorStateList(this, R.color.bg_secondary));
        animateButton(binding.btnRecord, 1.0f);
        timerHandler.removeCallbacksAndMessages(null);
    }

    private void animateButton(View view, float scale) {
        AnimatorSet set = new AnimatorSet();
        set.playTogether(
                ObjectAnimator.ofFloat(view, "scaleX", scale),
                ObjectAnimator.ofFloat(view, "scaleY", scale));
        set.setDuration(150);
        set.setInterpolator(new AccelerateDecelerateInterpolator());
        set.start();
    }

    private void startPulseAnimation() {
        Runnable pulse = new Runnable() {
            @Override
            public void run() {
                if (binding.pulseDot.getVisibility() == View.VISIBLE) {
                    ObjectAnimator.ofFloat(binding.pulseDot, "alpha", 1f, 0.2f, 1f)
                            .setDuration(800)
                            .start();
                    timerHandler.postDelayed(this, 900);
                }
            }
        };
        timerHandler.post(pulse);
    }

    private void startTypingAnimation() {
        binding.typingIndicator.setVisibility(View.VISIBLE);
        animateDot(binding.dot1, 0);
        animateDot(binding.dot2, 200);
        animateDot(binding.dot3, 400);
    }

    private void animateDot(View dot, long delay) {
        ObjectAnimator anim = ObjectAnimator.ofFloat(dot, "translationY", 0f, -8f, 0f);
        anim.setDuration(600);
        anim.setStartDelay(delay);
        anim.setRepeatCount(ObjectAnimator.INFINITE);
        anim.setInterpolator(new AccelerateDecelerateInterpolator());
        anim.start();
    }

    private void stopTypingAnimation() {
        binding.typingIndicator.setVisibility(View.GONE);
        binding.dot1.animate().cancel();
        binding.dot2.animate().cancel();
        binding.dot3.animate().cancel();
        binding.dot1.setTranslationY(0);
        binding.dot2.setTranslationY(0);
        binding.dot3.setTranslationY(0);
    }

    private void observeViewModel() {

        viewModel.getMessages().observe(this, messages -> {
            chatAdapter.submitList(messages);
            if (!messages.isEmpty()) {
                binding.recyclerMessages.smoothScrollToPosition(
                        messages.size() - 1);
            }
        });

        viewModel.getIsTranslating().observe(this, translating -> {
            if (translating) {
                startTypingAnimation();
            } else {
                stopTypingAnimation();
            }
            binding.etMessage.setEnabled(!translating);
            binding.btnSend.setAlpha(translating ? 0.4f : 1f);
        });

        // Lỗi → Toast
        viewModel.getErrorEvent().observe(this, error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private String getSpeechErrorMessage(int error) {
        switch (error) {
            case SpeechRecognizer.ERROR_AUDIO:            return "Sound error.";
            case SpeechRecognizer.ERROR_NO_MATCH:         return "Voice not recognized.";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:   return "No voice heard.";
            case SpeechRecognizer.ERROR_NETWORK:          return "Lỗi mạng khi nhận dạng.";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:  return "Network error during identification.";
            default:                                       return "Speech recognition error.";
        }
    }


    private abstract static class SimpleItemSelectedListener
            implements AdapterView.OnItemSelectedListener {
        @Override
        public void onNothingSelected(AdapterView<?> parent) {}
    }
}
