package com.rikchat.temanggungkita.presentation

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rikchat.temanggungkita.domain.model.*
import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.rikchat.temanggungkita.notifications.NotificationHelper
import com.rikchat.temanggungkita.notifications.NotifyScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

// ---------- Palet referensi: krem, hijau tua, sage, mustard ----------
val Cream = Color(0xFFF4F1E8)
val CreamSurface = Color(0xFFFFFDF7)
val DeepGreen = Color(0xFF1E5B4A)
val Sage = Color(0xFF8FAE9B)
val SageContainer = Color(0xFFDCE8DD)
val Mustard = Color(0xFFE3B34C)
val InkText = Color(0xFF20241F)
val MutedText = Color(0xFF6B7268)

private val LightColors = lightColorScheme(
    primary = DeepGreen,
    onPrimary = Color.White,
    primaryContainer = SageContainer,
    onPrimaryContainer = Color(0xFF143C30),
    secondary = Color(0xFF5F7D6B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2EADF),
    onSecondaryContainer = Color(0xFF2C3A30),
    tertiary = Color(0xFF9A7414),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF6E3B4),
    onTertiaryContainer = Color(0xFF4A3703),
    background = Cream,
    onBackground = InkText,
    surface = CreamSurface,
    onSurface = InkText,
    surfaceVariant = Color(0xFFECE7D8),
    onSurfaceVariant = MutedText,
    outline = Color(0xFFC9C2AE),
    outlineVariant = Color(0xFFDDD6C2),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FC8A9),
    onPrimary = Color(0xFF0C2B20),
    primaryContainer = Color(0xFF1E5B4A),
    onPrimaryContainer = Color(0xFFDCE8DD),
    secondary = Sage,
    onSecondary = Color(0xFF1C2A21),
    secondaryContainer = Color(0xFF2C3A30),
    onSecondaryContainer = Color(0xFFDCE8DD),
    tertiary = Mustard,
    onTertiary = Color(0xFF3A2B02),
    tertiaryContainer = Color(0xFF57430D),
    onTertiaryContainer = Color(0xFFF6E3B4),
    background = Color(0xFF141A17),
    onBackground = Color(0xFFE8EDE6),
    surface = Color(0xFF1E2621),
    onSurface = Color(0xFFE8EDE6),
    surfaceVariant = Color(0xFF2A332D),
    onSurfaceVariant = Color(0xFFA9B4A8),
    outline = Color(0xFF4A554D),
    outlineVariant = Color(0xFF39423C),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

@Composable
fun TemanggungKitaTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}

// ---------- Logo daun tembakau ----------
@Composable
fun LogoPin(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 40.dp) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        fun x(v: Float) = w * v / 108f
        fun y(v: Float) = h * v / 108f
        // Tangkai
        drawLine(DeepGreen, Offset(x(54f), y(86f)), Offset(x(54f), y(97f)), strokeWidth = w * 0.046f, cap = StrokeCap.Round)
        // Badan daun tembakau
        val leaf = Path().apply {
            moveTo(x(54f), y(14f))
            cubicTo(x(68f), y(24f), x(80f), y(34f), x(83f), y(50f))
            cubicTo(x(85f), y(66f), x(74f), y(82f), x(57f), y(90f))
            cubicTo(x(55f), y(91f), x(53f), y(91f), x(51f), y(90f))
            cubicTo(x(34f), y(82f), x(23f), y(66f), x(25f), y(50f))
            cubicTo(x(28f), y(34f), x(40f), y(24f), x(54f), y(14f))
            close()
        }
        drawPath(leaf, Color(0xFF2E7D52))
        // Separuh kanan lebih gelap
        val right = Path().apply {
            moveTo(x(54f), y(14f))
            cubicTo(x(68f), y(24f), x(80f), y(34f), x(83f), y(50f))
            cubicTo(x(85f), y(66f), x(74f), y(82f), x(57f), y(90f))
            cubicTo(x(55f), y(91f), x(54f), y(91f), x(54f), y(90f))
            lineTo(x(54f), y(14f))
            close()
        }
        drawPath(right, Color(0xFF1B5E3E))
        // Urat daun krem
        drawLine(Cream, Offset(x(54f), y(20f)), Offset(x(54f), y(88f)), strokeWidth = w * 0.039f, cap = StrokeCap.Round)
        val veins = listOf(
            Triple(38f, 70f, 30f), Triple(38f, 38f, 30f),
            Triple(54f, 73f, 46f), Triple(54f, 35f, 46f),
            Triple(70f, 68f, 63f), Triple(70f, 40f, 63f)
        )
        veins.forEach { (fromY, toX, toY) ->
            drawLine(Cream, Offset(x(54f), y(fromY)), Offset(x(toX), y(toY)), strokeWidth = w * 0.024f, cap = StrokeCap.Round)
        }
    }
}

// ---------- Root ----------
@Composable
fun TemanggungKitaRoot(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsState()
    val dark = state.darkTheme ?: isSystemInDarkTheme()
    TemanggungKitaTheme(dark) {
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(state.message) {
            state.message?.let {
                snackbar.showSnackbar(it)
                viewModel.showMessage(null)
            }
        }
        NotificationPermissionPrompt()
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when {
                state.showAuth -> AuthScreen(viewModel, state)
                state.detailId != null -> DetailScreen(viewModel, state)
                state.showCreate -> CreatePostScreen(viewModel, state)
                state.showAdmin -> AdminScreen(viewModel, state)
                else -> Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbar) },
                    bottomBar = { BottomBar(viewModel, state) }
                ) { padding ->
                    Box(Modifier.padding(padding)) {
                        when (state.tab) {
                            Tab.BERANDA -> HomeScreen(viewModel, state)
                            Tab.PETA -> MapScreen(viewModel, state)
                            Tab.NOTIFIKASI -> NotificationsScreen(viewModel, state)
                            Tab.PROFIL -> ProfileScreen(viewModel, state)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Penjelasan ramah sebelum meminta izin notifikasi Android 13+.
 * Ditampilkan sekali; pengguna bisa mengaktifkannya lagi dari Profil.
 */
@Composable
private fun NotificationPermissionPrompt() {
    val context = LocalContext.current
    var show by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) NotifyScheduler.checkNow(context)
    }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("temanggung_kita", Context.MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= 33 &&
            !NotificationHelper.permissionGranted(context) &&
            !prefs.getBoolean("notifPermissionAsked", false)
        ) {
            show = true
        }
    }
    if (show) {
        AlertDialog(
            onDismissRequest = { show = false },
            title = { Text("Aktifkan notifikasi?") },
            text = {
                Text(
                    "Temanggung Kita bisa memberi tahu kabar warga baru, komentar, " +
                        "konfirmasi, dan pengumuman admin lewat notifikasi HP. " +
                        "Pemeriksaannya berkala, jadi bisa terlambat beberapa menit. " +
                        "Bisa dimatikan kapan saja di Profil."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    show = false
                    context.getSharedPreferences("temanggung_kita", Context.MODE_PRIVATE)
                        .edit().putBoolean("notifPermissionAsked", true).apply()
                    if (Build.VERSION.SDK_INT >= 33) {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }) { Text("Izinkan") }
            },
            dismissButton = {
                TextButton(onClick = {
                    show = false
                    context.getSharedPreferences("temanggung_kita", Context.MODE_PRIVATE)
                        .edit().putBoolean("notifPermissionAsked", true).apply()
                }) { Text("Nanti saja") }
            }
        )
    }
}

@Composable
private fun BottomBar(viewModel: MainViewModel, state: UiState) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        shadowElevation = 8.dp,
        tonalElevation = 2.dp
    ) {
        // Ruang ekstra di atas agar lingkaran Posting terangkat utuh di dalam
        // batas bar (tanpa offset negatif yang terpotong tepi Surface).
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp)
                .padding(top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            NavItem(
                label = "Beranda",
                icon = if (state.tab == Tab.BERANDA) Icons.Filled.Home else Icons.Outlined.Home,
                selected = state.tab == Tab.BERANDA,
                modifier = Modifier.weight(1f)
            ) { viewModel.setTab(Tab.BERANDA) }
            NavItem(
                label = "Peta",
                icon = if (state.tab == Tab.PETA) Icons.Filled.Place else Icons.Outlined.Place,
                selected = state.tab == Tab.PETA,
                modifier = Modifier.weight(1f)
            ) { viewModel.setTab(Tab.PETA) }
            // Tombol + hijau tua: lingkaran utuh, label terbaca penuh di bawahnya
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .size(56.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { viewModel.openCreate() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Add, contentDescription = "Posting",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Posting", fontSize = 12.sp, maxLines = 1, softWrap = false,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(Modifier.weight(1f)) {
                NavItem(
                    label = "Notifikasi",
                    icon = if (state.tab == Tab.NOTIFIKASI) Icons.Filled.Notifications
                    else Icons.Outlined.Notifications,
                    selected = state.tab == Tab.NOTIFIKASI,
                    modifier = Modifier.fillMaxWidth()
                ) { viewModel.setTab(Tab.NOTIFIKASI) }
                if (state.unread > 0) {
                    Badge(
                        Modifier
                            .align(Alignment.TopCenter)
                            .offset(x = 14.dp, y = 2.dp),
                        containerColor = MaterialTheme.colorScheme.error
                    ) { Text(if (state.unread > 99) "99+" else state.unread.toString()) }
                }
            }
            NavItem(
                label = "Profil",
                icon = if (state.tab == Tab.PROFIL) Icons.Filled.Person else Icons.Outlined.Person,
                selected = state.tab == Tab.PROFIL,
                modifier = Modifier.weight(1f)
            ) { viewModel.setTab(Tab.PROFIL) }
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val color = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else Color.Transparent
                )
                .padding(horizontal = 16.dp, vertical = 3.dp)
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(24.dp))
        }
        Text(
            label, fontSize = 12.sp, color = color, maxLines = 1, softWrap = false,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

// ---------- Header ----------
@Composable
fun AppHeader(state: UiState, viewModel: MainViewModel, onSearchClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LogoPin(size = 42.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Temanggung Kita", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Place, contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    "Temanggung", fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = onSearchClick) {
            Icon(Icons.Outlined.Search, contentDescription = "Cari")
        }
        Box {
            IconButton(onClick = { viewModel.setTab(Tab.NOTIFIKASI) }) {
                Icon(Icons.Outlined.Notifications, contentDescription = "Notifikasi")
            }
            if (state.unread > 0) {
                Badge(
                    Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = 6.dp),
                    containerColor = MaterialTheme.colorScheme.error
                ) { Text(if (state.unread > 99) "99+" else state.unread.toString()) }
            }
        }
    }
}

// ---------- Beranda ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: MainViewModel, state: UiState) {
    var searchOpen by remember { mutableStateOf(state.query.isNotBlank()) }
    var searchText by remember { mutableStateOf(state.query) }
    Column(Modifier.fillMaxSize()) {
        AppHeader(state, viewModel) { searchOpen = !searchOpen }
        if (searchOpen) {
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                placeholder = { Text("Cari kejadian, info, tempat…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchText.isNotEmpty()) {
                        IconButton(onClick = {
                            searchText = ""
                            viewModel.search("")
                        }) { Icon(Icons.Filled.Close, contentDescription = "Bersihkan") }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = androidx.compose.ui.text.input.ImeAction.Search
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onSearch = { viewModel.search(searchText) }
                )
            )
        }
        // Filter ringkas: label kecil + baris chip geser; urutan jadi satu pil.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Kecamatan", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.weight(1f))
            if (state.queued.isNotEmpty()) {
                Icon(
                    Icons.Outlined.CloudUpload, contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.tertiary
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "${state.queued.size} antrean", fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Spacer(Modifier.width(8.dp))
            }
            var sortOpen by remember { mutableStateOf(false) }
            Box {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                        .clickable { sortOpen = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Urut: ${state.sort.label}", fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1, softWrap = false
                    )
                    Icon(
                        Icons.Filled.ArrowDropDown, contentDescription = "Pilih urutan",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                    SortMode.entries.forEach { sort ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    sort.label,
                                    fontWeight = if (state.sort == sort) FontWeight.Bold
                                    else FontWeight.Normal,
                                    color = if (state.sort == sort)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                sortOpen = false
                                viewModel.setSort(sort)
                            }
                        )
                    }
                }
            }
        }
        LazyRow(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterPill("Semua", state.kecamatan == null) { viewModel.setKecamatan(null) }
            }
            items(Districts) { district ->
                FilterPill(district, state.kecamatan == district) {
                    viewModel.setKecamatan(if (state.kecamatan == district) null else district)
                }
            }
        }
        Text(
            "Kategori", fontWeight = FontWeight.Bold, fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 6.dp)
        )
        LazyRow(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterPill("Semua", state.category == null) { viewModel.setCategory(null) }
            }
            items(Categories) { category ->
                FilterPill(
                    label = category,
                    selected = state.category == category,
                    icon = categoryIcon(category)
                ) {
                    viewModel.setCategory(if (state.category == category) null else category)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        PullToRefreshBox(
            isRefreshing = state.feedRefreshing,
            onRefresh = {
                viewModel.loadFeed(refreshing = true)
                viewModel.flushQueue()
            },
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                state.feedLoading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LogoPin(size = 56.dp)
                        Spacer(Modifier.height(14.dp))
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Memuat kabar Temanggung…",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                state.feedError != null && state.posts.isEmpty() -> ErrorState(
                    message = state.feedError,
                    onRetry = { viewModel.loadFeed() }
                )
                state.posts.isEmpty() -> EmptyFeed(state, viewModel)
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (state.fromCache) {
                        item {
                            InfoBanner(
                                "Menampilkan data tersimpan. Tarik ke bawah untuk menyegarkan."
                            )
                        }
                    }
                    items(state.posts, key = { it.id }) { post ->
                        PostCard(post, state, viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun FilterPill(label: String, selected: Boolean, icon: ImageVector? = null, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            label, color = fg, fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

fun categoryIcon(category: String): ImageVector = when (category) {
    "Kejadian" -> Icons.Outlined.WarningAmber
    "Info Warga" -> Icons.Outlined.Campaign
    "Tanya Jawab" -> Icons.Outlined.Forum
    "Kehilangan" -> Icons.Outlined.Search
    "Temuan" -> Icons.Outlined.Inventory2
    "Komunitas" -> Icons.Outlined.Groups
    "Budaya" -> Icons.Outlined.TheaterComedy
    else -> Icons.Outlined.Label
}

fun categoryColors(category: String, urgent: Boolean): Pair<Color, Color> = when {
    urgent -> Color(0xFFF9DEDC) to Color(0xFF8C1D18)
    category == "Kejadian" -> Color(0xFFF9DEDC) to Color(0xFF8C1D18)
    category == "Info Warga" -> Color(0xFFDCE9F7) to Color(0xFF1D4E79)
    category == "Tanya Jawab" -> Color(0xFFE7DEF5) to Color(0xFF4A2C82)
    category == "Kehilangan" -> Color(0xFFFBE3C5) to Color(0xFF7A4A08)
    category == "Temuan" -> Color(0xFFD3EFEA) to Color(0xFF14524A)
    category == "Komunitas" -> Color(0xFFDCE8DD) to Color(0xFF1E5B4A)
    category == "Budaya" -> Color(0xFFF6E3B4) to Color(0xFF6B4E05)
    else -> Color(0xFFECE7D8) to Color(0xFF4A4636)
}

fun statusColors(label: String): Pair<Color, Color> = when (label) {
    "AKTIF" -> Color(0xFFF6E3B4) to Color(0xFF6B4E05)
    "TERVERIFIKASI" -> Color(0xFFD3E8D2) to Color(0xFF1E5B2E)
    "Butuh Konfirmasi" -> Color(0xFFFBE3C5) to Color(0xFF7A4A08)
    "Selesai" -> Color(0xFFE3E0D8) to Color(0xFF5A574C)
    else -> Color(0xFFECE7D8) to Color(0xFF4A4636)
}

@Composable
fun LabelPill(text: String, bg: Color, fg: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------- Kartu postingan ----------
@Composable
fun PostCard(post: Post, state: UiState, viewModel: MainViewModel) {
    var menuOpen by remember { mutableStateOf(false) }
    var reportOpen by remember { mutableStateOf(false) }
    var deleteOpen by remember { mutableStateOf(false) }
    val isMine = state.me != null &&
        (post.authorId == state.me.id || post.authorUsername == state.me.username)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        onClick = { viewModel.openDetail(post.id) }
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val (bg, fg) = categoryColors(post.category, post.urgent)
                val label = buildString {
                    if (post.urgent) append("DARURAT")
                    else append(post.category.ifBlank { "INFO" }.uppercase())
                    if (post.kecamatan.isNotBlank()) append(" • ${post.kecamatan.uppercase()}")
                    val time = relativeTime(post.created)
                    if (time.isNotBlank()) append(" • $time")
                }
                LabelPill(label, bg, fg)
                if (post.pinned) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Filled.PushPin, contentDescription = "Disematkan",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
                Spacer(Modifier.weight(1f))
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Menu postingan")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(if (post.bookmarked) "Hapus bookmark" else "Bookmark") },
                            leadingIcon = {
                                Icon(
                                    if (post.bookmarked) Icons.Filled.Bookmark
                                    else Icons.Outlined.BookmarkBorder,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuOpen = false
                                viewModel.toggleBookmark(post.id)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Laporkan") },
                            leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                if (viewModel.requireLogin()) reportOpen = true
                            }
                        )
                        if (isMine) {
                            DropdownMenuItem(
                                text = { Text("Hapus postingan") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Delete, contentDescription = null)
                                },
                                onClick = {
                                    menuOpen = false
                                    deleteOpen = true
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (post.urgent) {
                    Icon(
                        Icons.Filled.Warning, contentDescription = null,
                        tint = Color(0xFFB3261E), modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    post.title, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    lineHeight = 23.sp, modifier = Modifier.weight(1f)
                )
            }
            if (!post.photoUrl.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                RemotePhoto(
                    url = post.photoUrl,
                    dataSaver = state.dataSaver,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }
            Spacer(Modifier.height(10.dp))
            val sLabel = statusLabel(post.status)
            val (sBg, sFg) = statusColors(sLabel)
            LabelPill(sLabel, sBg, sFg)
            if (post.body.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    post.body, fontSize = 14.sp, lineHeight = 20.sp,
                    maxLines = 3, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                buildString {
                    append(post.authorName.ifBlank { post.authorUsername })
                    if (post.authorUsername.isNotBlank()) append(" (@${post.authorUsername})")
                },
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardActionPill(
                    icon = Icons.Outlined.ThumbUp,
                    label = "Masih Terjadi",
                    count = post.confirmStill,
                    active = post.myConfirm == "still",
                    modifier = Modifier.weight(1f)
                ) { viewModel.confirm(post.id, "still") }
                CardActionPill(
                    icon = Icons.Outlined.Check,
                    label = "Sudah Beres",
                    count = post.confirmDone,
                    active = post.myConfirm == "done",
                    modifier = Modifier.weight(1f)
                ) { viewModel.confirm(post.id, "done") }
                CardActionPill(
                    icon = Icons.AutoMirrored.Filled.Comment,
                    label = "Komentar",
                    count = post.commentCount,
                    active = false,
                    modifier = Modifier.weight(1f)
                ) { viewModel.openDetail(post.id) }
            }
        }
    }
    if (reportOpen) {
        ReportDialog(
            onDismiss = { reportOpen = false },
            onReport = { reason ->
                reportOpen = false
                viewModel.report(post.id, reason)
            }
        )
    }
    if (deleteOpen) {
        ConfirmDialog(
            title = "Hapus postingan?",
            body = "\"${post.title}\" akan dihapus permanen.",
            confirmLabel = "Hapus",
            onDismiss = { deleteOpen = false },
            onConfirm = {
                deleteOpen = false
                viewModel.deletePost(post.id)
            }
        )
    }
}

@Composable
fun CardActionPill(
    icon: ImageVector, label: String, count: Int, active: Boolean,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val borderColor = if (active) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outline
    val fg = if (active) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurface
    Column(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(50))
            .background(
                if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            )
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                count.toString(), fontSize = 14.sp, color = fg,
                fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false
            )
        }
        Text(
            label, fontSize = 10.sp, lineHeight = 12.sp, color = fg,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ActionPill(
    icon: ImageVector, label: String, active: Boolean,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val borderColor = if (active) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outline
    val fg = if (active) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurface
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            )
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            label, fontSize = 13.sp, color = fg,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ReportDialog(onDismiss: () -> Unit, onReport: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Laporkan postingan") },
        text = {
            Column {
                Text(
                    "Pilih alasan laporan. Laporanmu membantu moderator menjaga Temanggung Kita tetap aman.",
                    fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                ReportReasons.forEach { reason ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onReport(reason) }
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Flag, contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(reason, fontSize = 15.sp)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun ConfirmDialog(
    title: String, body: String, confirmLabel: String,
    onDismiss: () -> Unit, onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun InfoBanner(text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Outlined.Info, contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Outlined.CloudOff, contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        Text("Belum bisa memuat", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            message, fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry, shape = RoundedCornerShape(50)) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Coba Lagi")
        }
    }
}

@Composable
private fun EmptyFeed(state: UiState, viewModel: MainViewModel) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LogoPin(size = 72.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Belum ada kabar di sini", fontSize = 19.sp, fontWeight = FontWeight.Bold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            when {
                state.query.isNotBlank() ->
                    "Tidak ada hasil untuk \"${state.query}\". Coba kata kunci lain."
                state.kecamatan != null || state.category != null ->
                    "Belum ada postingan untuk filter ini. Jadilah yang pertama berbagi kabar!"
                else ->
                    "Temanggung sedang tenang. Punya kabar kejadian atau info warga? Bagikan lewat tombol Posting."
            },
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { viewModel.openCreate() },
            shape = RoundedCornerShape(50)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Buat Postingan")
        }
        if (state.kecamatan != null || state.category != null || state.query.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = {
                viewModel.setKecamatan(null)
                viewModel.setCategory(null)
                viewModel.search("")
            }) { Text("Hapus semua filter") }
        }
    }
}

// ---------- Foto dari URL (tanpa library tambahan) ----------
private val bitmapCache = mutableMapOf<String, Bitmap>()

@Composable
fun RemotePhoto(url: String, dataSaver: Boolean, modifier: Modifier = Modifier) {
    var bitmap by remember(url) { mutableStateOf(bitmapCache[url]) }
    var failed by remember(url) { mutableStateOf(false) }
    var loadRequested by remember(url) { mutableStateOf(!dataSaver) }
    LaunchedEffect(url, loadRequested) {
        if (loadRequested && bitmap == null && !failed) {
            try {
                val loaded = withContext(Dispatchers.IO) {
                    URL(url).openStream().use { BitmapFactory.decodeStream(it) }
                }
                if (loaded != null) {
                    if (bitmapCache.size > 40) bitmapCache.clear()
                    bitmapCache[url] = loaded
                    bitmap = loaded
                } else failed = true
            } catch (_: Exception) {
                failed = true
            }
        }
    }
    Box(
        modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        when {
            bitmap != null -> Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "Foto postingan",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            failed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Outlined.BrokenImage, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Foto gagal dimuat", fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            !loadRequested -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { loadRequested = true }
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Outlined.Image, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Mode hemat data aktif — ketuk untuk memuat foto", fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            else -> CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
