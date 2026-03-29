package com.example.translatorapp.voicechat.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.translatorapp.R;
import com.example.translatorapp.databinding.ActivitySettingsBinding;
import com.example.translatorapp.voicechat.network.ApiClient;
import com.example.translatorapp.voicechat.repository.TranslateRepository;
import com.example.translatorapp.voicechat.util.PreferenceManager;

/**
 * SettingsActivity.java
 *
 * Cho phép người dùng:
 *  - Cấu hình URL server LibreTranslate
 *  - Test kết nối
 *  - Chọn ngôn ngữ mặc định nguồn / đích
 */
public class SettingsActivity extends AppCompatActivity {

    private ActivitySettingsBinding binding;
    private PreferenceManager prefs;
    private TranslateRepository repository;

    private String[] langNames;
    private String[] langCodes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding    = ActivitySettingsBinding.inflate(getLayoutInflater());
        prefs      = new PreferenceManager(this);
        repository = new TranslateRepository(this);
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        langNames = getResources().getStringArray(R.array.language_names);
        langCodes = getResources().getStringArray(R.array.language_codes);

        setupFields();
        setupSpinners();
        setupButtons();
    }

    private void setupFields() {
        binding.etServerUrl.setText(prefs.getServerUrl());
    }

    private void setupSpinners() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, langNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        binding.spinnerDefaultSource.setAdapter(adapter);
        binding.spinnerDefaultTarget.setAdapter(adapter);

        binding.spinnerDefaultSource.setSelection(getIndex(prefs.getSourceLang()));
        binding.spinnerDefaultTarget.setSelection(getIndex(prefs.getTargetLang()));
    }

    private void setupButtons() {
        binding.btnTestConnection.setOnClickListener(v -> testConnection());
        binding.btnSaveSettings.setOnClickListener(v -> saveSettings());
    }

    private void testConnection() {
        String url = getInputUrl();
        if (url.isEmpty()) {
            showStatus("Nhập URL server trước.", false);
            return;
        }

        binding.btnTestConnection.setEnabled(false);
        binding.tvConnectionStatus.setVisibility(View.VISIBLE);
        binding.tvConnectionStatus.setText("Đang kiểm tra…");
        binding.tvConnectionStatus.setTextColor(
                ContextCompat.getColor(this, R.color.text_secondary));

        // Reset ApiClient với URL mới để test
        ApiClient.reset();
        TranslateRepository testRepo = new TranslateRepository(this);
        testRepo.testConnection().observe(this, success -> {
            binding.btnTestConnection.setEnabled(true);
            if (success) {
                showStatus("✅ Kết nối thành công!", true);
            } else {
                showStatus("❌ Không kết nối được. Kiểm tra URL và server.", false);
            }
        });
    }

    private void saveSettings() {
        String url = getInputUrl();
        if (url.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập URL server.", Toast.LENGTH_SHORT).show();
            return;
        }

        int srcPos = binding.spinnerDefaultSource.getSelectedItemPosition();
        int tgtPos = binding.spinnerDefaultTarget.getSelectedItemPosition();

        prefs.setServerUrl(url);
        prefs.setSourceLang(langCodes[srcPos]);
        prefs.setTargetLang(langCodes[tgtPos]);

        // Reset ApiClient để áp dụng URL mới
        ApiClient.reset();

        Toast.makeText(this, "Đã lưu cài đặt.", Toast.LENGTH_SHORT).show();
        finish();
    }

    private String getInputUrl() {
        if (binding.etServerUrl.getText() == null) return "";
        return binding.etServerUrl.getText().toString().trim();
    }

    private void showStatus(String msg, boolean success) {
        binding.tvConnectionStatus.setVisibility(View.VISIBLE);
        binding.tvConnectionStatus.setText(msg);
        int colorRes = success ? R.color.accent_soft_yellow : R.color.accent_error;
        binding.tvConnectionStatus.setTextColor(ContextCompat.getColor(this, colorRes));
    }

    private int getIndex(String code) {
        if (code == null) return 0;
        for (int i = 0; i < langCodes.length; i++) {
            if (langCodes[i].equals(code)) return i;
        }
        return 0;
    }
}
