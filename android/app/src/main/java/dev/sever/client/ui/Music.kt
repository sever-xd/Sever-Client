package dev.sever.client.ui

import android.Manifest
import android.media.MediaPlayer
import android.media.audiofx.Visualizer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.math.hypot
import kotlin.math.sqrt

// Android packs the DC and Nyquist values together in the first pair.
internal fun spectrum(fft: ByteArray): FloatArray {
    val bins = fft.size / 2 - 1
    val bars = FloatArray(24)
    for (i in 1..bins) {
        val band = (i - 1) * bars.size / bins
        val magnitude = hypot(fft[i*2].toFloat(), fft[i*2+1].toFloat())
        bars[band] = maxOf(bars[band], sqrt(magnitude / 128f).coerceAtMost(1f))
    }
    return bars
}

@Composable
internal fun Music() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var file by remember { mutableStateOf<Uri?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    var fft by remember { mutableStateOf(false) }
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) { problem = null; file = it }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        fft = it
        problem = if (it) null else "Спектр выключен. Плеер доступен без разрешения."
    }
    val player = remember(file) { file?.let { MediaPlayer() } }
    var ready by remember(player) { mutableStateOf(false) }
    var playing by remember(player) { mutableStateOf(false) }
    var bars by remember(player) { mutableStateOf(FloatArray(24)) }
    DisposableEffect(player, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && playing) {
                player?.pause()
                playing = false
            }
        }
        lifecycle.addObserver(observer)
        if (player != null) {
            player.setOnPreparedListener { ready = true }
            player.setOnCompletionListener { playing = false }
            player.setOnErrorListener { _, _, _ ->
                ready = false
                playing = false
                problem = "Не удалось воспроизвести файл"
                true
            }
            try {
                player.setDataSource(context, requireNotNull(file))
                player.prepareAsync()
            } catch (_: Exception) { problem = "Не удалось открыть аудио" }
        }
        onDispose {
            lifecycle.removeObserver(observer)
            player?.release()
        }
    }
    DisposableEffect(player, playing, fft) {
        var analyzer: Visualizer? = null
        if (player != null && playing && fft) {
            try {
                val visualizer = Visualizer(player.audioSessionId)
                analyzer = visualizer
                visualizer.captureSize = Visualizer.getCaptureSizeRange().last()
                visualizer.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer, data: ByteArray, rate: Int) = Unit
                    override fun onFftDataCapture(v: Visualizer, data: ByteArray, rate: Int) {
                        bars = spectrum(data)
                    }
                }, minOf(20000, Visualizer.getMaxCaptureRate()), false, true)
                visualizer.enabled = true
            } catch (_: Exception) {
                fft = false
                problem = "Устройство не поддерживает спектр для этого трека"
            }
        }
        onDispose { analyzer?.release() }
    }
    Card(Modifier.fillMaxWidth().glass(24),colors=CardDefaults.cardColors(containerColor=Color.Transparent,contentColor=pearl)) {
        Column(Modifier.padding(14.dp)) {
            Text("Sever Music · локальный трек")
            file?.lastPathSegment?.let { Text(it.substringAfterLast('/'), maxLines = 1) }
            if (fft) Canvas(Modifier.fillMaxWidth().height(48.dp)) {
                val width = size.width / bars.size
                bars.forEachIndexed { index, level ->
                    val x = width * (index + .5f)
                    val half = size.height * .4f * level
                    drawLine(lavender, Offset(x, center.y-half), Offset(x, center.y+half), width * .52f, StrokeCap.Round)
                }
            }
            Row {
                TextButton({ choose.launch(arrayOf("audio/*")) }) { Text("Выбрать") }
                if (ready && player != null) {
                    TextButton({
                        if (playing) player.pause() else player.start()
                        playing = !playing
                    }) { Text(if (playing) "Пауза" else "Играть") }
                    TextButton({
                        if (fft) fft = false else permission.launch(Manifest.permission.RECORD_AUDIO)
                    }) { Text(if (fft) "Скрыть" else "Спектр") }
                }
            }
            if (ready && !fft) Text("Для спектра Android запрашивает доступ к микрофону. Анализируется только звук плеера.", style = MaterialTheme.typography.bodySmall)
            problem?.let { Text(it) }
        }
    }
}
