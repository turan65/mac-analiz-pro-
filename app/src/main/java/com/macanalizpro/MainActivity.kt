package com.macanalizpro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF0B1220)
private val Panel = Color(0xFF151F30)
private val Accent = Color(0xFF55D6A5)
private val Muted = Color(0xFF9AA9BD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MacAnalizApp() }
    }
}

@Composable
fun MacAnalizApp() {
    var selected by remember { mutableIntStateOf(0) }
    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Accent,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    NavigationBarItem(selected == 0, { selected = 0 },
                        icon = { Icon(Icons.Default.CalendarMonth, null) }, label = { Text("Maçlar") })
                    NavigationBarItem(selected == 1, { selected = 1 },
                        icon = { Icon(Icons.Default.Analytics, null) }, label = { Text("Analiz") })
                    NavigationBarItem(selected == 2, { selected = 2 },
                        icon = { Icon(Icons.Default.Shield, null) }, label = { Text("Kontrol") })
                }
            }
        ) { padding ->
            when (selected) {
                0 -> MatchesScreen(Modifier.padding(padding))
                1 -> AnalysisScreen(Modifier.padding(padding))
                else -> ControlScreen(Modifier.padding(padding))
            }
        }
    }
}

@Composable
fun MatchesScreen(modifier: Modifier = Modifier) {
    LazyColumn(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("MAÇ ANALİZ PRO", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("Futbolu verilerle\nincele.", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 36.sp)
            Text("İstatistik odaklı maç merkezi", color = Muted)
        }
        item { SectionTitle("BUGÜNÜN ÖZETİ") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Maç", "—", Modifier.weight(1f))
                StatCard("Canlı", "—", Modifier.weight(1f))
                StatCard("Lig", "—", Modifier.weight(1f))
            }
        }
        item { SectionTitle("ÖNE ÇIKAN KARŞILAŞMALAR") }
        item { MatchCard("Veri bekleniyor", "Takım A", "Takım B", "Fikstür servisi bağlandığında maçlar burada listelenecek.") }
        item {
            Text("Bu başlangıç sürümünde canlı fikstür bağlantısı henüz kurulmadı.",
                color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun AnalysisScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("MAÇ ANALİZİ", color = Accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text("Takım karşılaştırması", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        MatchCard("Örnek analiz alanı", "Ev Sahibi", "Deplasman", "Son 5–10 maç, atılan/yenen gol, kart ve korner verileri burada karşılaştırılacak.")
        SectionTitle("ANALİZ BAŞLIKLARI")
        StatCard("Form", "Henüz veri yok", Modifier.fillMaxWidth())
        StatCard("Gol ortalaması", "Henüz veri yok", Modifier.fillMaxWidth())
        StatCard("Savunma", "Henüz veri yok", Modifier.fillMaxWidth())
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
fun SectionTitle(text: String) {
    Text(text, color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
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
