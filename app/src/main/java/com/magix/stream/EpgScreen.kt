package com.magix.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.GZIPInputStream

private data class EpgProgramme(val channelId: String, val title: String, val description: String, val start: Long, val stop: Long)
private data class EpgData(val programmes: List<EpgProgramme>, val channelAliases: Map<String, String>)

@Composable
fun EpgScreen(channels: List<StreamItem>) {
    val defaultUrl = "https://github.com/noodlemctwoodle/epg-guide/releases/latest/download/guide.xml.gz"
    var epgUrl by remember { mutableStateOf(defaultUrl) }
    var programmes by remember { mutableStateOf<List<EpgProgramme>>(emptyList()) }
    var aliases by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            val data = withContext(Dispatchers.IO) { downloadXmltv(epgUrl) }
            programmes = data.programmes
            aliases = data.channelAliases
            if (programmes.isEmpty()) error = "The guide loaded, but it contains no programme entries."
        } catch (e: Exception) {
            error = "Guide download failed: ${e.message?.take(100) ?: "check the URL and connection"}"
            programmes = emptyList()
            aliases = emptyMap()
        } finally { loading = false }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = System.currentTimeMillis()
        }
    }

    val currentByChannel = programmes.filter { it.start <= now && it.stop > now }.groupBy { normalizeEpgKey(it.channelId) }
    val upcomingByChannel = programmes.filter { it.start > now }.groupBy { normalizeEpgKey(it.channelId) }
    val matched = channels.mapNotNull { channel ->
        val keys = buildList {
            if (channel.tvgId.isNotBlank()) add(normalizeEpgKey(channel.tvgId))
            if (channel.name.isNotBlank()) add(normalizeEpgKey(channel.name))
            aliases.forEach { (displayName, channelId) ->
                if (normalizeEpgKey(displayName) in this) add(normalizeEpgKey(channelId))
            }
        }.distinct()
        val current = keys.firstNotNullOfOrNull { key -> currentByChannel[key]?.firstOrNull() }
        val next = keys.firstNotNullOfOrNull { key -> upcomingByChannel[key]?.minByOrNull { it.start } }
        if (current == null && next == null) null else Triple(channel, current, next)
    }.distinctBy { it.first.url }

    Column(Modifier.fillMaxSize().background(Color(0xFF090914)).padding(horizontal = 16.dp)) {
        Text("TV Guide", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 14.dp))
        Text("Live now and coming up • UK XMLTV guide", color = Color.LightGray, fontSize = 12.sp,
            modifier = Modifier.padding(top = 3.dp, bottom = 10.dp))
        OutlinedTextField(value = epgUrl, onValueChange = { epgUrl = it }, modifier = Modifier.fillMaxWidth(),
            singleLine = true, label = { Text("XMLTV guide URL") }, shape = RoundedCornerShape(14.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { refresh++ }, enabled = !loading) {
                Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(6.dp)); Text("Update guide")
            }
            Spacer(Modifier.width(12.dp))
            if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color(0xFF22D3EE))
            else Text("${matched.size} channels matched", color = Color(0xFF22D3EE), fontSize = 12.sp)
        }
        if (error != null) Text(error!!, color = Color(0xFFFFB4AB), fontSize = 12.sp,
            modifier = Modifier.padding(vertical = 8.dp))
        if (!loading && programmes.isNotEmpty() && matched.isEmpty()) {
            Text("Guide data loaded (${programmes.size} programmes), but none match your playlist yet. Matching uses tvg-id and channel display names. Some streams may not have listings in this guide.",
                color = Color.LightGray, fontSize = 13.sp, modifier = Modifier.padding(vertical = 14.dp))
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            items(matched, key = { it.first.url }) { (channel, current, next) ->
                Column(Modifier.fillMaxWidth().background(Color(0xFF17172A), RoundedCornerShape(15.dp)).padding(13.dp)) {
                    Text(channel.name, color = Color(0xFF22D3EE), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    if (current != null) {
                        Text("NOW • ${timeLabel(current.start)}–${timeLabel(current.stop)}", color = Color(0xFF8B5CF6), fontSize = 10.sp,
                            modifier = Modifier.padding(top = 7.dp))
                        Text(current.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        if (current.description.isNotBlank()) Text(current.description, color = Color.LightGray, fontSize = 11.sp, maxLines = 2)
                    }
                    if (next != null) {
                        Text("NEXT • ${timeLabel(next.start)}", color = Color(0xFF8B5CF6), fontSize = 10.sp,
                            modifier = Modifier.padding(top = 7.dp))
                        Text(next.title, color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

private fun normalizeEpgKey(value: String): String = value.lowercase(Locale.UK).filter { it.isLetterOrDigit() }

private fun timeLabel(timestamp: Long): String =
    SimpleDateFormat("HH:mm", Locale.UK).apply { timeZone = TimeZone.getDefault() }.format(Date(timestamp))

private fun downloadXmltv(url: String): EpgData {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 20000
        readTimeout = 60000
        setRequestProperty("User-Agent", "MAGIX-Stream-Android/1.0")
        setRequestProperty("Accept", "application/xml,text/xml,application/gzip,*/*")
    }
    try {
        val status = connection.responseCode
        if (status !in 200..299) throw java.io.IOException("HTTP $status from guide provider")
        val raw = connection.inputStream
        val stream = if (url.substringBefore('?').endsWith(".gz", true) || connection.contentEncoding.equals("gzip", true)) GZIPInputStream(raw) else raw
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(stream, "UTF-8")
        // Keep only the current and nearest upcoming programme per channel.
        // The combined guide is large; retaining every broadcast would waste phone memory.
        val now = System.currentTimeMillis()
        val byChannel = mutableMapOf<String, MutableList<EpgProgramme>>()
        val aliases = mutableMapOf<String, String>()
        var inChannel = false
        var channelId = ""
        var event = parser.eventType
        var programmeChannel = ""
        var title = ""
        var description = ""
        var start = 0L
        var stop = 0L
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "channel" -> {
                        inChannel = true
                        channelId = parser.getAttributeValue(null, "id").orEmpty()
                    }
                    "display-name" -> if (inChannel) {
                        val display = parser.nextText().trim()
                        if (display.isNotBlank() && channelId.isNotBlank()) aliases[display] = channelId
                    }
                    "programme" -> {
                        inChannel = false
                        programmeChannel = parser.getAttributeValue(null, "channel").orEmpty()
                        start = parseXmltvTime(parser.getAttributeValue(null, "start").orEmpty())
                        stop = parseXmltvTime(parser.getAttributeValue(null, "stop").orEmpty())
                        title = ""
                        description = ""
                    }
                    "title" -> title = parser.nextText().trim()
                    "desc" -> description = parser.nextText().trim().take(500)
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "channel" -> inChannel = false
                    "programme" -> if (programmeChannel.isNotBlank() && title.isNotBlank() && start > 0L && stop > start && stop > now) {
                        val entry = EpgProgramme(programmeChannel, title, description, start, stop)
                        val list = byChannel.getOrPut(programmeChannel) { mutableListOf() }
                        if (start <= now) {
                            val existing = list.indexOfFirst { it.start <= now && it.stop > now }
                            if (existing < 0) list.add(entry) else if (start > list[existing].start) list[existing] = entry
                        } else {
                            val existing = list.indexOfFirst { it.start > now }
                            if (existing < 0) list.add(entry) else if (start < list[existing].start) list[existing] = entry
                        }
                    }
                }
            }
            event = parser.next()
        }
        stream.close()
        return EpgData(byChannel.values.flatten(), aliases)
    } finally { connection.disconnect() }
}

private fun parseXmltvTime(value: String): Long {
    return try {
        val cleaned = value.trim()
        val format = when {
            Regex("\\d{14}\\s+[+-]\\d{4}").matches(cleaned) -> SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US)
            Regex("\\d{14}").matches(cleaned) -> SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            else -> return 0L
        }
        format.isLenient = false
        format.parse(cleaned)?.time ?: 0L
    } catch (_: Exception) { 0L }
}
