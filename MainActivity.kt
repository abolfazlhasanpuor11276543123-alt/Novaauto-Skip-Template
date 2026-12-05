package com.novaauto.app

import android.os.Bundle
import android.os.Build
import android.content.Context
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val SUPABASE = "https://jxzgkitbnlehjggujpsx.supabase.co"
private const val PUBLIC_KEY = "sb_publishable_vklZ48LZOd32LsLTVK4hLQ_wakZTSum"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.setBackgroundDrawableResource(android.R.color.transparent)
        setContent {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                NovaautoRoot(this@MainActivity)
            }
        }
    }
}

data class Profile(val id:String,val username:String,val name:String,val role:String)
enum class Tab(val title:String,val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    HOME("خانه",Icons.Default.Dashboard), INSTAGRAM("اینستاگرام",Icons.Default.CameraAlt),
    INBOX("گفتگوها",Icons.Default.Forum), COMMENTS("کامنت‌ها",Icons.Default.Chat),
    AUTOMATION("اتوماسیون",Icons.Default.AutoMode), PUBLISH("انتشار",Icons.Default.Send),
    HEALTH("سلامت",Icons.Default.Favorite), SETTINGS("تنظیمات",Icons.Default.Settings), PROFILE("پروفایل",Icons.Default.AccountCircle)
}

enum class NovaPlatformProfile { HYPEROS, ONE_UI, PIXEL, COLOROS, GENERIC_ANDROID }

data class NovaAdaptiveStyle(
    val profile:NovaPlatformProfile,
    val accent:Color,
    val glassTint:Color,
    val surfaceAlpha:Float,
    val rimAlpha:Float,
    val motionScale:Float,
    val glassOpacity:Float = 0.18f,
    val glassStyle:String = "liquid",
    val interfaceStyle:String = "auto"
)

private fun readSystemProperty(name:String):String? = try {
    val c=Class.forName("android.os.SystemProperties")
    val m=c.getMethod("get",String::class.java)
    (m.invoke(null,name) as? String)?.takeIf { it.isNotBlank() }
} catch (_:Throwable) { null }

private fun detectAdaptiveStyle():NovaAdaptiveStyle {
    val manufacturer=Build.MANUFACTURER.orEmpty().lowercase()
    val brand=Build.BRAND.orEmpty().lowercase()
    val hyper=readSystemProperty("ro.mi.os.version.name")
        ?: readSystemProperty("ro.miui.ui.version.name")
        ?: readSystemProperty("ro.build.version.incremental")
    val isXiaomiFamily = manufacturer.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco")
    val isHyperOS = hyper?.contains("OS",ignoreCase=true) == true || hyper?.contains("Hyper",ignoreCase=true) == true
    val profile=when {
        isXiaomiFamily -> NovaPlatformProfile.HYPEROS
        manufacturer.contains("samsung") -> NovaPlatformProfile.ONE_UI
        manufacturer.contains("google") -> NovaPlatformProfile.PIXEL
        manufacturer.contains("oppo") || manufacturer.contains("realme") || manufacturer.contains("oneplus") -> NovaPlatformProfile.COLOROS
        else -> NovaPlatformProfile.GENERIC_ANDROID
    }
    // Keep a consistent shared layout; only material tokens adapt to the host device.
    return when(profile) {
        NovaPlatformProfile.HYPEROS -> if (isHyperOS) NovaAdaptiveStyle(profile,Color(0xFF73DCE8),Color(0xFF8ED9E8),.15f,.28f,1f)
            else NovaAdaptiveStyle(profile,Color(0xFF78D1DE),Color(0xFF8BCBD8),.16f,.26f,1f)
        NovaPlatformProfile.ONE_UI -> NovaAdaptiveStyle(profile,Color(0xFF9ABEFF),Color(0xFFB3C9E8),.17f,.25f,1f)
        NovaPlatformProfile.PIXEL -> NovaAdaptiveStyle(profile,Color(0xFFB6C8FF),Color(0xFFB8C7F0),.16f,.24f,1f)
        NovaPlatformProfile.COLOROS -> NovaAdaptiveStyle(profile,Color(0xFF8EDBD0),Color(0xFF9ADDD2),.16f,.25f,1f)
        NovaPlatformProfile.GENERIC_ANDROID -> NovaAdaptiveStyle(profile,Color(0xFF8CCFE8),Color(0xFF9BCDE2),.16f,.24f,1f)
    }
}

private val LocalNovaAdaptiveStyle = staticCompositionLocalOf {
    NovaAdaptiveStyle(NovaPlatformProfile.GENERIC_ANDROID,Color(0xFF8CCFE8),Color(0xFF9BCDE2),.16f,.24f,1f)
}

@Composable fun NovaautoRoot(context: Context) {
    var profile by remember { mutableStateOf<Profile?>(null) }
    var token by remember { mutableStateOf("") }
    var restoring by remember { mutableStateOf(true) }
    val uiPrefs = remember { context.getSharedPreferences("novaauto_ui_preferences", Context.MODE_PRIVATE) }
    val systemDark = isSystemInDarkTheme()
    var dark by remember { mutableStateOf(uiPrefs.getBoolean("dark_mode", true)) }
    val adaptiveStyle = remember { detectAdaptiveStyle() }
    var accentHex by remember { mutableStateOf(uiPrefs.getString("accent_hex", "#73DCE8") ?: "#73DCE8") }
    val accent = remember(accentHex) { runCatching { Color(android.graphics.Color.parseColor(accentHex)) }.getOrDefault(adaptiveStyle.accent) }
    var languageCode by remember { mutableStateOf(uiPrefs.getString("language_code", "fa") ?: "fa") }
    var glassOpacity by remember { mutableFloatStateOf(uiPrefs.getFloat("glass_opacity", .18f)) }
    var glassStyle by remember { mutableStateOf(uiPrefs.getString("glass_style", "liquid") ?: "liquid") }
    var interfaceStyle by remember { mutableStateOf(uiPrefs.getString("interface_style", "auto") ?: "auto") }
    fun saveDark(value:Boolean) { dark=value; uiPrefs.edit().putBoolean("dark_mode",value).apply() }
    fun saveAccent(value:String) { accentHex=value; uiPrefs.edit().putString("accent_hex",value).apply() }
    fun saveLanguage(value:String) { languageCode=value; uiPrefs.edit().putString("language_code",value).apply() }
    fun saveGlassOpacity(value:Float) { glassOpacity=value.coerceIn(.05f,.45f); uiPrefs.edit().putFloat("glass_opacity",glassOpacity).apply() }
    fun saveGlassStyle(value:String) { glassStyle=value; uiPrefs.edit().putString("glass_style",value).apply() }
    fun saveInterfaceStyle(value:String) { interfaceStyle=value; uiPrefs.edit().putString("interface_style",value).apply() }
    LaunchedEffect(Unit) {
        Thread {
            val restored = try { restoreSession(context) } catch (_: Exception) { clearSavedSession(context); null }
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                if (restored != null) { token=restored.accessToken; profile=restored.profile }
                restoring=false
            }
        }.start()
    }
    val selectedPlatform = when(interfaceStyle) {
        "hyperos" -> NovaPlatformProfile.HYPEROS
        "oneui" -> NovaPlatformProfile.ONE_UI
        "pixel" -> NovaPlatformProfile.PIXEL
        "coloros" -> NovaPlatformProfile.COLOROS
        else -> adaptiveStyle.profile
    }
    CompositionLocalProvider(LocalNovaAdaptiveStyle provides adaptiveStyle.copy(profile=selectedPlatform,accent=accent,glassTint=accent,glassOpacity=glassOpacity,glassStyle=glassStyle,interfaceStyle=interfaceStyle)) {
        MaterialTheme(colorScheme = if(dark) darkColorScheme(primary=accent,background=Color.Black,surface=Color(0xFF101010)) else lightColorScheme(primary=accent,background=Color.White,surface=Color(0xFFF5F5F5))) {
            when {
                restoring -> Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { NovaGlassBackdrop(true,accent); CircularProgressIndicator(color=accent) }
                profile == null -> LoginScreen(dark=dark,accent=accent,onLogin={session -> saveSession(context,session); token=session.accessToken; profile=session.profile})
                else -> MainScreen(profile!!,token,dark,{saveDark(it)},accent,{saveAccent(it)},languageCode,{saveLanguage(it)},glassStyle,{saveGlassStyle(it)},interfaceStyle,{saveInterfaceStyle(it)},glassOpacity,{saveGlassOpacity(it)},{ clearSavedSession(context); profile=null; token="" })
            }
        }
    }
}

@Composable fun LoginScreen(dark:Boolean,accent:Color,onLogin:(AuthSession)->Unit) {
    var user by remember { mutableStateOf("") }; var pass by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }; var loading by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        NovaGlassBackdrop(dark = dark, accent = accent)
        Column(Modifier.fillMaxWidth().align(Alignment.Center).padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(18.dp)) {
            Icon(Icons.Default.AutoAwesome,null,tint=LocalNovaAdaptiveStyle.current.accent,modifier=Modifier.size(44.dp))
            Text("Novaauto",fontSize=34.sp,fontWeight=FontWeight.SemiBold,color=if(dark) Color.White else Color.Black)
            Text("مدیریت هوشمند اینستاگرام",color=if(dark) Color(0xFFBDBDBD) else Color(0xFF555555),fontSize=14.sp)
            GlassPanel(Modifier.fillMaxWidth()) {
                OutlinedTextField(user,{user=it},label={Text("نام کاربری")},singleLine=true,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(15.dp),colors=glassFieldColors(dark))
                OutlinedTextField(pass,{pass=it},label={Text("رمز عبور")},singleLine=true,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(15.dp),colors=glassFieldColors(dark))
                if(error.isNotBlank()) Text(error,color=Color(0xFFFF8C8C),fontSize=12.sp)
                Button(onClick={
                    loading=true; error=""
                    Thread { try { val result=login(user,pass); android.os.Handler(android.os.Looper.getMainLooper()).post { onLogin(result); loading=false } }
                    catch(e:Exception){android.os.Handler(android.os.Looper.getMainLooper()).post{error=e.message ?: "ورود ناموفق";loading=false}} }.start()
                },enabled=!loading && user.isNotBlank() && pass.isNotBlank(),modifier=Modifier.fillMaxWidth().height(50.dp),shape=CircleShape,colors=ButtonDefaults.buttonColors(containerColor=if(dark) Color.White.copy(alpha=.13f) else Color.Black.copy(alpha=.07f),contentColor=if(dark) Color.White else Color.Black)) {
                    if(loading) CircularProgressIndicator(Modifier.size(18.dp),strokeWidth=2.dp,color=accent) else Text("ورود به حساب",fontWeight=FontWeight.SemiBold)
                }
            }
        }
    }
}

private val NovaAccent = Color(0xFF63D5E4)

@Composable private fun glassFieldColors(dark:Boolean) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalNovaAdaptiveStyle.current.accent.copy(alpha=.75f),
    unfocusedBorderColor = (if(dark) Color.White else Color.Black).copy(alpha=.28f),
    focusedLabelColor = LocalNovaAdaptiveStyle.current.accent,
    unfocusedLabelColor = (if(dark) Color.White else Color.Black).copy(alpha=.62f),
    focusedTextColor = if(dark) Color.White else Color.Black,
    unfocusedTextColor = if(dark) Color.White else Color.Black,
    cursorColor = LocalNovaAdaptiveStyle.current.accent,
    focusedContainerColor = Color.White.copy(alpha=if(dark) .075f else .82f),
    unfocusedContainerColor = Color.White.copy(alpha=if(dark) .045f else .70f)
)

@Composable fun NovaGlassBackdrop(dark:Boolean, accent:Color) {
    // Strict monochrome base requested by the user: pure #000000 / #FFFFFF.
    Box(Modifier.fillMaxSize().background(if(dark) Color(0xFF000000) else Color(0xFFFFFFFF)))
}

@Composable fun MainScreen(profile:Profile,token:String,dark:Boolean,onDark:(Boolean)->Unit,accent:Color,onAccent:(String)->Unit,languageCode:String,onLanguage:(String)->Unit,glassStyle:String,onGlassStyle:(String)->Unit,interfaceStyle:String,onInterfaceStyle:(String)->Unit,glassOpacity:Float,onGlassOpacity:(Float)->Unit,onLogout:()->Unit) {
    var selected by remember { mutableStateOf(Tab.HOME) }
    Box(Modifier.fillMaxSize()) {
        NovaGlassBackdrop(dark,accent)
        LazyColumn(Modifier.fillMaxSize().padding(horizontal=18.dp),verticalArrangement=Arrangement.spacedBy(18.dp),contentPadding=PaddingValues(top=16.dp,bottom=124.dp)) {
            item {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text("NOVAAUTO",fontSize=10.sp,letterSpacing=2.sp,color=if(dark) Color.White else Color.Black,fontWeight=FontWeight.Bold)
                        Text(selected.title,fontSize=30.sp,fontWeight=FontWeight.Bold,color=if(dark) Color.White else Color(0xFF102033))
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.AccountCircle,null,tint=accent,modifier=Modifier.size(30.dp).clickable { selected=Tab.PROFILE })
                }
            }
            item { when(selected) {
                Tab.HOME -> Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    GlassPanel {
                        Text("خوش آمدید، ${profile.name.ifBlank { profile.username }}",fontSize=19.sp,fontWeight=FontWeight.Bold,color=if(dark) Color.White else Color(0xFF102033))
                        Text("مرکز مدیریت و پایش Novaauto",color=if(dark) Color(0xFFB7C5D3) else Color(0xFF536477),fontSize=13.sp)
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.GraphicEq,null,tint=accent,modifier=Modifier.size(17.dp))
                            Text("اتصال و سلامت حساب را از پنل‌ها بررسی کنید",fontSize=12.sp,color=if(dark) Color(0xFFCAD6E2) else Color(0xFF536477))
                        }
                    }
                    listOf("اتصال اینستاگرام" to "در انتظار بررسی" to Icons.Default.CameraAlt,"گفتگوها" to "Webhook" to Icons.Default.Forum,"انتشارها" to "تأیید دستی" to Icons.Default.Send,"امنیت" to "پایش فعال" to Icons.Default.Security).chunked(2).forEach { row ->
                        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            row.forEach { entry ->
                                val title=entry.first.first; val value=entry.first.second; val icon=entry.second
                                GlassPanel(Modifier.weight(1f)) {
                                    Icon(icon,null,tint=accent,modifier=Modifier.size(22.dp))
                                    Text(title,fontWeight=FontWeight.SemiBold,fontSize=13.sp,color=if(dark) Color.White else Color(0xFF102033))
                                    Text(value,color=if(dark) Color(0xFFB7C5D3) else Color(0xFF536477),fontSize=11.sp)
                                }
                            }
                        }
                    }
                }
                Tab.INSTAGRAM -> NativeSection("اتصال اینستاگرام","",dark)
                Tab.INBOX -> NativeSection("گفتگوها و دایرکت","",dark)
                Tab.COMMENTS -> NativeSection("مدیریت کامنت‌ها","",dark)
                Tab.AUTOMATION -> NativeSection("قوانین پاسخ خودکار","",dark)
                Tab.PUBLISH -> NativeSection("انتشار محتوا","",dark)
                Tab.HEALTH -> HealthPanel(token,dark,accent)
                Tab.SETTINGS -> SettingsPanel(dark,onDark,accent,onAccent,languageCode,onLanguage,glassStyle,onGlassStyle,interfaceStyle,onInterfaceStyle,glassOpacity,onGlassOpacity)
                Tab.PROFILE -> ProfilePanel(profile,dark,onLogout)
            } }
        }
        GlassNavigation(selected,{selected=it},Modifier.align(Alignment.BottomCenter).padding(horizontal=12.dp, vertical=9.dp),dark,accent)
    }
}

private val NovaLanguages = listOf(
    "fa" to "فارسی", "en" to "English", "ar" to "العربية", "zh" to "中文", "hi" to "हिन्दी",
    "es" to "Español", "fr" to "Français", "de" to "Deutsch", "pt" to "Português", "ru" to "Русский",
    "ja" to "日本語", "ko" to "한국어", "tr" to "Türkçe", "it" to "Italiano", "nl" to "Nederlands",
    "sv" to "Svenska", "no" to "Norsk", "da" to "Dansk", "fi" to "Suomi", "pl" to "Polski",
    "uk" to "Українська", "el" to "Ελληνικά", "he" to "עברית", "id" to "Bahasa Indonesia",
    "ms" to "Bahasa Melayu", "th" to "ไทย", "vi" to "Tiếng Việt", "bn" to "বাংলা",
    "ur" to "اردو", "sw" to "Kiswahili", "ro" to "Română", "cs" to "Čeština"
)

@Composable private fun SettingsPanel(
    dark:Boolean,onDark:(Boolean)->Unit,accent:Color,onAccent:(String)->Unit,
    languageCode:String,onLanguage:(String)->Unit,glassStyle:String,onGlassStyle:(String)->Unit,interfaceStyle:String,onInterfaceStyle:(String)->Unit,glassOpacity:Float,onGlassOpacity:(Float)->Unit
) {
    var hex by remember(accent) { mutableStateOf(String.format("#%06X",0xFFFFFF and accent.toArgb())) }
    var languageExpanded by remember { mutableStateOf(false) }
    val fg=if(dark) Color.White else Color.Black
    val muted=if(dark) Color(0xFFBDBDBD) else Color(0xFF555555)
    GlassPanel {
        Text("تنظیمات",fontSize=20.sp,fontWeight=FontWeight.Bold,color=fg)
        Text("پوسته",fontWeight=FontWeight.SemiBold,color=fg)
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(if(dark) "تاریک · #000000" else "روشن · #FFFFFF",color=fg)
            Spacer(Modifier.weight(1f))
            Switch(checked=dark,onCheckedChange=onDark)
        }
        Text("رنگ رابط کاربری",fontWeight=FontWeight.SemiBold,color=fg)
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value=hex,onValueChange={hex=it.uppercase().take(7)},singleLine=true,
                label={Text("کد HEX")},modifier=Modifier.weight(1f),
                keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Characters),
                colors=OutlinedTextFieldDefaults.colors(
                    focusedTextColor=fg,unfocusedTextColor=fg,focusedLabelColor=accent,
                    unfocusedLabelColor=muted,focusedBorderColor=accent,unfocusedBorderColor=muted
                )
            )
            Button(onClick={
                val normalized=if(hex.startsWith("#")) hex else "#$hex"
                if(Regex("^#[0-9A-Fa-f]{6}$").matches(normalized)) onAccent(normalized)
            },colors=ButtonDefaults.buttonColors(containerColor=if(dark) Color.White.copy(alpha=.13f) else Color.Black.copy(alpha=.07f),contentColor=fg)) { Text("اعمال") }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            listOf("#73DCE8","#1688FF","#A78BFA","#FF8EAA","#F5BD70","#65D6C4","#FFFFFF","#FF7043","#9CCC65","#EC407A","#7E57C2","#26A69A").forEach { value ->
                val swatch=Color(android.graphics.Color.parseColor(value))
                Box(Modifier.size(27.dp).clip(CircleShape).background(swatch)
                    .border(if(value.equals(hex,true)) 3.dp else 1.dp,if(value.equals(hex,true)) fg else muted.copy(alpha=.35f),CircleShape)
                    .clickable { hex=value; onAccent(value) })
            }
        }
        Text("زبان برنامه",fontWeight=FontWeight.SemiBold,color=fg)
        Box {
            OutlinedButton(onClick={languageExpanded=true},modifier=Modifier.fillMaxWidth()) {
                Text(NovaLanguages.firstOrNull{it.first==languageCode}?.second ?: "فارسی",color=fg)
                Spacer(Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown,null,tint=fg)
            }
            DropdownMenu(expanded=languageExpanded,onDismissRequest={languageExpanded=false},modifier=Modifier.heightIn(max=360.dp).background(if(dark) Color(0xFF111111) else Color.White)) {
                NovaLanguages.forEach { (tag,label) ->
                    DropdownMenuItem(text={Text(label,color=fg)},onClick={onLanguage(tag);languageExpanded=false})
                }
            }
        }
        Text("متریال و استایل شیشه",fontWeight=FontWeight.SemiBold,color=fg)
        var glassExpanded by remember { mutableStateOf(false) }
        Box {
            OutlinedButton(onClick={glassExpanded=true},modifier=Modifier.fillMaxWidth()) {
                Text(when(glassStyle){"soft"->"Soft Glass";"clear"->"Clear Liquid Glass";"frosted"->"Frosted Glass";else->"Liquid Glass"},color=fg)
                Spacer(Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown,null,tint=fg)
            }
            DropdownMenu(expanded=glassExpanded,onDismissRequest={glassExpanded=false}) {
                listOf("liquid" to "Liquid Glass","soft" to "Soft Light Glass","clear" to "Clear Glass","frosted" to "Frosted Glass").forEach { (key,label) ->
                    DropdownMenuItem(text={Text(label)},onClick={onGlassStyle(key);glassExpanded=false})
                }
            }
        }
        Text("استایل رابط کاربری",fontWeight=FontWeight.SemiBold,color=fg)
        var interfaceExpanded by remember { mutableStateOf(false) }
        Box {
            OutlinedButton(onClick={interfaceExpanded=true},modifier=Modifier.fillMaxWidth()) {
                Text(when(interfaceStyle){"hyperos"->"Xiaomi HyperOS";"oneui"->"Samsung One UI";"pixel"->"Google Pixel";"coloros"->"OPPO / ColorOS";"ios"->"Apple-inspired";else->"Auto · تشخیص خودکار"},color=fg)
                Spacer(Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown,null,tint=fg)
            }
            DropdownMenu(expanded=interfaceExpanded,onDismissRequest={interfaceExpanded=false}) {
                listOf("auto" to "Auto · تشخیص خودکار","hyperos" to "Xiaomi HyperOS","oneui" to "Samsung One UI","pixel" to "Google Pixel","coloros" to "OPPO / ColorOS","ios" to "Apple-inspired").forEach { (key,label) ->
                    DropdownMenuItem(text={Text(label)},onClick={onInterfaceStyle(key);interfaceExpanded=false})
                }
            }
        }
        Text("میزان شفافیت شیشه · ${(glassOpacity*100).toInt()}٪",fontWeight=FontWeight.Medium,color=fg)
        Slider(value=glassOpacity,onValueChange=onGlassOpacity,valueRange=.05f.. .45f)
        Text("پروفایل رابط میزبان",fontWeight=FontWeight.SemiBold,color=fg)
        Text(when(LocalNovaAdaptiveStyle.current.profile){NovaPlatformProfile.HYPEROS->"Xiaomi HyperOS";NovaPlatformProfile.ONE_UI->"Samsung One UI";NovaPlatformProfile.PIXEL->"Google Pixel / Material You";NovaPlatformProfile.COLOROS->"OPPO / ColorOS";else->"Android عمومی"},color=muted,fontSize=12.sp)
        Text("۳۲ زبان قابل انتخاب",color=muted,fontSize=10.sp)
    }
}

@Composable private fun ProfilePanel(profile:Profile,dark:Boolean,onLogout:()->Unit) {
    val fg=if(dark) Color.White else Color.Black
    val muted=if(dark) Color(0xFFBDBDBD) else Color(0xFF555555)
    GlassPanel {
        Icon(Icons.Default.AccountCircle,null,tint=LocalNovaAdaptiveStyle.current.accent,modifier=Modifier.size(64.dp).align(Alignment.CenterHorizontally))
        Text(profile.name.ifBlank { profile.username },fontSize=21.sp,fontWeight=FontWeight.Bold,color=fg,modifier=Modifier.align(Alignment.CenterHorizontally))
        Divider(color=muted.copy(alpha=.22f))
        Text("نام کاربری: ${profile.username}",color=fg)
        Text("نام: ${profile.name}",color=muted)
        Text("نقش: ${profile.role}",color=muted)
        Button(onClick=onLogout,shape=CircleShape,colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFB94D62))) { Text("خروج از حساب") }
    }
}

@Composable fun NativeSection(title:String,detail:String,dark:Boolean) {
    GlassPanel {
        Text(title,fontSize=19.sp,fontWeight=FontWeight.Bold,color=if(dark) Color.White else Color(0xFF102033))
        if(detail.isNotBlank()) Text(detail,color=if(dark) Color(0xFFCAD6E2) else Color(0xFF536477),fontSize=13.sp)
        Button(onClick={},shape=CircleShape,colors=ButtonDefaults.buttonColors(containerColor=if(dark) Color.White.copy(alpha=.13f) else Color.Black.copy(alpha=.07f),contentColor=if(dark) Color.White else Color.Black)) { Text("به‌روزرسانی وضعیت") }
    }
}
@Composable fun HealthPanel(token:String,dark:Boolean,accent:Color) {
    var status by remember { mutableStateOf("برای دریافت آخرین وضعیت، بررسی را بزنید.") }
    GlassPanel {
        Text("سلامت و امنیت پیج",fontSize=19.sp,fontWeight=FontWeight.Bold,color=if(dark) Color.White else Color(0xFF102033))
        Text("این پنل جایگزین Account Status داخل Instagram نیست.",color=if(dark) Color(0xFFCAD6E2) else Color(0xFF536477),fontSize=12.sp)
        Text(status,color=if(dark) Color.White else Color(0xFF102033),fontSize=13.sp)
        Button(onClick={Thread { try { val d=callInstagram(token,JSONObject().put("action","list_health")); val paused=d.optBoolean("automation_paused"); val connected=d.optBoolean("connected"); android.os.Handler(android.os.Looper.getMainLooper()).post { status="اتوماسیون: ${if(paused) "متوقف" else "فعال"} · اتصال: ${if(connected) "متصل" else "نیازمند بررسی"}" } } catch(e:Exception){android.os.Handler(android.os.Looper.getMainLooper()).post{status=e.message ?: "خطا"}} }.start()},shape=CircleShape,colors=ButtonDefaults.buttonColors(containerColor=if(dark) Color.White.copy(alpha=.13f) else Color.Black.copy(alpha=.07f),contentColor=if(dark) Color.White else Color.Black)) { Text("بررسی سلامت") }
    }
}
@Composable fun GlassPanel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit) {
    val shape = RoundedCornerShape(26.dp)
    val darkSurface = MaterialTheme.colorScheme.background == Color.Black
    val style = LocalNovaAdaptiveStyle.current
    val liquid = style.glassStyle == "liquid"
    val styleFactor = when(style.glassStyle) { "soft" -> .72f; "clear" -> .42f; "frosted" -> 1.28f; else -> 1f }
    val surfaceAlpha = (style.glassOpacity * styleFactor).coerceIn(.025f,.55f)
    // Liquid Glass profile intentionally ports NovaCRM GlassCard material recipe.
    val crmSurface = Brush.linearGradient(listOf(
        Color.White.copy(alpha=if(darkSurface) .14f else .82f),
        style.accent.copy(alpha=if(darkSurface) .10f else .055f),
        (if(darkSurface) Color(0xFF17191D) else Color(0xFFF4F6F8)),
        Color.White.copy(alpha=if(darkSurface) .025f else .28f)
    ))
    val crmRim = Brush.linearGradient(listOf(
        Color.White.copy(alpha=.48f), style.accent.copy(alpha=.32f), Color.White.copy(alpha=.08f)
    ))
    // Keep each conditional branch the same Compose type: Brush.
    // Non-liquid profiles retain their original solid-color appearance via a two-stop brush.
    val fallbackSurfaceColor = if(darkSurface) Color.White.copy(alpha=surfaceAlpha) else Color.Black.copy(alpha=surfaceAlpha*.30f)
    val fallbackBorderColor = if(darkSurface) Color.White.copy(alpha=(surfaceAlpha*.9f).coerceIn(.04f,.28f)) else Color.Black.copy(alpha=(surfaceAlpha*.65f).coerceIn(.025f,.18f))
    val panelBrush: Brush = if(liquid) crmSurface else Brush.linearGradient(listOf(fallbackSurfaceColor, fallbackSurfaceColor))
    val rimBrush: Brush = if(liquid) crmRim else Brush.linearGradient(listOf(fallbackBorderColor, fallbackBorderColor))
    Box(modifier.fillMaxWidth().clip(shape)
        .background(panelBrush,shape)
        .border(1.dp,rimBrush,shape)
        .padding(17.dp)) {
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
    }
}

private data class NovaNavItem(val title:String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val tab:Tab?)

@Composable fun GlassNavigation(selected:Tab,onSelect:(Tab)->Unit,modifier:Modifier=Modifier,dark:Boolean=true,accent:Color=NovaAccent) {
    val primary=listOf(
        NovaNavItem("خانه",Icons.Default.Dashboard,Tab.HOME),
        NovaNavItem("اینستاگرام",Icons.Default.CameraAlt,Tab.INSTAGRAM),
        NovaNavItem("گفتگوها",Icons.Default.Forum,Tab.INBOX),
        NovaNavItem("انتشار",Icons.Default.Send,Tab.PUBLISH)
    )
    val extraTabs=listOf(Tab.COMMENTS,Tab.AUTOMATION,Tab.HEALTH,Tab.SETTINGS)
    val selectedIndex=when(selected){Tab.HOME->0;Tab.INSTAGRAM->1;Tab.INBOX->2;Tab.PUBLISH->3;else->-1}
    var moreExpanded by remember { mutableStateOf(false) }
    var dragDeltaPx by remember { mutableFloatStateOf(0f) }
    val density=androidx.compose.ui.platform.LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth().height(330.dp)) {
        val navWidth=maxWidth-66.dp
        val cellWidth=(navWidth-8.dp)/4
        val lensBaseOffset by animateDpAsState(cellWidth*selectedIndex.coerceAtLeast(0),spring(dampingRatio=.72f,stiffness=300f),label="navLensSnap")
        Box(Modifier.width(navWidth).height(68.dp).align(Alignment.BottomStart)
            .clip(CircleShape)
            .background(if(LocalNovaAdaptiveStyle.current.glassStyle=="liquid") Brush.linearGradient(listOf(Color.White.copy(alpha=if(dark) .14f else .82f),accent.copy(alpha=if(dark) .10f else .055f),if(dark) Color(0xFF17191D) else Color(0xFFF4F6F8),Color.White.copy(alpha=if(dark) .025f else .28f))) else Brush.linearGradient(listOf((if(dark) Color.White else Color.Black).copy(alpha=LocalNovaAdaptiveStyle.current.glassOpacity))))
            .border(.65.dp,if(dark) Color.White.copy(alpha=.18f) else Color.Black.copy(alpha=.12f),CircleShape)
            .pointerInput(selectedIndex,navWidth) {
                if(selectedIndex < 0) return@pointerInput
                val horizontalInset=with(density){8.dp.toPx()}
                detectDragGestures(onDragEnd={
                    val cell=(size.width-horizontalInset)/4f
                    val currentCenter=selectedIndex*cell+cell/2f+dragDeltaPx
                    val target=((currentCenter/cell)-0.5f).roundToInt().coerceIn(0,3)
                    onSelect(primary[target].tab!!)
                    dragDeltaPx=0f
                },onDragCancel={dragDeltaPx=0f}) { change,amount ->
                    change.consume()
                    val cell=(size.width-with(density){8.dp.toPx()})/4f
                    val minDelta=-(selectedIndex*cell)
                    val maxDelta=(3-selectedIndex)*cell
                    dragDeltaPx=(dragDeltaPx+amount.x).coerceIn(minDelta,maxDelta)
                }
            }
            .padding(4.dp)
        ) {
            val offsetPx=with(density){(lensBaseOffset+4.dp).toPx()}+dragDeltaPx
            if(selectedIndex >= 0) Box(Modifier.offset{IntOffset(offsetPx.roundToInt(),0)}.width(cellWidth).fillMaxHeight().padding(horizontal=2.dp,vertical=1.dp)
                .clip(RoundedCornerShape(24.dp))
                 .background(if(LocalNovaAdaptiveStyle.current.glassStyle=="liquid") Brush.linearGradient(listOf(Color.White.copy(alpha=.14f),accent.copy(alpha=.10f),Color.White.copy(alpha=.025f))) else Brush.linearGradient(listOf((if(dark) Color.White else Color.Black).copy(alpha=(LocalNovaAdaptiveStyle.current.glassOpacity*1.25f).coerceAtMost(.48f)))))
                .border(.55.dp,if(dark) Color.White.copy(alpha=.18f) else Color.Black.copy(alpha=.10f),RoundedCornerShape(24.dp)))
            Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically) {
                primary.forEachIndexed { index,item ->
                    val active=index==selectedIndex
                    val iconTint by animateColorAsState(accent,spring(dampingRatio=.82f,stiffness=330f),label="navIconTint")
                    val textTint=if(dark) Color(0xFFE5EDF5).copy(alpha=.88f) else Color(0xFF111111).copy(alpha=.88f)
                    Box(Modifier.weight(1f).fillMaxHeight().clip(CircleShape).clickable{onSelect(item.tab!!)},contentAlignment=Alignment.Center) {
                        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
                            Icon(item.icon,null,tint=iconTint,modifier=Modifier.size(20.dp))
                            Text(item.title,fontSize=9.sp,fontWeight=if(active) FontWeight.SemiBold else FontWeight.Medium,color=textTint,maxLines=1,softWrap=false)
                        }
                    }
                }
            }
        }
        // The More pill is a separate floating control at the bottom-right.
        Box(Modifier.size(58.dp).align(Alignment.BottomEnd).clip(CircleShape)
            .background(if(LocalNovaAdaptiveStyle.current.glassStyle=="liquid") Brush.linearGradient(listOf(Color.White.copy(alpha=if(dark) .14f else .82f),accent.copy(alpha=if(dark) .10f else .055f),if(dark) Color(0xFF17191D) else Color(0xFFF4F6F8),Color.White.copy(alpha=if(dark) .025f else .28f))) else Brush.linearGradient(listOf((if(dark) Color.White else Color.Black).copy(alpha=LocalNovaAdaptiveStyle.current.glassOpacity*.25f))))
            .border(.7.dp,if(dark) Color.White.copy(alpha=.20f) else Color.Black.copy(alpha=.12f),CircleShape)
            .clickable{moreExpanded=!moreExpanded},contentAlignment=Alignment.Center) {
            Icon(if(moreExpanded) Icons.Default.Close else Icons.Default.MoreHoriz,null,tint=accent,modifier=Modifier.size(25.dp))
        }
        // Custom anchored glass sheet: its right edge is aligned with the More pill,
        // so it opens directly above that control instead of jumping to screen-left.
        AnimatedVisibility(
            visible=moreExpanded,
            modifier=Modifier.align(Alignment.BottomEnd).offset(y=(-82).dp),
            enter=fadeIn(tween(150))+expandVertically(expandFrom=Alignment.Bottom,animationSpec=spring(dampingRatio=.82f,stiffness=360f)),
            exit=fadeOut(tween(110))+shrinkVertically(shrinkTowards=Alignment.Bottom,animationSpec=tween(150))
        ) {
            Column(
                Modifier.width(230.dp).clip(RoundedCornerShape(26.dp))
                    .background(if(LocalNovaAdaptiveStyle.current.glassStyle=="liquid") Brush.linearGradient(listOf(Color.White.copy(alpha=if(dark) .14f else .82f),accent.copy(alpha=if(dark) .10f else .055f),if(dark) Color(0xFF17191D) else Color(0xFFF4F6F8),Color.White.copy(alpha=if(dark) .025f else .28f))) else Brush.linearGradient(listOf((if(dark) Color.White else Color.Black).copy(alpha=(LocalNovaAdaptiveStyle.current.glassOpacity*1.15f).coerceAtMost(.5f)))))
                    .border(.7.dp,if(dark) Color.White.copy(alpha=.20f) else Color.Black.copy(alpha=.12f),RoundedCornerShape(26.dp))
                    .padding(9.dp),
                verticalArrangement=Arrangement.spacedBy(3.dp)
            ) {
                Box(Modifier.fillMaxWidth(.28f).height(3.dp).align(Alignment.CenterHorizontally).clip(CircleShape).background(Color.White.copy(alpha=.34f)))
                extraTabs.forEach { tab ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).clickable { moreExpanded=false; onSelect(tab) }
                            .padding(horizontal=12.dp,vertical=12.dp),
                        verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(tab.icon,null,tint=accent,modifier=Modifier.size(20.dp))
                        Text(tab.title,color=if(dark) Color.White else Color(0xFF203448),fontSize=13.sp,fontWeight=FontWeight.Medium)
                        if(tab==selected){Spacer(Modifier.weight(1f));Icon(Icons.Default.Check,null,tint=accent,modifier=Modifier.size(17.dp))}
                    }
                }
            }
        }
    }
}

data class AuthSession(val accessToken:String,val refreshToken:String,val profile:Profile)

private fun fetchProfile(access:String,userId:String):Profile {
    val rows=get("$SUPABASE/rest/v1/profiles?id=eq.$userId&select=id,username,full_name,role,is_active,invitation_accepted",access)
    if(rows.length()==0) error("پروفایل کاربر در جدول profiles پیدا نشد.")
    val p=rows.getJSONObject(0)
    if(p.has("is_active") && !p.isNull("is_active") && !p.getBoolean("is_active")) error("این حساب غیرفعال است.")
    if(p.optString("role")=="employee" && !p.optBoolean("invitation_accepted",true)) error("ابتدا دعوت‌نامه Novaauto را بپذیرید.")
    return Profile(userId,p.optString("username"),p.optString("full_name"),p.optString("role"))
}

private fun login(username:String,password:String):AuthSession {
    val result=post("$SUPABASE/functions/v1/username-login",JSONObject().put("username",username.lowercase()).put("password",password),null)
    val access=result.getString("access_token")
    val refresh=result.optString("refresh_token")
    if(refresh.isBlank()) error("سرور ورود refresh_token برنگرداند؛ ورود ماندگار قابل فعال‌سازی نیست.")
    val userId=fetchAuthUserId(access)
    return AuthSession(access,refresh,fetchProfile(access,userId))
}

private fun refreshSession(refreshToken:String):AuthSession {
    val result=post("$SUPABASE/auth/v1/token?grant_type=refresh_token",JSONObject().put("refresh_token",refreshToken),null)
    val access=result.getString("access_token")
    val refresh=result.optString("refresh_token").ifBlank { refreshToken }
    val userId=fetchAuthUserId(access)
    return AuthSession(access,refresh,fetchProfile(access,userId))
}

private fun fetchAuthUserId(access:String):String {
    val c=URL("$SUPABASE/auth/v1/user").openConnection() as HttpURLConnection
    c.requestMethod="GET"
    c.setRequestProperty("apikey",PUBLIC_KEY)
    c.setRequestProperty("Authorization","Bearer $access")
    val stream=if(c.responseCode in 200..299)c.inputStream else c.errorStream
    val body=stream.bufferedReader().use{it.readText()}
    if(c.responseCode !in 200..299) error(body)
    return JSONObject(body).getString("id")
}

private const val SESSION_PREFS="novaauto_secure_session"
private const val SESSION_KEY_ALIAS="novaauto_session_aes_v1"

private fun sessionKey():SecretKey {
    val store=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (store.getKey(SESSION_KEY_ALIAS,null) as? SecretKey)?.let{return it}
    val generator=KeyGenerator.getInstance("AES","AndroidKeyStore")
    generator.init(android.security.keystore.KeyGenParameterSpec.Builder(
        SESSION_KEY_ALIAS,android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT
    ).setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
     .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
    return generator.generateKey()
}

private fun saveSession(context:Context,session:AuthSession) {
    val plain=JSONObject().put("access",session.accessToken).put("refresh",session.refreshToken).toString().toByteArray(Charsets.UTF_8)
    val cipher=Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE,sessionKey())
    val encrypted=cipher.doFinal(plain)
    context.getSharedPreferences(SESSION_PREFS,Context.MODE_PRIVATE).edit()
        .putString("iv",Base64.encodeToString(cipher.iv,Base64.NO_WRAP))
        .putString("data",Base64.encodeToString(encrypted,Base64.NO_WRAP)).apply()
}

private fun clearSavedSession(context:Context) {
    context.getSharedPreferences(SESSION_PREFS,Context.MODE_PRIVATE).edit().clear().apply()
}

private fun restoreSession(context:Context):AuthSession? {
    val prefs=context.getSharedPreferences(SESSION_PREFS,Context.MODE_PRIVATE)
    val ivText=prefs.getString("iv",null) ?: return null
    val dataText=prefs.getString("data",null) ?: return null
    val cipher=Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE,sessionKey(),GCMParameterSpec(128,Base64.decode(ivText,Base64.NO_WRAP)))
    val saved=JSONObject(String(cipher.doFinal(Base64.decode(dataText,Base64.NO_WRAP)),Charsets.UTF_8))
    return try {
        refreshSession(saved.getString("refresh")).also { saveSession(context,it) }
    } catch (_:Exception) {
        try {
            val c=URL("$SUPABASE/auth/v1/user").openConnection() as HttpURLConnection
            c.requestMethod="GET"; c.setRequestProperty("apikey",PUBLIC_KEY); c.setRequestProperty("Authorization","Bearer ${saved.getString("access")}")
            val stream=if(c.responseCode in 200..299)c.inputStream else c.errorStream
            val user=JSONObject(stream.bufferedReader().use{it.readText()})
            AuthSession(saved.getString("access"),saved.getString("refresh"),fetchProfile(saved.getString("access"),user.getString("id")))
        } catch (_:Exception) { clearSavedSession(context); null }
    }
}

private fun callInstagram(token:String,body:JSONObject)=post("$SUPABASE/functions/v1/instagram-action",body,token)
private fun post(url:String,body:JSONObject,token:String?):JSONObject {
    val c=URL(url).openConnection() as HttpURLConnection
    c.requestMethod="POST"; c.doOutput=true; c.setRequestProperty("Content-Type","application/json")
    c.setRequestProperty("apikey",PUBLIC_KEY); c.setRequestProperty("Authorization","Bearer ${token ?: PUBLIC_KEY}")
    c.outputStream.use { it.write(body.toString().toByteArray()) }
    val stream=if(c.responseCode in 200..299)c.inputStream else c.errorStream
    val text=stream.bufferedReader().use{it.readText()}
    if(c.responseCode !in 200..299) error(text)
    return JSONObject(text)
}
private fun get(url:String,token:String):org.json.JSONArray {
    val c=URL(url).openConnection() as HttpURLConnection
    c.requestMethod="GET"; c.setRequestProperty("apikey",PUBLIC_KEY); c.setRequestProperty("Authorization","Bearer $token")
    val text=c.inputStream.bufferedReader().use{it.readText()}
    return org.json.JSONArray(text)
}
