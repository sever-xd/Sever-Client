package dev.sever.client.ui

import androidx.activity.compose.BackHandler
import dev.sever.client.data.SeverStyle
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun parseHex(value: String): Int? =
    value.removePrefix("#").takeIf { it.matches(Regex("[0-9a-fA-F]{6}")) }?.toInt(16)?.or(0xff000000.toInt())

@Composable
internal fun Studio(close: () -> Unit) {
    BackHandler(onBack = close)
    val prefs = LocalContext.current.getSharedPreferences("studio", 0)
    var name by remember { mutableStateOf(prefs.getString("name", "Sever").orEmpty()) }
    var hex by remember { mutableStateOf(prefs.getString("hex", "#FF344F").orEmpty()) }
    var second by remember { mutableStateOf(prefs.getString("second", "#7A72FF").orEmpty()) }
    var alias by remember { mutableStateOf(prefs.getString("alias", "").orEmpty()) }
    var number by remember { mutableStateOf(prefs.getString("number", "").orEmpty()) }
    var gift by remember { mutableStateOf(prefs.getString("gift", "").orEmpty()) }
    var effect by remember { mutableStateOf(prefs.getString("effect", "Неон").orEmpty()) }
    var speed by remember { mutableFloatStateOf(prefs.getFloat("speed", 1f)) }
    var strength by remember { mutableFloatStateOf(prefs.getFloat("strength", .6f)) }
    var premium by remember { mutableStateOf(prefs.getBoolean("star", false)) }
    var frame by remember { mutableStateOf(prefs.getBoolean("frame", true)) }
    val color = parseHex(hex)
    val accent = parseHex(second)
    Column(Modifier.fillMaxSize().background(Color(0xFF0D0D10)).safeDrawingPadding().imePadding()
        .verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Студия", Modifier.weight(1f), fontSize = 28.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = close) { Text("Закрыть") }
        }
        ProfilePreview(name, Color(color ?: 0xffff344f.toInt()), Color(accent ?: 0xffffffff.toInt()), effect, speed, strength, premium, frame)
        if (alias.isNotBlank() || number.isNotBlank() || gift.isNotBlank()) {
            Text("Локальная витрина · владение не подтверждено", color = Color.LightGray, fontSize = 12.sp)
            Text(listOf(gift, alias, number).filter { it.isNotBlank() }.joinToString("   ·   "), fontWeight = FontWeight.Bold)
        }
        Sync(if (color != null && accent != null)
            SeverStyle(hex, second, effect, speed, strength, frame, true) else null) { style ->
            hex = style.color
            second = style.accent
            effect = style.effect
            speed = style.speed
            strength = style.intensity
            frame = style.frame
        }
        Music()
        Text("Локальный предпросмотр. Имя и звезда Premium видны только здесь. Подписка Telegram не меняется.",
            color = Color.LightGray, fontSize = 13.sp)
        OutlinedTextField(name, { name = it.take(32) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Имя") })
        OutlinedTextField(hex, { hex = it.take(7) }, Modifier.fillMaxWidth(), singleLine = true,
            isError = color == null, label = { Text("Цвет HEX · #FF344F") })
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Цвет","Градиент","Неон","Огонь","Лёд","Хром","Радуга").forEach {
                FilterChip(effect == it, { effect = it }, { Text(it) })
            }
        }
        if (effect == "Градиент") OutlinedTextField(second, { second = it.take(7) }, Modifier.fillMaxWidth(),
            singleLine = true, isError = accent == null, label = { Text("Второй цвет HEX") })
        Text("Скорость")
        Slider(speed, { speed = it }, valueRange = .25f..2f)
        Text("Интенсивность")
        Slider(strength, { strength = it })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Рамка орбиты", Modifier.weight(1f))
            Switch(frame, { frame = it })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Звезда Premium", Modifier.weight(1f))
            Switch(premium, { premium = it })
        }
        Text("Локальная витрина", fontWeight = FontWeight.Bold)
        Text("Это примеры оформления. Они не регистрируют номер, имя или NFT в Telegram.", fontSize = 12.sp)
        OutlinedTextField(alias, { alias = it.take(33) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("@username") })
        OutlinedTextField(number, { number = it.take(24) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Коллекционный номер") })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("💎 Кристалл","🌹 Роза","🪐 Орбита").forEach { item ->
                FilterChip(gift == item, { gift = if (gift == item) "" else item }, { Text(item) })
            }
        }
        Button({
            prefs.edit().putString("alias", alias).putString("number", number).putString("gift", gift)
                .putString("second", if (accent != null) second else "#7A72FF").putString("name", name).putString("hex", hex).putString("effect", effect)
                .putFloat("speed", speed).putFloat("strength", strength).putBoolean("star", premium)
                .putBoolean("frame", frame).apply()
            close()
        }, Modifier.fillMaxWidth(), enabled = color != null && (effect != "Градиент" || accent != null) && name.isNotBlank()) { Text("Сохранить на устройстве") }
    }
}

@Composable
private fun ProfilePreview(name: String, tint: Color, accent: Color, effect: String, speed: Float, strength: Float, premium: Boolean, frame: Boolean) {
    val transition = rememberInfiniteTransition(label = "orbit")
    val phase by transition.animateFloat(0f, 1f, infiniteRepeatable(tween((6000 / speed).toInt(), easing = LinearEasing)), label = "rotation")
    val colors = remember(effect, tint, accent) {
        when (effect) {
            "Градиент" -> listOf(tint, accent, tint)
            "Огонь" -> listOf(Color.Red, Color(0xFFFFA600), Color.Yellow, Color.Red)
            "Лёд" -> listOf(Color.Cyan, Color.White, Color(0xFF729CFF), Color.Cyan)
            "Хром" -> listOf(Color.Gray, Color.White, Color.DarkGray, Color.White, Color.Gray)
            "Радуга" -> (0..6).map { Color.hsv(it * 60f, .8f, 1f) }
            "Цвет" -> listOf(tint, tint)
            else -> listOf(tint, Color.White, tint)
        }
    }
    val x = phase * 320f
    val gradient = Brush.linearGradient(colors, Offset(x - 320f, 0f), Offset(x, 0f), TileMode.Repeated)
    Column(Modifier.fillMaxWidth().background(Color(0xFF211E24), RoundedCornerShape(28.dp))
        .background(Brush.radialGradient(listOf(tint.copy(alpha = strength * .7f), Color.Transparent),
            Offset(320f + 280f * kotlin.math.cos(phase * 6.283185f), 0f), 540f), RoundedCornerShape(28.dp))
        .padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(88.dp).graphicsLayer { rotationZ = phase * 360f }
            .then(if (frame) Modifier.border(4.dp, Brush.sweepGradient(colors), CircleShape) else Modifier),
            contentAlignment = Alignment.Center) {
            Text(name.take(1).uppercase(), Modifier.graphicsLayer { rotationZ = -phase * 360f }, fontSize = 32.sp)
        }
        Text(name + if (premium) "  ★" else "", style = TextStyle(brush = gradient,
            shadow = if (effect == "Неон") Shadow(tint.copy(alpha = strength), blurRadius = 20f) else null,
            fontWeight = FontWeight.Black, fontSize = 27.sp))
    }
}
