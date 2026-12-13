package dev.sever.client.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.*

internal val pearl = Color(0xFFF8F8FF)
internal val mist = Color(0xFFC1C9E1)
internal val lavender = Color(0xFFBBC6FF)
internal val midnight = Color(0xFF0A0D1A)
private val rim = Brush.linearGradient(listOf(Color(0x94E9EDFF), Color(0x196D91EA),
    Color(0x328CACFF), Color(0x70D5C9FF)))
private val ice = Brush.linearGradient(listOf(Color(0xFFE0DDFF),Color(0xFFA8BAFF),Color(0xFFCAB6FF)))
private val tint = Brush.linearGradient(listOf(Color(0x383E456D),Color(0x89191F39),Color(0x56434E7D)))

internal fun Modifier.glass(radius: Int = 24, selected: Boolean = false): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    return clip(shape).background(if (selected) ice else tint)
        .background(Brush.verticalGradient(listOf(Color(0x18FFFFFF),Color.Transparent,Color(0x094B8DFF))))
        .border(1.dp,rim,shape)
}

internal fun Modifier.aurora() = drawWithCache {
    val w = size.width
    val h = size.height
    val lights = listOf(
        Brush.radialGradient(listOf(Color(0x85564091),Color.Transparent),Offset(-.08f*w,.18f*h),w*.78f),
        Brush.radialGradient(listOf(Color(0x994268BB),Color.Transparent),Offset(w*1.17f,h*.43f),w*.8f),
        Brush.radialGradient(listOf(Color(0x886E2F66),Color.Transparent),Offset(0f,h*.82f),w*.66f),
        Brush.radialGradient(listOf(Color(0x554240AD),Color.Transparent),Offset(w*.83f,h),w*.63f))
    onDrawBehind { drawRect(midnight); lights.forEach { drawRect(it) } }
}

@Composable
internal fun Ribbon(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val beam = Brush.horizontalGradient(listOf(Color(0xFF87D8FF), Color(0xFFA0A8FF),Color(0xFFCF92FF)))
        for (i in 0..28) {
            val t = i/28f
            val line = Path().apply {
                moveTo(0f,h*(.35f+t*.3f))
                cubicTo(w*.28f,h*(1.55f-t*1.7f),w*.58f,h*(-.7f+t*1.7f),w,h*(.65f-t*.2f))
            }
            drawPath(line,beam,alpha = if (i==0 || i==28) .84f else .09f,style = Stroke(if (i==0) 1.dp.toPx() else 1.6.dp.toPx()))
        }
    }
}

@Composable
internal fun FolderArt() {
    Canvas(Modifier.fillMaxWidth().height(116.dp)) {
        val w = 86.dp.toPx()
        val h = w*.7f
        drawCircle(Brush.radialGradient(listOf(Color(0x884678F2),Color.Transparent), center,w),w)
        for (i in 2 downTo 0) {
            val x = center.x - w*.5f + (i-1)*w*.26f
            val y = center.y - h*.4f - (i-1)*h*.27f
            val outline = Path().apply {
                moveTo(x,y+h*.8f)
                lineTo(x,y+h*.12f)
                quadraticBezierTo(x,y,x+w*.12f,y)
                lineTo(x+w*.39f,y)
                lineTo(x+w*.51f,y+h*.16f)
                lineTo(x+w*.88f,y+h*.16f)
                quadraticBezierTo(x+w,y+h*.16f,x+w,y+h*.32f)
                lineTo(x+w,y+h*.84f)
                quadraticBezierTo(x+w,y+h,x+w*.87f,y+h)
                lineTo(x+.13f*w,y+h)
                quadraticBezierTo(x,y+h,x,y+.8f*h)
            }
            drawPath(outline, Brush.linearGradient(listOf(Color(0xB9BAD6FF), Color(0xD137529E),Color(0xCC9272E6)),Offset(x,y),Offset(x+w,y+h)))
            drawPath(outline, Color(0xCCDEE8FF),style=Stroke(1.dp.toPx()))
        }
    }
}

// Follow the finger without consuming taps or vertical scroll gestures.
internal fun Modifier.lightTrace(): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val point = remember { mutableStateOf(Offset.Zero) }
    val amount = animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 85 else 320), label="reflection")
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val touch = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.pressed }
                pressed = touch != null
                if (touch != null) point.value = touch.position
            }
        }
    }.drawWithContent {
        drawContent()
        if (amount.value > 0f) {
            drawRect(Brush.radialGradient(listOf(Color(0x66D2DDFF), Color.Transparent),
                point.value, 106.dp.toPx()), alpha=amount.value)
        }
    }
}
