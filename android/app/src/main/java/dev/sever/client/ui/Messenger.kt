package dev.sever.client.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    var query by remember { mutableStateOf("") }
    var draft by remember(selected) { mutableStateOf("") }
    var moreChats by remember { mutableStateOf(false) }
    var moreEntries by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var reaction by remember(selected) { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val scroll = rememberLazyListState()
    val inbox = rememberLazyListState()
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
            val page = withContext(Dispatchers.IO) { repo.core.conversations(!older) }
            chats = ((if (older) chats else emptyList()) + page).distinctBy { it.id }
            moreChats = page.size == 40
        } else {
            val before = if (older) entries.last().id else 0
            val page = withContext(Dispatchers.IO) { repo.core.history(chat.id, before) }
            entries = ((if (older) entries else emptyList()) + page).distinctBy { it.id }
            moreEntries = page.size == 40
            if (!older) scroll.scrollToItem(0)
        }
    }
    fun back() {
        if (busy) return
        selected = null
        entries = emptyList()
        notice = null
    }
    LaunchedEffect(selected) { load() }
    BackHandler(selected != null) { back() }
    val chat = selected
    Column(Modifier.fillMaxSize().background(Color(0xFF0D0D10)).safeDrawingPadding().imePadding().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (chat != null) TextButton(onClick = ::back, enabled = !busy) { Text("Назад") }
            Text(chat?.title ?: "Чаты", Modifier.weight(1f), fontSize = 23.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (chat == null) TextButton(onClick = studio, enabled = !busy) { Text("Студия") }
            TextButton(onClick = { load() }, enabled = !busy) { Text("Обновить") }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        notice?.let { Text(it, color = Color(0xFFFFADB5), fontSize = 13.sp) }
        if (chat == null) {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Поиск по загруженным чатам") }, shape = RoundedCornerShape(20.dp))
            val filtered = remember(query, chats) { chats.filter { it.title.contains(query.trim(), true) } }
            LazyColumn(state = inbox, modifier = Modifier.weight(1f)) {
                if (!busy && filtered.isEmpty()) item { Text("Нет диалогов", Modifier.padding(20.dp)) }
                items(filtered, key = { it.id }) { row ->
                    Row(Modifier.fillMaxWidth().clickable(enabled = !busy) {
                        entries = emptyList()
                        moreEntries = false
                        selected = row
                    }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).background(Color(0xFF571F2C), CircleShape), contentAlignment = Alignment.Center) {
                            Text(row.title.take(1).uppercase(), fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(row.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(row.preview, color = Color.LightGray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(row.kind, color = Color(0xFFE5939C), fontSize = 11.sp)
                    }
                }
                if (moreChats) item { TextButton({ load(true) }, enabled = !busy) { Text("Ещё диалоги") } }
            }
        } else {
            LazyColumn(Modifier.weight(1f), state = scroll, reverseLayout = true, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!busy && entries.isEmpty()) item { Text("Нет сообщений") }
                items(entries, key = { it.id }) { entry ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = if (entry.outgoing) Alignment.CenterEnd else Alignment.CenterStart) {
                        Column(Modifier.widthIn(max = 300.dp).background(
                            if (entry.outgoing) Color(0xFF881F36) else Color(0xFF242429), RoundedCornerShape(18.dp)
                        ).clickable(enabled = !busy) { reaction = entry.id }.padding(12.dp)) {
                            if (!entry.outgoing && entry.author.isNotBlank()) Text(entry.author, fontWeight = FontWeight.Bold, color = Color(0xFFFFA0AB))
                            Text(entry.body)
                            Text((if (entry.edited) "Изменено · " else "") + clock.format(Instant.ofEpochSecond(entry.sentAt)),
                                color = Color.LightGray, fontSize = 11.sp)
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
                }, enabled = !busy && draft.isNotBlank()) { Text("Отправить") }
            }
        }
    }
}
