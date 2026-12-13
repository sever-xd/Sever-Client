package dev.sever.client.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.sever.client.data.TelegramAuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AuthStage { CONFIG, PHONE, CODE, PASSWORD, AUTHORIZED }

data class AuthUiState(
    val stage: AuthStage = AuthStage.PHONE,
    val busy: Boolean = false,
    val message: String? = null,
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    internal val repository = TelegramAuthRepository(application)
    private val mutableState = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = mutableState.asStateFlow()

    init {
        checkSession()
    }

    fun configure(id: String, hash: String) {
        if (state.value.busy || repository.configured) return
        repository.configure(id, hash)
        checkSession()
    }

    private fun checkSession() {
        if (!repository.configured) {
            mutableState.value = AuthUiState(stage = AuthStage.CONFIG)
            return
        }
        runAuth {
            if (repository.isAuthorized()) AuthUiState(stage = AuthStage.AUTHORIZED) else AuthUiState()
        }
    }

    fun sendCode(phone: String) = runAuth {
        repository.requestCode(phone.filterNot { it.isWhitespace() })
        AuthUiState(stage = AuthStage.CODE, message = "Код отправлен через Telegram")
    }

    fun submitCode(code: String) = runAuth {
        when (repository.submitCode(code)) {
            "AUTHORIZED" -> AuthUiState(stage = AuthStage.AUTHORIZED)
            "PASSWORD_REQUIRED" -> AuthUiState(
                stage = AuthStage.PASSWORD,
                message = "Для аккаунта включена двухэтапная проверка",
            )
            else -> error("Неизвестный ответ авторизации")
        }
    }

    fun submitPassword(password: String) = runAuth {
        repository.submitPassword(password)
        AuthUiState(stage = AuthStage.AUTHORIZED)
    }

    fun restart() { if (!state.value.busy) mutableState.value = AuthUiState() }

    private fun runAuth(action: suspend () -> AuthUiState) {
        if (mutableState.value.busy) return
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(busy = true, message = null)
            mutableState.value = try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.value.copy(busy = false, message = "Не удалось выполнить запрос. Проверьте данные и соединение.")
            }.copy(busy = false)
        }
    }
}
