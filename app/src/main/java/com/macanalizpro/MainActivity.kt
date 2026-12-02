package com.macanalizpro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Bg = Color(0xFF0B1220)
private val Panel = Color(0xFF151F30)
private val Accent = Color(0xFF55D6A5)
private val Muted = Color(0xFF9AA9BD)

data class MatchInfo(val id: String, val league: String, val home: String, val away: String, val score: String, val status: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MacAnalizApp() }
    }
}

private suspend fun loadMatches(): List<MatchInfo> = withContext(Dispatchers.IO) {
    val leagues = listOf("tur.1" to "Türkiye Süper Lig", "eng.1" to "İngiltere Premier Lig", "esp.1" to "İspanya LaLiga")
    val all = mutableListOf<MatchInfo>()
    leagues.forEach { (code, leagueName) ->
        var connection: HttpURLConnection? = null
        try {
            connection = (URL("https://site.api.espn.com/apis/site/v2/sports/soccer/" + code + "/scoreboard?limit=50").openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 10000
                setRequestProperty("User-Agent", "MacAnalizPro/1.0")
            }
            if (connection.responseCode == 200) {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val events = JSONObject(body).optJSONArray("events")
                if (events != null) for (i in 0 until events.length()) {
                    val event = events.optJSONObject(i) ?: continue
                    val comp = event.optJSONArray("competitions")?.optJSONObject(0) ?: continue
                    val teams = comp.optJSONArray("competitors") ?: continue
                    var home = "Ev sahibi"; var away = "Deplasman"; var hs = ""; var ascore = ""
                    for (j in 0 until teams.length()) {
                        val team = teams.optJSONObject(j) ?: continue
                        val name = team.optJSONObject("team")?.optString("displayName").orEmpty()
                        if (team.optString("homeAway") == "home") { home = name; hs = team.optString("score", "") }
                        else { away = name; ascore = team.optString("score", "") }
                    }
                    val status = comp.optJSONObject("status")?.optJSONObject("type")?.optString("shortDetail").orEmpty().ifBlank { "Programda" }
                    val score = if (hs.isNotBlank() && ascore.isNotBlank()) hs + " - " + ascore else event.optString("date").let { if (it.length >= 16) it.substring(11, 16) else "" }
                    all.add(MatchInfo(event.optString("id", code + i), leagueName, home, away, score, status))
                }
            }
        } catch (_: Exception) {
            // Hata veren lig atlanır; diğer ligler yüklenmeye devam eder.
        } finally { connection?.disconnect() }
    }
    all.distinctBy { it.id }
}

@Composable
fun MacAnalizApp() {
    var tab by remember { mutableIntStateOf(0) }
    var matches by remember { mutableStateOf<List<MatchInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(refresh) {
        loading = true
        matches = loadMatches()
        loading = false
    }
    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Panel, primary = Accent, onBackground = Color.White, onSurface = Color.White)) {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = Panel) {
                NavigationBarItem(tab == 0, { tab = 0 }, icon = { Icon(Icons.Default.CalendarMonth, null) }, label = { Text("Maçlar") })
                NavigationBarItem(tab == 1, { tab = 1 }, icon = { Icon(Icons.Default.Analytics, null) }, label = { Text("Analiz") })
                NavigationBarItem(tab == 2, { tab = 2 }, icon = { Icon(Icons.Default.Shield, null) }, label = { Text("Kontrol") })
                NavigationBarItem(tab == 3, { tab = 3 }, icon = { Icon(Icons.Default.Chat, null) }, label = { Text("Asistan") })
            }
        }) { padding ->
            when (tab) {
                0 -> MatchesScreen(matches, loading, { refresh++ }, Modifier.padding(padding))
                1 -> AnalysisScreen(matches, Modifier.padding(padding))
                2 -> ControlScreen(Modifier.padding(padding))
                else -> AssistantScreen(Modifier.padding(padding))
            }
        }
    }
}

@Composable
fun MatchesScreen(matches: List<MatchInfo>, loading: Boolean, onRefresh: () -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("MAÇ ANALİZ PRO", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("Futbolu verilerle\nincele.", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 36.sp)
            Text("İstatistik odaklı maç merkezi", color = Muted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("GÜNCEL FİKSTÜR", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, null); Text(" Yenile") }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Maç", matches.size.toString(), Modifier.weight(1f))
                StatCard("Canlı", matches.count { it.status.contains("LIVE", true) || it.status.contains("HT", true) }.toString(), Modifier.weight(1f))
                StatCard("Lig", matches.map { it.league }.distinct().size.toString(), Modifier.weight(1f))
            }
        }
        if (loading) item { Text("Fikstür yükleniyor…", color = Accent) }
        if (!loading && matches.isEmpty()) item { Text("Şu anda veri alınamadı. İnternet bağlantını kontrol edip Yenile'ye dokun.", color = Muted) }
        items(matches, key = { it.id }) { match ->
            MatchCard(match.league, match.home, match.away, match.score + " • " + match.status)
        }
        item { Text("Açık skor servisi: ESPN. Veri bulunmayan ligler listelenmeyebilir.", color = Muted, fontSize = 11.sp) }
    }
}

@Composable
fun AnalysisScreen(matches: List<MatchInfo>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("MAÇ ANALİZİ", color = Accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text("Takım karşılaştırması", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        StatCard("Bugün listelenen maç", matches.size.toString(), Modifier.fillMaxWidth())
        StatCard("Takip edilen lig", matches.map { it.league }.distinct().size.toString(), Modifier.fillMaxWidth())
        Text("Son 5–10 maç formu, gol, kart ve korner geçmişi sonraki veri katmanında eklenecek.", color = Muted, fontSize = 13.sp)
        Text("İstatistikler geçmiş performansı açıklar; gelecekteki sonucu garanti etmez.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun ControlScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("KENDİNİ KORU", color = Accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text("Kontrol sende kalsın.", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Bu uygulama bahis kuponu oluşturmaz, oran önermez ve para yatırmaya yönlendirmez.", color = Color.White)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Biraz ara vermek iyi gelebilir.", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Bahis dürtüsü geldiğinde uygulamayı kapatıp güvendiğin biriyle konuşmayı deneyebilirsin.", color = Muted)
                Text("Türkiye’de YEDAM: 115", color = Accent, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(label, color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Text(value, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun MatchCard(title: String, home: String, away: String, detail: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(home, fontWeight = FontWeight.Bold)
                Text("—", color = Muted)
                Text(away, fontWeight = FontWeight.Bold)
            }
            Text(detail, color = Muted, fontSize = 12.sp)
        }
    }
}
