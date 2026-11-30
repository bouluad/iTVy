package com.myiptv.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

val BG = Color(0xFF141414)
val SIDE = Color(0xFF0A0A0A)
val RED = Color(0xFFE50914)
val CARD = Color(0xFF2F2F2F)
val MUTED = Color(0xFFB3B3B3)

object UiState {
    var tab by mutableIntStateOf(0)
    var query by mutableStateOf("")
    var searchKind by mutableStateOf(Kind.MOVIE)
    val cat = mutableStateMapOf<Kind, String>()
    fun reset() {
        tab = 0
        query = ""
        searchKind = Kind.MOVIE
        cat.clear()
    }
}

/** A D-pad friendly button/card: white outline when focused, red when selected. */
@Composable
fun Tv(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier
            .onFocusChanged { focused = it.isFocused }
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) RED else CARD)
            .border(3.dp, if (focused) Color.White else Color.Transparent, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        content = content
    )
}

@Composable
fun Field(label: String, value: String, password: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = RED,
            unfocusedBorderColor = MUTED,
            focusedLabelColor = Color.White,
            unfocusedLabelColor = MUTED,
            cursorColor = Color.White
        )
    )
}

@Composable
fun LoginScreen(session: Session, onDone: (XtreamClient) -> Unit) {
    var url by rememberSaveable { mutableStateOf(session.url) }
    var user by rememberSaveable { mutableStateOf(session.user) }
    var pass by rememberSaveable { mutableStateOf(session.pass) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().background(BG).padding(horizontal = 48.dp, vertical = 27.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Logo(44.sp)
        Spacer(Modifier.height(24.dp))
        Column(Modifier.width(480.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field("Server URL (http://host:port)", url) { url = it }
            Field("Username", user) { user = it }
            Field("Password", pass, password = true) { pass = it }
            err?.let { Text(it, color = Color(0xFFFF6B6B), fontSize = 14.sp) }
            Tv(
                onClick = {
                    if (!busy && url.isNotBlank() && user.isNotBlank() && pass.isNotBlank()) {
                        busy = true
                        err = null
                        scope.launch {
                            val c = XtreamClient(url, user.trim(), pass.trim())
                            try {
                                if (c.login()) {
                                    session.save(url, user.trim(), pass.trim())
                                    onDone(c)
                                } else {
                                    err = "Wrong username or password, or the subscription is inactive."
                                }
                            } catch (e: Exception) {
                                err = "Cannot connect: ${e.message}"
                            }
                            busy = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                selected = true
            ) {
                Text(
                    if (busy) "Connecting..." else "Sign in",
                    color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
fun HomeScreen(c: XtreamClient, onPlay: (String) -> Unit, onSeries: (Item) -> Unit, onLogout: () -> Unit) {
    Row(Modifier.fillMaxSize().background(BG)) {
        Column(
            Modifier.width(200.dp).fillMaxHeight().background(SIDE).padding(horizontal = 16.dp, vertical = 27.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Logo(26.sp, Modifier.padding(start = 8.dp, bottom = 16.dp))
            listOf("Live TV", "Movies", "Series", "Search").forEachIndexed { i, t ->
                Tv({ UiState.tab = i }, Modifier.fillMaxWidth().height(48.dp), selected = UiState.tab == i) {
                    Text(t, color = Color.White, fontSize = 16.sp, modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            Tv(onLogout, Modifier.fillMaxWidth().height(48.dp)) {
                Text("Log out", color = MUTED, fontSize = 16.sp, modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp))
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight().padding(start = 32.dp, end = 48.dp, top = 27.dp, bottom = 27.dp)) {
            if (UiState.tab == 3) {
                SearchScreen(c, onPlay, onSeries)
            } else {
                val kind = when (UiState.tab) {
                    0 -> Kind.LIVE
                    1 -> Kind.MOVIE
                    else -> Kind.SERIES
                }
                key(kind) { Browse(c, kind, onPlay, onSeries) }
            }
        }
    }
}

@Composable
fun Browse(c: XtreamClient, kind: Kind, onPlay: (String) -> Unit, onSeries: (Item) -> Unit) {
    var cats by remember { mutableStateOf<List<Category>>(emptyList()) }
    var list by remember { mutableStateOf<List<Item>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf<String?>(null) }
    val cat = UiState.cat[kind] ?: ""

    LaunchedEffect(kind) {
        try {
            cats = c.categories(kind)
            if (cat.isEmpty() && cats.isNotEmpty()) UiState.cat[kind] = cats[0].id ?: ""
            if (cats.isEmpty()) loading = false
        } catch (e: Exception) {
            err = e.message
            loading = false
        }
    }
    LaunchedEffect(kind, cat) {
        if (cat.isNotEmpty()) {
            loading = true
            err = null
            try {
                list = c.items(kind, cat)
            } catch (e: Exception) {
                err = e.message
            }
            loading = false
        }
    }

    Row(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.width(210.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(cats) { cc ->
                Tv({ UiState.cat[kind] = cc.id ?: "" }, Modifier.fillMaxWidth().height(44.dp), selected = cat == cc.id) {
                    Text(cc.name ?: "", color = Color.White, fontSize = 14.sp, maxLines = 1,
                        modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 12.dp))
                }
            }
        }
        Spacer(Modifier.width(24.dp))
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when {
                err != null -> Text("Error: $err", color = Color.White, modifier = Modifier.align(Alignment.Center))
                loading -> CircularProgressIndicator(color = RED, modifier = Modifier.align(Alignment.Center))
                list.isEmpty() -> Text("Nothing here", color = MUTED, modifier = Modifier.align(Alignment.Center))
                else -> Results(kind, list, onPlay, onSeries)
            }
        }
    }
}

@Composable
fun SeriesScreen(c: XtreamClient, s: Item, onPlay: (String) -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var info by remember { mutableStateOf<Map<String, List<Episode>>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    var season by remember { mutableStateOf("") }

    LaunchedEffect(s.id) {
        try {
            val m = c.seasons(s.id)
            info = m
            season = m.keys.minByOrNull { it.toIntOrNull() ?: 0 } ?: ""
        } catch (e: Exception) {
            err = e.message
        }
    }
    val seasons = info?.keys?.sortedBy { it.toIntOrNull() ?: 0 } ?: emptyList()
    val eps = (info?.get(season) ?: emptyList()).sortedBy { it.num ?: 0 }

    Row(Modifier.fillMaxSize().background(BG).padding(horizontal = 48.dp, vertical = 27.dp)) {
        Column(Modifier.width(240.dp)) {
            Text(s.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 3)
            Spacer(Modifier.height(16.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(seasons) { sn ->
                    Tv({ season = sn }, Modifier.fillMaxWidth().height(44.dp), selected = season == sn) {
                        Text("Season $sn", color = Color.White, fontSize = 15.sp, modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp))
                    }
                }
            }
        }
        Spacer(Modifier.width(32.dp))
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when {
                err != null -> Text("Error: $err", color = Color.White, modifier = Modifier.align(Alignment.Center))
                info == null -> CircularProgressIndicator(color = RED, modifier = Modifier.align(Alignment.Center))
                eps.isEmpty() -> Text("No episodes found", color = MUTED, modifier = Modifier.align(Alignment.Center))
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(eps) { e ->
                        Tv({ onPlay(c.episodeUrl(e)) }, Modifier.fillMaxWidth().height(52.dp)) {
                            Text("E${e.num ?: ""}   ${e.title ?: ""}", color = Color.White, fontSize = 16.sp, maxLines = 1,
                                modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Results(kind: Kind, list: List<Item>, onPlay: (String) -> Unit, onSeries: (Item) -> Unit) {
    when {
                kind == Kind.LIVE -> LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(list) { ch ->
                        Tv({ onPlay(ch.url) }, Modifier.fillMaxWidth().height(56.dp)) {
                            Row(Modifier.align(Alignment.CenterStart).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = ch.image?.takeIf { it.isNotBlank() },
                                    contentDescription = null,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(ch.title, color = Color.White, fontSize = 16.sp, maxLines = 1)
                            }
                        }
                    }
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(140.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    gridItems(list) { m ->
                        Column {
                            Tv(
                                { if (kind == Kind.SERIES) onSeries(m) else onPlay(m.url) },
                                Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                            ) {
                                Text(m.title, color = MUTED, fontSize = 12.sp, modifier = Modifier.align(Alignment.Center).padding(8.dp))
                                AsyncImage(
                                    model = m.image?.takeIf { it.isNotBlank() },
                                    contentDescription = m.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Text(m.title, color = Color.White, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
    }
}

@Composable
fun SearchScreen(c: XtreamClient, onPlay: (String) -> Unit, onSeries: (Item) -> Unit) {
    val kind = UiState.searchKind
    val q = UiState.query.trim()
    var all by remember { mutableStateOf<List<Item>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(kind) {
        all = null
        err = null
        try {
            all = c.all(kind)
        } catch (e: Exception) {
            err = e.message
        }
    }
    val results = remember(all, q) {
        val a = all
        if (a == null || q.length < 2) emptyList() else a.filter { it.title.contains(q, ignoreCase = true) }.take(200)
    }

    Column(Modifier.fillMaxSize()) {
        Field("Search by title", UiState.query) { UiState.query = it }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Kind.LIVE to "Live TV", Kind.MOVIE to "Movies", Kind.SERIES to "Series").forEach { (k, name) ->
                Tv({ UiState.searchKind = k }, Modifier.width(120.dp).height(40.dp), selected = kind == k) {
                    Text(name, color = Color.White, fontSize = 14.sp, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                err != null -> Text("Error: $err", color = Color.White, modifier = Modifier.align(Alignment.Center))
                all == null -> CircularProgressIndicator(color = RED, modifier = Modifier.align(Alignment.Center))
                q.length < 2 -> Text("Type at least 2 letters", color = MUTED, modifier = Modifier.align(Alignment.Center))
                results.isEmpty() -> Text("No results", color = MUTED, modifier = Modifier.align(Alignment.Center))
                else -> Results(kind, results, onPlay, onSeries)
            }
        }
    }
}

@Composable
fun Logo(size: TextUnit, modifier: Modifier = Modifier) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = Color.White)) { append("i") }
            withStyle(SpanStyle(color = RED)) { append("TV") }
            withStyle(SpanStyle(color = Color.White)) { append("y") }
        },
        fontSize = size, fontWeight = FontWeight.ExtraBold, modifier = modifier
    )
}
