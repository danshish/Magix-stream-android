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
import org.json.JSONObject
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

@Composable
fun EpgScreen(channels: List<StreamItem>) {
    val defaultUrl = "https://github.com/noodlemctwoodle/epg-guide/releases/latest/download/guide.xml.gz"
    var epgUrl by remember { mutableStateOf(defaultUrl) }
    var programmes by remember { mutableStateOf<List<EpgProgramme>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            programmes = withContext(Dispatchers.IO) { downloadXmltv(epgUrl) }
            if (programmes.isEmpty()) error = "The guide downloaded but contained no programme entries."
        } catch (e: Exception) {
            error = "Couldn't load the guide. Check the connection or try another XMLTV URL."
        } finally { loading = false }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = System.currentTimeMillis()
        }
    }

    val currentByChannel = programmes.filter { it.start <= now && it.stop > now }.groupBy { it.channelId }
    val upcomingByChannel = programmes.filter { it.start > now }.groupBy { it.channelId }
    val matched = channels.mapNotNull { channel ->
        val keys = listOf(channel.tvgId, channel.name).filter { it.isNotBlank() }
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
        if (!loading && matched.isEmpty() && error == null) {
            Text("No channels matched yet. Matching uses playlist tvg-id first, then channel name. Check that your playlist has tvg-id values and the guide covers those channels.",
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

private fun timeLabel(timestamp: Long): String =
    SimpleDateFormat("HH:mm", Locale.UK).apply { timeZone = TimeZone.getDefault() }.format(Date(timestamp))

private fun downloadXmltv(url: String): List<EpgProgramme> {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 20000
        readTimeout = 45000
        setRequestProperty("User-Agent", "MAGIX-Stream-Android")
    }
    try {
        val raw = connection.inputStream
        val stream = if (url.substringBefore('?').endsWith(".gz", true)) GZIPInputStream(raw) else raw
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(stream, "UTF-8")
        val result = mutableListOf<EpgProgramme>()
        var event = parser.eventType
        var channel = ""
        var title = ""
        var description = ""
        var start = 0L
        var stop = 0L
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "programme" -> {
                        channel = parser.getAttributeValue(null, "channel").orEmpty()
                        start = parseXmltvTime(parser.getAttributeValue(null, "start").orEmpty())
                        stop = parseXmltvTime(parser.getAttributeValue(null, "stop").orEmpty())
                        title = ""
                        description = ""
                    }
                    "title" -> title = parser.nextText().trim()
                    "desc" -> description = parser.nextText().trim().take(500)
                }
                XmlPullParser.END_TAG -> if (parser.name == "programme" && channel.isNotBlank() && title.isNotBlank() && start > 0L && stop > start) {
                    result += EpgProgramme(channel, title, description, start, stop)
                }
            }
            event = parser.next()
        }
        stream.close()
        return result
    } finally { connection.disconnect() }
}

private fun parseXmltvTime(value: String): Long = try {
    val format = SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US)
    format.isLenient = false
    format.parse(value.trim())?.time ?: 0L
} catch (_: Exception) { 0L }
