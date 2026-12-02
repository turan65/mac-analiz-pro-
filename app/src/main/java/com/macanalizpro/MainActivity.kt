package com.macanalizpro

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

val Bg = Color(0xFF0B1220)
val Panel = Color(0xFF151F30)
val Accent = Color(0xFF55D6A5)
val Muted = Color(0xFF9AA9BD)

private data class LeagueSource(val sport: String, val league: String, val title: String)
private data class SportChoice(val label: String, val sources: List<LeagueSource>)

data class MatchInfo(
    val id: String,
    val sport: String,
    val league: String,
    val home: String,
    val away: String,
    val score: String,
    val status: String,
    val state: String,
    val startTime: String
)

private val sportChoices = listOf(
    SportChoice("Futbol", listOf(
        LeagueSource("soccer", "tur.1", "Türkiye Süper Lig"),
        LeagueSource("soccer", "eng.1", "İngiltere Premier Lig"),
        LeagueSource("soccer", "esp.1", "İspanya LaLiga"),
        LeagueSource("soccer", "ger.1", "Almanya Bundesliga"),
        LeagueSource("soccer", "ita.1", "İtalya Serie A"),
        LeagueSource("soccer", "fra.1", "Fransa Ligue 1")
    )),
    SportChoice("Basketbol", listOf(
        LeagueSource("basketball", "nba", "NBA"),
        LeagueSource("basketball", "wnba", "WNBA"),
        LeagueSource("basketball", "euroleague", "EuroLeague")
    )),
    SportChoice("Tenis", listOf(
        LeagueSource("tennis", "atp", "ATP"),
        LeagueSource("tennis", "wta", "WTA")
    )),
    SportChoice("Buz Hokeyi", listOf(
        LeagueSource("hockey", "nhl", "NHL")
    ))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MacAnalizApp() }
    }
}

private fun readMatches(source: LeagueSource): List<MatchInfo> {
    var connection: HttpURLConnection? = null
    return try {
        val endpoint = "https://site.api.espn.com/apis/site/v2/sports/${source.sport}/${source.league}/scoreboard?limit=100"
        connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            connectTimeout = 7000
            readTimeout = 9000
            setRequestProperty("User-Agent", "MacAnalizPro/1.1")
            setRequestProperty("Accept", "application/json")
        }
        if (connection.responseCode !in 200..299) return emptyList()
        val root = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val events = root.optJSONArray("events") ?: return emptyList()
        buildList {
            for (i in 0 until events.length()) {
                val event = events.optJSONObject(i) ?: continue
                val competition = event.optJSONArray("competitions")?.optJSONObject(0) ?: continue
                val teams = competition.optJSONArray("competitors") ?: continue
                var home = "Ev sahibi"
                var away = "Deplasman"
                var homeScore = ""
                var awayScore = ""
                for (j in 0 until teams.length()) {
                    val team = teams.optJSONObject(j) ?: continue
                    val name = team.optJSONObject("team")?.optString("displayName").orEmpty()
                    if (team.optString("homeAway") == "home") {
                        home = name.ifBlank { home }
                        homeScore = team.optString("score", "")
                    } else {
                        away = name.ifBlank { away }
                        awayScore = team.optString("score", "")
                    }
                }
                val statusObject = competition.optJSONObject("status")
                val typeObject = statusObject?.optJSONObject("type")
                val state = typeObject?.optString("state").orEmpty()
                val status = typeObject?.optString("shortDetail").orEmpty()
                    .ifBlank { typeObject?.optString("description").orEmpty() }
                    .ifBlank { "Programda" }
                val date = event.optString("date")
                val score = if (homeScore.isNotBlank() || awayScore.isNotBlank()) {
                    "$homeScore - $awayScore"
                } else {
                    date.replace("T", " ").take(16).ifBlank { "Saat bilgisi yok" }
                }
                add(MatchInfo(
                    id = event.optString("id", "${source.league}-$i"),
                    sport = source.sport,
                    league = source.title,
                    home = home,
                    away = away,
                    score = score,
                    status = status,
                    state = state,
                    startTime = date
                ))
            }
        }
    } catch (_: Exception) {
        emptyList()
    } finally {
        connection?.disconnect()
    }
}

private suspend fun loadMatches(sport: SportChoice): List<MatchInfo> = withContext(Dispatchers.IO) {
    sport.sources.flatMap { source -> readMatches(source) }
        .distinctBy { it.id }
        .sortedWith(compareBy<MatchInfo> { if (it.state == "in") 0 else if (it.state == "pre") 1 else 2 }.thenBy { it.startTime })
}

@Composable
fun MacAnalizApp() {
    var tab by remember { mutableIntStateOf(0) }
    var selectedSport by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf("Tümü") }
    var matches by remember { mutableStateOf<List<MatchInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var lastUpdated by remember { mutableStateOf("") }
    var selectedMatch by remember { mutableStateOf<MatchInfo?>(null) }
    val context = LocalContext.current
    val favorites = remember {
        mutableStateListOf<String>().apply {
            addAll(context.getSharedPreferences("mac_analiz", Context.MODE_PRIVATE)
                .getStringSet("favorites", emptySet()) ?: emptySet())
        }
    }

    fun toggleFavorite(id: String) {
        if (favorites.contains(id)) favorites.remove(id) else favorites.add(id)
        context.getSharedPreferences("mac_analiz", Context.MODE_PRIVATE)
            .edit().putStringSet("favorites", favorites.toSet()).apply()
    }

    LaunchedEffect(selectedSport) {
        while (true) {
            loading = true
            matches = loadMatches(sportChoices[selectedSport])
            lastUpdated = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale("tr", "TR"))
                .format(java.util.Date())
            loading = false
            delay(60_000)
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Accent,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = Panel) {
                NavigationBarItem(tab == 0, { tab = 0; selectedMatch = null }, icon = { Icon(Icons.Default.CalendarMonth, null) }, label = { Text("Maçlar") })
                NavigationBarItem(tab == 1, { tab = 1 }, icon = { Icon(Icons.Default.Favorite, null) }, label = { Text("Favoriler") })
                NavigationBarItem(tab == 2, { tab = 2 }, icon = { Icon(Icons.Default.Analytics, null) }, label = { Text("Analiz") })
                NavigationBarItem(tab == 3, { tab = 3 }, icon = { Icon(Icons.Default.Chat, null) }, label = { Text("Asistan") })
                NavigationBarItem(tab == 4, { tab = 4 }, icon = { Icon(Icons.Default.Shield, null) }, label = { Text("Güvenlik") })
            }
        }) { padding ->
            if (selectedMatch != null) {
                MatchDetailScreen(selectedMatch!!, { selectedMatch = null }, Modifier.padding(padding))
            } else when (tab) {
                0 -> MatchesScreen(
                    sportChoices[selectedSport], selectedSport, { selectedSport = it; filter = "Tümü" },
                    matches, loading, lastUpdated, filter, { filter = it },
                    favorites.toSet(), ::toggleFavorite, { selectedMatch = it }, { /* auto refresh on next interval */ },
                    Modifier.padding(padding)
                )
                1 -> FavoritesScreen(matches.filter { favorites.contains(it.id) }, favorites.size, { selectedMatch = it }, { toggleFavorite(it.id) }, Modifier.padding(padding))
                2 -> AnalysisScreen(matches, Modifier.padding(padding))
                3 -> AssistantScreen(Modifier.padding(padding))
                else -> ControlScreen(Modifier.padding(padding))
            }
        }
    }
}

@Composable
fun MatchesScreen(
    sport: SportChoice, selectedSport: Int, onSportChange: (Int) -> Unit,
    matches: List<MatchInfo>, loading: Boolean, lastUpdated: String,
    filter: String, onFilterChange: (String) -> Unit,
    favorites: Set<String>, onFavorite: (String) -> Unit,
    onMatch: (MatchInfo) -> Unit, onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = when (filter) {
        "Canlı" -> matches.filter { it.state == "in" }
        "Yaklaşan" -> matches.filter { it.state == "pre" }
        "Biten" -> matches.filter { it.state == "post" }
        else -> matches
    }
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 16.dp)) {
        item {
            Text("MAÇ ANALİZ PRO", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Sporun canlı merkezi", fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
            Text("Skorlar ve maç bilgileri otomatik yenilenir.", color = Muted, fontSize = 13.sp)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sportChoices.forEachIndexed { index, choice ->
                    FilterChip(
                        selected = selectedSport == index,
                        onClick = { onSportChange(index) },
                        label = { Text(choice.label, maxLines = 1) }
                    )
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("MAÇ LİSTESİ", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (loading) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = Accent)
                    else Text("Güncelleme: $lastUpdated", color = Muted, fontSize = 10.sp)
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, "Yenile", tint = Accent) }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Tümü", "Canlı", "Yaklaşan", "Biten").forEach { value ->
                    FilterChip(selected = filter == value, onClick = { onFilterChange(value) }, label = { Text(value) })
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Listelenen", visible.size.toString(), Modifier.weight(1f))
                StatCard("Canlı", matches.count { it.state == "in" }.toString(), Modifier.weight(1f))
                StatCard("Lig", matches.map { it.league }.distinct().size.toString(), Modifier.weight(1f))
            }
        }
        if (loading && matches.isEmpty()) item { Text("Canlı spor verileri yükleniyor…", color = Accent) }
        if (!loading && visible.isEmpty()) item {
            Text(
                if (filter == "Tümü") "Bu spor dalında şu anda maç verisi bulunamadı. Daha sonra yeniden kontrol et."
                else "Bu filtrede şu anda maç bulunmuyor.",
                color = Muted
            )
        }
        items(visible, key = { it.id }) { match ->
            MatchCard(match, favorites.contains(match.id), { onFavorite(match.id) }, { onMatch(match) })
        }
        item {
            Text("Veri kaynağı: ESPN açık skor uç noktaları. Kapsam ve güncellik liglere göre değişebilir; resmî yayın/veri lisansı ayrıca doğrulanmalıdır.", color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
fun MatchCard(match: MatchInfo, favorite: Boolean, onFavorite: () -> Unit, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(match.league.uppercase(), color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (match.state == "in") Text("● CANLI", color = Color(0xFFFF7777), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    else Text(match.status, color = Muted, fontSize = 10.sp)
                    IconButton(onClick = onFavorite, modifier = Modifier.size(34.dp)) {
                        Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favori", tint = if (favorite) Color(0xFFFF7A90) else Muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(match.home, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
                Text(match.score, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) { Text(match.away, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
            }
            Text("Maç detayları için dokun", color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
fun FavoritesScreen(matches: List<MatchInfo>, favoriteCount: Int, onMatch: (MatchInfo) -> Unit, onFavorite: (MatchInfo) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("FAVORİLERİM", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("Takip ettiklerin", fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("$favoriteCount kayıtlı favori", color = Muted)
        }
        if (matches.isEmpty()) item { Text("Favori maçların seçili spor dalının güncel listesinde görünmüyor. Maçlar sekmesinden takım veya maçı favorilerine ekleyebilirsin.", color = Muted) }
        items(matches, key = { it.id }) { MatchCard(it, true, { onFavorite(it) }, { onMatch(it) }) }
    }
}

@Composable
fun MatchDetailScreen(match: MatchInfo, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(onClick = onBack) { Text("← Maç listesine dön") }
        Text(match.league.uppercase(), color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Text(match.status, color = Muted, fontSize = 13.sp)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(match.home, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text(match.score, color = Accent, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp)
                Text(match.away, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
        }
        Text("Maç merkezi", fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text("Karşılaşma kimliği: ${match.id}", color = Muted, fontSize = 11.sp)
        Text("Ayrıntılı olay akışı, oyuncu istatistikleri ve resmî veri sağlayıcısı entegrasyonu bir sonraki geliştirme aşamasında bağlanacak. Bu ekranda henüz doğrulanmamış istatistik gösterilmez.", color = Muted, fontSize = 13.sp)
    }
}

@Composable
fun AnalysisScreen(matches: List<MatchInfo>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("VERİ MERKEZİ", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Text("Performans özeti", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        StatCard("Yüklenen maç", matches.size.toString(), Modifier.fillMaxWidth())
        StatCard("Canlı karşılaşma", matches.count { it.state == "in" }.toString(), Modifier.fillMaxWidth())
        StatCard("Takip edilen lig", matches.map { it.league }.distinct().size.toString(), Modifier.fillMaxWidth())
        Text("Takım formu, oyuncu performansı, şut, korner ve topa sahip olma gibi ayrıntılar için lisanslı ve kapsamlı bir spor veri API'si gereklidir. Veri yoksa tahmin veya istatistik uydurulmaz.", color = Muted, fontSize = 13.sp)
        Text("İstatistikler geçmiş performansı açıklar; gelecekteki sonucu garanti etmez.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun ControlScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("GÜVENLİK VE ŞEFFAFLIK", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Text("Spor bilgisi, güvenli deneyim.", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Bu uygulama bağımsız bir spor bilgi ve analiz platformudur. Gerçek para yatırma, bahis kabulü, kupon oynatma, para transferi veya bahis hesabı bağlantısı sunmaz.", color = Color.White)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sorumlu kullanım", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Spor verileri eğlence ve bilgilendirme amaçlıdır. Hiçbir analiz kesin sonuç veya kazanç garantisi vermez.", color = Muted)
                Text("Türkiye'de destek: YEDAM 115", color = Accent, fontWeight = FontWeight.Bold)
            }
        }
        Text("Gizlilik: Favori kayıtları bu cihazda saklanır. Hesap veya ödeme bilgisi toplanmaz.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(label, color = Muted, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
            Text(value, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
