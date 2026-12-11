package com.pj.cycleadventure;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

public class SoundManager {
    private final SoundPool soundPool;
    private final int jumpSoundId;
    private final int landSoundId;
    private final int coinSoundId;
    private final int clickSoundId;
    private final int gameOverSoundId;
    private final int rideSoundId;
    private boolean soundEnabled;
    private long lastRidePlayMs = 0;

    public SoundManager(Context context, boolean initialSoundEnabled) {
        this.soundEnabled = initialSoundEnabled;
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build();

        jumpSoundId = soundPool.load(context, R.raw.sfx_jump, 1);
        landSoundId = soundPool.load(context, R.raw.sfx_land, 1);
        coinSoundId = soundPool.load(context, R.raw.sfx_coin, 1);
        clickSoundId = soundPool.load(context, R.raw.sfx_click, 1);
        gameOverSoundId = soundPool.load(context, R.raw.sfx_gameover, 1);
        rideSoundId = soundPool.load(context, R.raw.sfx_ride, 1);
    }

    public void setSoundEnabled(boolean enabled) {
        this.soundEnabled = enabled;
    }

    public boolean isSoundEnabled() {
        return soundEnabled;
    }

    public void playJump() {
        if (soundEnabled) soundPool.play(jumpSoundId, 0.9f, 0.9f, 1, 0, 1.0f);
    }

    public void playLand() {
        if (soundEnabled) soundPool.play(landSoundId, 0.8f, 0.8f, 1, 0, 1.0f);
    }

    public void playCoin() {
        if (soundEnabled) soundPool.play(coinSoundId, 0.95f, 0.95f, 1, 0, 1.08f);
    }

    public void playClick() {
        if (soundEnabled) soundPool.play(clickSoundId, 0.7f, 0.7f, 1, 0, 1.0f);
    }

    public void playGameOver() {
        if (soundEnabled) soundPool.play(gameOverSoundId, 1.0f, 1.0f, 1, 0, 1.0f);
    }

    public void playRideTick(float speedRatio) {
        if (!soundEnabled) return;
        long now = System.currentTimeMillis();
        long interval = Math.max(130L, (long) (340L - speedRatio * 180L));
        if (now - lastRidePlayMs >= interval) {
            lastRidePlayMs = now;
            float rate = 0.85f + Math.min(0.45f, speedRatio * 0.4f);
            soundPool.play(rideSoundId, 0.25f, 0.25f, 0, 0, rate);
        }
    }

    public void release() {
        soundPool.release();
    }
}
