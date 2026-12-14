/*
 * Sever Client is based on the Telegram Android source code.
 * This file is licensed under the GNU GPL v. 2 or later.
 * Copyright Sever Development, 2026.
 */
package org.telegram.ui.Components;

/** Shared material and motion tokens for Sever Crystal surfaces. */
public final class SeverCrystalPalette {
    public static final int GRAPHITE_950 = 0xFF080C12;
    public static final int GRAPHITE_900 = 0xFF0D131C;
    public static final int GRAPHITE_800 = 0xFF17212D;
    public static final int SILVER_100 = 0xFFEAF2FA;
    public static final int SILVER_300 = 0xFFC1D0DF;
    public static final int ICE_300 = 0xFFA9D3F7;
    public static final int ICE_500 = 0xFF6D9FCB;

    public static final float SURFACE_RIM_WIDTH_PX = 1f;
    public static final float CARD_RADIUS_DP = 20f;

    public static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    private SeverCrystalPalette() {
    }
}
