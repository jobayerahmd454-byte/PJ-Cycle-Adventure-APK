package com.pj.cycleadventure;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

public class Coin {
    public float x;
    public float y;
    public float radius;
    public boolean collected = false;

    public Coin(float x, float y, float radius) {
        this.x = x;
        this.y = y;
        this.radius = radius;
    }

    public RectF getHitbox() {
        return new RectF(x - radius, y - radius, x + radius, y + radius);
    }

    public void draw(Canvas canvas, Paint paint, float animPhase) {
        if (collected) return;
        float bobY = y + (float) Math.sin(animPhase) * 6f;
        float scaleX = Math.max(0.35f, Math.abs((float) Math.cos(animPhase * 0.7f)));

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#F59E0B"));
        canvas.drawOval(
                x - radius * scaleX,
                bobY - radius,
                x + radius * scaleX,
                bobY + radius,
                paint
        );

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3f);
        paint.setColor(Color.parseColor("#FEF08A"));
        canvas.drawOval(
                x - radius * scaleX * 0.72f,
                bobY - radius * 0.72f,
                x + radius * scaleX * 0.72f,
                bobY + radius * 0.72f,
                paint
        );
    }
}
