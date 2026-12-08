package com.magix.stream

import android.content.Intent
import android.net.Uri
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private data class ArchiveTitle(
    val identifier: String, val title: String, val year: String, val creator: String,
    val description: String, val sourceName: String, val sourceUrl: String,
    val thumbnailUrl: String? = null, val licence: String = "Not verified"
)

private enum class ArchiveCategory(val label: String, val query: String, val commonsTerm: String) {
    FILMS("Films", "mediatype:movies AND (subject:film OR subject:short film)", "film"),
    TV("TV episodes", "mediatype:movies AND (subject:television OR subject:tv OR title:episode OR title:series)", "television episode"),
    SERIES("TV series", "mediatype:movies AND (subject:television OR subject:tv OR title:series)", "television series"),
    DOCS("Documentaries", "mediatype:movies AND subject:documentary", "documentary"),
    ANIMATION("Animation", "mediatype:movies AND (subject:animation OR subject:cartoons)", "animated film")
}

private enum class CatalogueSource(val label: String) {
    ALL("All sources"), ARCHIVE("Internet Archive"), COMMONS("Wikimedia Commons")
}

@Composable
fun ArchiveCatalogueScreen(initialCategory: String = "Films") {
    val context = LocalContext.current
    var category by remember { mutableStateOf(ArchiveCategory.entries.firstOrNull { it.label.equals(initialCategory, true) || (initialCategory.equals("Series", true) && it == ArchiveCategory.SERIES) } ?: ArchiveCategory.FILMS) }
    var source by remember { mutableStateOf(CatalogueSource.ALL) }
    var searchText by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<ArchiveTitle>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(category, source, refresh) {
        loading = true
        error = null
        val query = searchText.trim()
        try {
            results = withContext(Dispatchers.IO) {
                val found = mutableListOf<ArchiveTitle>()
                var failures = 0
                if (source == CatalogueSource.ALL || source == CatalogueSource.ARCHIVE) {
                    try { found += searchInternetArchive(category, query) } catch (_: Exception) { failures++ }
                }
                if (source == CatalogueSource.ALL || source == CatalogueSource.COMMONS) {
                    try { found += searchWikimediaCommons(category, query) } catch (_: Exception) { failures++ }
                }
                if (found.isEmpty() && failures > 0) throw java.io.IOException("All selected catalogue sources are unavailable.")
                found.distinctBy { it.sourceUrl }.take(80)
            }
        } catch (_: Exception) {
            error = "The selected catalogues couldn't be loaded. Check your connection and try again."
            results = emptyList()
        } finally { loading = false }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF090914)).padding(horizontal = 14.dp)) {
        Text(if (category == ArchiveCategory.SERIES || category == ArchiveCategory.TV) "TV shows & episodes" else "Discover",
            color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
        Text(if (category == ArchiveCategory.SERIES || category == ArchiveCategory.TV) "Explore television collections and episode archives"
            else "Browse open films, documentaries and archive collections",
            color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp, bottom = 12.dp))
        OutlinedTextField(
            value = searchText, onValueChange = { searchText = it }, modifier = Modifier.fillMaxWidth(),
            singleLine = true, placeholder = { Text("Search titles") }, leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = { TextButton(onClick = { refresh++ }) { Text("Search") } },
            shape = RoundedCornerShape(16.dp)
        )
        LazyRow(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ArchiveCategory.entries.toList()) { option ->
                FilterChip(selected = category == option, onClick = { category = option },
                    label = { Text(option.label, fontSize = 10.sp) })
            }
        }
        LazyRow(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(CatalogueSource.entries.toList()) { option ->
                FilterChip(selected = source == option, onClick = { source = option },
                    label = { Text(option.label, fontSize = 10.sp) })
            }
        }
        Text(if (source == CatalogueSource.ALL) "Multi-source catalogue" else source.label,
            color = Color(0xFF22D3EE), fontSize = 11.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp))
        when {
            loading -> Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF8B5CF6))
            }
            error != null -> Text(error!!, color = Color(0xFFFFB4AB), modifier = Modifier.padding(16.dp))
            results.isEmpty() -> Text("No titles found. Try another search or catalogue source.", color = Color.LightGray,
                modifier = Modifier.padding(16.dp))
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(results, key = { it.sourceName + ":" + it.identifier }) { item ->
                    Row(Modifier.fillMaxWidth().background(Color(0xFF17172A), RoundedCornerShape(16.dp))
                        .clickable { openCataloguePage(context, item.sourceUrl) }.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AsyncImage(model = item.thumbnailUrl ?: "https://archive.org/services/img/" + item.identifier,
                            contentDescription = item.title + " artwork", contentScale = ContentScale.Crop,
                            modifier = Modifier.width(104.dp).height(138.dp).background(Color(0xFF292943), RoundedCornerShape(10.dp)))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                            val meta = listOf(item.year, item.creator).filter { it.isNotBlank() }.joinToString(" • ")
                            if (meta.isNotBlank()) Text(meta, color = Color(0xFF22D3EE), fontSize = 11.sp,
                                modifier = Modifier.padding(top = 4.dp))
                            Text(item.sourceName, color = Color(0xFFB9A3FF), fontSize = 10.sp, modifier = Modifier.padding(top = 5.dp))
                            if (item.description.isNotBlank()) Text(item.description, color = Color.LightGray, fontSize = 11.sp,
                                maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 7.dp))
                            Text("Licence: " + item.licence, color = Color(0xFFFFD18B), fontSize = 9.sp,
                                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { openCataloguePage(context, item.sourceUrl) }) {
                                    Text("Source & rights")
                                    Spacer(Modifier.width(5.dp))
                                    Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        Text("Rights check: discovery listings are not streaming permissions. Internet Archive uploads may have uncertain rights; Wikimedia Commons licences vary by file. MAGIX Stream keeps results as source links until the individual title, media file, licence, attribution and UK distribution rights are verified.",
            color = Color(0xFF9AA3B5), fontSize = 10.sp, modifier = Modifier.padding(top = 5.dp, bottom = 12.dp))
    }
}

private fun openCataloguePage(context: android.content.Context, pageUrl: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pageUrl))) }
}

private fun searchInternetArchive(category: ArchiveCategory, search: String): List<ArchiveTitle> {
    val safeSearch = search.replace(Regex("[^A-Za-z0-9 ]"), " ").trim()
        .split(Regex("\\s+")).filter { it.isNotBlank() }.joinToString(" AND ")
    val query = if (safeSearch.isBlank()) category.query else category.query + " AND title:(" + safeSearch + ")"
    val candidates = listOf(query, category.query).distinct()
    var lastError: Exception? = null
    for (candidate in candidates) {
        val encoded = URLEncoder.encode(candidate, "UTF-8")
        val endpoint = "https://archive.org/advancedsearch.php?q=" + encoded +
            "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=year&fl%5B%5D=creator&fl%5B%5D=description" +
            "&rows=45&page=1&sort%5B%5D=downloads+desc&output=json"
        try {
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; instanceFollowRedirects = true; connectTimeout = 12000; readTimeout = 20000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "MAGIX-Stream-Android/1.1 (Android)")
            }
            val docs = try {
                val status = connection.responseCode
                if (status !in 200..299) throw java.io.IOException("Internet Archive HTTP " + status)
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                JSONObject(body).optJSONObject("response")?.optJSONArray("docs")
                    ?: throw java.io.IOException("Unexpected Internet Archive response")
            } finally { connection.disconnect() }
            val parsed = (0 until docs.length()).mapNotNull { index ->
                val doc = docs.optJSONObject(index) ?: return@mapNotNull null
                val id = doc.optString("identifier").trim()
                if (id.isBlank()) return@mapNotNull null
                ArchiveTitle(id, doc.optString("title").ifBlank { "Untitled archive item" },
                    doc.optString("year").takeIf { it != "null" } ?: "", jsonText(doc.opt("creator")).take(100),
                    jsonText(doc.opt("description")).replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").take(360),
                    "Internet Archive", "https://archive.org/details/" + id, "https://archive.org/services/img/" + id,
                    "Not verified — check item rights")
            }
            if (parsed.isNotEmpty()) return parsed
        } catch (e: Exception) { lastError = e }
    }
    if (lastError != null) throw java.io.IOException("Internet Archive unavailable", lastError)
    return emptyList()
}

private fun searchWikimediaCommons(category: ArchiveCategory, search: String): List<ArchiveTitle> {
    val terms = listOf(category.commonsTerm, search).filter { it.isNotBlank() }.joinToString(" ")
    val apiQuery = "filetype:video " + terms
    val endpoint = "https://commons.wikimedia.org/w/api.php?action=query&format=json&generator=search" +
        "&gsrsearch=" + URLEncoder.encode(apiQuery, "UTF-8") + "&gsrnamespace=6&gsrlimit=25" +
        "&prop=imageinfo&iiprop=url%7Cmime%7Cextmetadata&iiurlwidth=360"
    val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"; instanceFollowRedirects = true; connectTimeout = 12000; readTimeout = 20000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "MAGIX-Stream-Android/1.1 (Android)")
    }
    val root = try {
        val status = connection.responseCode
        if (status !in 200..299) throw java.io.IOException("Wikimedia Commons HTTP " + status)
        JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
    } finally { connection.disconnect() }
    val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
    val output = mutableListOf<ArchiveTitle>()
    val keys = pages.keys()
    while (keys.hasNext()) {
        val page = pages.optJSONObject(keys.next()) ?: continue
        val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
        if (!info.optString("mime").startsWith("video/", ignoreCase = true)) continue
        val pageTitle = page.optString("title")
        val metadata = info.optJSONObject("extmetadata")
        val artist = metadata?.optJSONObject("Artist")?.optString("value").orEmpty()
            .replace(Regex("<[^>]*>"), " ").take(100)
        val licence = metadata?.optJSONObject("LicenseShortName")?.optString("value")
            ?.replace(Regex("<[^>]*>"), " ") ?: "Licence metadata missing"
        val description = metadata?.optJSONObject("ImageDescription")?.optString("value")
            ?.replace(Regex("<[^>]*>"), " ")?.take(300).orEmpty()
        val pageUrl = "https://commons.wikimedia.org/wiki/" +
            URLEncoder.encode(pageTitle.replace(' ', '_'), "UTF-8")
        output += ArchiveTitle(page.optString("pageid"), pageTitle.removePrefix("File:")
            .substringBeforeLast('.').replace('_', ' '), "", artist, description,
            "Wikimedia Commons", pageUrl, info.optString("thumburl").takeIf { it.startsWith("https://") }, licence)
    }
    return output
}

private fun jsonText(value: Any?): String = when (value) {
    is org.json.JSONArray -> (0 until value.length()).joinToString(" ") { value.optString(it) }
    is String -> value
    else -> ""
}
