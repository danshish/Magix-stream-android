package com.magix.stream

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class OpenFilm(
    val title: String,
    val year: String,
    val genre: String,
    val description: String,
    val credit: String,
    val licence: String,
    val sourceUrl: String,
    val streamUrl: String? = null,
    val artwork: List<Color>
)

private val openFilms = listOf(
    OpenFilm(
        title = "Big Buck Bunny",
        year = "2008",
        genre = "Animation • Comedy",
        description = "A gentle giant rabbit sets out to defend his woodland friends from three mischievous bullies.",
        credit = "© copyright 2008, Blender Foundation / www.bigbuckbunny.org",
        licence = "Creative Commons Attribution 3.0 (CC BY 3.0)",
        sourceUrl = "https://peach.blender.org/",
        streamUrl = "https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
        artwork = listOf(Color(0xFF175B45), Color(0xFF9B713B))
    ),
    OpenFilm(
        title = "Sintel",
        year = "2010",
        genre = "Animation • Fantasy",
        description = "A young woman crosses a harsh landscape in search of the dragon she once befriended.",
        credit = "© copyright Blender Foundation / durian.blender.org",
        licence = "Creative Commons Attribution 3.0 (CC BY 3.0)",
        sourceUrl = "https://durian.blender.org/",
        artwork = listOf(Color(0xFF253B69), Color(0xFF8A4C4C))
    ),
    OpenFilm(
        title = "Tears of Steel",
        year = "2012",
        genre = "Sci-fi • Live action",
        description = "A science-fiction short from the Blender Institute, combining live action and visual effects.",
        credit = "(CC) Blender Foundation / mango.blender.org",
        licence = "Creative Commons Attribution 3.0 (CC BY 3.0)",
        sourceUrl = "https://mango.blender.org/",
        artwork = listOf(Color(0xFF26334C), Color(0xFF6D3B72))
    ),
    OpenFilm(
        title = "Elephants Dream",
        year = "2006",
        genre = "Animation • Sci-fi",
        description = "Two unusual characters explore a strange and seemingly endless machine.",
        credit = "Blender Foundation / Orange Open Movie Project",
        licence = "Open movie • check official project page for licence terms",
        sourceUrl = "https://orange.blender.org/",
        artwork = listOf(Color(0xFF34435B), Color(0xFF9B653D))
    ),
    OpenFilm(
        title = "Cosmos Laundromat: First Cycle",
        year = "2015",
        genre = "Animation • Fantasy",
        description = "A sheep meets a mysterious salesman who offers him the chance to experience another life.",
        credit = "Blender Foundation / Blender Institute",
        licence = "Open movie • check official project page for licence terms",
        sourceUrl = "https://studio.blender.org/projects/cosmos-laundromat/",
        artwork = listOf(Color(0xFF274D55), Color(0xFF6E477E))
    ),
    OpenFilm(
        title = "Spring",
        year = "2019",
        genre = "Animation • Fantasy",
        description = "A shepherd girl and her dog face ancient spirits to continue the cycle of life.",
        credit = "Blender Studio",
        licence = "Open movie • check official project page for licence terms",
        sourceUrl = "https://studio.blender.org/films/spring/",
        artwork = listOf(Color(0xFF46664C), Color(0xFF9A7651))
    ),
    OpenFilm(
        title = "Coffee Run",
        year = "2020",
        genre = "Animation • Drama",
        description = "A young woman runs through memories of a past relationship in this short animated film.",
        credit = "Blender Studio",
        licence = "Open movie • check official project page for licence terms",
        sourceUrl = "https://studio.blender.org/films/coffee-run/",
        artwork = listOf(Color(0xFF634C3B), Color(0xFF9A536B))
    ),
    OpenFilm(
        title = "Sprite Fright",
        year = "2021",
        genre = "Animation • Comedy • Horror",
        description = "A group of teenagers discover that the peaceful-looking forest has a mischievous secret.",
        credit = "Blender Studio",
        licence = "Open movie • check official project page for licence terms",
        sourceUrl = "https://studio.blender.org/films/sprite-fright/",
        artwork = listOf(Color(0xFF28533F), Color(0xFF704D8A))
    )
)

@Composable
fun OpenFilmsScreen(onPlay: (StreamItem) -> Unit) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var browseMore by remember { mutableStateOf(false) }
    if (browseMore) { ArchiveCatalogueScreen(initialCategory = "Films"); return }
    val visible = openFilms.filter {
        it.title.contains(search, true) || it.genre.contains(search, true) ||
            it.description.contains(search, true)
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF090914))) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Open cinema", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Openly licensed picks, plus a wider archive to explore", color = Color.LightGray,
                fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            OutlinedButton(onClick = { browseMore = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Explore, null)
                Spacer(Modifier.width(8.dp))
                Text("Browse more films")
            }
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search open films") },
                shape = RoundedCornerShape(15.dp)
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(visible, key = { it.title }) { film ->
                Column(
                    Modifier.fillMaxWidth()
                        .background(Color(0xFF17172A), RoundedCornerShape(20.dp))
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(150.dp)
                            .background(Brush.linearGradient(film.artwork), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("MAGIX OPEN CINEMA", color = Color.White.copy(alpha = .72f),
                                fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Text(film.title, color = Color.White, fontSize = 27.sp,
                                fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${film.year}  •  ${film.genre}", color = Color.White, fontSize = 11.sp)
                        }
                    }
                    Column(Modifier.padding(14.dp)) {
                        Text(film.description, color = Color.LightGray, fontSize = 12.sp)
                        Spacer(Modifier.height(9.dp))
                        Text(film.licence, color = Color(0xFF22D3EE), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(film.credit, color = Color(0xFFB8BDCA), fontSize = 10.sp,
                            modifier = Modifier.padding(top = 3.dp))
                        Row(
                            Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (film.streamUrl != null) {
                                Button(
                                    onClick = {
                                        onPlay(StreamItem(film.title, film.streamUrl, "Open cinema • ${film.licence}"))
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PlayArrow, null)
                                    Spacer(Modifier.width(5.dp))
                                    Text("Play in MAGIX")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(film.sourceUrl)))
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Official film page")
                                    Spacer(Modifier.width(5.dp))
                                    Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(15.dp))
                                }
                            }
                            TextButton(onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(film.sourceUrl)))
                                }
                            }) { Text("Rights & details") }
                        }
                    }
                }
            }
        }
    }
}
