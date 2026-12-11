package com.pj.cycleadventure;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    public enum GameState {
        MENU,
        PLAYING,
        PAUSED,
        GAME_OVER
    }

    public interface HudListener {
        void onHudUpdated(int score, int coins, int distanceMeters, int levelIndex);
        void onGameOver(int finalScore, int bestScore);
    }

    private Thread gameThread;
    private volatile boolean running = false;
    private volatile GameState state = GameState.MENU;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private final List<Obstacle> obstacles = new ArrayList<>();
    private final List<Coin> coins = new ArrayList<>();

    private BicyclePlayer player;
    private SoundManager soundManager;
    private HudListener hudListener;

    private int viewWidth = 1280;
    private int viewHeight = 720;
    private float groundY = 560f;
    private float density = 2.0f;

    private boolean inputLeft = false;
    private boolean inputRight = false;
    private boolean inputJump = false;
    private boolean inputBrake = false;
    private boolean inputAccel = false;

    private float scrollDistance = 0f;
    private float spawnTimer = 0f;
    private float animPhase = 0f;
    private int collectedCoins = 0;
    private int score = 0;
    private int bestScore = 0;
    private int selectedLevel = 1; // 1: Green Countryside, 2: Village Road, 3: Mountain Adventure
    private long lastHudPushMs = 0L;

    public GameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        player = new BicyclePlayer(180f * density, 500f, density);
        getHolder().addCallback(this);
    }

    public void setSoundManager(SoundManager soundManager) {
        this.soundManager = soundManager;
    }

    public void setHudListener(HudListener hudListener) {
        this.hudListener = hudListener;
    }

    public void setBestScore(int bestScore) {
        this.bestScore = bestScore;
    }

    public void setSelectedLevel(int level) {
        this.selectedLevel = Math.max(1, Math.min(3, level));
    }

    public int getSelectedLevel() {
        return selectedLevel;
    }

    public void setControlInput(boolean left, boolean right, boolean jump, boolean brake, boolean accel) {
        this.inputLeft = left;
        this.inputRight = right;
        this.inputBrake = brake;
        this.inputAccel = accel;
        if (jump && !this.inputJump && state == GameState.PLAYING) {
            player.jump(-690f * density);
            if (soundManager != null) {
                soundManager.playJump();
            }
        }
        this.inputJump = jump;
    }

    public void startNewGame(int level) {
        this.selectedLevel = level;
        this.scrollDistance = 0f;
        this.spawnTimer = 0.6f;
        this.collectedCoins = 0;
        this.score = 0;
        this.obstacles.clear();
        this.coins.clear();
        player.reset(Math.max(120f * density, viewWidth * 0.18f), groundY);
        this.state = GameState.PLAYING;
        pushHud(true);
    }

    public void pauseGame() {
        if (state == GameState.PLAYING) {
            state = GameState.PAUSED;
        }
    }

    public void resumeGame() {
        if (state == GameState.PAUSED) {
            state = GameState.PLAYING;
        }
    }

    public void returnToMenu() {
        state = GameState.MENU;
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        running = true;
        gameThread = new Thread(this, "PJCycleGameThread");
        gameThread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        viewWidth = Math.max(1, width);
        viewHeight = Math.max(1, height);
        groundY = viewHeight * 0.78f;
        if (player.y > groundY || player.grounded) {
            player.y = groundY;
        }
        player.x = Math.max(110f * density, viewWidth * 0.18f);
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        if (gameThread != null) {
            try {
                gameThread.join(1200);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public void run() {
        long prevTime = System.nanoTime();
        while (running) {
            long now = System.nanoTime();
            float dt = (now - prevTime) / 1_000_000_000f;
            prevTime = now;
            dt = Math.min(dt, 0.05f); // Clamp delta time for stability

            if (state == GameState.PLAYING) {
                updateGameplay(dt);
            } else if (state == GameState.MENU) {
                animPhase += dt * 3.0f;
                player.wheelAngle += dt * 160f;
                player.pedalAngle += dt * 240f;
            }

            renderFrame();
        }
    }

    private void updateGameplay(float dt) {
        animPhase += dt * 5.0f;

        float levelSpeedBonus = (selectedLevel - 1) * 35f * density;
        float baseWorldSpeed = (230f * density) + levelSpeedBonus;
        float extraSpeed = 0f;
        if (inputRight) extraSpeed += 90f * density;
        if (inputLeft) extraSpeed -= 75f * density;
        if (inputAccel) extraSpeed += 140f * density;
        if (inputBrake) extraSpeed -= 110f * density;

        float worldSpeed = Math.max(110f * density, baseWorldSpeed + extraSpeed);

        player.update(dt, groundY, 1650f * density, inputLeft, inputRight, inputAccel, inputBrake, soundManager);
        if (player.grounded) {
            if (soundManager != null) {
                soundManager.playRideTick(Math.min(1f, worldSpeed / (450f * density)));
            }
        }

        float dx = worldSpeed * dt;
        scrollDistance += dx;

        // Progressive level unlocking based on distance
        int distanceMeters = (int) (scrollDistance / (28f * density));
        if (distanceMeters >= 240 && selectedLevel < 3) {
            selectedLevel = 3;
        } else if (distanceMeters >= 110 && selectedLevel < 2) {
            selectedLevel = 2;
        }

        // Spawn obstacles and coins
        spawnTimer -= dt;
        if (spawnTimer <= 0f) {
            spawnPattern();
            float minGap = Math.max(1.05f, 1.75f - (selectedLevel * 0.18f));
            spawnTimer = minGap + random.nextFloat() * 0.75f;
        }

        // Move & check obstacles
        RectF playerBox = player.getHitbox();
        Iterator<Obstacle> obsIter = obstacles.iterator();
        while (obsIter.hasNext()) {
            Obstacle obs = obsIter.next();
            obs.x -= dx;

            if (!obs.passed && obs.x + obs.width < player.x) {
                obs.passed = true;
                score += 15;
            }

            if (RectF.intersects(playerBox, obs.getHitbox(groundY))) {
                triggerGameOver();
                return;
            }

            if (obs.x + obs.width < -120f * density) {
                obsIter.remove();
            }
        }

        // Move & collect coins
        Iterator<Coin> coinIter = coins.iterator();
        while (coinIter.hasNext()) {
            Coin coin = coinIter.next();
            coin.x -= dx;
            if (!coin.collected && RectF.intersects(playerBox, coin.getHitbox())) {
                coin.collected = true;
                collectedCoins++;
                score += 25;
                if (soundManager != null) {
                    soundManager.playCoin();
                }
            }
            if (coin.x + coin.radius < -80f * density) {
                coinIter.remove();
            }
        }

        score = distanceMeters * 2 + collectedCoins * 25 + player.airTrickBonus;
        pushHud(false);
    }

    private void spawnPattern() {
        float spawnX = viewWidth + 60f * density;
        Obstacle.Type[] pool;
        if (selectedLevel == 1) {
            pool = new Obstacle.Type[]{Obstacle.Type.ROCK, Obstacle.Type.BUMP, Obstacle.Type.PLANT_POT};
        } else if (selectedLevel == 2) {
            pool = new Obstacle.Type[]{Obstacle.Type.BARRIER, Obstacle.Type.BUMP, Obstacle.Type.ROCK, Obstacle.Type.PLANT_POT};
        } else {
            pool = new Obstacle.Type[]{Obstacle.Type.GAP, Obstacle.Type.BARRIER, Obstacle.Type.ROCK, Obstacle.Type.BUMP};
        }

        Obstacle.Type chosen = pool[random.nextInt(pool.length)];
        float w;
        float h;
        if (chosen == Obstacle.Type.GAP) {
            w = 88f * density;
            h = 20f * density;
        } else if (chosen == Obstacle.Type.BARRIER) {
            w = 46f * density;
            h = 46f * density;
        } else if (chosen == Obstacle.Type.BUMP) {
            w = 54f * density;
            h = 22f * density;
        } else {
            w = 42f * density;
            h = 34f * density;
        }

        obstacles.add(new Obstacle(chosen, spawnX, w, h));

        // Add arc of coins over obstacle
        int coinCount = 3;
        for (int i = 0; i < coinCount; i++) {
            float cx = spawnX + (i - 1) * (36f * density);
            float arcLift = (i == 1 ? 115f : 85f) * density;
            float cy = groundY - arcLift;
            coins.add(new Coin(cx, cy, 14f * density));
        }
    }

    private void triggerGameOver() {
        state = GameState.GAME_OVER;
        if (score > bestScore) {
            bestScore = score;
        }
        if (soundManager != null) {
            soundManager.playGameOver();
        }
        pushHud(true);
        if (hudListener != null) {
            post(() -> hudListener.onGameOver(score, bestScore));
        }
    }

    private void pushHud(boolean force) {
        if (hudListener == null) return;
        long now = System.currentTimeMillis();
        if (force || now - lastHudPushMs >= 90L) {
            lastHudPushMs = now;
            final int distM = (int) (scrollDistance / (28f * density));
            final int curScore = score;
            final int curCoins = collectedCoins;
            final int curLevel = selectedLevel;
            post(() -> hudListener.onHudUpdated(curScore, curCoins, distM, curLevel));
        }
    }

    private void renderFrame() {
        SurfaceHolder holder = getHolder();
        if (!holder.getSurface().isValid()) return;
        Canvas canvas = holder.lockCanvas();
        if (canvas == null) return;

        try {
            drawBackground(canvas);
            drawSceneryLayers(canvas);
            drawRoadAndGround(canvas);

            for (Coin coin : coins) {
                coin.draw(canvas, paint, animPhase);
            }
            for (Obstacle obs : obstacles) {
                obs.draw(canvas, groundY, paint);
            }

            player.draw(canvas, paint);
        } finally {
            holder.unlockCanvasAndPost(canvas);
        }
    }

    private void drawBackground(Canvas canvas) {
        int topColor;
        int bottomColor;
        if (selectedLevel == 1) {
            topColor = Color.parseColor("#38BDF8");
            bottomColor = Color.parseColor("#E0F2FE");
        } else if (selectedLevel == 2) {
            topColor = Color.parseColor("#60A5FA");
            bottomColor = Color.parseColor("#FEF3C7");
        } else {
            topColor = Color.parseColor("#0284C7");
            bottomColor = Color.parseColor("#FDE68A");
        }

        LinearGradient skyGradient = new LinearGradient(0, 0, 0, groundY, topColor, bottomColor, Shader.TileMode.CLAMP);
        paint.setShader(skyGradient);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRect(0, 0, viewWidth, groundY, paint);
        paint.setShader(null);

        // Glowing sun
        paint.setColor(Color.parseColor("#FDE047"));
        canvas.drawCircle(viewWidth * 0.82f, viewHeight * 0.18f, 38f * density, paint);

        // Fluffy drifting clouds
        paint.setColor(Color.argb(220, 255, 255, 255));
        float cloudSpacing = 320f * density;
        float cloudOffset = (scrollDistance * 0.12f) % cloudSpacing;
        for (float cx = -cloudSpacing - cloudOffset; cx < viewWidth + cloudSpacing; cx += cloudSpacing) {
            float cy = viewHeight * 0.18f;
            canvas.drawCircle(cx, cy, 24f * density, paint);
            canvas.drawCircle(cx + 22f * density, cy - 6f * density, 28f * density, paint);
            canvas.drawCircle(cx + 46f * density, cy, 22f * density, paint);
        }
    }

    private void drawSceneryLayers(Canvas canvas) {
        // Distant hills / mountains
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(selectedLevel == 3 ? Color.parseColor("#64748B") : Color.parseColor("#86EFAC"));
        float hillSpan = 260f * density;
        float hillOffset = (scrollDistance * 0.25f) % hillSpan;
        for (float hx = -hillSpan - hillOffset; hx < viewWidth + hillSpan; hx += hillSpan) {
            Path hill = new Path();
            hill.moveTo(hx, groundY);
            hill.quadTo(hx + hillSpan * 0.5f, groundY - 145f * density, hx + hillSpan, groundY);
            hill.close();
            canvas.drawPath(hill, paint);
        }

        // Midground trees / village cottages
        float treeSpan = 190f * density;
        float treeOffset = (scrollDistance * 0.55f) % treeSpan;
        for (float tx = -treeSpan - treeOffset; tx < viewWidth + treeSpan; tx += treeSpan) {
            if (selectedLevel == 2 && ((int) Math.abs(tx / treeSpan)) % 2 == 0) {
                // Small village house
                paint.setColor(Color.parseColor("#FDE68A"));
                canvas.drawRect(tx, groundY - 52f * density, tx + 64f * density, groundY - 10f * density, paint);
                paint.setColor(Color.parseColor("#DC2626"));
                Path roof = new Path();
                roof.moveTo(tx - 6f * density, groundY - 52f * density);
                roof.lineTo(tx + 32f * density, groundY - 82f * density);
                roof.lineTo(tx + 70f * density, groundY - 52f * density);
                roof.close();
                canvas.drawPath(roof, paint);
            } else {
                // Lush tree trunk & canopy
                paint.setColor(Color.parseColor("#78350F"));
                canvas.drawRect(tx + 16f * density, groundY - 45f * density, tx + 28f * density, groundY - 8f * density, paint);
                paint.setColor(Color.parseColor("#16A34A"));
                canvas.drawCircle(tx + 22f * density, groundY - 62f * density, 26f * density, paint);
                paint.setColor(Color.parseColor("#22C55E"));
                canvas.drawCircle(tx + 10f * density, groundY - 52f * density, 18f * density, paint);
                canvas.drawCircle(tx + 34f * density, groundY - 52f * density, 18f * density, paint);
            }
        }
    }

    private void drawRoadAndGround(Canvas canvas) {
        // Green grass border
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#22C55E"));
        canvas.drawRect(0, groundY - 10f * density, viewWidth, groundY + 4f * density, paint);

        // Roadway / path surface
        paint.setColor(selectedLevel == 2 ? Color.parseColor("#64748B") : Color.parseColor("#475569"));
        canvas.drawRect(0, groundY + 4f * density, viewWidth, viewHeight, paint);

        // Moving road dashes & wildflowers
        float dashSpan = 90f * density;
        float dashOffset = scrollDistance % dashSpan;
        paint.setColor(Color.parseColor("#F8FAFC"));
        for (float dx = -dashSpan - dashOffset; dx < viewWidth + dashSpan; dx += dashSpan) {
            canvas.drawRect(dx, groundY + 26f * density, dx + 44f * density, groundY + 33f * density, paint);
        }
    }
}
