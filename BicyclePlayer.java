package com.pj.cycleadventure;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

public class BicyclePlayer {
    public float x;
    public float y; // y represents wheel bottom contact position
    public float vx = 0f;
    public float vy = 0f;
    public boolean grounded = true;
    public float tiltAngle = 0f;
    public float wheelAngle = 0f;
    public float pedalAngle = 0f;
    public float landSquash = 0f;
    public float recoveryTimer = 0f;
    public int airTrickBonus = 0;
    private boolean trickAwardedThisJump = false;

    public final float wheelRadius;

    public BicyclePlayer(float startX, float groundY, float density) {
        this.x = startX;
        this.y = groundY;
        this.wheelRadius = 24f * density;
    }

    public void reset(float startX, float groundY) {
        this.x = startX;
        this.y = groundY;
        this.vx = 0f;
        this.vy = 0f;
        this.grounded = true;
        this.tiltAngle = 0f;
        this.wheelAngle = 0f;
        this.pedalAngle = 0f;
        this.landSquash = 0f;
        this.recoveryTimer = 0f;
        this.airTrickBonus = 0;
        this.trickAwardedThisJump = false;
    }

    public void jump(float jumpVelocity) {
        if (grounded) {
            vy = jumpVelocity;
            grounded = false;
            trickAwardedThisJump = false;
        }
    }

    public void update(float dt, float groundY, float gravity, boolean moveLeft, boolean moveRight,
                       boolean accel, boolean brake, SoundManager soundManager) {
        float baseSpeed = 240f;
        float targetVx = 0f;

        if (moveRight) targetVx += baseSpeed;
        if (moveLeft) targetVx -= baseSpeed * 0.7f;
        if (accel) targetVx += 180f;
        if (brake) targetVx *= 0.35f;

        // Smooth acceleration & braking interpolation
        float lerpFactor = Math.min(1f, dt * (brake ? 10f : 6.5f));
        vx += (targetVx - vx) * lerpFactor;

        if (!grounded) {
            vy += gravity * dt;
            y += vy * dt;

            // Tilt upward while ascending, slightly nose-down while descending
            float desiredTilt = Math.max(-24f, Math.min(18f, vy * 0.032f));
            tiltAngle += (desiredTilt - tiltAngle) * Math.min(1f, dt * 8f);

            // Air trick bonus when high enough and moving forward
            if (!trickAwardedThisJump && y < groundY - wheelRadius * 3.2f && vx > 220f) {
                trickAwardedThisJump = true;
                airTrickBonus += 50;
            }

            if (y >= groundY) {
                y = groundY;
                vy = 0f;
                grounded = true;
                landSquash = 1.0f;
                tiltAngle = 0f;
                if (soundManager != null) {
                    soundManager.playLand();
                }
            }
        } else {
            y = groundY;
            tiltAngle += (0f - tiltAngle) * Math.min(1f, dt * 14f);
        }

        if (landSquash > 0f) {
            landSquash = Math.max(0f, landSquash - dt * 5.5f);
        }

        if (recoveryTimer > 0f) {
            recoveryTimer = Math.max(0f, recoveryTimer - dt);
        }

        float effectiveSpeed = Math.max(120f, baseSpeed + vx);
        wheelAngle += (effectiveSpeed * dt / wheelRadius) * 57.3f;
        pedalAngle += (effectiveSpeed * dt / wheelRadius) * 85f;
    }

    public RectF getHitbox() {
        float bikeWidth = wheelRadius * 3.8f;
        float bikeHeight = wheelRadius * 3.4f;
        float left = x - bikeWidth * 0.45f;
        float top = y - bikeHeight;
        return new RectF(left + 12f, top + 14f, left + bikeWidth - 12f, y - 6f);
    }

    public void draw(Canvas canvas, Paint paint) {
        canvas.save();
        float pivotY = y - wheelRadius;
        canvas.rotate(tiltAngle, x, pivotY);

        float squashScaleY = 1.0f - (landSquash * 0.16f);
        float squashScaleX = 1.0f + (landSquash * 0.12f);
        canvas.scale(squashScaleX, squashScaleY, x, y);

        float rearWheelX = x - wheelRadius * 1.35f;
        float frontWheelX = x + wheelRadius * 1.35f;
        float wheelCenterY = y - wheelRadius;

        // Ground contact shadow when near ground
        float heightAboveGround = Math.max(0f, y - wheelCenterY - wheelRadius);
        float shadowAlpha = Math.max(30f, 120f - heightAboveGround * 0.4f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb((int) shadowAlpha, 15, 23, 42));
        canvas.drawOval(rearWheelX - wheelRadius * 0.8f, y - 4f, frontWheelX + wheelRadius * 0.8f, y + 6f, paint);

        // Wheels
        drawWheel(canvas, paint, rearWheelX, wheelCenterY, wheelRadius, wheelAngle);
        drawWheel(canvas, paint, frontWheelX, wheelCenterY, wheelRadius, wheelAngle);

        // Bicycle frame (vibrant red-orange)
        float crankX = x - wheelRadius * 0.25f;
        float crankY = wheelCenterY - wheelRadius * 0.1f;
        float seatPostTopX = x - wheelRadius * 0.65f;
        float seatPostTopY = wheelCenterY - wheelRadius * 1.45f;
        float headTubeTopX = x + wheelRadius * 0.95f;
        float headTubeTopY = wheelCenterY - wheelRadius * 1.35f;

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(6f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(Color.parseColor("#EF4444"));
        // Chainstay & seatstay
        canvas.drawLine(rearWheelX, wheelCenterY, crankX, crankY, paint);
        canvas.drawLine(rearWheelX, wheelCenterY, seatPostTopX, seatPostTopY, paint);
        // Seat tube, top tube, down tube
        canvas.drawLine(crankX, crankY, seatPostTopX, seatPostTopY, paint);
        canvas.drawLine(seatPostTopX, seatPostTopY, headTubeTopX, headTubeTopY, paint);
        canvas.drawLine(crankX, crankY, headTubeTopX, headTubeTopY, paint);
        // Front fork & handlebar
        paint.setColor(Color.parseColor("#1E293B"));
        canvas.drawLine(headTubeTopX, headTubeTopY, frontWheelX, wheelCenterY, paint);
        canvas.drawLine(headTubeTopX, headTubeTopY, headTubeTopX + wheelRadius * 0.25f, headTubeTopY - wheelRadius * 0.35f, paint);

        // Saddle seat
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#0F172A"));
        canvas.drawRoundRect(seatPostTopX - 16f, seatPostTopY - 8f, seatPostTopX + 18f, seatPostTopY + 2f, 5f, 5f, paint);

        // Rotating pedals & crank arm
        double pRad = Math.toRadians(pedalAngle);
        float pedalX = crankX + (float) Math.cos(pRad) * (wheelRadius * 0.45f);
        float pedalY = crankY + (float) Math.sin(pRad) * (wheelRadius * 0.45f);
        paint.setStrokeWidth(4f);
        paint.setColor(Color.parseColor("#CBD5E1"));
        canvas.drawLine(crankX, crankY, pedalX, pedalY, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#FACC15"));
        canvas.drawRect(pedalX - 7f, pedalY - 3f, pedalX + 7f, pedalY + 3f, paint);

        // Cyclist Rider (animated torso & helmet)
        float bob = (float) Math.sin(Math.toRadians(pedalAngle * 0.5f)) * 3.5f;
        float hipX = seatPostTopX + 2f;
        float hipY = seatPostTopY - 4f + bob;
        float shoulderX = headTubeTopX - 4f;
        float shoulderY = headTubeTopY - wheelRadius * 0.85f + bob;

        // Rider leg to pedal
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(7f);
        paint.setColor(Color.parseColor("#1D4ED8"));
        canvas.drawLine(hipX, hipY, pedalX, pedalY, paint);

        // Rider torso jacket
        paint.setStrokeWidth(11f);
        paint.setColor(Color.parseColor("#0EA5E9"));
        canvas.drawLine(hipX, hipY, shoulderX, shoulderY, paint);

        // Rider arm to handlebar
        paint.setStrokeWidth(6f);
        paint.setColor(Color.parseColor("#FDBA74"));
        canvas.drawLine(shoulderX, shoulderY, headTubeTopX + wheelRadius * 0.15f, headTubeTopY - wheelRadius * 0.25f, paint);

        // Rider head & colorful helmet
        float headX = shoulderX + 5f;
        float headY = shoulderY - wheelRadius * 0.55f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#FDBA74"));
        canvas.drawCircle(headX, headY, wheelRadius * 0.36f, paint);

        paint.setColor(Color.parseColor("#F97316"));
        canvas.drawArc(
                headX - wheelRadius * 0.4f,
                headY - wheelRadius * 0.44f,
                headX + wheelRadius * 0.42f,
                headY + wheelRadius * 0.12f,
                180f, 180f, true, paint
        );

        canvas.restore();
    }

    private void drawWheel(Canvas canvas, Paint paint, float cx, float cy, float r, float angleDeg) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5.5f);
        paint.setColor(Color.parseColor("#0F172A"));
        canvas.drawCircle(cx, cy, r, paint);

        paint.setStrokeWidth(2f);
        paint.setColor(Color.parseColor("#E2E8F0"));
        for (int i = 0; i < 6; i++) {
            double rad = Math.toRadians(angleDeg + i * 60.0);
            float sx = cx + (float) Math.cos(rad) * (r * 0.85f);
            float sy = cy + (float) Math.sin(rad) * (r * 0.85f);
            canvas.drawLine(cx, cy, sx, sy, paint);
        }

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#FACC15"));
        canvas.drawCircle(cx, cy, r * 0.22f, paint);
    }
}
