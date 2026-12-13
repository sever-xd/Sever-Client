package dev.sever.client.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.res.painterResource
import dev.sever.client.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sever.client.data.TelegramAuthRepository
import dev.sever.core.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.*

private val clock = DateTimeFormatter.ofPattern("dd.MM · HH:mm").withZone(ZoneId.systemDefault())

@Composable
internal fun Messenger(repo: TelegramAuthRepository, studio: () -> Unit) {
    var chats by remember { mutableStateOf(emptyList<Conversation>()) }
    var selected by remember { mutableStateOf<Conversation?>(null) }
    var entries by remember { mutableStateOf(emptyList<ChatEntry>()) }
    var folders by remember { mutableStateOf(emptyList<ChatFolder>()) }
    val portraits = remember(repo) { Portraits(repo) }
    val screens = rememberSaveableStateHolder()
    var profile by remember(selected) { mutableStateOf(false) }
    var draft by remember(selected) { mutableStateOf("") }
    var moreChats by remember { mutableStateOf(false) }
    var moreEntries by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var reaction by remember(selected) { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val scroll = rememberLazyListState()

    fun request(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        notice = null
        scope.launch {
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { notice = "Запрос не выполнен. Проверьте соединение и права в чате." }
            finally { busy = false }
        }
    }
    fun load(older: Boolean = false) = request {
        val chat = selected
        if (chat == null) {
            if (!older) {
                try { folders = withContext(Dispatchers.IO) { repo.core.chatFolders() } }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { notice = "Папки Telegram не обновились" }
            }
            val page = withContext(Dispatchers.IO) { repo.core.conversations(!older) }
            chats = ((if (older) chats else emptyList()) + page).distinctBy { it.id }
            // A Telegram folder marker can take up one slot in a page.
            moreChats = page.isNotEmpty()
        } else {
            val before = if (older) entries.last().id else 0
            val page = withContext(Dispatchers.IO) { repo.core.history(chat.id, before) }
            entries = ((if (older) entries else emptyList()) + page).distinctBy { it.id }
            moreEntries = page.size == 40
            if (!older) scroll.scrollToItem(0)
        }
    }
    fun back() {
        if (profile) { profile = false; return }
        if (busy) return
        selected = null
        entries = emptyList()
        notice = null
    }
    LaunchedEffect(selected) { load() }
    BackHandler(selected != null) { back() }
    val chat = selected
    Column(Modifier.fillMaxSize().aurora().safeDrawingPadding().imePadding().padding(horizontal = 14.dp)) {
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        notice?.let { Text(it, color = mist, fontSize = 13.sp) }
        if (chat == null) {
            screens.SaveableStateProvider("inbox") {
                Inbox(chats, folders, portraits, busy, moreChats, { load() }, { load(true) }, studio) {
                    entries = emptyList()
                    moreEntries = false
                    selected = it
                }
            }
        } else if (profile) {
            Glyph(R.drawable.ic_back, "Назад", ::back)
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)) {
                Box(Modifier.fillMaxWidth().height(170.dp),contentAlignment=Alignment.Center) {
                    Ribbon(Modifier.fillMaxSize())
                    Portrait(chat, portraits, 126)
                }
                Text(chat.title,style=MaterialTheme.typography.titleLarge)
                Text(chat.kind,color=mist)
                if (chat.username.isNotBlank()) androidx.compose.foundation.text.selection.SelectionContainer {
                    Text("@" + chat.username,Modifier.glass().padding(16.dp),color=lavender)
                }
                Button(onClick=::back,modifier=Modifier.fillMaxWidth().height(52.dp)) {
                    Text(if (chat.kind=="Канал") "Перейти в канал" else "Открыть чат")
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(vertical=8.dp).glass(26),verticalAlignment=Alignment.CenterVertically) {
                Glyph(R.drawable.ic_back, "Назад", ::back)
                Row(Modifier.weight(1f).clickable { profile = true }.padding(vertical=6.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Portrait(chat,portraits,42)
                    Column {
                        Text(chat.title,maxLines=1,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.titleMedium)
                        Text(if(chat.username.isBlank()) chat.kind else "@"+chat.username,color=mist,fontSize=12.sp,maxLines=1)
                    }
                }
                Glyph(R.drawable.ic_refresh, "Обновить") { load() }
            }
            LazyColumn(Modifier.weight(1f), state = scroll, reverseLayout = true, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!busy && entries.isEmpty()) item { Text("Нет сообщений") }
                items(entries, key = { it.id }) { entry ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = if (entry.outgoing) Alignment.CenterEnd else Alignment.CenterStart) {
                        Column(Modifier.widthIn(max = 300.dp).glass(19)
                            .background(if (entry.outgoing) Color(0x885361C0) else Color.Transparent).clickable(enabled = !busy) { reaction = entry.id }.padding(12.dp)) {
                            if (!entry.outgoing && entry.author.isNotBlank()) Text(entry.author, fontWeight = FontWeight.Bold, color = lavender)
                            Text(entry.body)
                            Text((if (entry.edited) "Изменено · " else "") + clock.format(Instant.ofEpochSecond(entry.sentAt)),
                                color = mist, fontSize = 11.sp)
                        }
                    }
                }
                if (moreEntries) item { TextButton({ load(true) }, enabled = !busy) { Text("Ранее") } }
            }
            reaction?.let { id ->
                AlertDialog(onDismissRequest = { reaction = null }, title = { Text("Реакция") },
                    text = { Row {
                        listOf("👍","❤","🔥","").forEach { emoji ->
                            TextButton({
                                reaction = null
                                request {
                                    withContext(Dispatchers.IO) { repo.core.react(chat.id, id, emoji) }
                                    notice = if (emoji.isEmpty()) "Реакция снята" else "Реакция отправлена  $emoji"
                                }
                            }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(0.dp)) { Text(emoji.ifEmpty { "Снять" }) }
                        }
                    } }, confirmButton = { TextButton({ reaction = null }) { Text("Закрыть") } })
            }
            if (chat.kind != "Канал") Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(draft, { if (it.length <= 4096) draft = it }, Modifier.weight(1f),
                    enabled = !busy, placeholder = { Text("Сообщение") }, maxLines = 4, shape = RoundedCornerShape(20.dp))
                TextButton({
                    val text = draft
                    request {
                        val sent = withContext(Dispatchers.IO) { repo.core.sendText(chat.id, text) }
                        entries = listOf(sent) + entries
                        draft = ""
                        scroll.scrollToItem(0)
                    }
                }, enabled = !busy && draft.isNotBlank()) { Icon(painterResource(R.drawable.ic_plane),"Отправить") }
            }
        }
    }
}
