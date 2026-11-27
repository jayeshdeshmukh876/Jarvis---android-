package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private val Navy = Color(0xFF070B16)
private val Panel = Color(0xFF111A2B)
private val Cyan = Color(0xFF35D7F2)
private data class ChatLine(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        setContent { JarvisScreen(onSpeak = { speak(it) }) }
    }
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale("en", "IN")
    }
    private fun speak(text: String) {
        tts?.language = if (text.any { it.code in 0x0900..0x097F }) Locale("hi", "IN") else Locale("en", "IN")
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }
    override fun onDestroy() { tts?.stop(); tts?.shutdown(); super.onDestroy() }
}

@Composable
private fun JarvisScreen(onSpeak: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("jarvis_settings", 0) }
    var apiKey by remember { mutableStateOf(prefs.getString("api_key", "") ?: "") }
    var showSettings by remember { mutableStateOf(apiKey.isBlank()) }
    var draft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) draft = spoken
        }
    }
    val messages = remember { mutableStateListOf(ChatLine("Good day, Sir. JARVIS is online. Add your Gemini API key in Settings to begin.", false)) }
    val scope = rememberCoroutineScope()

    MaterialTheme(colorScheme = darkColorScheme(
        background = Navy, surface = Panel, primary = Cyan,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0A1830), Navy)))) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("J.A.R.V.I.S.", color = Cyan, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("PERSONAL AI ASSISTANT  •  ONLINE", color = Color.LightGray, fontSize = 10.sp, letterSpacing = 1.5.sp)
                }
                IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, "Settings", tint = Cyan) }
            }
            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(112.dp).background(Color(0x2235D7F2), CircleShape), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(82.dp).background(Color(0x3335D7F2), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.GraphicEq, null, tint = Cyan, modifier = Modifier.size(42.dp))
                    }
                }
            }
            Text("AT YOUR SERVICE, SIR", color = Cyan, fontSize = 11.sp, letterSpacing = 2.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp))
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp), reverseLayout = false) {
                items(messages) { line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start) {
                        Surface(color = if (line.fromUser) Color(0xFF12394B) else Panel,
                            shape = RoundedCornerShape(16.dp), modifier = Modifier.padding(vertical = 5.dp).widthIn(max = 310.dp)) {
                            Text(line.text, Modifier.padding(13.dp), color = Color.White, fontSize = 15.sp)
                        }
                    }
                }
                if (busy) item { Text("JARVIS is thinking…", color = Cyan, modifier = Modifier.padding(10.dp)) }
            }
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS")
                    }
                    try { speechLauncher.launch(intent) } catch (_: Exception) { }
                }) { Icon(Icons.Default.Mic, "Voice input", tint = Cyan) }
                BasicTextField(value = draft, onValueChange = { draft = it },
                    modifier = Modifier.weight(1f).background(Panel, RoundedCornerShape(24.dp)).padding(14.dp),
                    singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 15.sp),
                    decorationBox = { inner -> if (draft.isEmpty()) Text("Talk to me, Sir…", color = Color.Gray); inner() })
                IconButton(enabled = !busy && draft.isNotBlank(), onClick = {
                    val prompt = draft.trim(); draft = ""
                    messages.add(ChatLine(prompt, true)); busy = true
                    scope.launch {
                        val answer = withContext(Dispatchers.IO) { askGemini(apiKey, messages.dropLast(1).takeLast(12), prompt) }
                        messages.add(ChatLine(answer, false)); busy = false; onSpeak(answer)
                    }
                }) { Icon(Icons.Default.Send, "Send", tint = Cyan) }
            }
        }
        if (showSettings) {
            var keyInput by remember { mutableStateOf(apiKey) }
            AlertDialog(
                onDismissRequest = { showSettings = false },
                title = { Text("JARVIS Settings") },
                text = {
                    Column {
                        Text("Gemini API Key", color = Cyan)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = keyInput, onValueChange = { keyInput = it },
                            placeholder = { Text("Paste your private API key") }, singleLine = true)
                        Spacer(Modifier.height(8.dp))
                        Text("Keep this key private. This starter stores it in app preferences; do not share the APK with your key entered.", fontSize = 12.sp, color = Color.LightGray)
                    }
                },
                confirmButton = { TextButton(onClick = {
                    apiKey = keyInput.trim()
                    prefs.edit().putString("api_key", apiKey).apply()
                    showSettings = false
                }) { Text("SAVE") } },
                dismissButton = { TextButton(onClick = { showSettings = false }) { Text("CANCEL") } },
                containerColor = Panel, titleContentColor = Color.White, textContentColor = Color.White
            )
        }
    }
}

private fun askGemini(key: String, previous: List<ChatLine>, prompt: String): String {
    if (key.isBlank()) return "Sir, please add your Gemini API key in Settings."
    return try {
        val contents = JSONArray()
        previous.forEach { line ->
            contents.put(JSONObject().put("role", if (line.fromUser) "user" else "model")
                .put("parts", JSONArray().put(JSONObject().put("text", line.text))))
        }
        contents.put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", prompt))))
        val body = JSONObject()
            .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text",
                "You are JARVIS, a helpful personal AI assistant. Address the user as Sir. Reply in the language the user uses: Hindi, English, or Hinglish. Be warm, concise, accurate, and honest."))))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", 0.7).put("maxOutputTokens", 1200))
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent")
            .addHeader("x-goog-api-key", key)
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        OkHttpClient().newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) return "Sir, Gemini API error (${response.code}). Please check your API key, model access, and quota."
            val json = JSONObject(raw)
            json.getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
        }
    } catch (e: Exception) { "Sir, connection problem: ${e.localizedMessage ?: "Please try again."}" }
}
