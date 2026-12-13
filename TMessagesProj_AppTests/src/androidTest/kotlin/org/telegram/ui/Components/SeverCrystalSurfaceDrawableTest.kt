/*
 * Sever Client is based on the Telegram Android source code.
 * This file is licensed under the GNU GPL v. 2 or later.
 * Copyright Sever Development, 2026.
 */
package org.telegram.ui.Components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import org.telegram.messenger.SeverCrystalSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class SeverCrystalSurfaceDrawableTest {
    @Test
    fun crystalSurfaceDrawsWithinItsBoundsAndRespondsToPress() {
        val drawable = SeverCrystalSurfaceDrawable(22f)
        drawable.setBounds(12, 12, 252, 132)
        val bitmap = Bitmap.createBitmap(264, 144, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawable.draw(canvas)
        val restingColor = bitmap.getPixel(132, 72)
        assertNotEquals(Color.TRANSPARENT, restingColor)
        assertEquals(Color.TRANSPARENT, bitmap.getPixel(4, 4))

        bitmap.eraseColor(Color.TRANSPARENT)
        drawable.setPressed(true)
        drawable.draw(canvas)
        assertNotEquals(restingColor, bitmap.getPixel(132, 72))
        bitmap.recycle()
    }

    @Test
    fun nicknameColorsKeepContrastAcrossLightAndDarkThemes() {
        val previousStyle = SeverCrystalSettings.getNicknameStyle()
        try {
            SeverCrystalSettings.setNicknameStyle(1)
            assertEquals(0xFF9CCBFA.toInt(), SeverCrystalSettings.getNicknameColor(Color.WHITE))
            assertEquals(0xFF3D76A5.toInt(), SeverCrystalSettings.getNicknameColor(0xFF111111.toInt()))

            SeverCrystalSettings.setNicknameStyle(2)
            assertEquals(0xFFE0E7F0.toInt(), SeverCrystalSettings.getNicknameColor(Color.WHITE))
            assertEquals(0xFF5C6E80.toInt(), SeverCrystalSettings.getNicknameColor(0xFF111111.toInt()))
        } finally {
            SeverCrystalSettings.setNicknameStyle(previousStyle)
        }
    }
}
