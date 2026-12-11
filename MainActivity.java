package com.pj.cycleadventure;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity implements GameView.HudListener {

    private static final String PREFS_NAME = "pj_cycle_adventure_prefs";
    private static final String KEY_BEST_SCORE = "best_score";
    private static final String KEY_SOUND_ENABLED = "sound_enabled";

    private GameView gameView;
    private SoundManager soundManager;
    private SharedPreferences prefs;

    private View hudTopBar;
    private View controlsOverlay;
    private View mainMenuOverlay;
    private View settingsOverlay;
    private View pauseOverlay;
    private View gameOverOverlay;

    private TextView tvScore;
    private TextView tvCoins;
    private TextView tvDistance;
    private TextView tvLevelName;
    private TextView tvMenuBestScore;
    private TextView tvFinalScore;
    private TextView tvBestScore;
    private Button btnMenuSound;
    private Button btnToggleSoundSettings;

    private boolean leftPressed = false;
    private boolean rightPressed = false;
    private boolean jumpPressed = false;
    private boolean brakePressed = false;
    private boolean accelPressed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int savedBest = prefs.getInt(KEY_BEST_SCORE, 0);
        boolean savedSound = prefs.getBoolean(KEY_SOUND_ENABLED, true);

        soundManager = new SoundManager(this, savedSound);

        gameView = findViewById(R.id.gameView);
        gameView.setSoundManager(soundManager);
        gameView.setBestScore(savedBest);
        gameView.setHudListener(this);

        bindViews();
        updateSoundLabels();
        updateBestScoreLabels(savedBest);
        setupButtons();
        showMainMenu();
    }

    private void bindViews() {
        hudTopBar = findViewById(R.id.hudTopBar);
        controlsOverlay = findViewById(R.id.controlsOverlay);
        mainMenuOverlay = findViewById(R.id.mainMenuOverlay);
        settingsOverlay = findViewById(R.id.settingsOverlay);
        pauseOverlay = findViewById(R.id.pauseOverlay);
        gameOverOverlay = findViewById(R.id.gameOverOverlay);

        tvScore = findViewById(R.id.tvScore);
        tvCoins = findViewById(R.id.tvCoins);
        tvDistance = findViewById(R.id.tvDistance);
        tvLevelName = findViewById(R.id.tvLevelName);
        tvMenuBestScore = findViewById(R.id.tvMenuBestScore);
        tvFinalScore = findViewById(R.id.tvFinalScore);
        tvBestScore = findViewById(R.id.tvBestScore);

        btnMenuSound = findViewById(R.id.btnMenuSound);
        btnToggleSoundSettings = findViewById(R.id.btnToggleSoundSettings);
    }

    private void setupButtons() {
        Button btnPlay = findViewById(R.id.btnPlay);
        Button btnSettings = findViewById(R.id.btnSettings);
        Button btnCloseSettings = findViewById(R.id.btnCloseSettings);
        Button btnSelectLevel1 = findViewById(R.id.btnSelectLevel1);
        Button btnSelectLevel2 = findViewById(R.id.btnSelectLevel2);
        Button btnSelectLevel3 = findViewById(R.id.btnSelectLevel3);
        Button btnPause = findViewById(R.id.btnPause);
        Button btnResume = findViewById(R.id.btnResume);
        Button btnPauseRestart = findViewById(R.id.btnPauseRestart);
        Button btnPauseMenu = findViewById(R.id.btnPauseMenu);
        Button btnGameOverRestart = findViewById(R.id.btnGameOverRestart);
        Button btnGameOverMenu = findViewById(R.id.btnGameOverMenu);

        btnPlay.setOnClickListener(v -> {
            soundManager.playClick();
            startGameplay(gameView.getSelectedLevel());
        });

        btnSettings.setOnClickListener(v -> {
            soundManager.playClick();
            mainMenuOverlay.setVisibility(View.GONE);
            settingsOverlay.setVisibility(View.VISIBLE);
        });

        btnCloseSettings.setOnClickListener(v -> {
            soundManager.playClick();
            settingsOverlay.setVisibility(View.GONE);
            mainMenuOverlay.setVisibility(View.VISIBLE);
        });

        View.OnClickListener toggleSoundListener = v -> {
            soundManager.setSoundEnabled(!soundManager.isSoundEnabled());
            prefs.edit().putBoolean(KEY_SOUND_ENABLED, soundManager.isSoundEnabled()).apply();
            updateSoundLabels();
            soundManager.playClick();
        };
        btnMenuSound.setOnClickListener(toggleSoundListener);
        btnToggleSoundSettings.setOnClickListener(toggleSoundListener);

        btnSelectLevel1.setOnClickListener(v -> {
            soundManager.playClick();
            gameView.setSelectedLevel(1);
            settingsOverlay.setVisibility(View.GONE);
            startGameplay(1);
        });

        btnSelectLevel2.setOnClickListener(v -> {
            soundManager.playClick();
            gameView.setSelectedLevel(2);
            settingsOverlay.setVisibility(View.GONE);
            startGameplay(2);
        });

        btnSelectLevel3.setOnClickListener(v -> {
            soundManager.playClick();
            gameView.setSelectedLevel(3);
            settingsOverlay.setVisibility(View.GONE);
            startGameplay(3);
        });

        btnPause.setOnClickListener(v -> {
            soundManager.playClick();
            resetTouchInputs();
            gameView.pauseGame();
            controlsOverlay.setVisibility(View.GONE);
            pauseOverlay.setVisibility(View.VISIBLE);
        });

        btnResume.setOnClickListener(v -> {
            soundManager.playClick();
            pauseOverlay.setVisibility(View.GONE);
            controlsOverlay.setVisibility(View.VISIBLE);
            gameView.resumeGame();
        });

        btnPauseRestart.setOnClickListener(v -> {
            soundManager.playClick();
            pauseOverlay.setVisibility(View.GONE);
            startGameplay(gameView.getSelectedLevel());
        });

        btnPauseMenu.setOnClickListener(v -> {
            soundManager.playClick();
            showMainMenu();
        });

        btnGameOverRestart.setOnClickListener(v -> {
            soundManager.playClick();
            gameOverOverlay.setVisibility(View.GONE);
            startGameplay(gameView.getSelectedLevel());
        });

        btnGameOverMenu.setOnClickListener(v -> {
            soundManager.playClick();
            showMainMenu();
        });

        bindTouchControl(findViewById(R.id.btnLeft), 1);
        bindTouchControl(findViewById(R.id.btnRight), 2);
        bindTouchControl(findViewById(R.id.btnJump), 3);
        bindTouchControl(findViewById(R.id.btnBrake), 4);
        bindTouchControl(findViewById(R.id.btnAccel), 5);
    }

    private void bindTouchControl(View button, int controlId) {
        button.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            boolean pressed = (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_MOVE);
            boolean released = (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_CANCEL);

            if (pressed || released) {
                boolean value = pressed && !released;
                switch (controlId) {
                    case 1: leftPressed = value; break;
                    case 2: rightPressed = value; break;
                    case 3: jumpPressed = value; break;
                    case 4: brakePressed = value; break;
                    case 5: accelPressed = value; break;
                }
                gameView.setControlInput(leftPressed, rightPressed, jumpPressed, brakePressed, accelPressed);
                if (action == MotionEvent.ACTION_DOWN) {
                    v.performClick();
                }
            }
            return true;
        });
    }

    private void resetTouchInputs() {
        leftPressed = false;
        rightPressed = false;
        jumpPressed = false;
        brakePressed = false;
        accelPressed = false;
        gameView.setControlInput(false, false, false, false, false);
    }

    private void startGameplay(int level) {
        resetTouchInputs();
        mainMenuOverlay.setVisibility(View.GONE);
        settingsOverlay.setVisibility(View.GONE);
        pauseOverlay.setVisibility(View.GONE);
        gameOverOverlay.setVisibility(View.GONE);

        hudTopBar.setVisibility(View.VISIBLE);
        controlsOverlay.setVisibility(View.VISIBLE);
        gameView.startNewGame(level);
    }

    private void showMainMenu() {
        resetTouchInputs();
        gameView.returnToMenu();
        hudTopBar.setVisibility(View.GONE);
        controlsOverlay.setVisibility(View.GONE);
        settingsOverlay.setVisibility(View.GONE);
        pauseOverlay.setVisibility(View.GONE);
        gameOverOverlay.setVisibility(View.GONE);
        mainMenuOverlay.setVisibility(View.VISIBLE);
    }

    private void updateSoundLabels() {
        String label = getString(soundManager.isSoundEnabled() ? R.string.sound_on : R.string.sound_off);
        btnMenuSound.setText(label);
        btnToggleSoundSettings.setText(label);
    }

    private void updateBestScoreLabels(int best) {
        String text = getString(R.string.best_score) + ": " + best;
        tvMenuBestScore.setText(text);
        tvBestScore.setText(text);
    }

    @Override
    public void onHudUpdated(int score, int coins, int distanceMeters, int levelIndex) {
        tvScore.setText("SCORE: " + score);
        tvCoins.setText("COINS: " + coins);
        tvDistance.setText("DIST: " + distanceMeters + "m");
        if (levelIndex == 1) {
            tvLevelName.setText(R.string.level_1);
        } else if (levelIndex == 2) {
            tvLevelName.setText(R.string.level_2);
        } else {
            tvLevelName.setText(R.string.level_3);
        }
    }

    @Override
    public void onGameOver(int finalScore, int bestScore) {
        resetTouchInputs();
        controlsOverlay.setVisibility(View.GONE);
        tvFinalScore.setText(getString(R.string.final_score) + ": " + finalScore);
        updateBestScoreLabels(bestScore);
        prefs.edit().putInt(KEY_BEST_SCORE, bestScore).apply();
        gameOverOverlay.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onPause() {
        super.onPause();
        resetTouchInputs();
        gameView.pauseGame();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (soundManager != null) {
            soundManager.release();
        }
    }
}
