package dev.sever.client.ui

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import dev.sever.client.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel



@Composable
fun SeverApp(viewModel: AuthViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var studio by remember { mutableStateOf(false) }
    if (studio) {
        Studio { studio = false }
        return
    }
    if (state.stage == AuthStage.AUTHORIZED) {
        Messenger(viewModel.repository) { studio = true }
        return
    }
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .aurora(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.size(46.dp).glass(16),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(painterResource(R.drawable.sever_mark), contentDescription = null, modifier = Modifier.fillMaxSize())
                }
                Column {
                    Text("SEVER", fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("CLIENT  /  TELEGRAM", fontSize = 9.sp, color = mist, letterSpacing = 1.4.sp)
                }
            }

            AnimatedContent(
                targetState = state.stage,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "auth-stage",
                modifier = Modifier.fillMaxWidth(),
            ) { stage ->
                when (stage) {
                    AuthStage.CONFIG -> {
                        var id by remember { mutableStateOf("") }
                        var hash by remember { mutableStateOf("") }
                        Column(Modifier.fillMaxWidth().glass(28).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Ribbon(Modifier.fillMaxWidth().height(80.dp))
                            Text("Подключить Telegram", style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
                            Text("Введите ключи приложения с my.telegram.org. Они хранятся в памяти до перезапуска клиента.", color = mist, fontSize = 14.sp)
                            OutlinedTextField(id, { id = it.trim() }, Modifier.fillMaxWidth(), singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), label = { Text("API ID") })
                            OutlinedTextField(hash, { hash = it.trim() }, Modifier.fillMaxWidth(), singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                visualTransformation = PasswordVisualTransformation(), label = { Text("API Hash") })
                            Button({ viewModel.configure(id, hash) }, Modifier.fillMaxWidth(),
                                enabled = !state.busy && (id.toIntOrNull() ?: 0) > 0 && hash.matches(Regex("[a-fA-F0-9]{32}"))) {
                                Text(if (state.busy) "Проверка сеанса…" else "Продолжить")
                            }
                        }
                    }
                    AuthStage.PHONE -> AuthCard(
                        eyebrow = "ВАШЕ ПРОСТРАНСТВО",
                        title = "Начнём с\nвашего номера",
                        description = "Войдите через Telegram. Код подтверждения отправляет Telegram.",
                        value = phone,
                        onValueChange = { phone = it },
                        placeholder = "+7 900 000 00 00",
                        keyboardType = KeyboardType.Phone,
                        message = state.message,
                        busy = state.busy,
                        button = "Продолжить",
                        onSubmit = { viewModel.sendCode(phone) },
                    )
                    AuthStage.CODE -> AuthCard(
                        eyebrow = "ПРОВЕРКА TELEGRAM",
                        title = "Введите код",
                        description = "Мы не передаём код серверам Sever. Он используется только для входа в Telegram.",
                        value = code,
                        onValueChange = { code = it },
                        placeholder = "Код из Telegram",
                        keyboardType = KeyboardType.NumberPassword,
                        message = state.message,
                        busy = state.busy,
                        button = "Подтвердить",
                        onSubmit = { viewModel.submitCode(code) },
                        footnote = "Проверьте официальное приложение Telegram, если SMS не пришло.",
                    )
                    AuthStage.PASSWORD -> AuthCard(
                        eyebrow = "ДВУХЭТАПНАЯ ПРОВЕРКА",
                        title = "Пароль Telegram",
                        description = "Пароль обрабатывается локально и передаётся только Telegram.",
                        value = password,
                        onValueChange = { password = it },
                        placeholder = "Пароль 2FA",
                        keyboardType = KeyboardType.Password,
                        message = state.message,
                        busy = state.busy,
                        button = "Войти",
                        onSubmit = { viewModel.submitPassword(password) },
                        secret = true,
                    )
                    AuthStage.AUTHORIZED -> Unit
                }
            }

            if (state.stage == AuthStage.PHONE || state.stage == AuthStage.CONFIG) {
                TextButton(onClick = { studio = true }) { Text("Студия оформления") }
            } else {
                TextButton(onClick = viewModel::restart, enabled = !state.busy) { Text("Изменить номер") }
            }
            Text(
                "Независимый клиент. Не связан с Telegram.",
                modifier = Modifier.fillMaxWidth(),
                color = mist,
                fontSize = 11.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun AuthCard(
    eyebrow: String,
    title: String,
    description: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    message: String?,
    busy: Boolean,
    button: String,
    onSubmit: () -> Unit,
    footnote: String? = null,
    secret: Boolean = false,
) {
    Column(
        modifier = Modifier.fillMaxWidth()
            .glass(28)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(eyebrow, color = lavender, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
        Text(title, fontSize = 32.sp, lineHeight = 37.sp, fontWeight = FontWeight.SemiBold)
        Text(description, color = mist, fontSize = 13.sp, lineHeight = 19.sp)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(placeholder, color = mist) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = lavender,
                unfocusedBorderColor = Color(0xFF7782AB),
                focusedContainerColor = Color(0x6610162C),
                unfocusedContainerColor = Color(0x6610162C),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
            ),
        )
        if (message != null) Text(message, color = mist, fontSize = 12.sp)
        Button(
            onClick = onSubmit,
            enabled = !busy && value.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = lavender, disabledContainerColor = Color(0xFF40486D)),
        ) {
            if (busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            else Text(button, fontWeight = FontWeight.SemiBold)
        }
        if (footnote != null) Text(footnote, color = mist, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

