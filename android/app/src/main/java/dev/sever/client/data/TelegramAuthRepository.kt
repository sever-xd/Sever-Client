package dev.sever.client.data

import android.content.Context
import dev.sever.client.BuildConfig
import dev.sever.core.SeverCore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TelegramAuthRepository(context: Context) {
    private val appContext = context.applicationContext
    private var id = BuildConfig.TELEGRAM_API_ID
    private var hash = BuildConfig.TELEGRAM_API_HASH
    val configured get() = (id.toIntOrNull() ?: 0) > 0 && hash.matches(Regex("[a-fA-F0-9]{32}"))

    fun configure(apiId: String, apiHash: String) {
        check(!configured)
        id = apiId.trim()
        hash = apiHash.trim()
    }

    internal val core: SeverCore by lazy {
        val apiId = id.toIntOrNull()
            ?: error("Telegram API credentials are not configured for this build")
        check(configured) {
            "Telegram API credentials are not configured for this build"
        }
        SeverCore(
            apiId = apiId,
            apiHash = hash,
            sessionPath = appContext.noBackupFilesDir.resolve("telegram-session.sqlite").absolutePath,
        )
    }

    suspend fun requestCode(phone: String): String = withContext(Dispatchers.IO) {
        core.requestLoginCode(phone)
    }

    suspend fun submitCode(code: String): String = withContext(Dispatchers.IO) {
        core.submitLoginCode(code)
    }

    suspend fun submitPassword(password: String): String = withContext(Dispatchers.IO) {
        core.submitPassword(password)
    }

    suspend fun isAuthorized(): Boolean = withContext(Dispatchers.IO) {
        core.isAuthorized()
    }
}
