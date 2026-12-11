package com.pj.cycleadventure;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

public class Obstacle {
    public enum Type {
        ROCK,
        BARRIER,
        BUMP,
        GAP,
        PLANT_POT
    }

    public final Type type;
    public float x;
    public float width;
    public float height;
    public boolean passed = false;

    public Obstacle(Type type, float x, float width, float height) {
        this.type = type;
        this.x = x;
        this.width = width;
        this.height = height;
    }

    public RectF getHitbox(float groundY) {
        if (type == Type.GAP) {
            return new RectF(x + width * 0.2f, groundY - 4f, x + width * 0.8f, groundY + 40f);
        }
        float insetX = width * 0.14f;
        float insetY = height * 0.12f;
        return new RectF(x + insetX, groundY - height + insetY, x + width - insetX, groundY);
    }

    public void draw(Canvas canvas, float groundY, Paint paint) {
        switch (type) {
            case ROCK:
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.parseColor("#64748B"));
                RectF rock = new RectF(x, groundY - height, x + width, groundY);
                canvas.drawRoundRect(rock, height * 0.45f, height * 0.45f, paint);
                paint.setColor(Color.parseColor("#94A3B8"));
                canvas.drawCircle(x + width * 0.35f, groundY - height * 0.68f, height * 0.18f, paint);
                break;

            case BARRIER:
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.parseColor("#B45309"));
                canvas.drawRect(x + width * 0.15f, groundY - height, x + width * 0.28f, groundY, paint);
                canvas.drawRect(x + width * 0.72f, groundY - height, x + width * 0.85f, groundY, paint);
                RectF plank = new RectF(x, groundY - height * 0.85f, x + width, groundY - height * 0.55f);
                paint.setColor(Color.parseColor("#F59E0B"));
                canvas.drawRoundRect(plank, 8f, 8f, paint);
                paint.setColor(Color.parseColor("#DC2626"));
                canvas.drawRect(x + width * 0.25f, groundY - height * 0.85f, x + width * 0.42f, groundY - height * 0.55f, paint);
                canvas.drawRect(x + width * 0.62f, groundY - height * 0.85f, x + width * 0.78f, groundY - height * 0.55f, paint);
                break;

            case BUMP:
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.parseColor("#F97316"));
                RectF bump = new RectF(x, groundY - height, x + width, groundY + 8f);
                canvas.drawArc(bump, 180f, 180f, true, paint);
                break;

            case GAP:
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.parseColor("#0284C7"));
                canvas.drawRect(x, groundY - 2f, x + width, groundY + 120f, paint);
                paint.setColor(Color.parseColor("#38BDF8"));
                canvas.drawLine(x + 8f, groundY + 16f, x + width - 8f, groundY + 16f, paint);
                break;

            case PLANT_POT:
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.parseColor("#C2410C"));
                canvas.drawRect(x + width * 0.2f, groundY - height * 0.45f, x + width * 0.8f, groundY, paint);
                paint.setColor(Color.parseColor("#16A34A"));
                canvas.drawCircle(x + width * 0.5f, groundY - height * 0.68f, height * 0.34f, paint);
                paint.setColor(Color.parseColor("#F43F5E"));
                canvas.drawCircle(x + width * 0.35f, groundY - height * 0.72f, height * 0.1f, paint);
                canvas.drawCircle(x + width * 0.65f, groundY - height * 0.65f, height * 0.1f, paint);
                break;
        }
    }
}
