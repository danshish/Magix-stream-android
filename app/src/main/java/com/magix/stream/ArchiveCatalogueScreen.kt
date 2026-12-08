package com.magix.stream

import android.content.Intent
import android.net.Uri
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
    val identifier: String,
    val title: String,
    val year: String,
    val creator: String,
    val description: String
) {
    val detailsUrl: String get() = "https://archive.org/details/$identifier"
}

private enum class ArchiveCategory(val label: String, val query: String) {
    FILMS("Films", "mediatype:movies AND (subject:film OR subject:short film)"),
    TV("TV episodes", "mediatype:movies AND (subject:television OR subject:tv OR title:episode OR title:series)"),
    DOCS("Documentaries", "mediatype:movies AND subject:documentary"),
    ANIMATION("Animation", "mediatype:movies AND (subject:animation OR subject:cartoons)")
}

@Composable
fun ArchiveCatalogueScreen(initialCategory: String = "Films") {
    val context = LocalContext.current
    var category by remember { mutableStateOf(ArchiveCategory.entries.firstOrNull { it.label == initialCategory } ?: ArchiveCategory.FILMS) }
    var searchText by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<ArchiveTitle>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(category, refresh) {
        loading = true
        error = null
        val query = buildString {
            append(category.query)
            if (searchText.isNotBlank()) {
                val safe = searchText.trim().replace(Regex("[^A-Za-z0-9 ]"), " ")
                    .split(Regex("\\s+")).filter { it.isNotBlank() }.joinToString(" AND ")
                if (safe.isNotBlank()) append(" AND title:($safe)")
            }
        }
        try {
            results = withContext(Dispatchers.IO) { searchInternetArchive(query) }
        } catch (e: Exception) {
            error = "Catalogue couldn't be loaded. Check your connection and try again."
            results = emptyList()
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF090914)).padding(horizontal = 14.dp)) {
        Text("Discover", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 14.dp))
        Text("Browse archival films, television and documentaries", color = Color.LightGray,
            fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp, bottom = 12.dp))

        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Search titles") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                TextButton(onClick = { refresh++ }) { Text("Search") }
            },
            shape = RoundedCornerShape(16.dp)
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(ArchiveCategory.entries.toList()) { option ->
                FilterChip(
                    selected = category == option,
                    onClick = { category = option },
                    label = { Text(option.label, fontSize = 10.sp) }
                )
            }
        }

        Text("Internet Archive catalogue", color = Color(0xFF22D3EE), fontSize = 11.sp,
            fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))

        when {
            loading -> Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF8B5CF6))
            }
            error != null -> Text(error!!, color = Color(0xFFFFB4AB), modifier = Modifier.padding(16.dp))
            results.isEmpty() -> Text("No titles found. Try another search.", color = Color.LightGray,
                modifier = Modifier.padding(16.dp))
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(results, key = { it.identifier }) { item ->
                    Column(
                        Modifier.fillMaxWidth().background(Color(0xFF17172A), RoundedCornerShape(16.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.detailsUrl)))
                                }
                            }.padding(14.dp)
                    ) {
                        Text(item.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val meta = listOf(item.year, item.creator).filter { it.isNotBlank() }.joinToString(" • ")
                        if (meta.isNotBlank()) Text(meta, color = Color(0xFF22D3EE), fontSize = 11.sp,
                            modifier = Modifier.padding(top = 4.dp))
                        if (item.description.isNotBlank()) Text(item.description, color = Color.LightGray,
                            fontSize = 11.sp, maxLines = 3, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 7.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.detailsUrl)))
                                }
                            }) {
                                Text("Open source page")
                                Spacer(Modifier.width(5.dp))
                                Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }

        Text(
            "Rights check: these are discovery results, not pre-cleared streaming licences. Internet Archive says it cannot guarantee the copyright status of uploaded items. MAGIX Stream will only enable in-app playback after the individual title, file, licence and UK rights have been checked.",
            color = Color(0xFF9AA3B5), fontSize = 10.sp,
            modifier = Modifier.padding(top = 5.dp, bottom = 12.dp)
        )
    }
}

private fun searchInternetArchive(query: String): List<ArchiveTitle> {
    val fields = "identifier,title,year,creator,description"
    val encodedQuery = URLEncoder.encode(query, "UTF-8")
    val scrapeUrl = "https://archive.org/services/search/v1/scrape?q=$encodedQuery&fields=$fields&count=40"
    val advancedUrl = "https://archive.org/advancedsearch.php?q=$encodedQuery" +
        "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=year&fl%5B%5D=creator&fl%5B%5D=description" +
        "&rows=60&page=1&sort%5B%5D=downloads+desc&output=json"

    fun request(endpoint: String, scrape: Boolean): List<ArchiveTitle> {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 25000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "MAGIX-Stream-Android/1.0")
        }
        try {
            val status = connection.responseCode
            val input = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = input?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) throw java.io.IOException("Internet Archive returned HTTP $status")
            val root = JSONObject(body)
            val docs = if (scrape) root.optJSONArray("items") else root.optJSONObject("response")?.optJSONArray("docs")
            if (docs == null) throw java.io.IOException("Unexpected Internet Archive response")
            return (0 until docs.length()).mapNotNull { index ->
                val doc = docs.optJSONObject(index) ?: return@mapNotNull null
                val identifier = doc.optString("identifier").trim()
                if (identifier.isBlank()) return@mapNotNull null
                val descriptionValue = doc.opt("description")
                val description = when (descriptionValue) {
                    is org.json.JSONArray -> (0 until descriptionValue.length()).joinToString(" ") { descriptionValue.optString(it) }
                    is String -> descriptionValue
                    else -> ""
                }
                ArchiveTitle(
                    identifier = identifier,
                    title = doc.optString("title").ifBlank { "Untitled archive item" },
                    year = doc.optString("year").takeIf { it != "null" } ?: "",
                    creator = doc.opt("creator").let { value ->
                        when (value) {
                            is org.json.JSONArray -> value.optString(0)
                            is String -> value
                            else -> ""
                        }
                    },
                    description = description.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").take(420)
                )
            }
        } finally {
            connection.disconnect()
        }
    }

    // Use the documented Advanced Search JSON endpoint first. The scrape endpoint
    // has a different response shape and can return empty results on some queries.
    val advanced = runCatching { request(advancedUrl, false) }.getOrDefault(emptyList())
    if (advanced.isNotEmpty()) return advanced
    val primary = runCatching { request(scrapeUrl, true) }.getOrDefault(emptyList())
    if (primary.isNotEmpty()) return primary
    if (query.contains("television", true) || query.contains("episode", true)) {
        val broadQuery = "mediatype:movies AND subject:television"
        val broadUrl = "https://archive.org/advancedsearch.php?q=" +
            URLEncoder.encode(broadQuery, "UTF-8") +
            "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=year&fl%5B%5D=creator&fl%5B%5D=description" +
            "&rows=60&page=1&sort%5B%5D=downloads+desc&output=json"
        return request(broadUrl, false)
    }
    return emptyList()
}
