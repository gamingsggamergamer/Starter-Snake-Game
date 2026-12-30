package com.snake.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Random;

public class GameView extends View {
    private static final int COLS = 20, ROWS = 26;
    private static final int READY = 0, PLAYING = 1, PAUSED = 2, OVER = 3;
    private final ArrayList<int[]> snake = new ArrayList<>();
    private final ArrayDeque<int[]> pendingDirs = new ArrayDeque<>();
    private int dx = 1, dy = 0, foodX, foodY, score, best, state = READY, delay;
    private final Random rnd = new Random();
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SharedPreferences prefs;
    private float cell, ox, oy, downX, downY;
    private final RectF r = new RectF(), pauseBtn = new RectF();
    private boolean swiped, moved;

    private final Runnable tick = new Runnable() { public void run() {
        if (state != PLAYING) return;
        step(); invalidate(); h.postDelayed(this, delay);
    }};

    public GameView(Context c) {
        super(c);
        prefs = c.getSharedPreferences("snake", Context.MODE_PRIVATE);
        best = prefs.getInt("best", 0);
        reset();
    }

    private void reset() {
        snake.clear(); pendingDirs.clear();
        int cx = COLS / 2, cy = ROWS / 2;
        for (int i = 0; i < 4; i++) snake.add(new int[]{cx - i, cy});
        dx = 1; dy = 0; score = 0; delay = 160;
        placeFood();
    }

    private void placeFood() {
        while (true) {
            int x = rnd.nextInt(COLS), y = rnd.nextInt(ROWS);
            boolean hit = false;
            for (int[] s : snake) if (s[0] == x && s[1] == y) { hit = true; break; }
            if (!hit) { foodX = x; foodY = y; return; }
        }
    }

    private void step() {
        if (!pendingDirs.isEmpty()) { int[] d = pendingDirs.poll(); dx = d[0]; dy = d[1]; }
        int[] head = snake.get(0);
        int nx = (head[0] + dx + COLS) % COLS, ny = (head[1] + dy + ROWS) % ROWS; // wrap walls
        boolean eat = nx == foodX && ny == foodY;
        int limit = eat ? snake.size() : snake.size() - 1;
        for (int i = 0; i < limit; i++) {
            int[] s = snake.get(i);
            if (s[0] == nx && s[1] == ny) { gameOver(); return; }
        }
        snake.add(0, new int[]{nx, ny});
        if (eat) {
            score++;
            if (delay > 70) delay -= 4;
            if (snake.size() >= COLS * ROWS) { gameOver(); return; }
            placeFood();
        } else snake.remove(snake.size() - 1);
    }

    private void gameOver() {
        state = OVER;
        if (score > best) { best = score; prefs.edit().putInt("best", best).apply(); }
        try { Vibrator v = (Vibrator) getContext().getSystemService(Context.VIBRATOR_SERVICE); if (v != null) v.vibrate(200); } catch (Exception ignored) {}
        invalidate();
    }

    private void start() { state = PLAYING; h.removeCallbacks(tick); h.postDelayed(tick, delay); invalidate(); }
    public void pauseGame() { if (state == PLAYING) { state = PAUSED; h.removeCallbacks(tick); invalidate(); } }

    private void queueDir(int ndx, int ndy) {
        int[] last = pendingDirs.isEmpty() ? new int[]{dx, dy} : pendingDirs.peekLast();
        if ((ndx == -last[0] && ndy == -last[1]) || (ndx == last[0] && ndy == last[1])) return;
        if (pendingDirs.size() < 3) pendingDirs.add(new int[]{ndx, ndy});
    }

    @Override protected void onSizeChanged(int w, int hh, int ow, int oh) {
        float top = hh * 0.11f, bottom = hh * 0.04f;
        cell = Math.min(w * 0.94f / COLS, (hh - top - bottom) / ROWS);
        ox = (w - cell * COLS) / 2f; oy = top + (hh - top - bottom - cell * ROWS) / 2f;
        float s = hh * 0.055f;
        pauseBtn.set(w - s - w * 0.04f, top / 2f - s / 2f, w - w * 0.04f, top / 2f + s / 2f);
    }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), hh = getHeight();
        c.drawColor(0xFF0B0F0D);
        // header
        p.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        p.setColor(0xFFE5E7EB); p.setTextSize(hh * 0.035f); p.setTextAlign(Paint.Align.LEFT);
        float ty = hh * 0.055f + p.getTextSize() * 0.35f;
        c.drawText("Score " + score, w * 0.05f, ty, p);
        p.setColor(0xFF9CA3AF); p.setTextSize(hh * 0.025f); p.setTextAlign(Paint.Align.CENTER);
        c.drawText("Best " + best, w * 0.55f, ty, p);
        // pause button
        if (state == PLAYING || state == PAUSED) {
            p.setColor(0xFF1F2937); c.drawRoundRect(pauseBtn, 16, 16, p);
            p.setColor(0xFFE5E7EB);
            float bw = pauseBtn.width(), bx = pauseBtn.left, by = pauseBtn.top;
            if (state == PLAYING) {
                c.drawRect(bx + bw * 0.32f, by + bw * 0.28f, bx + bw * 0.44f, by + bw * 0.72f, p);
                c.drawRect(bx + bw * 0.56f, by + bw * 0.28f, bx + bw * 0.68f, by + bw * 0.72f, p);
            } else {
                android.graphics.Path tri = new android.graphics.Path();
                tri.moveTo(bx + bw * 0.36f, by + bw * 0.26f); tri.lineTo(bx + bw * 0.74f, by + bw * 0.5f);
                tri.lineTo(bx + bw * 0.36f, by + bw * 0.74f); tri.close(); c.drawPath(tri, p);
            }
        }
        // board
        p.setColor(0xFF111A15);
        r.set(ox, oy, ox + cell * COLS, oy + cell * ROWS); c.drawRoundRect(r, 18, 18, p);
        p.setColor(0xFF15211B);
        for (int x = 0; x < COLS; x++) for (int y = 0; y < ROWS; y++)
            if ((x + y) % 2 == 0) c.drawRect(ox + x * cell, oy + y * cell, ox + (x + 1) * cell, oy + (y + 1) * cell, p);
        // food
        p.setColor(0xFFF87171);
        c.drawCircle(ox + (foodX + 0.5f) * cell, oy + (foodY + 0.5f) * cell, cell * 0.38f, p);
        // snake
        float pad = cell * 0.08f;
        for (int i = snake.size() - 1; i >= 0; i--) {
            int[] s = snake.get(i);
            float t = snake.size() > 1 ? (float) i / (snake.size() - 1) : 0;
            int g = (int) (222 - 90 * t);
            p.setColor(0xFF000000 | (74 - (int)(30 * t)) << 16 | g << 8 | (128 - (int)(50 * t)));
            r.set(ox + s[0] * cell + pad, oy + s[1] * cell + pad, ox + (s[0] + 1) * cell - pad, oy + (s[1] + 1) * cell - pad);
            c.drawRoundRect(r, cell * 0.3f, cell * 0.3f, p);
        }
        // eyes
        int[] hd = snake.get(0);
        float hx = ox + (hd[0] + 0.5f) * cell, hy = oy + (hd[1] + 0.5f) * cell, e = cell * 0.2f;
        p.setColor(0xFF0B0F0D);
        float px = -dy * e, py = dx * e, fx = dx * e * 0.8f, fy = dy * e * 0.8f;
        c.drawCircle(hx + px + fx, hy + py + fy, cell * 0.09f, p);
        c.drawCircle(hx - px + fx, hy - py + fy, cell * 0.09f, p);
        // overlays
        if (state != PLAYING) {
            p.setColor(0xB0000000); c.drawRect(0, 0, w, hh, p);
            p.setTextAlign(Paint.Align.CENTER); p.setColor(0xFFFFFFFF);
            String title = state == READY ? "SNAKE" : state == PAUSED ? "Paused" : "Game Over";
            String sub = state == READY ? "Swipe to steer. Tap to start." : state == PAUSED ? "Tap to resume" : "Score " + score + "   Best " + best;
            p.setTextSize(hh * 0.065f); c.drawText(title, w / 2f, hh * 0.44f, p);
            p.setTypeface(Typeface.DEFAULT); p.setTextSize(hh * 0.026f); p.setColor(0xFFD1D5DB);
            c.drawText(sub, w / 2f, hh * 0.51f, p);
            if (state == OVER) { p.setColor(0xFF4ADE80); c.drawText("Tap to play again", w / 2f, hh * 0.57f, p); }
        }
    }

    @Override public boolean onTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getX(); downY = ev.getY(); swiped = false; moved = false; return true;
            case MotionEvent.ACTION_MOVE: {
                if (state != PLAYING || swiped) return true;
                float ddx = ev.getX() - downX, ddy = ev.getY() - downY, th = cell * 0.9f;
                if (Math.abs(ddx) > th || Math.abs(ddy) > th) {
                    if (Math.abs(ddx) > Math.abs(ddy)) queueDir(ddx > 0 ? 1 : -1, 0);
                    else queueDir(0, ddy > 0 ? 1 : -1);
                    downX = ev.getX(); downY = ev.getY(); moved = true; // allow chained swipes
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                float mx = Math.abs(ev.getX() - downX), my = Math.abs(ev.getY() - downY);
                boolean tap = !moved && mx < cell * 0.7f && my < cell * 0.7f;
                if (!tap) return true;
                RectF hit = new RectF(pauseBtn); hit.inset(-30, -30);
                if (state == PLAYING && hit.contains(ev.getX(), ev.getY())) pauseGame();
                else if (state == READY || state == PAUSED) start();
                else if (state == OVER) { reset(); start(); }
                return true;
            }
        }
        return super.onTouchEvent(ev);
    }
}
