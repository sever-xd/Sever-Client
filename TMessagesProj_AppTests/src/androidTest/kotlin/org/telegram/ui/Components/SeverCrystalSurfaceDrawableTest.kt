/*
 * Sever Client is based on the Telegram Android source code.
 * This file is licensed under the GNU GPL v. 2 or later.
 * Copyright Sever Development, 2026.
 */
package org.telegram.ui.Components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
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
}
