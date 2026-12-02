package com.macanalizpro

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AssistantScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("MAÇ ANALİZ PRO", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text("Yapay Zekâ Asistanı", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Accent, modifier = Modifier.size(30.dp))
                Text("Merhaba! Ben uygulama asistanının sohbet ekranıyım.", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Burada uygulamanın kullanımı, futbol istatistikleri ve maç verilerinin ne anlama geldiği hakkında soru sorabileceksin.", color = Color.White)
                Text("Gerçek yapay zekâ servisi henüz sunucuya bağlanmadı. Bu nedenle şu anda mesaj gönderme aktif değil; bağlantı hazır olduğunda sohbet çalışır hâle gelecek.", color = Muted, fontSize = 13.sp)
            }
        }
        Text("Örnek sorular", color = Accent, fontWeight = FontWeight.Bold)
        listOf("Son 5 maç formu ne anlatır?", "Gol ortalaması nasıl yorumlanır?", "Canlı maç verileri ne sıklıkla yenilenir?").forEach { question ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                Text(question, Modifier.fillMaxWidth().padding(15.dp), color = Color.White)
            }
        }
        Spacer(Modifier.weight(1f))
        OutlinedTextField(
            value = "",
            onValueChange = {},
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("AI bağlantısı kurulunca mesaj yazabileceksin…") },
            shape = RoundedCornerShape(16.dp)
        )
    }
}
