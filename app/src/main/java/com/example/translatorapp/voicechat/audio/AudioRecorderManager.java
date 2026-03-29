package com.example.translatorapp.voicechat.audio;

import android.content.Context;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AudioRecorderManager {

    private static final String TAG      = "AudioRecorderManager";
    private static final int    MAX_SECS = 120;


    public interface RecordingCallback {
        void onTimerTick(int secondsElapsed);

        void onRecordingStopped(File audioFile);

        void onRecordingError(String errorMessage);
    }


    private final Context         context;
    private       MediaRecorder   recorder;
    private       File            currentFile;
    private       boolean         isRecording = false;
    private       int             elapsedSeconds = 0;

    private final Handler         timerHandler = new Handler(Looper.getMainLooper());
    private       Runnable        timerRunnable;
    private       RecordingCallback callback;


    public AudioRecorderManager(Context context) {
        this.context = context.getApplicationContext();
    }


    public void startRecording(RecordingCallback callback) {
        if (isRecording) {
            Log.w(TAG, "Already recording — ignored.");
            return;
        }
        this.callback      = callback;
        this.elapsedSeconds = 0;

        currentFile = createAudioFile();
        if (currentFile == null) {
            callback.onRecordingError("Unable to create an audio file..");
            return;
        }

        try {
            recorder = buildMediaRecorder(currentFile.getAbsolutePath());
            recorder.prepare();
            recorder.start();
            isRecording = true;
            startTimer();
            Log.d(TAG, "Recording started → " + currentFile.getAbsolutePath());
        } catch (IOException | IllegalStateException e) {
            Log.e(TAG, "startRecording failed", e);
            releaseRecorder();
            callback.onRecordingError("Recording startup error: " + e.getMessage());
        }
    }


    public void stopRecording() {
        if (!isRecording) return;

        stopTimer();
        try {
            recorder.stop();
        } catch (RuntimeException e) {
            Log.w(TAG, "Stop called too early — discarding file.", e);
            releaseRecorder();
            if (currentFile != null) currentFile.delete();
            if (callback != null)
                callback.onRecordingError("The recording is too short. Please try again.");
            return;
        } finally {
            releaseRecorder();
            isRecording = false;
        }

        Log.d(TAG, "Recording stopped. Duration: " + elapsedSeconds + "s");
        if (callback != null) callback.onRecordingStopped(currentFile);
    }

    public void cancelRecording() {
        if (!isRecording) return;
        stopTimer();
        try { recorder.stop(); } catch (Exception ignored) {}
        releaseRecorder();
        isRecording = false;
        if (currentFile != null) currentFile.delete();
        Log.d(TAG, "Recording cancelled.");
    }

    public boolean isRecording() {
        return isRecording;
    }


    private MediaRecorder buildMediaRecorder(String outputPath) {
        MediaRecorder mr;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            mr = new MediaRecorder(context);
        } else {
            //noinspection deprecation
            mr = new MediaRecorder();
        }
        mr.setAudioSource(MediaRecorder.AudioSource.MIC);
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        mr.setAudioSamplingRate(16000);
        mr.setAudioEncodingBitRate(128_000);
        mr.setOutputFile(outputPath);
        return mr;
    }

    private File createAudioFile() {
        try {
            File dir = new File(context.getCacheDir(), "recordings");
            if (!dir.exists()) dir.mkdirs();

            cleanOldFiles(dir);

            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss",
                    Locale.getDefault()).format(new Date());
            return new File(dir, "REC_" + timestamp + ".m4a");
        } catch (Exception e) {
            Log.e(TAG, "createAudioFile failed", e);
            return null;
        }
    }

    private void cleanOldFiles(File dir) {
        long oneHourAgo = System.currentTimeMillis() - (60 * 60 * 1000L);
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.lastModified() < oneHourAgo) {
                boolean deleted = f.delete();
                Log.d(TAG, "Cleaned old file: " + f.getName() + " → " + deleted);
            }
        }
    }

    private void startTimer() {
        timerRunnable = new Runnable() {
            @Override
            public void run() {
                elapsedSeconds++;
                if (callback != null) callback.onTimerTick(elapsedSeconds);

                if (elapsedSeconds >= MAX_SECS) {
                    stopRecording();
                    return;
                }
                timerHandler.postDelayed(this, 1000);
            }
        };
        timerHandler.postDelayed(timerRunnable, 1000);
    }

    private void stopTimer() {
        if (timerRunnable != null) {
            timerHandler.removeCallbacks(timerRunnable);
        }
    }

    private void releaseRecorder() {
        if (recorder != null) {
            recorder.release();
            recorder = null;
        }
    }
}
