/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.misc;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BatchParticlesDrawHelper;

import java.util.ArrayList;

public class CGSnowflakesEffect {

    private static final long FRAME_INTERVAL_MS = 33;
    private static final long SAME_FRAME_MS = 4;
    private static final long MAX_STEP_MS = 50;
    private static final float SPAWN_FRAME_MS = 1000f / 60f;

    private static final int TEXTURE_SIZE_DP = 10;
    private static Bitmap batchBitmap;
    private static Bitmap simpleBitmap;

    private final BatchParticlesDrawHelper.BatchParticlesBuffer batchParticlesBuffer;
    private final Paint batchParticlesPaint;

    private final Paint particlePaint;
    private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF bitmapRect = new RectF();

    private int colorKey = Theme.key_actionBarDefaultTitle;
    private int forcedColor;
    private int color;

    private final int viewType;
    private final int maxCount;
    private final int spawnPerFrame;

    private final ArrayList<Particle> particles = new ArrayList<>();
    private final ArrayList<Particle> freeParticles = new ArrayList<>();

    private long lastAnimationTime;
    private float spawnProgress;

    private View invalidateTarget;
    private boolean invalidateScheduled;
    private long invalidateScheduledTime;
    private final Runnable invalidateRunnable = () -> {
        invalidateScheduled = false;
        if (invalidateTarget != null) {
            invalidateTarget.invalidate();
        }
    };

    private static class Particle {
        float x;
        float y;
        float vx;
        float vy;
        float velocity;
        float alpha;
        float lifeTime;
        float currentTime;
        float scale;
        int type;
    }

    public CGSnowflakesEffect(int viewType) {
        this.viewType = viewType;
        this.maxCount = viewType == 0 ? 100 : 300;
        this.spawnPerFrame = viewType == 0 ? 1 : 10;

        particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        particlePaint.setStrokeWidth(dp(1.5f));
        particlePaint.setStrokeCap(Paint.Cap.ROUND);
        particlePaint.setStyle(Paint.Style.STROKE);

        if (BatchParticlesDrawHelper.isAvailable()) {
            if (batchBitmap == null) {
                batchBitmap = createParticlesBitmap(true);
            }
            batchParticlesBuffer = new BatchParticlesDrawHelper.BatchParticlesBuffer(maxCount);
            batchParticlesPaint = BatchParticlesDrawHelper.createBatchParticlesPaint(batchBitmap);
        } else {
            batchParticlesBuffer = null;
            batchParticlesPaint = null;
        }

        updateColors();

        for (int a = 0; a < 20; a++) {
            freeParticles.add(new Particle());
        }
    }

    public void setForcedColor(int forcedColor) {
        this.forcedColor = forcedColor;
        updateColors();
    }

    public void setColorKey(int key) {
        colorKey = key;
        updateColors();
    }

    public void updateColors() {
        final int color = forcedColor != 0 ? forcedColor : Theme.getColor(colorKey) & 0xffe6e6e6;
        if (this.color != color) {
            this.color = color;
            particlePaint.setColor(color);
            bitmapPaint.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
        }
    }

    public void onDraw(View parent, Canvas canvas) {
        if (parent == null || canvas == null) {
            return;
        }
        updateColors();

        final long now = System.currentTimeMillis();
        if (lastAnimationTime != 0 && now - lastAnimationTime < SAME_FRAME_MS) {
            drawParticles(canvas);
            return;
        }
        final long dt = lastAnimationTime == 0 ? 0 : Math.min(MAX_STEP_MS, now - lastAnimationTime);
        updateParticles(dt);
        spawnParticles(parent, lastAnimationTime == 0 ? SPAWN_FRAME_MS : dt);
        lastAnimationTime = now;

        drawParticles(canvas);
        scheduleInvalidate(parent, now);
    }

    private void drawParticles(Canvas canvas) {
        final int count = Math.min(maxCount, particles.size());
        if (count == 0) {
            return;
        }
        final int texSize = dp(TEXTURE_SIZE_DP);
        if (batchParticlesBuffer != null) {
            for (int a = 0; a < count; a++) {
                final Particle particle = particles.get(a);
                final float h = particle.type == 0 ? (texSize / 2f) : (texSize / 2f * particle.scale);
                final float tx = particle.type == 0 ? texSize : 0;
                final int alpha = Math.max(0, Math.min(255, (int) (255f * particle.alpha)));

                batchParticlesBuffer.setParticleColor(a, ColorUtils.setAlphaComponent(color, alpha));
                batchParticlesBuffer.setParticleVertexCords(a, particle.x - h, particle.y - h, particle.x + h, particle.y + h);
                batchParticlesBuffer.setParticleTextureCords(a, tx, 0, tx + texSize, texSize);
            }
            BatchParticlesDrawHelper.draw(canvas, batchParticlesBuffer, count, batchParticlesPaint);
        } else {
            if (simpleBitmap == null) {
                simpleBitmap = createParticlesBitmap(false);
            }
            for (int a = 0; a < count; a++) {
                final Particle particle = particles.get(a);
                final int alpha = Math.max(0, Math.min(255, (int) (255f * particle.alpha)));
                if (particle.type == 0) {
                    particlePaint.setAlpha(alpha);
                    canvas.drawPoint(particle.x, particle.y, particlePaint);
                } else {
                    final float h = texSize / 2f * particle.scale;
                    bitmapRect.set(particle.x - h, particle.y - h, particle.x + h, particle.y + h);
                    bitmapPaint.setAlpha(alpha);
                    canvas.drawBitmap(simpleBitmap, null, bitmapRect, bitmapPaint);
                }
            }
        }
    }

    private void updateParticles(long dt) {
        int count = particles.size();
        for (int a = 0; a < count; a++) {
            final Particle particle = particles.get(a);
            if (particle.currentTime >= particle.lifeTime) {
                if (freeParticles.size() < 40) {
                    freeParticles.add(particle);
                }
                count--;
                particles.set(a, particles.get(count));
                particles.remove(count);
                a--;
                continue;
            }
            if (particle.currentTime < 200.0f) {
                particle.alpha = AndroidUtilities.accelerateInterpolator.getInterpolation(particle.currentTime / 200.0f);
            } else if (viewType == 0) {
                particle.alpha = 1.0f - AndroidUtilities.decelerateInterpolator.getInterpolation((particle.currentTime - 200.0f) / (particle.lifeTime - 200.0f));
            } else if (particle.lifeTime - particle.currentTime < 2000) {
                particle.alpha = AndroidUtilities.decelerateInterpolator.getInterpolation((particle.lifeTime - particle.currentTime) / 2000);
            }
            particle.x += particle.vx * particle.velocity * dt / 500.0f;
            particle.y += particle.vy * particle.velocity * dt / 500.0f;
            particle.currentTime += dt;
        }
    }

    private void spawnParticles(View parent, float dt) {
        spawnProgress += spawnPerFrame * dt / SPAWN_FRAME_MS;
        final int tries = (int) spawnProgress;
        spawnProgress -= tries;

        final int width = parent.getMeasuredWidth();
        final int height = parent.getMeasuredHeight();
        for (int i = 0; i < tries && particles.size() < maxCount; i++) {
            if (Utilities.random.nextFloat() <= 0.7f) {
                continue;
            }
            final int statusBarHeight = AndroidUtilities.statusBarHeight;
            final float cx = Utilities.random.nextFloat() * width;
            final float cy;
            if (viewType == 0) {
                cy = statusBarHeight + Utilities.random.nextFloat() * (height - dp(20) - statusBarHeight);
            } else {
                cy = Utilities.random.nextFloat() * height;
            }

            final int angle = Utilities.random.nextInt(40) - 20 + 90;

            final Particle particle = freeParticles.isEmpty() ? new Particle() : freeParticles.remove(freeParticles.size() - 1);
            particle.x = cx;
            particle.y = cy;
            particle.vx = (float) Math.cos(Math.PI / 180.0 * angle);
            particle.vy = (float) Math.sin(Math.PI / 180.0 * angle);
            particle.alpha = 0.0f;
            particle.currentTime = 0;
            particle.scale = Utilities.random.nextFloat() * 1.2f;
            particle.type = Utilities.random.nextInt(2);
            if (viewType == 0) {
                particle.lifeTime = 2000 + Utilities.random.nextInt(100);
            } else {
                particle.lifeTime = 3000 + Utilities.random.nextInt(2000);
            }
            particle.velocity = 20.0f + Utilities.random.nextFloat() * 4.0f;
            particles.add(particle);
        }
    }

    private void scheduleInvalidate(View parent, long now) {
        if (invalidateTarget != parent) {
            if (invalidateTarget != null) {
                invalidateTarget.removeCallbacks(invalidateRunnable);
            }
            invalidateTarget = parent;
            invalidateScheduled = false;
        }
        if (invalidateScheduled && now - invalidateScheduledTime < FRAME_INTERVAL_MS * 3) {
            return;
        }
        invalidateScheduled = true;
        invalidateScheduledTime = now;
        parent.postOnAnimationDelayed(invalidateRunnable, FRAME_INTERVAL_MS);
    }

    private static Bitmap createParticlesBitmap(boolean useFull) {
        final Paint particleThinPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        particleThinPaint.setStrokeWidth(dp(0.5f));
        particleThinPaint.setStrokeCap(Paint.Cap.ROUND);
        particleThinPaint.setStyle(Paint.Style.STROKE);
        particleThinPaint.setColor(0xFFFFFFFF);

        final Bitmap particleBitmap = Bitmap.createBitmap(useFull ? dp(TEXTURE_SIZE_DP * 2) : dp(TEXTURE_SIZE_DP), dp(TEXTURE_SIZE_DP), Bitmap.Config.ARGB_8888);
        final Canvas bitmapCanvas = new Canvas(particleBitmap);
        final float px = dpf2(2.0f) * 2;
        final float px1 = -dpf2(0.57f) * 2;
        final float py1 = dpf2(1.55f) * 2;
        final float x = dp(TEXTURE_SIZE_DP / 2f);
        final float y = dp(TEXTURE_SIZE_DP / 2f);
        final float angleDiff = (float) (Math.PI / 180 * 60);

        float angle = (float) -Math.PI / 2;
        for (int a = 0; a < 6; a++) {
            float x1 = (float) Math.cos(angle) * px;
            float y1 = (float) Math.sin(angle) * px;
            final float cx = x1 * 0.66f;
            final float cy = y1 * 0.66f;
            bitmapCanvas.drawLine(x, y, x + x1, y + y1, particleThinPaint);

            final float angle2 = (float) (angle - Math.PI / 2);
            x1 = (float) (Math.cos(angle2) * px1 - Math.sin(angle2) * py1);
            y1 = (float) (Math.sin(angle2) * px1 + Math.cos(angle2) * py1);
            bitmapCanvas.drawLine(x + cx, y + cy, x + x1, y + y1, particleThinPaint);

            x1 = (float) (-Math.cos(angle2) * px1 - Math.sin(angle2) * py1);
            y1 = (float) (-Math.sin(angle2) * px1 + Math.cos(angle2) * py1);
            bitmapCanvas.drawLine(x + cx, y + cy, x + x1, y + y1, particleThinPaint);

            angle += angleDiff;
        }

        if (useFull) {
            final Paint particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            particlePaint.setStrokeWidth(dp(1.5f));
            particlePaint.setStrokeCap(Paint.Cap.ROUND);
            particlePaint.setStyle(Paint.Style.STROKE);
            particlePaint.setColor(0xFFFFFFFF);
            bitmapCanvas.drawPoint(dp(TEXTURE_SIZE_DP * 1.5f), dp(TEXTURE_SIZE_DP / 2f), particlePaint);
        }

        return particleBitmap;
    }
}
