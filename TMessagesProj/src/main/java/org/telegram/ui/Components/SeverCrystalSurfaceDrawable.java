/*
 * Sever Client is based on the Telegram Android source code.
 * This file is licensed under the GNU GPL v. 2 or later.
 * Copyright Sever Development, 2026.
 */
package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.LiteMode;
import org.telegram.messenger.SharedConfig;

/** A lightweight GPU-friendly crystal glass surface for Sever-owned UI. */
public final class SeverCrystalSurfaceDrawable extends Drawable {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint reflectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint facetPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path clipPath = new Path();
    private final Path facetPath = new Path();
    private final float radius;
    private int drawableAlpha = 255;
    private boolean pressed;
    private Shader fillShader;
    private Shader reflectionShader;
    private Shader facetShader;
    private Shader rimShader;

    public SeverCrystalSurfaceDrawable(float radiusPx) {
        radius = radiusPx;
        fillPaint.setStyle(Paint.Style.FILL);
        reflectionPaint.setStyle(Paint.Style.FILL);
        facetPaint.setStyle(Paint.Style.FILL);
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(SeverCrystalPalette.SURFACE_RIM_WIDTH_PX);
        pressPaint.setColor(0x18DCEEFF);
        pressPaint.setStyle(Paint.Style.FILL);
    }

    public void setPressed(boolean pressed) {
        if (this.pressed != pressed) {
            this.pressed = pressed;
            invalidateSelf();
        }
    }

    @Override
    protected void onBoundsChange(@NonNull Rect bounds) {
        super.onBoundsChange(bounds);
        rect.set(bounds);
        rect.inset(0.5f, 0.5f);
        clipPath.reset();
        clipPath.addRoundRect(rect, radius, radius, Path.Direction.CW);
        fillShader = new LinearGradient(rect.left, rect.top, rect.left, rect.bottom,
                new int[]{SeverCrystalPalette.withAlpha(SeverCrystalPalette.GRAPHITE_800, 0xD3),
                        SeverCrystalPalette.withAlpha(SeverCrystalPalette.GRAPHITE_900, 0xCB),
                        SeverCrystalPalette.withAlpha(SeverCrystalPalette.GRAPHITE_950, 0xD2)},
                new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP);
        reflectionShader = new LinearGradient(rect.left, rect.top, rect.left, rect.top + rect.height() * 0.72f,
                new int[]{0x36EDF7FF, 0x12B9D7F7, 0x00B9D7F7},
                new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP);
        facetPath.reset();
        facetPath.moveTo(rect.left, rect.top);
        facetPath.lineTo(rect.left + rect.width() * 0.38f, rect.top);
        facetPath.lineTo(rect.left + rect.width() * 0.69f, rect.top + rect.height() * 0.32f);
        facetPath.lineTo(rect.left + rect.width() * 0.39f, rect.top + rect.height() * 0.25f);
        facetPath.close();
        facetShader = new LinearGradient(rect.left, rect.top, rect.left + rect.width() * 0.68f, rect.top + rect.height() * 0.42f,
                new int[]{0x26FFFFFF, 0x0CDEEEFF, 0x00FFFFFF},
                new float[]{0f, 0.56f, 1f}, Shader.TileMode.CLAMP);
        rimShader = new LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
                new int[]{SeverCrystalPalette.withAlpha(SeverCrystalPalette.ICE_300, 0x8A),
                        SeverCrystalPalette.withAlpha(SeverCrystalPalette.ICE_500, 0x36),
                        SeverCrystalPalette.withAlpha(SeverCrystalPalette.SILVER_100, 0x44)},
                new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP);
        fillPaint.setShader(fillShader);
        reflectionPaint.setShader(reflectionShader);
        facetPaint.setShader(facetShader);
        rimPaint.setShader(rimShader);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (rect.isEmpty()) {
            return;
        }
        canvas.save();
        canvas.clipPath(clipPath);
        fillPaint.setAlpha(drawableAlpha);
        pressPaint.setAlpha(pressed ? Math.round(0x24 * drawableAlpha / 255f) : 0);
        canvas.drawRoundRect(rect, radius, radius, fillPaint);
        boolean useFullReflections = LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS)
                && SharedConfig.getDevicePerformanceClass() != SharedConfig.PERFORMANCE_CLASS_LOW;
        if (useFullReflections) {
            reflectionPaint.setAlpha(drawableAlpha);
            facetPaint.setAlpha(drawableAlpha);
            canvas.drawRoundRect(rect, radius, radius, reflectionPaint);
            canvas.drawPath(facetPath, facetPaint);
        }
        if (pressed) {
            canvas.drawRoundRect(rect, radius, radius, pressPaint);
        }
        canvas.restore();
        if (useFullReflections) {
            rimPaint.setShader(rimShader);
        } else {
            // Keep the crystal outline readable while skipping two translucent overlay passes
            // on older devices or when the user has disabled liquid-glass motion.
            rimPaint.setShader(null);
            rimPaint.setColor(0x507FA8CC);
        }
        rimPaint.setAlpha(drawableAlpha);
        canvas.drawRoundRect(rect, radius, radius, rimPaint);
    }

    @Override
    public void setAlpha(int alpha) {
        drawableAlpha = Math.max(0, Math.min(255, alpha));
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        fillPaint.setColorFilter(colorFilter);
        reflectionPaint.setColorFilter(colorFilter);
        facetPaint.setColorFilter(colorFilter);
        rimPaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
