package com.rikchat.temanggungkita.presentation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.rikchat.temanggungkita.data.local.*
import com.rikchat.temanggungkita.domain.model.*
import java.text.SimpleDateFormat
import java.util.*

private val Teal = Color(0xFF00695C)
private val Amber = Color(0xFFFF8F00)

@Composable
fun TemanggungKitaTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) darkColorScheme(primary = Color(0xFF80CBC4), secondary = Color(0xFFFFCC80))
    else lightColorScheme(primary = Teal, secondary = Amber, background = Color(0xFFF7F5EF), surface = Color.White)
    MaterialTheme(colorScheme = colors, content = content)
}

private data class Tab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
private val Tabs = listOf(
    Tab("Beranda", Icons.Default.Home), Tab("Peta", Icons.Default.Map),
    Tab("Buat", Icons.Default.AddCircle), Tab("Notifikasi", Icons.Default.Notifications),
    Tab("Profil", Icons.Default.Person)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemanggungKitaRoot(vm: MainViewModel) {
    val state by vm.state.collectAsState()
    val dark = state.profile.darkTheme ?: isSystemInDarkTheme()
    TemanggungKitaTheme(dark) {
        var tab by remember { mutableIntStateOf(0) }
        var selectedPostId by remember { mutableStateOf<String?>(null) }
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(state.message) {
            state.message?.let { snackbar.showSnackbar(it); vm.clearMessage() }
        }
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar {
                    Tabs.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = tab == i, onClick = { tab = i; selectedPostId = null },
                            icon = {
                                BadgedBox(badge = {
                                    if (t.label == "Notifikasi" && state.notifications.any { !it.isRead })
                                        Badge { Text(state.notifications.count { !it.isRead }.toString()) }
                                }) { Icon(t.icon, t.label) }
                            },
                            label = { Text(t.label) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                val selected = state.posts.firstOrNull { it.id == selectedPostId }
                when {
                    selected != null -> PostDetailScreen(state, selected, vm) { selectedPostId = null }
                    tab == 0 -> FeedScreen(state, vm) { selectedPostId = it }
                    tab == 1 -> MapFacilitiesScreen(state, vm)
                    tab == 2 -> CreatePostScreen(state, vm) { tab = 0 }
                    tab == 3 -> NotificationsScreen(state, vm)
                    else -> ProfileScreen(state, vm) { selectedPostId = it }
                }
            }
        }
    }
}

private fun timeLabel(ts: Long): String {
    val diff = System.currentTimeMillis() - ts
    return when {
        diff < 3600_000 -> "${maxOf(1, diff / 60_000)} mnt lalu"
        diff < 86400_000 -> "${diff / 3600_000} jam lalu"
        else -> SimpleDateFormat("d MMM, HH.mm", Locale("in", "ID")).format(Date(ts))
    }
}

@Composable
private fun StatusChip(status: String) {
    val color = when (status) {
        "Aktif" -> Color(0xFFC62828); "Butuh Konfirmasi" -> Amber
        "Terverifikasi" -> Teal; else -> Color(0xFF2E7D32)
    }
    AssistChip(onClick = {}, label = { Text(status) },
        colors = AssistChipDefaults.assistChipColors(labelColor = color))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(state: UiState, vm: MainViewModel, openPost: (String) -> Unit) {
    var refreshing by remember { mutableStateOf(false) }
    val pullState = rememberPullToRefreshState()
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text("Temanggung Kita", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Forum warga Kabupaten Temanggung • offline-first", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(state.query, vm::setQuery, Modifier.fillMaxWidth(),
                placeholder = { Text("Cari kejadian, kecamatan, tag…") },
                leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true,
                shape = RoundedCornerShape(16.dp))
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(state.district == null, { vm.setDistrict(null) }, label = { Text("Semua kecamatan") }) }
            items(Districts) { d -> FilterChip(state.district == d, { vm.setDistrict(if (state.district == d) null else d) }, label = { Text(d) }) }
        }
        Spacer(Modifier.height(6.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(state.category == null, { vm.setCategory(null) }, label = { Text("Semua kategori") }) }
            items(Categories) { c -> FilterChip(state.category == c, { vm.setCategory(if (state.category == c) null else c) }, label = { Text(c) }) }
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Urut:", style = MaterialTheme.typography.labelLarge)
            SortMode.values().forEach { mode ->
                FilterChip(state.sort == mode, { vm.setSort(mode) }, label = { Text(mode.label) }, modifier = Modifier.padding(start = 6.dp))
            }
        }
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = {
            refreshing = true; vm.refresh(); refreshing = false
        }, state = pullState, modifier = Modifier.weight(1f)) {
            if (state.loading) {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(4) {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Box(Modifier.fillMaxWidth(0.7f).height(18.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                                Spacer(Modifier.height(8.dp))
                                Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                                Spacer(Modifier.height(6.dp))
                                Box(Modifier.fillMaxWidth(0.5f).height(14.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                            }
                        }
                    }
                }
            } else if (state.visiblePosts.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada postingan yang cocok.\nCoba longgarkan filter atau buat laporan pertama.", textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.visiblePosts, key = { it.id }) { post ->
                        PostCard(post, state.profile.dataSaver, { openPost(post.id) }, { vm.toggleBookmark(post) })
                    }
                }
            }
        }
    }
}

@Composable
private fun PostCard(post: PostEntity, dataSaver: Boolean, onClick: () -> Unit, onBookmark: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable { onClick() }, shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Text(post.authorName.take(1).uppercase(), fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(post.authorName, fontWeight = FontWeight.SemiBold)
                    Text("${post.district} • ${timeLabel(post.createdAt)}${if (post.isSample) " • contoh" else ""}${if (post.syncState == "pending") " • antrean offline" else ""}",
                        style = MaterialTheme.typography.bodySmall)
                }
                if (post.pinned) Icon(Icons.Default.PushPin, "Disematkan", tint = Amber)
                IconButton(onClick = onBookmark) {
                    Icon(if (post.bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, "Bookmark")
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(post.body, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
            if (!dataSaver && post.photoUris.isNotBlank())
                Text("📷 ${post.photoUris.split("|").size} foto terlampir", style = MaterialTheme.typography.bodySmall)
            if (dataSaver && post.photoUris.isNotBlank())
                Text("Mode hemat data: foto tidak dimuat otomatis", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusChip(post.status)
                AssistChip(onClick = {}, label = { Text(post.category) })
                Text("✓ ${post.confirmStill} masih • ${post.confirmDone} beres", style = MaterialTheme.typography.bodySmall)
            }
            if (post.moderation == "pending")
                Text("Menunggu moderasi", color = Amber, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun PostDetailScreen(state: UiState, post: PostEntity, vm: MainViewModel, back: () -> Unit) {
    var commentText by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<CommentEntity?>(null) }
    var showReport by remember { mutableStateOf(false) }
    val comments = state.comments.filter { it.postId == post.id }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.Default.ArrowBack, "Kembali") }
            Text("Detail Laporan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { vm.toggleBookmark(post) }) {
                Icon(if (post.bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, "Bookmark")
            }
            IconButton(onClick = { showReport = true }) { Icon(Icons.Default.Flag, "Laporkan") }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
            item {
                Text(post.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${post.authorName} • ${post.district} • ${timeLabel(post.createdAt)}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { StatusChip(post.status); AssistChip(onClick = {}, label = { Text(post.category) }) }
                Spacer(Modifier.height(8.dp))
                Text(post.body)
                Text("Pin perkiraan tingkat kecamatan (privasi): ${"%.3f".format(post.lat)}, ${"%.3f".format(post.lng)}",
                    style = MaterialTheme.typography.bodySmall)
                if (!state.profile.dataSaver) PhotoStrip(post.photoUris)
                Spacer(Modifier.height(12.dp))
                Text("Konfirmasi komunitas", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.confirm(post, true) }) { Text("Masih terjadi (${post.confirmStill})") }
                    OutlinedButton(onClick = { vm.confirm(post, false) }) { Text("Sudah beres (${post.confirmDone})") }
                }
                Spacer(Modifier.height(12.dp))
                Text("Komentar (${comments.size})", fontWeight = FontWeight.Bold)
            }
            items(comments.filter { it.level == 0 || it.parentId == null }, key = { it.id }) { c ->
                CommentBlock(c, comments, vm) { replyTo = it }
            }
        }
        if (replyTo != null) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Membalas ${replyTo!!.authorName}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { replyTo = null }) { Text("Batal") }
            }
        }
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(commentText, { commentText = it }, Modifier.weight(1f),
                placeholder = { Text("Tulis komentar sopan…") }, shape = RoundedCornerShape(16.dp))
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                vm.addComment(post.id, replyTo?.id, (replyTo?.level ?: -1) + 1, commentText)
                commentText = ""; replyTo = null
            }) { Text("Kirim") }
        }
    }
    if (showReport) {
        AlertDialog(onDismissRequest = { showReport = false }, title = { Text("Laporkan postingan") },
            text = {
                Column {
                    ReportReasons.forEach { reason ->
                        TextButton(onClick = { vm.report(post.id, reason); showReport = false }) { Text(reason) }
                    }
                }
            }, confirmButton = {}, dismissButton = { TextButton(onClick = { showReport = false }) { Text("Batal") } })
    }
}

@Composable
private fun CommentBlock(comment: CommentEntity, all: List<CommentEntity>, vm: MainViewModel, onReply: (CommentEntity) -> Unit) {
    val hidden = comment.upvotes < -2
    Column(Modifier.padding(start = (comment.level * 18).dp)) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text(comment.authorName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                Text(if (hidden) "Komentar disembunyikan karena skor rendah." else comment.body)
                Row {
                    TextButton(onClick = { vm.upvote(comment.id) }) { Text("▲ ${comment.upvotes}") }
                    if (comment.level < 2) TextButton(onClick = { onReply(comment) }) { Text("Balas") }
                }
            }
        }
        all.filter { it.parentId == comment.id }.forEach { child ->
            Spacer(Modifier.height(6.dp)); CommentBlock(child, all, vm, onReply)
        }
    }
}

@Composable
private fun PhotoStrip(photoUris: String) {
    if (photoUris.isBlank()) return
    val context = LocalContext.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
        items(photoUris.split("|")) { uriString ->
            val bitmap = remember(uriString) {
                try {
                    context.contentResolver.openInputStream(Uri.parse(uriString))?.use {
                        BitmapFactory.decodeStream(it)?.asImageBitmap()
                    }
                } catch (e: Exception) { null }
            }
            if (bitmap != null) Image(bitmap, null, Modifier.size(140.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
            else Box(Modifier.size(140.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) { Text("Foto") }
        }
    }
}

@Composable
fun MapFacilitiesScreen(state: UiState, vm: MainViewModel) {
    val context = LocalContext.current
    var showEvents by remember { mutableStateOf(true) }
    var showFacilities by remember { mutableStateOf(true) }
    var selectedFacility by remember { mutableStateOf<FacilityEntity?>(null) }
    var locationGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { locationGranted = it }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Peta & Fasilitas", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("Peta skematik Temanggung (pin perkiraan kecamatan). Peta jalan penuh via tombol Navigasi.", style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            FilterChip(showEvents, { showEvents = !showEvents }, label = { Text("Kejadian Aktif") })
            FilterChip(showFacilities, { showFacilities = !showFacilities }, label = { Text("Ruang Tenang / Fasilitas") })
        }
        if (!locationGranted) {
            OutlinedButton(onClick = { permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }) {
                Icon(Icons.Default.MyLocation, null); Spacer(Modifier.width(6.dp)); Text("Izinkan lokasi kasar (foreground saja)")
            }
        } else Text("Lokasi kasar aktif untuk urutan terdekat (tidak dibagikan).", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        // Peta Compose sederhana: proyeksi lat/lng wilayah Temanggung ke kanvas.
        Card(Modifier.fillMaxWidth().height(300.dp), shape = RoundedCornerShape(20.dp)) {
            Canvas(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFDCEFE6), Color(0xFFF3EAD3))))) {
                val minLat = -7.42; val maxLat = -7.12; val minLng = 109.95; val maxLng = 110.35
                fun project(lat: Double, lng: Double) = Offset(
                    ((lng - minLng) / (maxLng - minLng) * size.width).toFloat(),
                    ((maxLat - lat) / (maxLat - minLat) * size.height).toFloat()
                )
                // Gunung Sumbing & Sindoro skematik
                listOf(Offset(size.width * 0.25f, size.height * 0.35f), Offset(size.width * 0.62f, size.height * 0.22f)).forEach { c ->
                    drawCircle(Color(0xFF9DBE9C), radius = 52f, center = c)
                    drawCircle(Color(0xFF6E9B6A), radius = 30f, center = c)
                }
                drawLine(Color.White, Offset(0f, size.height * 0.75f), Offset(size.width, size.height * 0.3f), strokeWidth = 10f)
                drawLine(Color(0xFFB0BEC5), Offset(size.width * 0.1f, size.height), Offset(size.width * 0.55f, 0f), strokeWidth = 7f)
                if (showEvents) state.posts.filter { it.category == "Kejadian" && it.status != "Selesai/Sudah Beres" && it.moderation == "approved" }
                    .forEach { drawCircle(Color(0xFFC62828), radius = 13f, center = project(it.lat, it.lng)); drawCircle(Color.White, radius = 5f, center = project(it.lat, it.lng)) }
                if (showFacilities) state.facilities.forEach {
                    drawCircle(Teal, radius = 12f, center = project(it.lat, it.lng)); drawCircle(Color.White, radius = 5f, center = project(it.lat, it.lng))
                }
            }
        }
        Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("● Kejadian aktif", color = Color(0xFFC62828), style = MaterialTheme.typography.bodySmall)
            Text("● Fasilitas publik", color = Teal, style = MaterialTheme.typography.bodySmall)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            if (showFacilities) items(state.facilities, key = { it.id }) { f ->
                Card(Modifier.fillMaxWidth().clickable { selectedFacility = f }, shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(f.name, fontWeight = FontWeight.Bold)
                        Text("${f.type} • ${f.district} • ${f.openHours}", style = MaterialTheme.typography.bodySmall)
                        Text(f.accessibilityTags, style = MaterialTheme.typography.bodySmall)
                        Text("Diverifikasi ${f.verifiedCount} warga", style = MaterialTheme.typography.bodySmall, color = Teal)
                    }
                }
            }
        }
    }
    selectedFacility?.let { f ->
        AlertDialog(onDismissRequest = { selectedFacility = null }, title = { Text(f.name) },
            text = { Text("${f.type}\n${f.addressHint}, ${f.district}\nJam buka: ${f.openHours}\nAksesibilitas: ${f.accessibilityTags}\nDiverifikasi ${f.verifiedCount} warga") },
            confirmButton = {
                Row {
                    TextButton(onClick = { vm.verifyFacility(f.id, true); selectedFacility = null }) { Text("Masih sesuai? Ya") }
                    TextButton(onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:${f.lat},${f.lng}?q=${f.lat},${f.lng}(${Uri.encode(f.name)})"))
                        context.startActivity(intent)
                    }) { Text("Navigasi") }
                }
            },
            dismissButton = { TextButton(onClick = { selectedFacility = null }) { Text("Tutup") } })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostScreen(state: UiState, vm: MainViewModel, done: () -> Unit) {
    var kind by remember { mutableStateOf("Kejadian") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("Temanggung") }
    var status by remember { mutableStateOf("Aktif") }
    var disclaimer by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf<List<String>>(emptyList()) }
    var showEthics by remember { mutableStateOf(!state.profile.ethicsAccepted) }
    var facilityType by remember { mutableStateOf(FacilityTypes[0]) }
    var openHours by remember { mutableStateOf("06.00–18.00") }
    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        photos = uris.take(3).map { it.toString() }
    }
    if (showEthics) {
        AlertDialog(onDismissRequest = {}, title = { Text("Aturan & Etika Warga") },
            text = { Text("• Dilarang mengunggah foto korban secara terbuka.\n• Dilarang doxxing nomor HP/plat tanpa konteks resmi; samarkan wajah dan plat.\n• Iklan/jual-beli dipisah dari feed berita.\n• Tulis hanya info yang kamu yakini akurat, tandai bila belum terkonfirmasi.") },
            confirmButton = {
                Button(onClick = {
                    vm.saveProfile(state.profile.copy(ethicsAccepted = true)); showEthics = false
                }) { Text("Saya paham & setuju") }
            })
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Buat Postingan", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Lokasi hanya perkiraan tingkat kecamatan demi privasi.", style = MaterialTheme.typography.bodySmall)
        }
        item {
            Text("Jenis", fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Categories + "Tambah Titik Fasilitas") { c ->
                    FilterChip(kind == c, { kind = c }, label = { Text(c) })
                }
            }
        }
        item { OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text(if (kind == "Tambah Titik Fasilitas") "Nama fasilitas *" else "Judul *") }) }
        item { OutlinedTextField(body, { body = it }, Modifier.fillMaxWidth().height(130.dp), label = { Text("Isi / keterangan") }) }
        item {
            Text("Kecamatan *", fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Districts) { d -> FilterChip(district == d, { district = d }, label = { Text(d) }) }
            }
        }
        if (kind == "Tambah Titik Fasilitas") {
            item {
                Text("Jenis fasilitas", fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FacilityTypes) { t -> FilterChip(facilityType == t, { facilityType = t }, label = { Text(t) }) }
                }
            }
            item { OutlinedTextField(openHours, { openHours = it }, Modifier.fillMaxWidth(), label = { Text("Jam buka") }) }
        } else {
            item {
                Text("Status laporan", fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PostStatuses) { s -> FilterChip(status == s, { status = s }, label = { Text(s) }) }
                }
            }
            item {
                OutlinedButton(onClick = { photoLauncher.launch("image/*") }) {
                    Icon(Icons.Default.PhotoCamera, null); Spacer(Modifier.width(6.dp))
                    Text("Tambah foto (${photos.size}/3)")
                }
                Text("Foto dikompresi saat sinkronisasi. Samarkan wajah & plat nomor sebelum unggah; blur otomatis belum tersedia.",
                    style = MaterialTheme.typography.bodySmall)
                if (!state.profile.dataSaver) PhotoStrip(photos.joinToString("|"))
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(disclaimer, { disclaimer = it })
                Text("Saya menyatakan info ini akurat sejauh yang saya tahu dan bukan hoaks. *")
            }
        }
        item {
            Button(
                onClick = {
                    if (kind == "Tambah Titik Fasilitas")
                        vm.createFacility(title, facilityType, district, openHours, body.ifBlank { "perlu verifikasi warga" }, done)
                    else vm.createPost(title, body, kind, district, status, photos, done)
                },
                enabled = title.isNotBlank() && disclaimer,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("Simpan & antrekan sinkronisasi") }
            if (title.isBlank() || !disclaimer)
                Text("Judul dan disclaimer wajib diisi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun NotificationsScreen(state: UiState, vm: MainViewModel) {
    LaunchedEffect(Unit) { vm.markNotificationsRead() }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Notifikasi", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("Balasan, konfirmasi, posko/kecamatan diikuti, dan status moderasi. Push FCM aktif setelah server tersambung.",
            style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.notifications, key = { it.id }) { n ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(n.title, fontWeight = FontWeight.Bold)
                        Text(n.body)
                        Text("${n.kind} • ${timeLabel(n.createdAt)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(state: UiState, vm: MainViewModel, openPost: (String) -> Unit) {
    val context = LocalContext.current
    var name by remember(state.profile.name) { mutableStateOf(state.profile.name) }
    var email by remember(state.profile.email) { mutableStateOf(state.profile.email) }
    var showDelete by remember { mutableStateOf(false) }
    val favorites = state.profile.favoriteDistricts.split(",").filter { it.isNotBlank() }
    val myPosts = state.posts.filter { it.authorId == state.userId }
    val bookmarks = state.posts.filter { it.bookmarked }
    val badge = when {
        state.profile.reputation >= 500 -> "Warga Terpercaya"
        state.profile.reputation >= 200 -> "Kontributor Aktif"
        else -> "Warga Baru"
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Profil", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                            Text(state.profile.name.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(state.profile.name, fontWeight = FontWeight.Bold)
                            Text("🏅 $badge • reputasi ${state.profile.reputation}")
                            Text("Antrean offline: ${state.pendingCount} postingan", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Masuk lokal sementara (nama/email). OTP Supabase aktif setelah backend tersambung.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nama tampil") })
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") })
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { vm.saveProfile(state.profile.copy(name = name.ifBlank { "Warga Temanggung" }, email = email)) }) { Text("Simpan profil") }
                }
            }
        }
        item {
            Text("Kecamatan favorit", fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Districts) { d ->
                    FilterChip(d in favorites, {
                        val next = if (d in favorites) favorites - d else favorites + d
                        vm.saveProfile(state.profile.copy(favoriteDistricts = next.joinToString(",")))
                    }, label = { Text(d) })
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Mode hemat data / darurat", fontWeight = FontWeight.Bold)
                            Text("Teks saja, foto tidak dimuat otomatis saat sinyal lemah.", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(state.profile.dataSaver, { vm.saveProfile(state.profile.copy(dataSaver = it)) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Tema gelap", fontWeight = FontWeight.Bold)
                            Text("Kosong = mengikuti sistem.", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(state.profile.darkTheme ?: isSystemInDarkTheme(), { vm.saveProfile(state.profile.copy(darkTheme = it)) })
                    }
                }
            }
        }
        item { Text("Bookmark (${bookmarks.size})", fontWeight = FontWeight.Bold) }
        items(bookmarks, key = { "b" + it.id }) { post -> PostCard(post, state.profile.dataSaver, { openPost(post.id) }, { vm.toggleBookmark(post) }) }
        item { Text("Riwayat laporan saya (${myPosts.size})", fontWeight = FontWeight.Bold) }
        items(myPosts, key = { "m" + it.id }) { post -> PostCard(post, state.profile.dataSaver, { openPost(post.id) }, { vm.toggleBookmark(post) }) }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Panel Moderasi (demo lokal)", fontWeight = FontWeight.Bold)
                    Text("Pending/hidden: ${state.posts.count { it.moderation == "pending" || it.moderation == "hidden" }} postingan",
                        style = MaterialTheme.typography.bodySmall)
                    state.posts.filter { it.moderation == "pending" || it.moderation == "hidden" }.take(5).forEach { post ->
                        Text("• ${post.title} (${post.moderation}, ${post.reportCount} laporan)", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { vm.moderate(post, "approved") }) { Text("Setujui") }
                            OutlinedButton(onClick = { vm.moderate(post, "rejected") }) { Text("Tolak") }
                            OutlinedButton(onClick = { vm.moderate(post, "approved", pinned = true) }) { Text("Pin") }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Suspend akun saya (uji moderasi)", Modifier.weight(1f))
                        Switch(state.profile.suspended, { vm.saveProfile(state.profile.copy(suspended = it)) })
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val text = "Ekspor data Temanggung Kita\nNama: ${state.profile.name}\nEmail: ${state.profile.email}\n" +
                        "Favorit: ${state.profile.favoriteDistricts}\nPostingan saya: ${myPosts.size}\nBookmark: ${bookmarks.size}"
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
                    }, "Ekspor data"))
                }) { Text("Export data") }
                OutlinedButton(onClick = { showDelete = true }, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text("Delete account")
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Temanggung Kita v1.0.0\nPengembang: Thoriq Ichsani — Temanggung, Jawa Tengah, Indonesia",
                style = MaterialTheme.typography.bodySmall)
        }
    }
    if (showDelete) {
        AlertDialog(onDismissRequest = { showDelete = false }, title = { Text("Hapus akun lokal?") },
            text = { Text("Postingan dan profil lokalmu akan dihapus dari perangkat ini.") },
            confirmButton = { Button(onClick = { vm.deleteAccount(); showDelete = false }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Batal") } })
    }
}
