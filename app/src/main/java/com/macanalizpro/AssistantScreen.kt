package com.macanalizpro

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val ASSISTANT_API_URL = "https://mac-analiz-pro.vercel.app/api/chat"

private data class ChatMessage(val text: String, val fromUser: Boolean)

private suspend fun requestAssistant(message: String): String = withContext(Dispatchers.IO) {
    var connection: HttpURLConnection? = null
    try {
        connection = (URL(ASSISTANT_API_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        val payload = JSONObject().put("message", message).toString()
        connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        val response = if (responseText.isNotBlank()) JSONObject(responseText) else JSONObject()
        if (status !in 200..299) {
            throw IllegalStateException(response.optString("error").ifBlank { "Asistan servisi yanıt veremedi (HTTP $status)." })
        }
        response.optString("answer").takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Asistandan boş yanıt alındı.")
    } catch (error: Exception) {
        throw IllegalStateException(
            when (error) {
                is java.net.SocketTimeoutException -> "Bağlantı zaman aşımına uğradı. Lütfen tekrar dene."
                is java.net.UnknownHostException -> "İnternet bağlantısı kurulamadı. Bağlantını kontrol et."
                else -> error.message ?: "Beklenmeyen bir bağlantı hatası oluştu."
            }
        )
    } finally {
        connection?.disconnect()
    }
}

@Composable
fun AssistantScreen(modifier: Modifier = Modifier) {
    val messages = remember {
        mutableStateListOf(
            ChatMessage("Merhaba! Futbol istatistikleri ve uygulamanın kullanımı hakkında sorularını yanıtlayabilirim.", false)
        )
    }
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    fun sendMessage(raw: String = input) {
        val message = raw.trim()
        if (message.isEmpty() || loading) return
        if (message.length > 4000) {
            errorText = "Mesaj 4000 karakterden kısa olmalı."
            return
        }
        messages.add(ChatMessage(message, true))
        input = ""
        errorText = null
        loading = true
        scope.launch {
            try {
                messages.add(ChatMessage(requestAssistant(message), false))
            } catch (error: Exception) {
                errorText = error.message ?: "Asistanla bağlantı kurulamadı."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(messages.size, loading) {
        val lastIndex = messages.size + if (loading) 1 else 0
        if (lastIndex > 0) listState.animateScrollToItem(lastIndex - 1)
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("MAÇ ANALİZ PRO", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text("Yapay Zekâ Asistanı", fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Futbol verilerini anlamana yardımcı olur", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(messages) { message ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(0.88f),
                        colors = CardDefaults.cardColors(
                            containerColor = if (message.fromUser) Color(0xFF214B43) else Panel
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            message.text,
                            modifier = Modifier.padding(14.dp),
                            color = Color.White,
                            fontSize = 14.sp
                        )
                    }
                }
            }
            if (loading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Accent, strokeWidth = 2.dp)
                        Text("Asistan yanıt hazırlıyor…", color = Muted, fontSize = 13.sp)
                    }
                }
            }
        }

        if (messages.size == 1 && !loading) {
            Text("Örnek sorular", color = Accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Son 5 maç formu ne anlatır?", "Gol ortalaması nasıl yorumlanır?").forEach { question ->
                    OutlinedButton(
                        onClick = { sendMessage(question) },
                        enabled = !loading,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(question, fontSize = 11.sp, maxLines = 2)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        errorText?.let {
            Text(it, color = Color(0xFFFF8A80), fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { if (it.length <= 4000) input = it },
                modifier = Modifier.weight(1f),
                enabled = !loading,
                placeholder = { Text("Mesajını yaz…") },
                shape = RoundedCornerShape(16.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { sendMessage() })
            )
            IconButton(
                onClick = { sendMessage() },
                enabled = input.isNotBlank() && !loading
            ) {
                Icon(Icons.Default.Send, contentDescription = "Mesaj gönder", tint = if (input.isNotBlank() && !loading) Accent else Muted)
            }
        }
        Text(
            "Bilgilendirme amaçlıdır. Bahis tahmini, oran veya kupon önerisi sunmaz.",
            color = Muted,
            fontSize = 10.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}
