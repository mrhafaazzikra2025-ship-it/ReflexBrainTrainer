package com.example.reflexbraintrainer;

import android.graphics.Color;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.Random;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StreakFragment extends Fragment {

    private Button btnBackToNormal, btnStartStreakGame;
    private FrameLayout streakTargetPanel;
    private TextView tvStreakPanelStatus, tvCurrentStreak;
    private ImageView ivHeart1, ivHeart2, ivHeart3;

    // Dual handlers: one for spawn timing, one for reaction timeout
    private final Handler spawnHandler = new Handler();
    private final Handler timeoutHandler = new Handler();

    private Runnable spawnRunnable;
    private Runnable timeoutRunnable;

    private long triggerStartTime;
    private boolean isRoundActive = false;
    private boolean isTargetClickable = false;

    private int currentStreakCount = 0;
    private int playerLivesRemaining = 3;

    // Background music only
    private MediaPlayer bgMediaPlayer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_streak, container, false);

        btnBackToNormal = view.findViewById(R.id.btnBackToNormal);
        btnStartStreakGame = view.findViewById(R.id.btnStartStreakGame);
        streakTargetPanel = view.findViewById(R.id.streakTargetPanel);
        tvStreakPanelStatus = view.findViewById(R.id.tvStreakPanelStatus);
        tvCurrentStreak = view.findViewById(R.id.tvCurrentStreak);

        ivHeart1 = view.findViewById(R.id.ivHeart1);
        ivHeart2 = view.findViewById(R.id.ivHeart2);
        ivHeart3 = view.findViewById(R.id.ivHeart3);

        btnBackToNormal.setOnClickListener(v -> {
            clearAllTimers();
            stopGameAudio();

            if (getActivity() != null) {
                getActivity()
                        .getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, new GameFragment())
                        .commit();
            }
        });

        btnStartStreakGame.setOnClickListener(v -> beginStreakGameLoop());
        streakTargetPanel.setOnClickListener(v -> interceptPanelClick());

        return view;
    }

    private void beginStreakGameLoop() {

        playerLivesRemaining = 3;
        currentStreakCount = 0;

        tvCurrentStreak.setText("Current Streak: " + currentStreakCount + " 🔥");

        ivHeart1.setVisibility(View.VISIBLE);
        ivHeart2.setVisibility(View.VISIBLE);
        ivHeart3.setVisibility(View.VISIBLE);

        btnStartStreakGame.setVisibility(View.GONE);
        btnBackToNormal.setEnabled(false);

        triggerNextRound();
    }

    private void triggerNextRound() {

        isRoundActive = true;
        isTargetClickable = false;

        tvStreakPanelStatus.setText("CONCENTRATE...");
        streakTargetPanel.setBackgroundColor(Color.parseColor("#B0BEC5"));

        stopMediaPlayerOnly();

        bgMediaPlayer = MediaPlayer.create(getContext(), R.raw.calming_loop);

        if (bgMediaPlayer != null) {
            bgMediaPlayer.setLooping(true);
            bgMediaPlayer.start();
        }

        int randomDelay = new Random().nextInt(4500) + 1500;

        spawnRunnable = () -> {

            isTargetClickable = true;

            streakTargetPanel.setBackgroundColor(Color.parseColor("#E53935"));
            tvStreakPanelStatus.setText("TAP QUICKLY!");

            // Stop music when target appears
            stopMediaPlayerOnly();

            triggerStartTime = System.currentTimeMillis();

            // Difficulty scaling
            int allowedTimeWindow = calculateDynamicTimeoutWindow();

            timeoutRunnable = () -> deductUserLife("Too slow! Time ran out.");

            timeoutHandler.postDelayed(timeoutRunnable, allowedTimeWindow);
        };

        spawnHandler.postDelayed(spawnRunnable, randomDelay);
    }

    /**
     * Difficulty increases as streak grows.
     */
    private int calculateDynamicTimeoutWindow() {

        if (currentStreakCount < 3) {
            return 1200;
        } else if (currentStreakCount < 7) {
            return 900;
        } else if (currentStreakCount < 12) {
            return 700;
        } else {
            return 500;
        }
    }

    private void interceptPanelClick() {

        if (!isRoundActive) {
            return;
        }

        if (isTargetClickable) {

            timeoutHandler.removeCallbacks(timeoutRunnable);

            long totalDuration =
                    System.currentTimeMillis() - triggerStartTime;

            int currentLimit = calculateDynamicTimeoutWindow();

            if (totalDuration <= currentLimit) {

                currentStreakCount++;

                tvCurrentStreak.setText(
                        "Current Streak: " + currentStreakCount + " 🔥"
                );

                isRoundActive = false;

                triggerNextRound();

            } else {

                deductUserLife("Not fast enough!");
            }

        } else {

            // Clicked before red appeared
            spawnHandler.removeCallbacks(spawnRunnable);

            deductUserLife("Early click! Focus.");
        }
    }

    private void deductUserLife(String penaltyMessage) {

        timeoutHandler.removeCallbacks(timeoutRunnable);
        spawnHandler.removeCallbacks(spawnRunnable);

        stopMediaPlayerOnly();

        playerLivesRemaining--;

        if (playerLivesRemaining == 2) {

            ivHeart3.setVisibility(View.INVISIBLE);

        } else if (playerLivesRemaining == 1) {

            ivHeart2.setVisibility(View.INVISIBLE);

        } else if (playerLivesRemaining <= 0) {

            ivHeart1.setVisibility(View.INVISIBLE);
            terminateGameSession();
            return;
        }

        Toast.makeText(
                getContext(),
                penaltyMessage,
                Toast.LENGTH_SHORT
        ).show();

        isRoundActive = false;

        triggerNextRound();
    }

    private void terminateGameSession() {

        isRoundActive = false;
        isTargetClickable = false;

        clearAllTimers();
        stopGameAudio();

        tvStreakPanelStatus.setText("GAME OVER");
        streakTargetPanel.setBackgroundColor(Color.parseColor("#263238"));

        Toast.makeText(
                getContext(),
                "Run over! Final Streak score: " + currentStreakCount,
                Toast.LENGTH_LONG
        ).show();

        commitStreakRecordToCloud(currentStreakCount);

        btnStartStreakGame.setVisibility(View.VISIBLE);
        btnStartStreakGame.setText("RETRY SURVIVAL");

        btnBackToNormal.setEnabled(true);
    }

    private void commitStreakRecordToCloud(int totalStreak) {

        if (getContext() == null) {
            return;
        }

        int currentUserId =
                SharedPrefManager
                        .getInstance(getContext())
                        .getUserId();

        if (currentUserId == -1) {
            return;
        }

        RetrofitClient.getInstance()
                .getAPI()
                .submitScore(currentUserId, totalStreak, 1)
                .enqueue(new Callback<ApiResponse>() {

                    @Override
                    public void onResponse(Call<ApiResponse> call,
                                           Response<ApiResponse> response) {

                        if (response.isSuccessful()
                                && response.body() != null
                                && !response.body().isError()) {

                            Toast.makeText(
                                    getContext(),
                                    "Streak synced to server!",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse> call,
                                          Throwable t) {

                        Toast.makeText(
                                getContext(),
                                "Score tracked locally.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void clearAllTimers() {

        if (spawnRunnable != null) {
            spawnHandler.removeCallbacks(spawnRunnable);
        }

        if (timeoutRunnable != null) {
            timeoutHandler.removeCallbacks(timeoutRunnable);
        }
    }

    private void stopMediaPlayerOnly() {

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

    private void stopGameAudio() {
        stopMediaPlayerOnly();
    }

    @Override
    public void onStop() {
        super.onStop();

        clearAllTimers();
        stopGameAudio();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        clearAllTimers();
        stopGameAudio();
    }
}