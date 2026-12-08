package com.sonora.music

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Ink = Color(0xFF111310)
private val Panel = Color(0xFF1B1D18)
private val Panel2 = Color(0xFF24261F)
private val Gold = Color(0xFFC6A879)
private val Mint = Color(0xFFB5C9A9)
private val Muted = Color(0xFF9A9B91)
private val Paper = Color(0xFFF0EBDD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(17, 19, 16)
        window.navigationBarColor = android.graphics.Color.rgb(17, 19, 16)
        setContent { SonoraApp() }
    }
}

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val genre: String = "Independent discovery",
    val year: String = "—",
    val score: Int = 0,
    val reason: String = "An exploratory pick. Add more taste preferences for a clearer match.",
    val providerUrl: String? = null,
    val demo: Boolean = false
)

private val sampleTracks = emptyList<Track>()

class TasteStore(private val activity: ComponentActivity) {
    private val prefs get() = activity.getSharedPreferences("sonora_native", 0)
    fun get(key: String) = prefs.getString(key, "") ?: ""
    fun put(key: String, value: String) { prefs.edit().putString(key, value).apply() }
    fun getList(key: String) = prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()
    fun putList(key: String, value: Set<String>) { prefs.edit().putStringSet(key, value.toSet()).apply() }
    fun getTracks(key: String): List<Track> {
        val array = org.json.JSONArray(prefs.getString(key, "[]"))
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                add(Track(
                    id = item.optString("id"), title = item.optString("title"),
                    artist = item.optString("artist"), genre = item.optString("genre"),
                    year = item.optString("year"), score = item.optInt("score"),
                    reason = item.optString("reason"), providerUrl = item.optString("providerUrl").takeIf { it.isNotBlank() },
                    demo = item.optBoolean("demo")
                ))
            }
        }
    }
    fun putTracks(key: String, tracks: List<Track>) {
        val array = org.json.JSONArray()
        tracks.forEach { track ->
            array.put(JSONObject().apply {
                put("id", track.id); put("title", track.title); put("artist", track.artist)
                put("genre", track.genre); put("year", track.year); put("score", track.score)
                put("reason", track.reason); put("providerUrl", track.providerUrl); put("demo", track.demo)
            })
        }
        prefs.edit().putString(key, array.toString()).apply()
    }
    fun completed() = prefs.getBoolean("taste_done", false)
    fun setCompleted(value: Boolean) { prefs.edit().putBoolean("taste_done", value).apply() }
}

@Composable
private fun SonoraApp() {
    val activity = androidx.compose.ui.platform.LocalContext.current as ComponentActivity
    val store = remember { TasteStore(activity) }
    var intro by remember { mutableStateOf(true) }
    var tab by remember { mutableStateOf("Discover") }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Track?>(null) }
    var results by remember { mutableStateOf<List<Track>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var genres by remember { mutableStateOf(store.get("genres")) }
    var moods by remember { mutableStateOf(store.get("moods")) }
    var sounds by remember { mutableStateOf(store.get("sounds")) }
    var tasteDone by remember { mutableStateOf(store.completed()) }
    var showTaste by remember { mutableStateOf(!store.completed()) }
    var reportOpen by remember { mutableStateOf(false) }
    var storyOpen by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(store.getList("saved")) }
    var liked by remember { mutableStateOf(store.getList("liked")) }
    var savedLibrary by remember { mutableStateOf(store.getTracks("saved_tracks")) }
    var likedLibrary by remember { mutableStateOf(store.getTracks("liked_tracks")) }
    val scope = rememberCoroutineScope()
    val alpha by animateFloatAsState(if (intro) 1f else 0f, tween(650, easing = FastOutSlowInEasing), label = "introFade")

    LaunchedEffect(Unit) { delay(1450); intro = false }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Ink, surface = Panel, primary = Gold, secondary = Mint,
            onBackground = Paper, onSurface = Paper, onPrimary = Ink
        )
    ) {
        Box(Modifier.fillMaxSize().background(Ink)) {
            Column(Modifier.fillMaxSize()) {
                TopBar(onAbout = { aboutOpen = true }, onEditTaste = { tab = "Discover"; showTaste = true })
                when {
                    selected != null -> TrackDetail(
                        track = selected!!,
                        saved = saved.contains(selected!!.id),
                        liked = liked.contains(selected!!.id),
                        reportOpen = reportOpen,
                        storyOpen = storyOpen,
                        onBack = { selected = null; reportOpen = false; storyOpen = false },
                        onReport = { reportOpen = !reportOpen },
                        onStory = { storyOpen = !storyOpen },
                        onSave = {
                            saved = if (saved.contains(selected!!.id)) saved - selected!!.id else saved + selected!!.id
                            store.putList("saved", saved)
                            savedLibrary = if (saved.contains(selected!!.id)) savedLibrary.filterNot { it.id == selected!!.id } else savedLibrary.filterNot { it.id == selected!!.id } + selected!!
                            store.putTracks("saved_tracks", savedLibrary)
                        },
                        onLike = {
                            liked = if (liked.contains(selected!!.id)) liked - selected!!.id else liked + selected!!.id
                            store.putList("liked", liked)
                            likedLibrary = if (liked.contains(selected!!.id)) likedLibrary.filterNot { it.id == selected!!.id } else likedLibrary.filterNot { it.id == selected!!.id } + selected!!
                            store.putTracks("liked_tracks", likedLibrary)
                        },
                        onSpotify = { openSpotify(activity, selected!!) }
                    )
                    else -> {
                        when (tab) {
                            "Discover" -> DiscoverScreen(
                                query, { query = it }, results, loading, message,
                                showTaste, genres, { genres = it }, moods, { moods = it }, sounds, { sounds = it },
                                onCompleteTaste = {
                                    store.put("genres", genres); store.put("moods", moods); store.put("sounds", sounds)
                                    store.setCompleted(true); tasteDone = true; showTaste = false
                                },
                                onSearch = {
                                    if (query.trim().length < 2) {
                                        message = "Enter at least two characters to search."
                                    } else {
                                        scope.launch {
                                            loading = true; message = ""
                                            val response = withContext(Dispatchers.IO) { searchSonora(query.trim(), genres, moods, sounds) }
                                            results = response.first
                                            message = response.second
                                            loading = false
                                        }
                                    }
                                },
                                onOpen = { selected = it }
                            )
                            "Your vault" -> CollectionScreen("Your vault", savedLibrary, onOpen = { selected = it })
                            "Liked songs" -> CollectionScreen("Liked songs", likedLibrary, onOpen = { selected = it })
                        }
                        Spacer(Modifier.weight(1f))
                        BottomNavigation(tab) { tab = it }
                    }
                }
            }
            if (intro) IntroScreen(Modifier.alpha(alpha))
            if (aboutOpen) AboutDialog(onClose = { aboutOpen = false })
        }
    }
}

@Composable
private fun TopBar(onAbout: () -> Unit, onEditTaste: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Ink).statusBarsPadding().padding(horizontal = 22.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Gold, Color(0xFF75654C)))), Alignment.Center) {
            Icon(Icons.Default.GraphicEq, null, tint = Ink, modifier = Modifier.size(23.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("SONORA", color = Paper, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 3.sp)
            Text("DISCOVER DEEPER. LISTEN CLOSER.", color = Muted, fontSize = 8.sp, letterSpacing = 1.2.sp)
        }
        IconButton(onClick = onEditTaste) { Icon(Icons.Default.Tune, "Edit taste profile", tint = Gold) }
        IconButton(onClick = onAbout) { Icon(Icons.Default.Info, "About SONORA", tint = Gold) }
    }
}

@Composable
private fun IntroScreen(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(Ink), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(86.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF514633), Ink))), Alignment.Center) {
                Icon(Icons.Default.GraphicEq, null, tint = Gold, modifier = Modifier.size(44.dp))
            }
            Spacer(Modifier.height(22.dp))
            Text("SONORA", color = Paper, fontSize = 30.sp, letterSpacing = 7.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.height(8.dp))
            Text("DISCOVER DEEPER. LISTEN CLOSER.", color = Gold, fontSize = 9.sp, letterSpacing = 1.8.sp)
        }
    }
}

@Composable
private fun DiscoverScreen(
    query: String, onQuery: (String) -> Unit, results: List<Track>, loading: Boolean, message: String,
    showTaste: Boolean, genres: String, onGenres: (String) -> Unit, moods: String, onMoods: (String) -> Unit,
    sounds: String, onSounds: (String) -> Unit, onCompleteTaste: () -> Unit, onSearch: () -> Unit,
    onOpen: (Track) -> Unit
) {
    val list = if (query.isBlank()) sampleTracks else results
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        item {
            Text("YOUR PERSONAL MUSIC JOURNAL", color = Gold, fontSize = 9.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(10.dp))
            Text("A world of music\n", color = Paper, fontSize = 31.sp, fontWeight = FontWeight.Light, lineHeight = 35.sp)
            Text("waiting to be found.", color = Gold, fontSize = 31.sp, fontWeight = FontWeight.Light, lineHeight = 35.sp)
            Spacer(Modifier.height(8.dp))
            Text("Less scrolling. More music you didn't know you needed.", color = Muted, fontSize = 13.sp)
        }
        if (showTaste) {
            item {
                Surface(color = Panel, shape = RoundedCornerShape(22.dp), border = BorderStroke(1.dp, Color(0xFF38372D))) {
                    Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, null, tint = Gold)
                            Spacer(Modifier.width(8.dp))
                            Text("BUILD YOUR TASTE PROFILE", color = Gold, fontSize = 10.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("Tell SONORA what you enjoy. Recommendations will explain which of your preferences actually matched.", color = Muted, fontSize = 12.sp)
                        TasteField("Genres", genres, onGenres, "indie pop, dream pop, alternative")
                        TasteField("Moods", moods, onMoods, "dreamy, reflective, energetic")
                        TasteField("Sounds", sounds, onSounds, "soft vocals, layered guitars")
                        Button(onClick = onCompleteTaste, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink), shape = RoundedCornerShape(13.dp)) {
                            Text("SAVE MY TASTE PROFILE", fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                        }
                        Text("Saved privately on this device. You can update it later.", color = Muted, fontSize = 10.sp)
                    }
                }
            }
        }
        item {
            Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Color(0xFF34352D))) {
                Column(Modifier.padding(14.dp)) {
                    Text("FIND A RECORDING", color = Gold, fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Search, null, tint = Muted)
                        Spacer(Modifier.width(9.dp))
                        androidx.compose.material3.TextField(
                            value = query, onValueChange = onQuery, modifier = Modifier.weight(1f),
                            placeholder = { Text("Search songs or artists", color = Muted, fontSize = 13.sp) },
                            singleLine = true, colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = Paper, unfocusedTextColor = Paper
                            )
                        )
                        IconButton(onClick = onSearch) { Icon(Icons.Default.ArrowForward, "Search", tint = Gold) }
                    }
                }
            }
        }
        if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = Gold, trackColor = Panel2) }
        if (message.isNotBlank()) item { Text(message, color = Muted, fontSize = 12.sp) }
        item {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(if (query.isBlank()) "THE LISTENING ROOM" else "CATALOGUE RESULTS", color = Gold, fontSize = 9.sp, letterSpacing = 1.6.sp)
                    Text(if (query.isBlank()) "Start exploring" else "Matched recordings", color = Paper, fontSize = 21.sp, fontWeight = FontWeight.Light)
                }
                Text(if (query.isBlank()) "SAMPLE" else "MUSICBRAINZ", color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
            }
        }
        if (list.isEmpty() && !loading) item { Text(if (query.isBlank()) "Search for an artist or recording to begin discovering music. Your saved tracks will stay in your library." else "No catalogue matches. Try another spelling or a different artist.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp) }
        items(list, key = { it.id }) { track -> TrackCard(track, onClick = { onOpen(track) }) }
        item {
            Surface(color = Panel, shape = RoundedCornerShape(17.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("A NOTE ON TRUST", color = Gold, fontSize = 9.sp, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(7.dp))
                    Text("SONORA separates catalogue facts from editorial stories. No invented biographies, fake play counts or unlicensed audio.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun TasteField(label: String, value: String, onValue: (String) -> Unit, hint: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label.uppercase(), color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
        OutlinedTextField(
            value = value, onValueChange = onValue, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(hint, fontSize = 12.sp, color = Muted) }, singleLine = true,
            shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Paper, unfocusedTextColor = Paper, focusedBorderColor = Gold,
                unfocusedBorderColor = Color(0xFF44443A), cursorColor = Gold
            )
        )
    }
}

@Composable
private fun TrackCard(track: Track, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = Panel, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Color(0xFF34352D))
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(62.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Color(0xFF66563F), Color(0xFF27362F)))), Alignment.Center) {
                Icon(Icons.Default.GraphicEq, null, tint = Gold, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(track.genre.uppercase(), color = Gold, fontSize = 8.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(4.dp))
                Text(track.title, color = Paper, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, color = Muted, fontSize = 12.sp, maxLines = 1)
            }
            Column(horizontalAlignment = Alignment.End) {
                if (track.score > 0) Text("${track.score}%", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, tint = Muted)
            }
        }
    }
}

@Composable
private fun CollectionScreen(title: String, tracks: List<Track>, onOpen: (Track) -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("YOUR LIBRARY", color = Gold, fontSize = 9.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Text(title, color = Paper, fontSize = 30.sp, fontWeight = FontWeight.Light)
        Spacer(Modifier.height(18.dp))
        if (tracks.isEmpty()) Text("Nothing here yet. Save or like a track to keep it close.", color = Muted, fontSize = 13.sp)
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(tracks, key = { it.id }) { TrackCard(it) { onOpen(it) } }
        }
    }
}

@Composable
private fun TrackDetail(
    track: Track, saved: Boolean, liked: Boolean, reportOpen: Boolean, storyOpen: Boolean,
    onBack: () -> Unit, onReport: () -> Unit, onStory: () -> Unit, onSave: () -> Unit,
    onLike: () -> Unit, onSpotify: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                Icon(Icons.Default.ArrowBack, null, tint = Gold); Spacer(Modifier.width(6.dp)); Text("BACK TO DISCOVER", color = Gold, fontSize = 10.sp, letterSpacing = 1.sp)
            }
        }
        item {
            Box(Modifier.fillMaxWidth().height(205.dp).clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(Color(0xFF76634A), Color(0xFF24362E), Color(0xFF161A17)))), Alignment.Center) {
                Icon(Icons.Default.GraphicEq, null, tint = Gold, modifier = Modifier.size(80.dp))
            }
        }
        item {
            Text(track.genre.uppercase() + "  ·  " + track.year, color = Gold, fontSize = 9.sp, letterSpacing = 1.4.sp)
            Text(track.title, color = Paper, fontSize = 29.sp, fontWeight = FontWeight.Light)
            Text(track.artist, color = Muted, fontSize = 15.sp)
            if (track.demo) Text("ILLUSTRATIVE SAMPLE — NOT A REAL RECORDING", color = Gold, fontSize = 9.sp)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Button(onClick = onSpotify, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink), shape = RoundedCornerShape(13.dp)) {
                    Icon(Icons.Default.OpenInNew, null); Spacer(Modifier.width(6.dp)); Text("SPOTIFY")
                }
                OutlinedButton(onClick = onSave, shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Gold)) {
                    Icon(if (saved) Icons.Default.BookmarkAdded else Icons.Default.BookmarkAdd, null, tint = Gold)
                }
                OutlinedButton(onClick = onLike, shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Gold)) {
                    Icon(if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = Gold)
                }
            }
        }
        item {
            InfoPanel("WHY SONORA PICKED THIS", track.reason, reportOpen, onReport, "OPEN RECOMMENDATION REPORT")
        }
        item {
            InfoPanel("ARTIST & RECORDING STORY", "Stories appear only after claim-level evidence and editorial review. SONORA will not invent a creation story.", storyOpen, onStory, "READ STORY STATUS")
        }
        item {
            Text("LISTENING NOTE", color = Gold, fontSize = 9.sp, letterSpacing = 1.5.sp)
            Text("This is catalogue metadata, not audio. SONORA does not host or stream recordings. Open Spotify to find the recording.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
            if (!track.providerUrl.isNullOrBlank()) {
                TextButton(onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(track.providerUrl)))
                }) { Text("CATALOGUE SOURCE", color = Gold, fontSize = 10.sp, letterSpacing = 1.sp) }
            }
        }
    }
}

@Composable
private fun InfoPanel(title: String, body: String, expanded: Boolean, onToggle: () -> Unit, action: String) {
    Surface(color = Panel, shape = RoundedCornerShape(17.dp), border = BorderStroke(1.dp, Color(0xFF38372D))) {
        Column(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, modifier = Modifier.weight(1f), color = Gold, fontSize = 9.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = Gold)
            }
            Text(action, color = Muted, fontSize = 9.sp)
            AnimatedVisibility(expanded) {
                Text(body, Modifier.padding(top = 12.dp), color = Paper, fontSize = 13.sp, lineHeight = 20.sp)
            }
        }
    }
}

@Composable
private fun BottomNavigation(selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Panel).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        listOf("Discover" to Icons.Default.Explore, "Your vault" to Icons.Default.Bookmarks, "Liked songs" to Icons.Default.FavoriteBorder).forEach { (label, icon) ->
            val active = selected == label
            Column(
                Modifier.clip(RoundedCornerShape(14.dp)).clickable { onSelect(label) }.padding(horizontal = 13.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon, null, tint = if (active) Gold else Muted, modifier = Modifier.size(21.dp))
                Spacer(Modifier.height(3.dp))
                Text(label, color = if (active) Gold else Muted, fontSize = 9.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun AboutDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Panel,
        title = { Text("THE PERSON BEHIND SONORA", color = Gold, fontSize = 12.sp, letterSpacing = 1.2.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Dhruv", color = Paper, fontSize = 26.sp, fontWeight = FontWeight.Light)
                Text("I started SONORA with a simple idea: finding music should feel personal, thoughtful and exciting again. This project is my attempt to build a quieter kind of discovery experience—one that helps listeners explore beyond the familiar and understand why a song found its way to them.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                Text("Thanks for listening, and for being part of the journey.", color = Gold, fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("CLOSE", color = Gold) } }
    )
}

private fun openSpotify(activity: ComponentActivity, track: Track) {
    if (track.demo) return
    val url = "https://open.spotify.com/search/" + Uri.encode("${track.artist} ${track.title}")
    activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

private suspend fun searchSonora(query: String, genres: String, moods: String, sounds: String): Pair<List<Track>, String> {
    val base = BuildConfig.SONORA_API_BASE_URL.trim().trimEnd('/')
    return try {
        withContext(Dispatchers.IO) {
            if (base.isNotBlank()) {
                val connection = (URL("$base/v1/discover/search").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 9000
                    readTimeout = 12000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                val payload = JSONObject().apply {
                    put("query", query)
                    put("profile", JSONObject().apply {
                        put("genres", genres.split(",").map { it.trim() }.filter { it.isNotBlank() })
                        put("moods", moods.split(",").map { it.trim() }.filter { it.isNotBlank() })
                        put("descriptors", sounds.split(",").map { it.trim() }.filter { it.isNotBlank() })
                        put("known_artists", org.json.JSONArray())
                    })
                }
                connection.outputStream.use { it.write(payload.toString().toByteArray()) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = stream.bufferedReader().use { it.readText() }
                connection.disconnect()
                if (code !in 200..299) throw IllegalStateException("SONORA service returned HTTP $code")
                val root = JSONObject(response)
                val array = root.optJSONArray("recommendations") ?: org.json.JSONArray()
                val mapped = buildList {
                    for (i in 0 until array.length()) {
                        val item = array.optJSONObject(i) ?: continue
                        val meta = item.optJSONObject("catalogue") ?: JSONObject()
                        add(Track(
                            id = meta.optString("id", "record-$i"),
                            title = meta.optString("title", "Untitled recording"),
                            artist = meta.optString("artist", "Unknown artist"),
                            genre = meta.optJSONArray("genres")?.let { a -> (0 until a.length()).joinToString(" · ") { a.optString(it) } }?.ifBlank { "Genre not tagged" } ?: "Genre not tagged",
                            year = meta.optString("release_date", "—").take(4),
                            score = item.optInt("match_score", 0),
                            reason = item.optString("why_recommended", "Exploratory catalogue match."),
                            providerUrl = meta.optString("provider_url").takeIf { it.isNotBlank() }
                        ))
                    }
                }
                return@withContext mapped to if (mapped.isEmpty()) "No catalogue matches. Try a different search." else "SONORA taste ranking · MusicBrainz metadata · ${mapped.size} results."
            }

            // Native fallback: MusicBrainz metadata search works without a separately hosted SONORA server.
            val url = URL("https://musicbrainz.org/ws/2/recording/?query=${Uri.encode(query)}&fmt=json&limit=20")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 15000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "SONORA/1.0 (https://github.com/dhruvbhattacharjee009-creator/Sonora)")
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            connection.disconnect()
            if (code !in 200..299) throw IllegalStateException("MusicBrainz returned HTTP $code")
            val root = JSONObject(body)
            val recordings = root.optJSONArray("recordings") ?: org.json.JSONArray()
            val preferredGenres = genres.split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
            val mapped = buildList {
                for (i in 0 until recordings.length()) {
                    val item = recordings.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    val title = item.optString("title")
                    val credits = item.optJSONArray("artist-credit") ?: org.json.JSONArray()
                    val artist = (0 until credits.length()).mapNotNull { index ->
                        val credit = credits.optJSONObject(index)
                        credit?.optString("name")?.takeIf { it.isNotBlank() }
                            ?: credit?.optJSONObject("artist")?.optString("name")?.takeIf { it.isNotBlank() }
                    }.joinToString(" ")
                    if (id.isBlank() || title.isBlank() || artist.isBlank()) continue
                    val tags = item.optJSONArray("tags") ?: org.json.JSONArray()
                    val tagList = (0 until tags.length()).mapNotNull { index ->
                        tags.optJSONObject(index)?.optString("name")?.trim()?.takeIf { it.isNotBlank() }
                    }.distinct()
                    val overlap = if (preferredGenres.isEmpty() || tagList.isEmpty()) 0.0 else
                        tagList.count { it.lowercase() in preferredGenres }.toDouble() / preferredGenres.size
                    val score = (overlap.coerceIn(0.0, 1.0) * 100).toInt()
                    val reason = when {
                        preferredGenres.isEmpty() -> "An exploratory catalogue result. Add genre preferences to make the match explanation more personal."
                        tagList.isEmpty() -> "MusicBrainz has no genre tags for this recording, so SONORA cannot claim a genre match."
                        score > 0 -> "Its MusicBrainz genre tags overlap with your stated preferences."
                        else -> "This result broadens your search; its available genre tags do not match your stated preferences."
                    }
                    add(Track(
                        id = "musicbrainz:$id",
                        title = title,
                        artist = artist,
                        genre = tagList.take(3).joinToString(" · ").ifBlank { "Genre not tagged" },
                        year = item.optString("first-release-date", "—").take(4),
                        score = score,
                        reason = reason,
                        providerUrl = "https://musicbrainz.org/recording/$id"
                    ))
                }
            }.sortedByDescending { it.score }
            mapped to if (mapped.isEmpty()) "No MusicBrainz matches. Try a different search." else
                "MusicBrainz catalogue · ${mapped.size} recordings · Genre overlap only; no audio analysis or streaming."
        }
    } catch (error: Exception) {
        emptyList<Track>() to "Could not reach the music catalogue. Check your connection and try again."
    }
}
