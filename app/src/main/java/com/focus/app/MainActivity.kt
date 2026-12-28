package com.focus.app
import android.app.AppOpsManager
import android.content.Intent
import android.os.*
import android.provider.Settings
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    private var version by mutableIntStateOf(0)
    private var target = ""
    private val picker = registerForActivityResult(PickVisualMedia()) { uri ->
        val pkg = target.ifEmpty { return@registerForActivityResult }
        if (uri != null) thread {
            val ok = saveVideo(pkg, uri)
            runOnUiThread { version++; android.widget.Toast.makeText(this, if (ok) "Video saved" else "Couldn’t save video", 0).show() }
        }
    }
    override fun onResume() { super.onResume(); version++ }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putString("t", target) }
    override fun onCreate(b: Bundle?) {
        super.onCreate(b); enableEdgeToEdge(); target = b?.getString("t") ?: ""
        setContent {
            MaterialTheme(lightColorScheme(primary = ink)) {
                var tab by remember { mutableIntStateOf(0) }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0xFF176188), .03f to Color(0xFF176188), .27f to Color(0xFFDAEEF7), 1f to Color(0xFFE0F1F9)))) {
                    Canvas(Modifier.fillMaxSize()) {
                        val u = size.width / 1080; val b = size.height - 1920 * u
                        fun y(v: Int) = v * u + b
                        val wave = Path().apply {
                            moveTo(-60 * u, y(1540))
                            if (tab == 0) { cubicTo(250 * u, y(1800), 450 * u, y(1640), 650 * u, y(1460)); cubicTo(800 * u, y(1340), 950 * u, y(1410), 1140 * u, y(1540)) }
                            else { cubicTo(250 * u, y(1800), 550 * u, y(1840), 760 * u, y(1630)); cubicTo(880 * u, y(1500), 950 * u, y(1450), 1140 * u, y(1420)) }
                        }
                        for (i in 0..7) drawPath(wave, Color(0xFF176188).copy(alpha = .13f), style = Stroke((190 - i * 17) * u))
                    }
                    Column(Modifier.fillMaxSize().statusBarsPadding()) {
                        key(version, tab) {
                            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(top = 26.dp, bottom = 16.dp)) {
                                item { Title(listOf("Today", "Limits", "videos", "Stats", "setting")[tab], if (tab == 0) 27 else 0) }
                                when (tab) { 0 -> today(); 1 -> appLimits(); 2 -> videos(); 3 -> stats(); else -> settings() }
                            }
                        }
                        Row(Modifier.fillMaxWidth().background(Color(0xD9D0E5EA), RoundedCornerShape(topStart = 56.dp, topEnd = 56.dp)).navigationBarsPadding().padding(top = 18.dp, bottom = 22.dp)) {
                            listOf("◔" to "Today", "⏱" to "Limits", "▶" to "Videos", "▥" to "Stats", "⚙" to "Settings").forEachIndexed { i, (icon, name) ->
                                Column(Modifier.weight(1f).clickable { tab = i }, horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(icon, color = ink, fontSize = 20.sp)
                                    Text(name, color = ink, fontSize = 13.sp, fontWeight = if (tab == i) FontWeight.ExtraBold else FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    private val ink = Color(0xFF062634)
    @Composable private fun Label(t: String, size: Int = 24, italic: Boolean = true, modifier: Modifier = Modifier) =
        Text(t, modifier, color = ink, fontSize = size.sp, fontWeight = FontWeight.Medium, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal)
    @Composable private fun Title(t: String, start: Int) {
        val shape = RoundedCornerShape(20.dp)
        Box(Modifier.padding(start = start.dp, bottom = 6.dp).size(140.dp, 40.dp).background(Color(0xFF7F929B), shape).padding(start = 3.dp, bottom = 4.dp).background(ink, shape), Alignment.Center) {
            Text(t, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Medium, fontStyle = FontStyle.Italic)
        }
    }
    @Composable private fun Pill(t: String, width: Int = 110, height: Int = 48, outline: Boolean = false, onClick: () -> Unit) {
        Box(Modifier.width(width.dp).heightIn(min = height.dp).background(if (outline) Color.Transparent else ink, CircleShape).border(2.dp, ink, CircleShape).clickable(onClick = onClick).padding(8.dp), Alignment.Center) {
            Text(t, color = if (outline) ink else Color.White, fontSize = 18.sp, textAlign = TextAlign.Center)
        }
    }
    @Composable private fun Sheet(content: @Composable ColumnScope.() -> Unit) =
        Column(Modifier.fillMaxWidth().background(Color(0xFFF8FAFA), RoundedCornerShape(8.dp)).padding(18.dp), content = content)
    private fun LazyListScope.today() {
        if (!usageOk() || !serviceOk()) item { Sheet { Label("Focus isn’t active yet. Allow both permissions in Settings.", 16, false) } }
        val used = usage(); val limits = limits()
        if (limits.isEmpty()) item { Label("Set a limit in the Limits tab to start.", 18) }
        items(limits.entries.toList()) { (pkg, limit) ->
            val min = (used[pkg] ?: 0) / 60_000
            Column(Modifier.padding(start = 17.dp).width(180.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Label(label(pkg))
                Box(Modifier.padding(top = 8.dp).size(160.dp), Alignment.Center) {
                    Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                        drawArc(Color(0xFF0F5D83), 0f, 360f, false, style = Stroke(19.dp.toPx()))
                        drawArc(Color(0xFF99D4EE), -90f, 360f * (min.toFloat() / limit).coerceAtMost(1f), false, style = Stroke(19.dp.toPx()))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Label("$min min used", 19); Label("${maxOf(0, limit - min)} min left", 17) }
                }
            }
        }
    }
    private fun LazyListScope.appLimits() {
        val popular = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.instagram.android", "com.facebook.katana", "com.google.android.youtube")
        val apps = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName }.distinct().filter { it != packageName }
            .sortedWith(compareBy({ it !in popular }, { label(it).lowercase() }))
        items(apps, key = { it }) { pkg ->
            var limit by remember { mutableIntStateOf(limits()[pkg] ?: 0) }
            fun set(v: Int) {
                limit = v.coerceIn(0, 1440)
                prefs().edit().apply { if (limit == 0) remove("limit_$pkg") else putInt("limit_$pkg", limit) }.apply()
            }
            Column {
                Label(if (limit == 0) label(pkg) else "${label(pkg)} · $limit min")
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    listOf(-5 to "- 5", 5 to "+ 5", 15 to "+ 15", -15 to "- 15").forEach { (step, t) ->
                        Box(Modifier.size(54.dp).border(1.5.dp, ink, RoundedCornerShape(7.dp)).clickable { set(limit + step) }, Alignment.Center) { Label(t, 22) }
                    }
                }
            }
        }
    }
    private fun LazyListScope.videos() {
        val apps = limits().keys.toList()
        if (apps.isEmpty()) item { Label("Add a limit first, then choose its video here.", 18) }
        items(apps) { pkg ->
            val has = video(pkg).exists()
            Column {
                Label(label(pkg))
                Label(if (has) "video is ready" else "no video yet", 20, false)
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(if (has) "replace" else "choose") { target = pkg; picker.launch(PickVisualMediaRequest(PickVisualMedia.VideoOnly)) }
                    if (has) {
                        Pill("preview", 113, outline = true) { startActivity(Intent(this@MainActivity, ReminderActivity::class.java).putExtra("pkg", pkg).putExtra("preview", true)) }
                        IconButton({ video(pkg).delete(); version++ }) { Icon(Icons.Filled.Delete, "Delete video", Modifier.size(34.dp), tint = ink) }
                    }
                }
            }
        }
    }
    private fun LazyListScope.stats() {
        if (!usageOk()) { item { Sheet { Label("Allow usage access to see reports.", 18, false) } }; return }
        val week = (0L..6L).map { LocalDate.now().minusDays(it) }.map { it to history(it) / 60_000 }
        val max = maxOf(1, week.maxOf { it.second })
        item { Sheet { Label("Today: ${week[0].second} min", 22); Label("Last 7 days: ${week.sumOf { it.second }} min", 18, false) } }
        items(week) { (day, min) ->
            Label("$day · $min min", 17)
            Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(14.dp).background(Color(0xFF99D4EE), CircleShape)) {
                Box(Modifier.fillMaxWidth(min.toFloat() / max).fillMaxHeight().background(Color(0xFF0F5D83), CircleShape))
            }
        }
    }
    private fun usageOk() = getSystemService(AppOpsManager::class.java)
        .checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
    private fun serviceOk() = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        ?.contains("$packageName/") == true
    private fun LazyListScope.settings() = item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Sheet { Label("Usage access measures how long each app is on screen.", 18, false) }
            Pill(if (usageOk()) "Usage access: on" else "Allow usage access", 180, 60) { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
            Sheet { Label(getString(R.string.why), 18, false) }
            Pill(if (serviceOk()) "Accessibility: on" else "I agree: open accessibility", 220, 60) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            Sheet { Label("Switch greyed out? Open App info, tap ⋮, then Allow restricted settings.", 18, false) }
            Pill("Open App info", 180) { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$packageName"))) }
        }
    }
}
