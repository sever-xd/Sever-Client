package dev.sever.client.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dev.sever.client.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun Sync(style: SeverStyle?, onRestore: (SeverStyle) -> Unit) {
    var open by remember { mutableStateOf(false) }
    TextButton({ open = !open }) { Text(if (open) "Свернуть" else "Синхронизация Sever") }
    if (!open) return
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var session by remember { mutableStateOf<SeverSession?>(null) }
    var hidden by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    fun run(action: suspend () -> String) {
        if (busy) return
        busy = true
        scope.launch {
            try { info = action() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { info = "Запрос не выполнен. Проверьте подключение и вход в Sever." }
            finally { busy = false }
        }
    }
    fun login(create: Boolean) = run {
        try {
            session = SeverApi.login(email, password, create)
            if (session == null) "Проверьте почту для подтверждения и войдите." else "Вход выполнен"
        } finally { password = "" }
    }
    val active = session
    if (active == null) {
        Text("Отдельный аккаунт Sever. Используйте адрес почты и отдельный пароль для оформления.")
        OutlinedTextField(email, { email = it }, enabled = !busy, singleLine = true, label = { Text("Почта") })
        OutlinedTextField(password, { password = it }, enabled = !busy, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), label = { Text("Пароль Sever") })
        val enabled = !busy && email.contains('@') && password.length >= 6
        Row {
            TextButton({ login(false) }, enabled = enabled) { Text("Войти") }
            TextButton({ login(true) }, enabled = enabled) { Text("Регистрация") }
        }
    } else {
        Text("После публикации цвета, эффект имени и рамка будут общедоступны. Загрузка заменит настройки предпросмотра.")
        Row {
            Text("Скрыть значок", Modifier.padding(12.dp))
            Switch(hidden, { hidden = it }, enabled = !busy)
        }
        Row {
            TextButton({ run {
                SeverApi.publish(active, requireNotNull(style).copy(hidden = hidden))
                "Оформление опубликовано"
            } }, enabled = !busy && style != null) { Text("Опубликовать") }
            TextButton({ run {
                val saved = SeverApi.restore(active)
                if (saved == null) "Профиль ещё не опубликован" else {
                    hidden = saved.hidden
                    onRestore(saved)
                    "Оформление загружено"
                }
            } }, enabled = !busy) { Text("Загрузить") }
            TextButton({ session = null; info = "" }, enabled = !busy) { Text("Выйти") }
        }
    }
    if (busy) LinearProgressIndicator() else if (info.isNotBlank()) Text(info)
}
