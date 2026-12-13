package dev.sever.client.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sever.client.R
import dev.sever.client.data.TelegramAuthRepository
import dev.sever.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.time.*
import java.time.format.DateTimeFormatter

internal class Portraits(private val repo: TelegramAuthRepository) {
    private val cache = LruCache<Pair<Long,Long>,ImageBitmap>(48)
    private val slots = Semaphore(3)
    suspend fun get(row: Conversation): ImageBitmap? {
        if (row.photoId == 0L) return null
        val key = row.id to row.photoId
        cache.get(key)?.let { return it }
        return try {
            slots.withPermit {
                withContext(Dispatchers.IO) {
                    val bytes = repo.core.avatar(row.id)
                    if (bytes.isEmpty()) return@withContext null
                    BitmapFactory.decodeByteArray(bytes,0,bytes.size)?.asImageBitmap()?.also { cache.put(key,it) }
                }
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { null }
    }
}

@Composable
internal fun Portrait(row: Conversation, portraits: Portraits, diameter: Int = 50) {
    val image by produceState<ImageBitmap?>(null,row.id,row.photoId) { value = portraits.get(row) }
    Box(Modifier.size(diameter.dp).glass(120).padding(2.dp).clip(CircleShape)
        .background(Brush.linearGradient(listOf(Color(0xFF7667BC), Color(0xFF233F76)))),
        contentAlignment = Alignment.Center) {
        val bitmap = image
        if (bitmap == null) Text(row.title.take(1).uppercase(),fontWeight = FontWeight.Bold,fontSize = (diameter*.39f).sp)
        else Image(bitmap,null,Modifier.fillMaxSize(),contentScale = ContentScale.Crop)
    }
}

@Composable
internal fun Glyph(id: Int, label: String, onClick: () -> Unit) {
    IconButton(onClick) { Icon(painterResource(id),label,tint = pearl) }
}

internal data class Tab(val id: Int,val label: String, val pins: List<Long> = emptyList()) {
    fun contains(c: Conversation) = when(id) {
        0 -> !c.archived
        -1 -> !c.archived && c.kind == "Личный"
        -2 -> !c.archived && c.kind == "Канал"
        -3 -> !c.archived && c.kind == "Бот"
        -4 -> !c.archived && c.kind == "Группа"
        -5 -> c.archived
        else -> id in c.folders
    }
}

private val time = DateTimeFormatter.ofPattern("HH:mm")
private val date = DateTimeFormatter.ofPattern("dd.MM")
private fun stamp(epoch: Long): String {
    if (epoch == 0L) return ""
    val local = Instant.ofEpochSecond(epoch).atZone(ZoneId.systemDefault())
    return local.format(if (local.toLocalDate() == LocalDate.now()) time else date)
}

@Composable
private fun ChatCard(row: Conversation, portraits: Portraits, pinned: Boolean, open: () -> Unit) {
    Row(Modifier.fillMaxWidth().glass(22).lightTrace().clickable(onClick = open).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        Portrait(row,portraits)
        Column(Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(row.title,style = MaterialTheme.typography.titleMedium, maxLines = 1,overflow = TextOverflow.Ellipsis)
            Text(row.preview.ifBlank { row.username.takeIf { it.isNotBlank() }?.let { "@$it" } ?: row.kind },
                color = mist,fontSize = 13.sp,maxLines = 1,overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End,verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(stamp(row.timestamp),color = mist,fontSize = 12.sp)
            if (row.unread>0) Text(row.unread.toString(),Modifier.glass(20,true).padding(horizontal=8.dp,vertical=1.dp),
                color = midnight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            else if (pinned) Icon(painterResource(R.drawable.ic_pin),"Закреплено",Modifier.size(17.dp),tint=lavender)
        }
    }
}

@Composable
internal fun Inbox(chats: List<Conversation>, folders: List<ChatFolder>, portraits: Portraits,
                  busy: Boolean, more: Boolean, refresh: () -> Unit, next: () -> Unit,
                  studio: () -> Unit, open: (Conversation) -> Unit) {
    var search by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var managing by remember { mutableStateOf(false) }
    var active by rememberSaveable { mutableIntStateOf(0) }
    val tabs = remember(folders) {
        listOf(Tab(0,"Все")) + folders.map { Tab(it.id,it.title,it.pinned) } +
            listOf(Tab(-1,"Личные"),Tab(-2,"Каналы"),Tab(-3,"Боты"),Tab(-4,"Группы"),Tab(-5,"Архив"))
    }
    val tab = tabs.find { it.id==active } ?: tabs.first()
    val shown = remember(chats,tab,query) {
        val term = query.trim().removePrefix("@")
        chats.filter { tab.contains(it) && (it.title.contains(term,true) || it.username.contains(term,true)) }
            .sortedBy { tab.pins.indexOf(it.id).takeIf { i -> i>=0 } ?: Int.MAX_VALUE }
    }
    BackHandler(managing || search) {
        if (managing) managing = false else { search = false; query = "" }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (managing) Glyph(R.drawable.ic_back,"Назад") { managing = false }
            else Icon(painterResource(R.drawable.ic_plane),null,Modifier.padding(horizontal=10.dp).size(32.dp), tint=lavender)
            Text(if (managing) "Папки" else "Sever",Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
            if (!managing) Glyph(R.drawable.ic_search,"Поиск") { search = !search; query = "" }
            Glyph(R.drawable.ic_refresh,"Обновить",refresh)
        }
        if (managing) {
            LazyColumn(Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FolderArt()
                    Text("Папки чатов",Modifier.fillMaxWidth(),textAlign=androidx.compose.ui.text.style.TextAlign.Center,
                        style=MaterialTheme.typography.titleLarge)
                    Text("Количество чатов среди загруженных",Modifier.padding(vertical=12.dp),fontSize=13.sp,color=mist)
                }
                items(tabs,key={ it.id }) { item ->
                    val picked = item.id == tab.id
                    val ink = if (picked) midnight else pearl
                    Row(Modifier.fillMaxWidth().glass(22,picked).lightTrace().clickable { active=item.id; managing=false }
                        .padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                        Icon(painterResource(R.drawable.ic_folder),null,tint=ink)
                        Text(item.label,Modifier.weight(1f),color=ink)
                        Text(chats.count(item::contains).toString(),color=ink)
                        if (picked) Icon(painterResource(R.drawable.ic_check),"Выбрано",tint=ink)
                    }
                }
                if (more) item { TextButton(next,enabled=!busy) { Text("Ещё диалоги") } }
            }
        } else {
            if (search) OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,
                shape=RoundedCornerShape(22.dp),placeholder={ Text("Имя или @username") })
            LazyRow(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                items(tabs,key={it.id}) { item ->
                    val picked = tab.id==item.id
                    val unread = chats.count { item.contains(it) && it.unread>0 }
                    Row(Modifier.glass(24,picked).clickable { active=item.id }.padding(horizontal=14.dp, vertical=9.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        Text(item.label,color=if(picked) midnight else pearl,style=MaterialTheme.typography.labelLarge)
                        if (unread>0) Text("  $unread",color=if(picked) Color(0xFF394693) else lavender,fontSize=13.sp)
                    }
                }
            }
            key(tab.id,query) {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (shown.isEmpty() && !busy) item { Text("Среди загруженных чатов совпадений нет",Modifier.padding(20.dp),color=mist) }
                    items(shown,key={it.id}) { row ->
                        ChatCard(row,portraits,if(tab.id>0) row.id in tab.pins else row.pinned) { if (!busy) open(row) }
                    }
                    if (more) item { TextButton(next,enabled=!busy) { Text("Ещё диалоги") } }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom=8.dp).glass(36).padding(6.dp),horizontalArrangement=Arrangement.SpaceAround) {
            listOf(R.drawable.ic_chat to "Чаты",R.drawable.ic_folder to "Папки",R.drawable.ic_studio to "Студия").forEachIndexed { index, (icon,label) ->
                val selected = index == if(managing) 1 else 0
                Row(Modifier.then(if(selected) Modifier.glass(30,true) else Modifier).clickable {
                    if (index==2) studio() else managing=index==1
                }.padding(horizontal=15.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
                    Icon(painterResource(icon),label,tint=if(selected) midnight else pearl)
                    if (selected) Text("  $label",color=midnight,style=MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
