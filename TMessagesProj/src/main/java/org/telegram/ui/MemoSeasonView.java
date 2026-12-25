package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

import org.telegram.messenger.MemoSeason;
import org.telegram.messenger.R;

import java.util.Random;

/** Seasonal decoration on top of the bottom menu or the message input, and a few small things falling from the top of the screen. */
public class MemoSeasonView extends View {

    private static final int COUNT = 10;

    /** The rounded panel to decorate. */
    public interface Anchor {
        /** Puts the panel bounds, in the coordinates of this view, into out; returns its opacity. */
        float bounds(View view, RectF out);
    }

    private final Anchor anchor;
    /** How much the decoration is squeezed vertically, and how far it is lifted. */
    private final float heightScale;
    private final float lift;
    private final RectF pill = new RectF();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF rect = new RectF();
    private final Random random = new Random();

    private int season = -1;
    private Bitmap decoration;
    private Bitmap[] particles;

    private final float[] x = new float[COUNT];
    private final float[] y = new float[COUNT];
    private final float[] speed = new float[COUNT];
    private final float[] size = new float[COUNT];
    private final float[] phase = new float[COUNT];
    private final float[] spin = new float[COUNT];
    private boolean placed;
    private long lastTime;

    public MemoSeasonView(Context context, Anchor anchor, float heightScale, float lift) {
        super(context);
        this.anchor = anchor;
        this.heightScale = heightScale;
        this.lift = lift;
    }

    private Bitmap load(int id) {
        return BitmapFactory.decodeResource(getResources(), id);
    }

    private void checkSeason() {
        int current = MemoSeason.index();
        if (current == season) {
            return;
        }
        season = current;
        int[][] ids = {
                {R.drawable.memo_season_winter, R.drawable.memo_particle_winter_0},
                {R.drawable.memo_season_spring, R.drawable.memo_particle_spring_0, R.drawable.memo_particle_spring_1},
                {R.drawable.memo_season_summer, R.drawable.memo_particle_summer_0, R.drawable.memo_particle_summer_1},
                {R.drawable.memo_season_autumn, R.drawable.memo_particle_autumn_0, R.drawable.memo_particle_autumn_1}
        };
        decoration = load(ids[season][0]);
        particles = new Bitmap[ids[season].length - 1];
        for (int i = 0; i < particles.length; i++) {
            particles[i] = load(ids[season][i + 1]);
        }
    }

    private void reset(int i, float top) {
        x[i] = random.nextFloat() * getWidth();
        y[i] = top;
        speed[i] = dp(45 + random.nextInt(35));
        size[i] = dp(10 + random.nextInt(5));
        phase[i] = random.nextFloat() * 6.28f;
        spin[i] = random.nextFloat() * 60 - 30;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (getWidth() == 0) {
            return;
        }
        checkSeason();

        // the decoration image is drawn for a 561px wide panel, with 12px sides and 45px above it
        pill.setEmpty();
        float alpha = anchor.bounds(this, pill);
        if (alpha > 0 && !pill.isEmpty()) {
            float k = pill.width() / 561f;
            float ky = k * heightScale;
            float top = pill.top - lift;
            rect.set(pill.left - 12 * k, top - 45 * ky, pill.right + 12 * k, top + 40 * ky);
            paint.setAlpha((int) (255 * Math.min(1f, alpha)));
            canvas.drawBitmap(decoration, null, rect, paint);
        }

        long now = SystemClock.elapsedRealtime();
        float dt = Math.min(50, now - lastTime) / 1000f;
        lastTime = now;
        if (!placed) {
            placed = true;
            for (int i = 0; i < COUNT; i++) {
                // all start above the screen, at different distances, so they arrive one by one
                reset(i, -random.nextFloat() * getHeight() * 0.6f);
            }
        }
        for (int i = 0; i < COUNT; i++) {
            y[i] += speed[i] * dt;
            phase[i] += dt * 1.5f;
            if (y[i] > getHeight() + size[i]) {
                reset(i, -size[i]);
            }
            Bitmap bitmap = particles[i % particles.length];
            float w = size[i];
            float h = w * bitmap.getHeight() / bitmap.getWidth();
            float px = x[i] + (float) Math.sin(phase[i]) * dp(8);
            canvas.save();
            canvas.rotate((float) Math.sin(phase[i] * 0.7f) * spin[i], px, y[i]);
            rect.set(px - w / 2, y[i] - h / 2, px + w / 2, y[i] + h / 2);
            paint.setAlpha(255);
            if (y[i] > -h) {
                canvas.drawBitmap(bitmap, null, rect, paint);
            }
            canvas.restore();
        }
        postInvalidateOnAnimation();
    }
}
