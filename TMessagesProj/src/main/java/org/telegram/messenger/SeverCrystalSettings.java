/*
 * Sever Client is based on the Telegram Android source code.
 * This file is licensed under the GNU GPL v. 2 or later.
 * Copyright Sever Development, 2026.
 */
package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

/** Local-only profile decorations for Sever Crystal UI. These values never leave this device. */
public final class SeverCrystalSettings {
    private static final String PREFS = "sever_crystal_local";
    private static final String KEY_FRAME = "profile_frame";
    private static final String KEY_BANNER = "profile_banner";
    private static final String KEY_NICKNAME = "profile_nickname";
    private static final String KEY_EFFECT = "profile_effect";

    private SeverCrystalSettings() {}

    private static SharedPreferences preferences() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int getFrameStyle() {
        return preferences().getInt(KEY_FRAME, 0);
    }

    public static void setFrameStyle(int style) {
        preferences().edit().putInt(KEY_FRAME, Math.max(0, Math.min(2, style))).apply();
    }

    public static int getBannerStyle() {
        return preferences().getInt(KEY_BANNER, 0);
    }

    public static void setBannerStyle(int style) {
        preferences().edit().putInt(KEY_BANNER, Math.max(0, Math.min(2, style))).apply();
    }

    public static int getNicknameStyle() {
        return preferences().getInt(KEY_NICKNAME, 0);
    }

    public static void setNicknameStyle(int style) {
        preferences().edit().putInt(KEY_NICKNAME, Math.max(0, Math.min(2, style))).apply();
    }

    public static int getEffectStyle() {
        return preferences().getInt(KEY_EFFECT, 0);
    }

    public static void setEffectStyle(int style) {
        preferences().edit().putInt(KEY_EFFECT, Math.max(0, Math.min(2, style))).apply();
    }

    public static int getNicknameColor(int fallback) {
        switch (getNicknameStyle()) {
            case 1:
                return 0xFF9CCBFA;
            case 2:
                return 0xFFE0E7F0;
            default:
                return fallback;
        }
    }

    public static int[] getFrameColors() {
        switch (getFrameStyle()) {
            case 1:
                return new int[]{0xFFEAF7FF, 0xFF7AAED3, 0xFFDBF0FF, 0xFF5F8DAE, 0xFFEAF7FF};
            case 2:
                return new int[]{0xFFF4F7FF, 0xFFA8B7DB, 0xFFE0EAFF, 0xFF8F9FCC, 0xFFF4F7FF};
            default:
                return new int[]{0xFFE7F2FC, 0xFF9FC8EB, 0xFFDCEBFA, 0xFF86A9CF, 0xFFE7F2FC};
        }
    }
}
