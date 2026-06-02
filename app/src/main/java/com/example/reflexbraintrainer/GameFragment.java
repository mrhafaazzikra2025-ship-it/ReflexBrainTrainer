package com.example.reflexbraintrainer;

import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.Random;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GameFragment extends Fragment {

    private FrameLayout gameTargetPanel;
    private TextView tvPanelStatus, tvTimerResult;
    private Button btnStartGame;
    private Button btnGoToStreak;

    private final Handler gameHandler = new Handler(Looper.getMainLooper());
    private Runnable gameRunnable;

    private long startTime, endTime;
    private boolean isGameActive = false;
    private boolean isTargetVisible = false;

    // Audio Engine
    private MediaPlayer bgMediaPlayer;
    private SoundPool alertSoundPool;
    private int alertSoundId;
    private int alertStreamId = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_game,
                container,
                false
        );

        gameTargetPanel = view.findViewById(R.id.gameTargetPanel);
        tvPanelStatus = view.findViewById(R.id.tvPanelStatus);
        tvTimerResult = view.findViewById(R.id.tvTimerResult);
        btnStartGame = view.findViewById(R.id.btnStartGame);

        // NEW BUTTON
        btnGoToStreak = view.findViewById(R.id.btnGoToStreak);

        initializeAudio();

        btnStartGame.setOnClickListener(v -> startReflexTest());

        gameTargetPanel.setOnClickListener(v -> handlePanelClick());

        // Navigate to Streak Mode
        btnGoToStreak.setOnClickListener(v -> {

            stopBackgroundMusic();

            if (alertSoundPool != null && alertStreamId != 0) {
                alertSoundPool.stop(alertStreamId);
                alertStreamId = 0;
            }

            if (gameRunnable != null) {
                gameHandler.removeCallbacks(gameRunnable);
            }

            if (getActivity() != null) {
                getActivity()
                        .getSupportFragmentManager()
                        .beginTransaction()
                        .replace(
                                R.id.fragment_container,
                                new StreakFragment()
                        )
                        .commit();
            }
        });

        return view;
    }

    private void initializeAudio() {

        AudioAttributes audioAttributes =
                new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(
                                AudioAttributes.CONTENT_TYPE_SONIFICATION
                        )
                        .build();

        alertSoundPool =
                new SoundPool.Builder()
                        .setMaxStreams(1)
                        .setAudioAttributes(audioAttributes)
                        .build();

        if (getContext() != null) {

            alertSoundId =
                    alertSoundPool.load(
                            getContext(),
                            R.raw.alert_trigger,
                            1
                    );
        }
    }

    private void startReflexTest() {

        if (isGameActive) return;

        isGameActive = true;
        isTargetVisible = false;

        btnStartGame.setEnabled(false);

        tvTimerResult.setText(
                "Result: --- ms"
        );

        tvPanelStatus.setText(
                "WAIT FOR IT..."
        );

        gameTargetPanel.setBackgroundColor(
                Color.parseColor("#757575")
        );

        if (getContext() != null) {

            stopBackgroundMusic();

            bgMediaPlayer =
                    MediaPlayer.create(
                            getContext(),
                            R.raw.calming_loop
                    );

            if (bgMediaPlayer != null) {
                bgMediaPlayer.setLooping(true);
                bgMediaPlayer.start();
            }
        }

        int randomDelay =
                new Random().nextInt(3000) + 2000;

        gameRunnable = () -> {

            isTargetVisible = true;

            gameTargetPanel.setBackgroundColor(
                    Color.parseColor("#4CAF50")
            );

            tvPanelStatus.setText(
                    "TAP NOW!!"
            );

            stopBackgroundMusic();

            if (alertSoundPool != null) {

                alertStreamId =
                        alertSoundPool.play(
                                alertSoundId,
                                1.0f,
                                1.0f,
                                1,
                                -1,
                                1.0f
                        );
            }

            startTime =
                    System.currentTimeMillis();
        };

        gameHandler.postDelayed(
                gameRunnable,
                randomDelay
        );
    }

    private void handlePanelClick() {

        if (!isGameActive) return;

        if (isTargetVisible) {

            if (alertSoundPool != null
                    && alertStreamId != 0) {

                alertSoundPool.stop(
                        alertStreamId
                );

                alertStreamId = 0;
            }

            endTime =
                    System.currentTimeMillis();

            long inputScore =
                    endTime - startTime;

            tvTimerResult.setText(
                    "Result: "
                            + inputScore
                            + " ms"
            );

            saveScoreToServer(
                    (int) inputScore
            );

            resetGameEngine();

        } else {

            if (gameRunnable != null) {
                gameHandler.removeCallbacks(
                        gameRunnable
                );
            }

            if (alertSoundPool != null
                    && alertStreamId != 0) {

                alertSoundPool.stop(
                        alertStreamId
                );

                alertStreamId = 0;
            }

            stopBackgroundMusic();

            Toast.makeText(
                    getContext(),
                    "Too early! Focus and try again.",
                    Toast.LENGTH_SHORT
            ).show();

            resetGameEngine();
        }
    }

    private void stopBackgroundMusic() {

        if (bgMediaPlayer != null) {

            try {

                if (bgMediaPlayer.isPlaying()) {
                    bgMediaPlayer.stop();
                }

            } catch (IllegalStateException ignored) {
            }

            bgMediaPlayer.release();
            bgMediaPlayer = null;
        }
    }

    private void resetGameEngine() {

        isGameActive = false;
        isTargetVisible = false;

        if (alertSoundPool != null
                && alertStreamId != 0) {

            alertSoundPool.stop(
                    alertStreamId
            );

            alertStreamId = 0;
        }

        btnStartGame.setEnabled(true);

        tvPanelStatus.setText(
                "TAP START TO PLAY AGAIN"
        );

        gameTargetPanel.setBackgroundColor(
                Color.parseColor("#757575")
        );

        stopBackgroundMusic();
    }

    private void saveScoreToServer(int reactionTime) {

        if (getContext() == null) return;

        int currentUserId =
                SharedPrefManager
                        .getInstance(getContext())
                        .getUserId();

        if (currentUserId == -1) return;

        // 0 = Reflex Mode
        final int GAME_MODE_REFLEX = 0;

        RetrofitClient.getInstance()
                .getAPI()
                .submitScore(
                        currentUserId,
                        reactionTime,
                        GAME_MODE_REFLEX
                )
                .enqueue(
                        new Callback<ApiResponse>() {

                            @Override
                            public void onResponse(
                                    Call<ApiResponse> call,
                                    Response<ApiResponse> response) {

                                if (response.isSuccessful()
                                        && response.body() != null
                                        && !response.body().isError()) {

                                    Toast.makeText(
                                            getContext(),
                                            "Score synchronized to cloud!",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                } else {

                                    Toast.makeText(
                                            getContext(),
                                            "Sync Error: Database rejected write.",
                                            Toast.LENGTH_SHORT
                                    ).show();
                                }
                            }

                            @Override
                            public void onFailure(
                                    Call<ApiResponse> call,
                                    Throwable t) {

                                Toast.makeText(
                                        getContext(),
                                        "Network disconnected. Local score drop.",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        });
    }

    @Override
    public void onStop() {
        super.onStop();

        stopBackgroundMusic();

        if (alertSoundPool != null
                && alertStreamId != 0) {

            alertSoundPool.stop(
                    alertStreamId
            );

            alertStreamId = 0;
        }

        if (alertSoundPool != null) {
            alertSoundPool.release();
            alertSoundPool = null;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (gameRunnable != null) {
            gameHandler.removeCallbacks(
                    gameRunnable
            );
        }

        stopBackgroundMusic();

        if (alertSoundPool != null
                && alertStreamId != 0) {

            alertSoundPool.stop(
                    alertStreamId
            );

            alertStreamId = 0;
        }

        if (alertSoundPool != null) {
            alertSoundPool.release();
            alertSoundPool = null;
        }
    }
}