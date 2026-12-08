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
import androidx.compose.material.icons.filled.ArrowBack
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
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private data class ArchiveTitle(
    val identifier: String,
    val title: String,
    val year: String,
    val creator: String,
    val description: String,
    val sourceName: String,
    val sourceUrl: String,
    val thumbnailUrl: String? = null,
    val licence: String = "Not verified",
    val showId: Int? = null
)

private enum class ArchiveCategory(val label: String, val query: String, val commonsTerm: String) {
    FILMS("Films", "mediatype:movies AND (subject:film OR subject:short film)", "film"),
    TV("TV episodes", "mediatype:movies AND (subject:television OR subject:tv OR title:episode OR title:series)", "television episode"),
    SERIES("TV series", "mediatype:movies AND (subject:television OR subject:tv OR title:series)", "television series"),
    DOCS("Documentaries", "mediatype:movies AND subject:documentary", "documentary"),
    ANIMATION("Animation", "mediatype:movies AND (subject:animation OR subject:cartoons)", "animated film")
}

private enum class CatalogueSource(val label: String) {
    ALL("All sources"), ARCHIVE("Internet Archive"), COMMONS("Wikimedia Commons"), TVMAZE("TVmaze")
}

@Composable
fun ArchiveCatalogueScreen(initialCategory: String = "Films") {
    val context = LocalContext.current
    var category by remember {
        mutableStateOf(
            ArchiveCategory.entries.firstOrNull {
                it.label.equals(initialCategory, true) ||
                    (initialCategory.equals("Series", true) && it == ArchiveCategory.SERIES)
            } ?: ArchiveCategory.FILMS
        )
    }
    var source by remember { mutableStateOf(CatalogueSource.ALL) }
    var searchText by remember { mutableStateOf("") }
    var submittedQuery by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<ArchiveTitle>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var warnings by remember { mutableStateOf<List<String>>(emptyList()) }
    var page by remember { mutableIntStateOf(0) }
    var hasMore by remember { mutableStateOf(true) }
    var selectedShow by remember { mutableStateOf<ArchiveTitle?>(null) }
    var episodes by remember { mutableStateOf<List<ArchiveTitle>>(emptyList()) }

    LaunchedEffect(category, source, page, submittedQuery, selectedShow?.showId) {
        loading = true
        error = null
        warnings = emptyList()
        try {
            val selected = selectedShow
            if (selected != null) {
                episodes = withContext(Dispatchers.IO) { fetchTvMazeEpisodes(selected.showId!!) }
            } else {
                val outcome = withContext(Dispatchers.IO) {
                    searchCatalogues(category, source, submittedQuery, page)
                }
                results = (if (page == 0) outcome.items else
                    (results + outcome.items).distinctBy { it.sourceName + ":" + it.identifier }).take(1000)
                warnings = outcome.warnings
                hasMore = outcome.items.isNotEmpty() && results.size < 1000 &&
                    !(source == CatalogueSource.TVMAZE && submittedQuery.isNotBlank())
            }
        } catch (e: Exception) {
            if (page == 0) results = emptyList()
            error = if (selectedShow != null) "Episodes couldn't be loaded. Please try again."
                else "The catalogue couldn't be loaded. Check your connection and try again."
            hasMore = false
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF090914)).padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            if (selectedShow != null) {
                IconButton(onClick = { selectedShow = null; episodes = emptyList() }) {
                    Icon(Icons.Default.ArrowBack, "Back to series", tint = Color(0xFF22D3EE))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    selectedShow?.title ?: if (category == ArchiveCategory.SERIES || category == ArchiveCategory.TV)
                        "TV shows & episodes" else "Discover",
                    color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 14.dp)
                )
                Text(
                    if (selectedShow != null) "Episode guide and original source information"
                    else if (category == ArchiveCategory.SERIES || category == ArchiveCategory.TV)
                        "Explore television collections, series and episode guides"
                    else "Browse films, documentaries and animation from multiple catalogues",
                    color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp, bottom = 12.dp)
                )
            }
        }

        if (selectedShow == null) {
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search titles") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    TextButton(onClick = {
                        submittedQuery = searchText.trim()
                        page = 0
                        results = emptyList()
                        hasMore = true
                    }) { Text("Search") }
                },
                shape = RoundedCornerShape(16.dp)
            )

            LazyRow(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(ArchiveCategory.entries.toList()) { option ->
                    FilterChip(
                        selected = category == option,
                        onClick = {
                            category = option
                            selectedShow = null
                            page = 0
                            results = emptyList()
                        },
                        label = { Text(option.label, fontSize = 10.sp) }
                    )
                }
            }

            LazyRow(
                Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(CatalogueSource.entries.toList()) { option ->
                    FilterChip(
                        selected = source == option,
                        onClick = {
                            source = option
                            page = 0
                            results = emptyList()
                        },
                        enabled = option != CatalogueSource.TVMAZE || category == ArchiveCategory.SERIES,
                        label = { Text(option.label, fontSize = 10.sp) }
                    )
                }
            }

            Text(
                if (source == CatalogueSource.ALL) "Multi-source catalogue"
                else source.label,
                color = Color(0xFF22D3EE), fontSize = 11.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        when {
            loading && results.isEmpty() && episodes.isEmpty() -> Box(
                Modifier.fillMaxWidth().padding(28.dp),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) { CircularProgressIndicator(color = Color(0xFF8B5CF6)) }

            error != null && results.isEmpty() && episodes.isEmpty() ->
                Text(error!!, color = Color(0xFFFFB4AB), modifier = Modifier.padding(16.dp))

            selectedShow != null && episodes.isEmpty() && !loading ->
                Text("No episode records were returned for this series.", color = Color.LightGray, modifier = Modifier.padding(16.dp))

            selectedShow != null -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(episodes, key = { it.identifier }) { episode ->
                    CatalogueCard(episode) { openCataloguePage(context, episode.sourceUrl) }
                }
            }

            results.isEmpty() && !loading ->
                Text("No titles found. Try another search or catalogue source.", color = Color.LightGray,
                    modifier = Modifier.padding(16.dp))

            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(results, key = { it.sourceName + ":" + it.identifier }) { item ->
                    CatalogueCard(item) {
                        if (item.sourceName == "TVmaze" && item.showId != null) {
                            selectedShow = item
                            episodes = emptyList()
                        } else {
                            openCataloguePage(context, item.sourceUrl)
                        }
                    }
                }
                item {
                    if (loading) {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            CircularProgressIndicator(color = Color(0xFF8B5CF6))
                        }
                    } else if (hasMore && results.size < 1000) {
                        OutlinedButton(
                            onClick = { page++ },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
                        ) { Text("Load more titles  ·  ${results.size}/1,000") }
                    } else {
                        Text(
                            if (results.size >= 1000) "Showing the first 1,000 catalogue matches. Refine your search for more."
                            else "You've reached the end of these catalogue results.",
                            color = Color(0xFF9AA3B5), fontSize = 10.sp,
                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                        )
                    }
                }
            }
        }

        if (warnings.isNotEmpty()) {
            Text(warnings.joinToString("  •  "), color = Color(0xFFFFD18B), fontSize = 9.sp,
                modifier = Modifier.padding(vertical = 4.dp))
        }

        Text(
            "TV programme metadata: TVmaze (CC BY-SA), https://www.tvmaze.com. Discovery is not streaming permission. Internet Archive rights vary by item; Wikimedia Commons licences vary by file. TVmaze supplies programme metadata, not episode video. MAGIX only enables playback for media files that have been separately verified and approved for the relevant territories.",
            color = Color(0xFF9AA3B5), fontSize = 10.sp,
            modifier = Modifier.padding(top = 5.dp, bottom = 12.dp)
        )
    }
}

@Composable
private fun CatalogueCard(item: ArchiveTitle, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(Color(0xFF17172A), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(
            model = item.thumbnailUrl,
            contentDescription = item.title + " artwork",
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(104.dp).height(138.dp)
                .background(Color(0xFF292943), RoundedCornerShape(10.dp))
        )
        Column(Modifier.weight(1f)) {
            Text(item.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            val meta = listOf(item.year, item.creator).filter { it.isNotBlank() }.joinToString(" • ")
            if (meta.isNotBlank()) Text(meta, color = Color(0xFF22D3EE), fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp))
            Text(item.sourceName, color = Color(0xFFB9A3FF), fontSize = 10.sp,
                modifier = Modifier.padding(top = 5.dp))
            if (item.description.isNotBlank()) Text(item.description, color = Color.LightGray,
                fontSize = 11.sp, maxLines = 3, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 7.dp))
            Text("Licence / rights: " + item.licence, color = Color(0xFFFFD18B), fontSize = 9.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 5.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onClick) {
                    Text(if (item.sourceName == "TVmaze") "View episodes" else "Source & rights")
                    Spacer(Modifier.width(5.dp))
                    Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

private data class CatalogueOutcome(
    val items: List<ArchiveTitle>,
    val warnings: List<String>
)

private fun searchCatalogues(
    category: ArchiveCategory,
    source: CatalogueSource,
    query: String,
    page: Int
): CatalogueOutcome {
    val found = mutableListOf<ArchiveTitle>()
    val warnings = mutableListOf<String>()
    val useArchive = source == CatalogueSource.ALL || source == CatalogueSource.ARCHIVE
    val useCommons = source == CatalogueSource.ALL || source == CatalogueSource.COMMONS
    val useTvMaze = category == ArchiveCategory.SERIES &&
        (source == CatalogueSource.ALL || source == CatalogueSource.TVMAZE)

    if (useArchive) try {
        found += searchInternetArchive(category, query, page)
    } catch (_: Exception) { warnings += "Internet Archive unavailable" }

    if (useCommons) try {
        found += searchWikimediaCommons(category, query, page)
    } catch (_: Exception) { warnings += "Wikimedia Commons unavailable" }

    if (useTvMaze) try {
        found += searchTvMazeShows(query, page)
    } catch (_: Exception) { warnings += "TVmaze unavailable" }

    if (found.isEmpty() && warnings.size > 0) {
        throw java.io.IOException("All selected catalogue providers are unavailable")
    }
    return CatalogueOutcome(found.distinctBy { it.sourceName + ":" + it.identifier }, warnings)
}

private fun searchInternetArchive(category: ArchiveCategory, search: String, page: Int): List<ArchiveTitle> {
    val safeSearch = search.replace(Regex("[^A-Za-z0-9 ]"), " ").trim()
        .split(Regex("\\s+")).filter { it.isNotBlank() }.joinToString(" AND ")
    val query = if (safeSearch.isBlank()) category.query else category.query + " AND title:(" + safeSearch + ")"
    val endpoint = "https://archive.org/advancedsearch.php?q=" + URLEncoder.encode(query, "UTF-8") +
        "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=year&fl%5B%5D=creator&fl%5B%5D=description" +
        "&rows=100&page=" + (page + 1) + "&sort%5B%5D=downloads+desc&output=json"
    val root = getJson(endpoint)
    val response = root.optJSONObject("response") ?: return emptyList()
    val docs = response.optJSONArray("docs") ?: return emptyList()
    return (0 until docs.length()).mapNotNull { index ->
        val doc = docs.optJSONObject(index) ?: return@mapNotNull null
        val id = doc.optString("identifier").trim()
        if (id.isBlank()) return@mapNotNull null
        ArchiveTitle(
            identifier = id,
            title = doc.optString("title").ifBlank { "Untitled archive item" },
            year = doc.optString("year").takeIf { it != "null" } ?: "",
            creator = jsonText(doc.opt("creator")).take(100),
            description = jsonText(doc.opt("description")).replace(Regex("<[^>]*>"), " ")
                .replace(Regex("\\s+"), " ").take(360),
            sourceName = "Internet Archive",
            sourceUrl = "https://archive.org/details/" + id,
            thumbnailUrl = "https://archive.org/services/img/" + id,
            licence = "Not verified — check individual item"
        )
    }
}

private fun searchWikimediaCommons(category: ArchiveCategory, search: String, page: Int): List<ArchiveTitle> {
    val terms = listOf(category.commonsTerm, search).filter { it.isNotBlank() }.joinToString(" ")
    val endpoint = "https://commons.wikimedia.org/w/api.php?action=query&format=json&generator=search" +
        "&gsrsearch=" + URLEncoder.encode("filetype:video " + terms, "UTF-8") +
        "&gsrnamespace=6&gsrlimit=25&gsroffset=" + (page * 25) +
        "&prop=imageinfo&iiprop=url%7Cmime%7Cextmetadata&iiurlwidth=360"
    val root = getJson(endpoint)
    val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
    val output = mutableListOf<ArchiveTitle>()
    val keys = pages.keys()
    while (keys.hasNext()) {
        val pageObject = pages.optJSONObject(keys.next()) ?: continue
        val info = pageObject.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
        if (!info.optString("mime").startsWith("video/", ignoreCase = true)) continue
        val pageTitle = pageObject.optString("title")
        val metadata = info.optJSONObject("extmetadata")
        val artist = metadata?.optJSONObject("Artist")?.optString("value").orEmpty()
            .replace(Regex("<[^>]*>"), " ").take(100)
        val licence = metadata?.optJSONObject("LicenseShortName")?.optString("value")
            ?.replace(Regex("<[^>]*>"), " ") ?: "Licence metadata missing"
        val description = metadata?.optJSONObject("ImageDescription")?.optString("value")
            ?.replace(Regex("<[^>]*>"), " ")?.take(300).orEmpty()
        val pageUrl = "https://commons.wikimedia.org/wiki/" +
            URLEncoder.encode(pageTitle.replace(' ', '_'), "UTF-8")
        output += ArchiveTitle(
            identifier = pageObject.optString("pageid"),
            title = pageTitle.removePrefix("File:").substringBeforeLast('.').replace('_', ' '),
            year = "",
            creator = artist,
            description = description,
            sourceName = "Wikimedia Commons",
            sourceUrl = pageUrl,
            thumbnailUrl = info.optString("thumburl").takeIf { it.startsWith("https://") },
            licence = licence
        )
    }
    return output
}

private fun searchTvMazeShows(search: String, page: Int): List<ArchiveTitle> {
    val endpoint = if (search.isNotBlank()) {
        "https://api.tvmaze.com/search/shows?q=" + URLEncoder.encode(search, "UTF-8")
    } else {
        "https://api.tvmaze.com/shows?page=" + page
    }
    val json = getJsonArray(endpoint)
    return (0 until json.length()).mapNotNull { index ->
        val wrapper = json.optJSONObject(index) ?: return@mapNotNull null
        val show = if (search.isNotBlank()) wrapper.optJSONObject("show") ?: return@mapNotNull null else wrapper
        val id = show.optInt("id", -1)
        if (id < 0) return@mapNotNull null
        val image = show.optJSONObject("image")
        ArchiveTitle(
            identifier = id.toString(),
            title = show.optString("name").ifBlank { "Untitled series" },
            year = show.optString("premiered").take(4),
            creator = listOf(show.optString("language"), show.optJSONArray("genres")?.let { jsonStringArray(it) })
                .filterNotNull().filter { it.isNotBlank() }.joinToString(" • "),
            description = show.optString("summary").replace(Regex("<[^>]*>"), " ")
                .replace(Regex("\\s+"), " ").take(300),
            sourceName = "TVmaze",
            sourceUrl = show.optString("url").ifBlank { "https://www.tvmaze.com/shows/" + id },
            thumbnailUrl = image?.optString("medium")?.takeIf { it.startsWith("https://") },
            licence = "Programme metadata CC BY-SA — not a video licence",
            showId = id
        )
    }
}

private fun fetchTvMazeEpisodes(showId: Int): List<ArchiveTitle> {
    val json = getJsonArray("https://api.tvmaze.com/shows/" + showId + "/episodes")
    return (0 until json.length()).mapNotNull { index ->
        val episode = json.optJSONObject(index) ?: return@mapNotNull null
        val number = episode.optInt("number", 0)
        val season = episode.optInt("season", 0)
        val name = episode.optString("name").ifBlank { "Episode " + number }
        val image = episode.optJSONObject("image")
        ArchiveTitle(
            identifier = episode.optString("id"),
            title = "S" + season.toString().padStart(2, '0') + "E" + number.toString().padStart(2, '0') + " · " + name,
            year = episode.optString("airdate"),
            creator = episode.optString("runtime").takeIf { it.isNotBlank() && it != "null" }?.plus(" min").orEmpty(),
            description = episode.optString("summary").replace(Regex("<[^>]*>"), " ")
                .replace(Regex("\\s+"), " ").take(300),
            sourceName = "TVmaze episode guide",
            sourceUrl = episode.optString("url").ifBlank { "https://www.tvmaze.com" },
            thumbnailUrl = image?.optString("medium")?.takeIf { it.startsWith("https://") },
            licence = "Episode metadata CC BY-SA — video not supplied"
        )
    }
}

private fun getJson(endpoint: String): JSONObject {
    val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        instanceFollowRedirects = true
        connectTimeout = 12000
        readTimeout = 20000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "MAGIX-Stream-Android/1.2 (Android)")
    }
    return try {
        val status = connection.responseCode
        if (status !in 200..299) throw java.io.IOException("HTTP " + status)
        JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
    } finally { connection.disconnect() }
}

private fun getJsonArray(endpoint: String): JSONArray {
    val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        instanceFollowRedirects = true
        connectTimeout = 12000
        readTimeout = 25000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "MAGIX-Stream-Android/1.2 (Android)")
    }
    return try {
        val status = connection.responseCode
        if (status !in 200..299) throw java.io.IOException("HTTP " + status)
        JSONArray(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
    } finally { connection.disconnect() }
}

private fun openCataloguePage(context: android.content.Context, pageUrl: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pageUrl))) }
}

private fun jsonText(value: Any?): String = when (value) {
    is JSONArray -> (0 until value.length()).joinToString(" ") { value.optString(it) }
    is String -> value
    else -> ""
}

private fun jsonStringArray(value: JSONArray): String =
    (0 until value.length()).joinToString(", ") { value.optString(it) }
