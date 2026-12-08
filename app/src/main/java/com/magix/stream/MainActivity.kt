package com.magix.stream

import android.net.Uri
import android.os.Bundle
import android.content.pm.ActivityInfo
import android.view.View
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.cast.CastPlayer
import androidx.media3.cast.MediaRouteButton
import androidx.media3.cast.rememberMediaRouteButtonState
import androidx.media3.common.MediaItem
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.net.URL
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

data class StreamItem(val name: String, val url: String, val group: String = "My playlist", val tvgId: String = "")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MagixStreamApp() }
    }
}

private val Ink = Color(0xFF090914)
private val Panel = Color(0xFF17172A)
private val Purple = Color(0xFF8B5CF6)
private val Cyan = Color(0xFF22D3EE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MagixStreamApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("magix_stream", 0) }
    var channels by remember { mutableStateOf(loadItems(prefs.getString("channels", "[]") ?: "[]")) }
    var films by remember { mutableStateOf(loadItems(prefs.getString("films", "[]") ?: "[]")) }
    var selected by remember { mutableStateOf<StreamItem?>(null) }
    var tab by remember { mutableStateOf("Home") }
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showAdd by remember { mutableStateOf(false) }
    var addTo by remember { mutableStateOf("Live TV") }
    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    var favourites by remember { mutableStateOf(prefs.getStringSet("favourites", emptySet())?.toSet() ?: emptySet()) }
    var history by remember { mutableStateOf(loadItems(prefs.getString("history", "[]") ?: "[]")) }
    var profile by remember { mutableStateOf(prefs.getString("profile", "Main profile") ?: "Main profile") }
    var playlistLoading by remember { mutableStateOf(false) }
    var showIntro by remember { mutableStateOf(true) }

    fun persist() {
        prefs.edit().putString("channels", saveItems(channels))
            .putString("films", saveItems(films))
            .putString("history", saveItems(history))
            .putStringSet("favourites", favourites)
            .putString("profile", profile).apply()
    }

    fun openItem(item: StreamItem) {
        selected = item
        history = (listOf(item) + history.filterNot { it.url == item.url }).take(40)
        persist()
    }

    val playlistPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                    val parsed = parseM3u(reader.readText())
                    if (parsed.isNotEmpty()) {
                        channels = (parsed + channels).distinctBy { it.url }
                        persist()
                        Toast.makeText(context, "Imported ${parsed.size} channels", Toast.LENGTH_LONG).show()
                    } else Toast.makeText(context, "No playable entries found", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Could not read playlist: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun loadEnglishPlaylist() {
        if (playlistLoading) return
        playlistLoading = true
        Thread {
            try {
                val connection = URL("https://iptv-org.github.io/iptv/languages/eng.m3u").openConnection().apply {
                    connectTimeout = 15000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "MAGIX Stream Android")
                }
                val body = connection.getInputStream().bufferedReader().use { it.readText() }
                val parsed = parseM3u(body)
                Handler(Looper.getMainLooper()).post {
                    if (parsed.isNotEmpty()) {
                        channels = (parsed + channels).distinctBy { it.url }
                        persist()
                        Toast.makeText(context, "MAGIX Stream synced ${parsed.size} English channels", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "No stream entries were found in the playlist", Toast.LENGTH_LONG).show()
                    }
                    playlistLoading = false
                }
            } catch (e: Exception) {
                Handler(Looper.getMainLooper()).post {
                    playlistLoading = false
                    Toast.makeText(context, "Playlist download failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    LaunchedEffect(Unit) { loadEnglishPlaylist() }
    LaunchedEffect(Unit) { delay(8000); showIntro = false }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Purple, secondary = Cyan,
        onBackground = Color.White, onSurface = Color.White
    )) {
        if (showIntro) {
            MagixIntroScreen()
        } else Scaffold(
            containerColor = Ink,
            topBar = {
                if (selected == null) TopAppBar(
                    title = {
                        Column {
                            Text("MAGIX", color = Cyan, fontWeight = FontWeight.Black, letterSpacing = 3.sp, fontSize = 13.sp)
                            Text("STREAM", color = Color.White, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                        }
                    },
                    actions = { IconButton(onClick = { playlistPicker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Default.PlaylistAdd, "Import playlist", tint = Cyan)
                    } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Ink)
                )
            },
            bottomBar = {
                if (selected == null) NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    listOf("Home", "Live TV", "Films", "Series", "More").forEach { item ->
                        val icon = when (item) {
                            "Home" -> Icons.Default.Home
                            "Discover" -> Icons.Default.Explore
                            "Live TV" -> Icons.Default.LiveTv
                            "Films" -> Icons.Default.Movie
                            "Series" -> Icons.Default.Tv
                            "TV Guide" -> Icons.Default.CalendarMonth
                            "More" -> Icons.Default.Menu
                            else -> Icons.Default.Favorite
                        }
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = { tab = item; selected = null },
                            icon = { Icon(icon, contentDescription = item) },
                            label = { Text(item, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Cyan, selectedTextColor = Cyan,
                                indicatorColor = Purple.copy(alpha = .22f),
                                unselectedIconColor = Color.LightGray,
                                unselectedTextColor = Color.LightGray
                            )
                        )
                    }
                }
            }
        ) { padding ->
            if (selected != null) {
                PlayerScreen(selected!!, onBack = { selected = null }, modifier = Modifier.padding(padding))
            } else {
                Column(Modifier.fillMaxSize().padding(padding)) {
                    when (tab) {
                        "Home" -> {
                            HeroBanner(
                                onLive = { tab = "Live TV" }, onFilms = { tab = "Films" },
                                onImport = { playlistPicker.launch(arrayOf("*/*")) }
                            )
                            SectionTitle("Your library")
                            val recent = (history + channels + films).distinctBy { it.url }.take(5)
                            if (recent.isEmpty()) EmptyState("Your watchlist starts here", "Import an authorised IPTV playlist or add a film URL.")
                            else LazyColumn { items(recent) { StreamRow(it, onClick = { openItem(it) }) } }
                        }
                        "Discover" -> ArchiveCatalogueScreen()
                        "Live TV" -> {
                            PageHeader("Live television", "English channels sync automatically when the app opens")
                            SearchBox(query, { query = it })
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { playlistPicker.launch(arrayOf("*/*")) }) {
                                    Icon(Icons.Default.UploadFile, null); Spacer(Modifier.width(6.dp)); Text("Import M3U")
                                }
                                OutlinedButton(onClick = { addTo = "Live TV"; showAdd = true }) {
                                    Icon(Icons.Default.Add, null); Text(" Add channel")
                                }
                            }
                            if (playlistLoading) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = Cyan)
                                    Spacer(Modifier.width(9.dp))
                                    Text("Syncing your channel guide…", color = Color.LightGray, fontSize = 12.sp)
                                }
                            } else {
                                TextButton(onClick = { loadEnglishPlaylist() }, modifier = Modifier.padding(start = 12.dp)) {
                                    Icon(Icons.Default.Refresh, null, tint = Cyan)
                                    Text(" Refresh channel list", color = Cyan)
                                }
                            }
                            val searched = channels.filter { it.name.contains(query, true) || it.group.contains(query, true) }
                            val categories = listOf("All") + searched.map { channelCategory(it) }.distinct().sorted()
                            if (searched.isEmpty()) EmptyState("Getting your channels ready", "MAGIX Stream loads its built-in English community playlist automatically. You can also add your own authorised streams.")
                            else {
                                if (selectedCategory !in categories) selectedCategory = "All"
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(categories) { category ->
                                        FilterChip(
                                            selected = selectedCategory == category,
                                            onClick = { selectedCategory = category },
                                            label = { Text(category) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = Purple.copy(alpha = .35f),
                                                selectedLabelColor = Cyan,
                                                labelColor = Color.LightGray
                                            )
                                        )
                                    }
                                }
                                val filtered = searched.filter { selectedCategory == "All" || channelCategory(it) == selectedCategory }
                                val grouped = filtered.groupBy { channelCategory(it) }.toSortedMap()
                                LazyColumn {
                                    grouped.forEach { (category, entries) ->
                                        item(key = "heading_$category") { SectionTitle("$category  ·  ${entries.size}") }
                                        items(entries, key = { it.url }) { channel ->
                                            StreamRow(channel, onClick = { openItem(channel) }, trailing = {
                                                IconButton(onClick = { val updated = favourites + channel.url; favourites = updated; prefs.edit().putStringSet("favourites", updated).apply() }) {
                                                    Icon(Icons.Default.FavoriteBorder, null, tint = Cyan)
                                                }
                                            })
                                        }
                                    }
                                }
                            }
                        }
                        "Films" -> OpenFilmsScreen(onPlay = { openItem(it) })
                        "Series" -> ArchiveCatalogueScreen(initialCategory = "TV series")
                        "TV Guide" -> EpgScreen(channels)
                        "Profile" -> {
                            PageHeader("Profiles", "Choose a viewing profile on this device")
                            listOf("Main profile", "Kids profile", "Guest profile").forEach { name ->
                                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                                    .background(Panel, RoundedCornerShape(14.dp)).clickable {
                                        profile = name
                                        prefs.edit().putString("profile", name).apply()
                                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(if (name == "Kids profile") Icons.Default.ChildCare else Icons.Default.Person, null, tint = Cyan)
                                    Spacer(Modifier.width(12.dp))
                                    Text(name, color = Color.White, modifier = Modifier.weight(1f))
                                    if (profile == name) Icon(Icons.Default.CheckCircle, null, tint = Cyan)
                                }
                            }
                            SectionTitle("Recently watched")
                            if (history.isEmpty()) EmptyState("Nothing watched yet", "Start playing authorised content and it will appear here.")
                            else LazyColumn { items(history) { StreamRow(it, onClick = { openItem(it) }) } }
                        }
                        "More" -> {
                            PageHeader("More", "Your MAGIX Stream library and settings")
                            val destinations = listOf(
                                "Discover" to Icons.Default.Explore,
                                "TV Guide" to Icons.Default.CalendarMonth,
                                "Favourites" to Icons.Default.Favorite,
                                "Profile" to Icons.Default.Person
                            )
                            destinations.forEach { (destination, destinationIcon) ->
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)
                                        .background(Panel, RoundedCornerShape(14.dp))
                                        .clickable { tab = destination }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(destinationIcon, null, tint = Cyan)
                                    Spacer(Modifier.width(12.dp))
                                    Text(destination, color = Color.White, modifier = Modifier.weight(1f))
                                    Icon(Icons.Default.ChevronRight, null, tint = Color.LightGray)
                                }
                            }
                        }
                        "Favourites" -> {
                            PageHeader("Favourites", "Your saved channels and films")
                            val all = (channels + films).filter { it.url in favourites }
                            if (all.isEmpty()) EmptyState("Nothing saved yet", "Use the heart beside a channel to save it here.")
                            else LazyColumn { items(all) { StreamRow(it, onClick = { openItem(it) }) } }
                        }
                        else -> {
                            PageHeader("Your library", "Choose a section from More")
                        }
                    }
                }
            }
        }

        if (showAdd) {
            AlertDialog(
                onDismissRequest = { showAdd = false },
                title = { Text("Add $addTo") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(newName, { newName = it }, label = { Text("Name") }, singleLine = true)
                        OutlinedTextField(newUrl, { newUrl = it }, label = { Text("Stream URL (https://)") }, singleLine = true)
                        Text("Only add streams you own or are authorised to access.", color = Color.LightGray, fontSize = 12.sp)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (newName.isNotBlank() && newUrl.startsWith("https://")) {
                            val item = StreamItem(newName.trim(), newUrl.trim(), "Added by you")
                            if (addTo == "Films" || addTo == "Series") films = films + item else channels = channels + item
                            persist(); newName = ""; newUrl = ""; showAdd = false
                        } else Toast.makeText(context, "Enter a name and a valid HTTPS URL", Toast.LENGTH_SHORT).show()
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
                containerColor = Panel
            )
        }
    }
}


@Composable
fun MagixIntroScreen() {
    val transition = rememberInfiniteTransition(label = "magix_intro")
    val pulse by transition.animateFloat(
        initialValue = 0.88f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1250, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logo_pulse"
    )
    val orbit by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "orbit"
    )
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(8000, easing = LinearEasing),
        label = "intro_progress"
    )
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF050510), Color(0xFF17102F), Color(0xFF071A2B)))),
        contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height * .40f)
            drawCircle(Purple.copy(alpha = .13f), size.minDimension * .39f, center)
            drawCircle(Cyan.copy(alpha = .09f), size.minDimension * .31f, center, style = Stroke(width = 3.dp.toPx()))
            drawCircle(Purple.copy(alpha = .20f), size.minDimension * .43f, center, style = Stroke(width = 1.5.dp.toPx()))
            val angle = Math.toRadians(orbit.toDouble())
            val orbitPoint = androidx.compose.ui.geometry.Offset(
                center.x + kotlin.math.cos(angle).toFloat() * size.minDimension * .39f,
                center.y + kotlin.math.sin(angle).toFloat() * size.minDimension * .39f
            )
            drawCircle(Cyan, 6.dp.toPx(), orbitPoint)
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size((148 * pulse).dp).background(
                Brush.linearGradient(listOf(Color(0xFFB04CFF), Color(0xFF5730C9), Color(0xFF08CFEA))),
                RoundedCornerShape(38.dp)
            ), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.LiveTv, contentDescription = "MAGIX Stream", tint = Color.White, modifier = Modifier.size(88.dp))
                Box(Modifier.align(Alignment.BottomEnd).padding(10.dp).size(38.dp)
                    .background(Color(0xFF080817), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PlayArrow, null, tint = Cyan, modifier = Modifier.size(29.dp))
                }
            }
            Spacer(Modifier.height(34.dp))
            Text("MAGIX", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 6.sp)
            Text("STREAM", color = Cyan, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 8.sp)
            Spacer(Modifier.height(12.dp))
            Text("YOUR ENTERTAINMENT. UNLIMITED POSSIBILITIES.", color = Color.LightGray,
                fontSize = 9.sp, letterSpacing = 1.2.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(54.dp))
            Box(Modifier.fillMaxWidth().height(5.dp).background(Color.White.copy(alpha = .12f), CircleShape)) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(Purple, Cyan)), CircleShape))
            }
            Spacer(Modifier.height(14.dp))
            Text("POWERING UP YOUR EXPERIENCE", color = Color.White.copy(alpha = .72f),
                fontSize = 10.sp, letterSpacing = 2.sp)
        }
    }
}

@Composable
fun HeroBanner(onLive: () -> Unit, onFilms: () -> Unit, onImport: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(16.dp)
            .background(Brush.linearGradient(listOf(Color(0xFF29204D), Color(0xFF102A3A), Color(0xFF17172A))), RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Text("YOUR ENTERTAINMENT.", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Text("Everything on\none screen.", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 34.sp)
        Spacer(Modifier.height(8.dp))
        Text("Live channels. Films. Your library.", color = Color.LightGray, fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onLive) { Icon(Icons.Default.LiveTv, null); Text(" Live TV") }
            OutlinedButton(onClick = onFilms) { Icon(Icons.Default.Movie, null); Text(" Films") }
        }
        TextButton(onClick = onImport) { Text("＋ Import an authorised playlist", color = Cyan) }
    }
}

@Composable
fun PageHeader(title: String, subtitle: String) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(title, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Color.LightGray, fontSize = 12.sp)
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(title, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
}

@Composable
fun SearchBox(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, onChange, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = { Text("Search channels and titles") },
        leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun EmptyState(title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.Tv, null, tint = Purple, modifier = Modifier.size(46.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(6.dp))
        Text(body, color = Color.LightGray, fontSize = 13.sp)
    }
}

@Composable
fun StreamRow(item: StreamItem, onClick: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp)
            .background(Panel, RoundedCornerShape(14.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).background(Purple.copy(alpha = .2f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.PlayArrow, null, tint = Cyan)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.name, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.group, color = Color.LightGray, fontSize = 11.sp)
        }
        trailing?.invoke()
        Icon(Icons.Default.ChevronRight, null, tint = Color.Gray)
    }
}

@OptIn(UnstableApi::class, ExperimentalApi::class)
@Composable
fun PlayerScreen(item: StreamItem, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    var fullScreen by remember { mutableStateOf(false) }
    val localPlayer = remember(item.url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(item.url))
            prepare()
            playWhenReady = true
        }
    }
    val player = remember(localPlayer) {
        CastPlayer.Builder(context).setLocalPlayer(localPlayer).build()
    }
    val castButtonState = rememberMediaRouteButtonState()
    DisposableEffect(localPlayer) { onDispose { localPlayer.release() } }
    DisposableEffect(fullScreen) {
        val decor = activity?.window?.decorView
        val oldOrientation = activity?.requestedOrientation
        if (fullScreen) {
            decor?.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            decor?.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            decor?.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
            if (oldOrientation != null) activity?.requestedOrientation = oldOrientation
        }
    }
    Box(modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx -> PlayerView(ctx).apply {
                this.player = player
                useController = true
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                setKeepContentOnPlayerReset(true)
            } },
            update = { it.player = player },
            modifier = Modifier.fillMaxSize()
        )
        if (!fullScreen) {
            Row(
                Modifier.align(Alignment.TopStart).fillMaxWidth()
                    .background(Ink.copy(alpha = .94f)).padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Color.White) }
                Column(Modifier.weight(1f)) {
                    Text(item.name, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("MAGIX Stream Player", color = Cyan, fontSize = 10.sp)
                }
                CompositionLocalProvider(LocalContentColor provides Cyan) {
                    MediaRouteButton(modifier = Modifier.size(44.dp), state = castButtonState)
                }
                IconButton(onClick = { fullScreen = true }) {
                    Icon(Icons.Default.Fullscreen, "Enter full screen", tint = Cyan)
                }
            }
            Text(
                "If playback fails, check that the source is reachable and authorised.",
                color = Color.White.copy(alpha = .75f), fontSize = 11.sp,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Ink.copy(alpha = .8f)).padding(10.dp)
            )
        } else {
            Row(Modifier.align(Alignment.TopEnd).padding(10.dp)
                .background(Ink.copy(alpha = .65f), RoundedCornerShape(30.dp))) {
                CompositionLocalProvider(LocalContentColor provides Cyan) {
                    MediaRouteButton(modifier = Modifier.size(44.dp), state = castButtonState)
                }
                IconButton(onClick = { fullScreen = false }) {
                    Icon(Icons.Default.FullscreenExit, "Exit full screen", tint = Color.White)
                }
            }
        }
    }
}

fun channelCategory(item: StreamItem): String {
    val text = (item.name + " " + item.group).lowercase()
    return when {
        listOf("news", "bbc news", "sky news", "cnn", "al jazeera").any { it in text } -> "News"
        listOf("sport", "sports", "football", "cricket", "rugby", "tennis", "espn", "sky sports").any { it in text } -> "Sport"
        listOf("kids", "children", "cartoon", "disney", "nickelodeon", "cbeebies").any { it in text } -> "Kids"
        listOf("music", "mtv", "vevo", "radio").any { it in text } -> "Music"
        listOf("movie", "movies", "film", "cinema").any { it in text } -> "Movies"
        listOf("documentary", "history", "discovery", "nature", "wildlife").any { it in text } -> "Documentaries"
        listOf("entertainment", "drama", "comedy", "reality", "lifestyle").any { it in text } -> "Entertainment"
        else -> "General"
    }
}

fun parseM3u(content: String): List<StreamItem> {
    val result = mutableListOf<StreamItem>()
    var name = "Channel"
    var group = "Imported playlist"
    var lastExtinf = ""
    content.lineSequence().forEach { raw ->
        val line = raw.trim()
        if (line.startsWith("#EXTINF", true)) {
            lastExtinf = line
            name = line.substringAfter(",", "Channel").trim().ifBlank { "Channel" }
            group = Regex("group-title=\\\"([^\\\"]*)\\\"").find(line)?.groupValues?.getOrNull(1) ?: "Imported playlist"
        } else if (line.startsWith("https://") || line.startsWith("http://")) {
            val tvgId = Regex("tvg-id=\\\"([^\\\"]*)\\\"").find(lastExtinf)?.groupValues?.getOrNull(1).orEmpty()
            result += StreamItem(name, line, group, tvgId)
            name = "Channel"
            lastExtinf = ""
        }
    }
    return result
}

fun loadItems(raw: String): List<StreamItem> = try {
    val arr = JSONArray(raw)
    (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        StreamItem(o.optString("name"), o.optString("url"), o.optString("group"), o.optString("tvgId"))
    }
} catch (_: Exception) { emptyList() }

fun saveItems(items: List<StreamItem>): String {
    val arr = JSONArray()
    items.forEach { arr.put(JSONObject().put("name", it.name).put("url", it.url).put("group", it.group).put("tvgId", it.tvgId)) }
    return arr.toString()
}
