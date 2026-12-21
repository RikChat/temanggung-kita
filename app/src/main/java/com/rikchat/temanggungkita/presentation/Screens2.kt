package com.rikchat.temanggungkita.presentation

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rikchat.temanggungkita.domain.model.*
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.rikchat.temanggungkita.notifications.NotifMode
import com.rikchat.temanggungkita.notifications.NotificationHelper

// Perkiraan koordinat kecamatan untuk peta skematik (lat, lng).
val DistrictCoords: Map<String, Pair<Double, Double>> = mapOf(
    "Temanggung" to (-7.316 to 110.172), "Parakan" to (-7.293 to 110.095),
    "Kranggan" to (-7.383 to 110.213), "Bulu" to (-7.318 to 110.108),
    "Kaloran" to (-7.383 to 110.268), "Candiroto" to (-7.218 to 110.055),
    "Ngadirejo" to (-7.258 to 110.052), "Kedu" to (-7.282 to 110.135),
    "Tembarak" to (-7.348 to 110.165), "Selopampang" to (-7.357 to 110.105),
    "Pringsurat" to (-7.398 to 110.288), "Jumo" to (-7.302 to 110.252),
    "Gemawang" to (-7.255 to 110.235), "Kandangan" to (-7.235 to 110.178),
    "Kledung" to (-7.302 to 110.028), "Bansari" to (-7.292 to 110.068),
    "Tlogomulyo" to (-7.352 to 110.128), "Tretep" to (-7.182 to 110.035),
    "Bejen" to (-7.188 to 110.098), "Wonoboyo" to (-7.205 to 110.132)
)

private fun jitter(seed: String): Pair<Float, Float> {
    val h = seed.hashCode()
    return ((h % 41) - 20) / 900f to (((h / 41) % 41) - 20) / 900f
}

// ---------- Peta & Fasilitas ----------
@Composable
fun MapScreen(viewModel: MainViewModel, state: UiState) {
    val context = LocalContext.current
    var showEvents by remember { mutableStateOf(true) }
    var showFacilities by remember { mutableStateOf(true) }
    var typeFilter by remember { mutableStateOf<String?>(null) }
    var addOpen by remember { mutableStateOf(false) }
    var selectedFacility by remember { mutableStateOf<Facility?>(null) }

    val activePosts = state.posts.filter { !isDoneStatus(it.status) }
    val facilities = state.facilities.filter { typeFilter == null || it.type == typeFilter }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LogoPin(size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Peta & Fasilitas", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Kejadian aktif dan titik fasilitas warga",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = {
                viewModel.loadFeed()
                viewModel.loadFacilities()
            }) { Icon(Icons.Outlined.Refresh, contentDescription = "Segarkan") }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterPill(
                    "Kejadian Aktif (${activePosts.size})", showEvents,
                    Icons.Outlined.WarningAmber
                ) { showEvents = !showEvents }
            }
            item {
                FilterPill(
                    "Fasilitas (${facilities.size})", showFacilities,
                    Icons.Outlined.Place
                ) { showFacilities = !showFacilities }
            }
            item {
                FilterPill("Semua Jenis", typeFilter == null) { typeFilter = null }
            }
            items(FacilityTypes) { type ->
                FilterPill(type, typeFilter == type) {
                    typeFilter = if (typeFilter == type) null else type
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        // Peta skematik Kabupaten Temanggung
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(300.dp)
                .shadow(3.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFFE7EEDF))
        ) {
            val primary = MaterialTheme.colorScheme.primary
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                fun project(lat: Double, lng: Double): Offset {
                    val x = ((lng - 109.98) / (110.34 - 109.98)).toFloat() * w
                    val y = ((-7.14 - lat) / (-7.14 - -7.44)).toFloat() * h
                    return Offset(x, y)
                }
                // Lereng gunung (Sumbing di barat, Sindoro di barat laut)
                val sumbing = Path().apply {
                    moveTo(w * 0.02f, h * 0.85f)
                    lineTo(w * 0.20f, h * 0.35f)
                    lineTo(w * 0.38f, h * 0.85f)
                    close()
                }
                drawPath(sumbing, Sage.copy(alpha = 0.45f))
                val sindoro = Path().apply {
                    moveTo(w * 0.00f, h * 0.45f)
                    lineTo(w * 0.14f, h * 0.08f)
                    lineTo(w * 0.30f, h * 0.45f)
                    close()
                }
                drawPath(sindoro, Sage.copy(alpha = 0.35f))
                drawCircle(Mustard, radius = 16f, center = Offset(w * 0.86f, h * 0.16f))
                // Jalan penghubung antar-kecamatan (skematik)
                val roadPairs = listOf(
                    "Parakan" to "Temanggung", "Temanggung" to "Kranggan",
                    "Kranggan" to "Pringsurat", "Temanggung" to "Kandangan",
                    "Kandangan" to "Gemawang", "Gemawang" to "Jumo",
                    "Jumo" to "Kaloran", "Parakan" to "Ngadirejo",
                    "Ngadirejo" to "Candiroto", "Candiroto" to "Tretep",
                    "Temanggung" to "Tembarak", "Parakan" to "Kledung",
                    "Temanggung" to "Bulu", "Wonoboyo" to "Bejen"
                )
                roadPairs.forEach { (a, b) ->
                    val ca = DistrictCoords[a]
                    val cb = DistrictCoords[b]
                    if (ca != null && cb != null) {
                        drawLine(
                            Color.White.copy(alpha = 0.9f),
                            project(ca.first, ca.second), project(cb.first, cb.second),
                            strokeWidth = 7f
                        )
                        drawLine(
                            Color(0xFFC9C2AE),
                            project(ca.first, ca.second), project(cb.first, cb.second),
                            strokeWidth = 2f
                        )
                    }
                }
                // Titik kecamatan
                DistrictCoords.forEach { (_, coord) ->
                    val p = project(coord.first, coord.second)
                    drawCircle(Color.White, radius = 7f, center = p)
                    drawCircle(primary, radius = 7f, center = p, style = Stroke(2.5f))
                }
                // Pin kejadian aktif
                if (showEvents) {
                    activePosts.forEach { post ->
                        val coord = DistrictCoords[post.kecamatan] ?: return@forEach
                        val (jx, jy) = jitter(post.id)
                        val p = project(coord.first + jy, coord.second + jx)
                        drawCircle(
                            if (post.urgent) Color(0xFFB3261E) else Mustard,
                            radius = 13f, center = p
                        )
                        drawCircle(Color.White, radius = 13f, center = p, style = Stroke(3f))
                        drawCircle(Color.White, radius = 4.5f, center = p)
                    }
                }
                // Pin fasilitas
                if (showFacilities) {
                    facilities.forEach { facility ->
                        val coord = DistrictCoords[facility.kecamatan] ?: return@forEach
                        val (jx, jy) = jitter(facility.id)
                        val p = project(coord.first + jy, coord.second + jx)
                        drawCircle(DeepGreen, radius = 11f, center = p)
                        drawCircle(Color.White, radius = 11f, center = p, style = Stroke(3f))
                        drawCircle(Cream, radius = 4f, center = p)
                    }
                }
            }
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.88f))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                LegendRow(Color(0xFFB3261E), "Darurat")
                LegendRow(Mustard, "Kejadian aktif")
                LegendRow(DeepGreen, "Fasilitas")
            }
            Text(
                "Peta skematik", fontSize = 11.sp, color = Color(0xFF5A6B5E),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Titik Fasilitas (${facilities.size})",
                fontSize = 16.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { if (viewModel.requireLogin()) addOpen = true },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("Tambah Titik", fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        when {
            state.facilitiesLoading -> Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f), Alignment.Center
            ) { CircularProgressIndicator(color = MaterialTheme.colorScheme.primary) }
            state.facilitiesError != null && state.facilities.isEmpty() -> Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                ErrorState(state.facilitiesError) { viewModel.loadFacilities() }
            }
            facilities.isEmpty() -> Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Outlined.Place, contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text("Belum ada titik fasilitas", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Bantu warga lain: tambahkan tempat ibadah, air minum gratis, toilet aksesibel, atau ruang tenang di sekitarmu.",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            else -> LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(facilities, key = { it.id }) { facility ->
                    FacilityCard(
                        facility = facility,
                        expanded = selectedFacility?.id == facility.id,
                        onToggle = {
                            selectedFacility =
                                if (selectedFacility?.id == facility.id) null else facility
                        },
                        onVerify = { ok -> viewModel.verifyFacility(facility.id, ok) },
                        onOpenMaps = {
                            val query = Uri.encode(
                                "${facility.name}, ${facility.address}, " +
                                    "${facility.kecamatan}, Temanggung"
                            )
                            val intent = Intent(
                                Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query")
                            )
                            runCatching { context.startActivity(intent) }
                                .onFailure {
                                    viewModel.showMessage(
                                        "Tidak ada aplikasi peta di perangkat ini."
                                    )
                                }
                        }
                    )
                }
            }
        }
    }
    if (addOpen) {
        AddFacilityDialog(
            busy = state.busy,
            defaultKecamatan = state.me?.kecamatan?.ifBlank { "Temanggung" } ?: "Temanggung",
            onDismiss = { addOpen = false },
            onSubmit = { name, type, kecamatan, address, hours, tags ->
                viewModel.addFacility(name, type, kecamatan, address, hours, tags) {
                    addOpen = false
                }
            }
        )
    }
}

@Composable
private fun LegendRow(color: Color, label: String) {
    Row(
        Modifier.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.5.dp, Color.White, CircleShape)
        )
        Spacer(Modifier.width(7.dp))
        Text(label, fontSize = 12.sp, color = Color(0xFF2C3A30))
    }
}

fun facilityIcon(type: String) = when (type) {
    "Tempat Ibadah" -> Icons.Outlined.Mosque
    "Air Minum Gratis" -> Icons.Outlined.WaterDrop
    "Toilet Aksesibel" -> Icons.Outlined.Accessible
    "Ruang Laktasi" -> Icons.Outlined.ChildCare
    "Rest Area" -> Icons.Outlined.Chair
    "Posko" -> Icons.Outlined.Campaign
    "Puskesmas" -> Icons.Outlined.LocalHospital
    "Ruang Tenang" -> Icons.Outlined.SelfImprovement
    else -> Icons.Outlined.Place
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FacilityCard(
    facility: Facility, expanded: Boolean,
    onToggle: () -> Unit, onVerify: (Boolean) -> Unit, onOpenMaps: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(20.dp)),
        onClick = onToggle
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        facilityIcon(facility.type), contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(facility.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        "${facility.type} • ${facility.kecamatan}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (facility.verified) {
                    LabelPill("TERVERIFIKASI", Color(0xFFD3E8D2), Color(0xFF1E5B2E))
                } else {
                    LabelPill("Belum terverifikasi", Color(0xFFFBE3C5), Color(0xFF7A4A08))
                }
            }
            if (facility.address.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Outlined.Place, contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(facility.address, fontSize = 13.sp)
                }
            }
            if (facility.hours.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Schedule, contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(facility.hours, fontSize = 13.sp)
                }
            }
            if (facility.tags.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    facility.tags.forEach { tag ->
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                tag, fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
            if (expanded) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))
                Text(
                    "Masih sesuai? (${facility.verifyOk} ya • ${facility.verifyNo} berubah)",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionPill(
                        Icons.Outlined.Check, "Masih Sesuai",
                        facility.myVerify == true, Modifier.weight(1f)
                    ) { onVerify(true) }
                    ActionPill(
                        Icons.Outlined.Close, "Sudah Berubah",
                        facility.myVerify == false, Modifier.weight(1f)
                    ) { onVerify(false) }
                    ActionPill(
                        Icons.Outlined.Directions, "Rute", false, Modifier.weight(1f)
                    ) { onOpenMaps() }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFacilityDialog(
    busy: Boolean, defaultKecamatan: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(FacilityTypes.first()) }
    var kecamatan by remember { mutableStateOf(defaultKecamatan) }
    var address by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var tagsText by remember { mutableStateOf("") }
    var typeExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Titik Fasilitas") },
        text = {
            Column(
                Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Nama tempat") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                ExposedDropdownMenuBox(
                    expanded = typeExpanded, onExpandedChange = { typeExpanded = it }
                ) {
                    OutlinedTextField(
                        value = type, onValueChange = {}, readOnly = true,
                        label = { Text("Jenis fasilitas") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        FacilityTypes.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t) },
                                leadingIcon = { Icon(facilityIcon(t), contentDescription = null) },
                                onClick = {
                                    type = t
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                DistrictDropdown(kecamatan) { kecamatan = it }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = address, onValueChange = { address = it },
                    label = { Text("Alamat / patokan") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = hours, onValueChange = { hours = it },
                    label = { Text("Jam buka (mis. 24 jam)") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = tagsText, onValueChange = { tagsText = it },
                    label = { Text("Tag, pisahkan koma") },
                    placeholder = { Text("mis. ramah kursi roda, parkir luas") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    error = when {
                        name.trim().length < 3 -> "Nama tempat minimal 3 karakter."
                        address.trim().length < 5 -> "Alamat/patokan minimal 5 karakter."
                        else -> null
                    }
                    if (error == null) {
                        onSubmit(
                            name, type, kecamatan, address, hours,
                            tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        )
                    }
                },
                shape = RoundedCornerShape(50)
            ) { Text("Tambahkan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

// ---------- Notifikasi ----------
@Composable
fun NotificationsScreen(viewModel: MainViewModel, state: UiState) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LogoPin(size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Notifikasi", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (state.unread > 0) "${state.unread} belum dibaca"
                    else "Semua sudah dibaca",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.loggedIn && state.unread > 0) {
                TextButton(onClick = { viewModel.markAllRead() }) {
                    Icon(
                        Icons.Outlined.DoneAll, contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("Tandai Dibaca")
                }
            }
        }
        when {
            !state.loggedIn -> GuestPrompt(
                title = "Masuk untuk melihat notifikasi",
                body = "Notifikasi komentar, konfirmasi, dan kabar darurat di kecamatan favoritmu akan muncul di sini.",
                viewModel = viewModel
            )
            state.notifLoading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            state.notifications.isEmpty() -> Column(
                Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Outlined.NotificationsNone, contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Text("Belum ada notifikasi", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Kabar baru tentang postingan dan komentarmu akan muncul di sini.",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = { viewModel.loadNotifications() },
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null,
                        modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Segarkan")
                }
            }
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.notifications, key = { it.id }) { notif ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (notif.read)
                                MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(18.dp)),
                        onClick = {
                            notif.postId?.let { viewModel.openDetail(it) }
                        }
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Box(
                                Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    when {
                                        notif.kind.contains("comment", true) ||
                                            notif.kind.contains("komentar", true) ->
                                            Icons.Outlined.Forum
                                        notif.kind.contains("confirm", true) ||
                                            notif.kind.contains("konfirmasi", true) ->
                                            Icons.Outlined.CheckCircle
                                        notif.kind.contains("urgent", true) ||
                                            notif.kind.contains("darurat", true) ->
                                            Icons.Outlined.WarningAmber
                                        else -> Icons.Outlined.Notifications
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    notif.title, fontWeight = FontWeight.Bold, fontSize = 15.sp
                                )
                                if (notif.body.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(notif.body, fontSize = 13.sp, lineHeight = 18.sp)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    relativeTime(notif.created), fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!notif.read) {
                                Box(
                                    Modifier
                                        .padding(top = 6.dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GuestPrompt(title: String, body: String, viewModel: MainViewModel, fill: Boolean = true) {
    Column(
        Modifier
            .then(if (fill) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LogoPin(size = 72.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            title, fontWeight = FontWeight.Bold, fontSize = 18.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            body, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { viewModel.openAuth() },
            shape = RoundedCornerShape(50),
            modifier = Modifier.height(50.dp)
        ) {
            Icon(Icons.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Masuk / Daftar", fontWeight = FontWeight.Bold)
        }
    }
}


/** Pengaturan notifikasi Android di Profil (juga untuk tamu). */
@Composable
fun NotificationSettingsCard(viewModel: MainViewModel, state: UiState) {
    val context = LocalContext.current
    var permissionGranted by remember {
        mutableStateOf(NotificationHelper.permissionGranted(context))
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        if (granted) viewModel.setNotifEnabled(true)
    }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().shadow(3.dp, RoundedCornerShape(20.dp))
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.Notifications, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Notifikasi HP", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Kabar warga, komentar, konfirmasi, pengumuman. " +
                            "Diperiksa berkala, bisa terlambat beberapa menit.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.notifEnabled,
                    onCheckedChange = { on ->
                        if (on && !permissionGranted && Build.VERSION.SDK_INT >= 33) {
                            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.setNotifEnabled(on)
                        }
                    }
                )
            }
            if (state.notifEnabled) {
                Row(
                    Modifier.padding(start = 52.dp, end = 16.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterPill("Semua", state.notifMode == NotifMode.SEMUA) {
                        viewModel.setNotifMode(NotifMode.SEMUA)
                    }
                    FilterPill("Postingan baru saja", state.notifMode == NotifMode.POSTINGAN_SAJA) {
                        viewModel.setNotifMode(NotifMode.POSTINGAN_SAJA)
                    }
                }
                if (!permissionGranted) {
                    Text(
                        "Izin notifikasi belum diberikan. Nyalakan sakelar di atas " +
                            "atau izinkan lewat pengaturan HP.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 52.dp, end = 16.dp, bottom = 6.dp)
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (!permissionGranted && Build.VERSION.SDK_INT >= 33) {
                            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.testNotification()
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.padding(start = 52.dp, end = 16.dp, bottom = 10.dp)
                ) {
                    Icon(
                        Icons.Outlined.NotificationsActive, contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Tes Notifikasi", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ---------- Profil ----------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(viewModel: MainViewModel, state: UiState) {
    val context = LocalContext.current
    var editOpen by remember { mutableStateOf(false) }
    var passwordOpen by remember { mutableStateOf(false) }
    var deleteOpen by remember { mutableStateOf(false) }
    var logoutOpen by remember { mutableStateOf(false) }
    var section by remember { mutableStateOf("mine") } // mine | bookmark

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LogoPin(size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                "Profil", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            if (state.loggedIn) {
                IconButton(onClick = { viewModel.loadProfileExtras() }) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Segarkan profil")
                }
            }
        }
        if (!state.loggedIn) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            ) {
                GuestPrompt(
                    title = "Kamu sedang melihat sebagai tamu",
                    body = "Masuk untuk posting kabar, berkomentar, menyimpan bookmark, dan mengumpulkan poin warga.",
                    viewModel = viewModel,
                    fill = false
                )
                Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    NotificationSettingsCard(viewModel, state)
                }
                Spacer(Modifier.height(24.dp))
            }
            return@Column
        }
        val me = state.me!!
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(22.dp))
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(Cream),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    me.name.ifBlank { me.username }.firstOrNull()
                                        ?.uppercase() ?: "W",
                                    fontSize = 28.sp, fontWeight = FontWeight.ExtraBold,
                                    color = DeepGreen
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        me.name.ifBlank { me.username },
                                        fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    if (me.isAdmin) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Filled.Verified, contentDescription = "Admin",
                                            tint = Mustard, modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    "@${me.username} • ${me.kecamatan}",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                                if (me.email.isNotBlank()) {
                                    Text(
                                        me.email, fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                            .copy(alpha = 0.75f)
                                    )
                                }
                            }
                        }
                        if (me.bio.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                me.bio, fontSize = 14.sp, lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LabelPill(
                                me.badge.ifBlank { "Warga Temanggung" }.uppercase(),
                                Mustard, Color(0xFF4A3703)
                            )
                            LabelPill(
                                "${me.points} POIN",
                                Cream, DeepGreen
                            )
                            if (me.isAdmin) {
                                LabelPill("ADMIN", Color(0xFFF9DEDC), Color(0xFF8C1D18))
                            }
                        }
                        if (me.favKecamatan.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Kecamatan favorit", fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                me.favKecamatan.forEach { fav ->
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.White.copy(alpha = 0.18f))
                                            .clickable {
                                                viewModel.setTab(Tab.BERANDA)
                                                viewModel.setKecamatan(fav)
                                            }
                                            .padding(horizontal = 11.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            fav, fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (state.queued.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.CloudUpload, contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Antrean offline (${state.queued.size})",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { viewModel.flushQueue() }) {
                                    Text("Kirim Sekarang")
                                }
                            }
                            state.queued.forEach { item ->
                                Row(
                                    Modifier.padding(top = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "• ${item.title}", fontSize = 13.sp,
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    IconButton(
                                        onClick = { viewModel.deleteQueued(item.id) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Hapus antrean",
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp)
                ) {
                    listOf(
                        "mine" to "Postingan Saya (${state.myPosts.size})",
                        "bookmark" to "Bookmark (${state.bookmarkedPosts.size})"
                    ).forEach { (key, label) ->
                        val selected = section == key
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                                .clickable { section = key }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            val shown = if (section == "mine") state.myPosts else state.bookmarkedPosts
            if (state.profileLoading && shown.isEmpty()) {
                item {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(28.dp), Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else if (shown.isEmpty()) {
                item {
                    Text(
                        if (section == "mine")
                            "Belum ada postingan. Bagikan kabar pertamamu lewat tombol Posting."
                        else
                            "Belum ada bookmark. Ketuk ikon bookmark pada postingan untuk menyimpannya.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp, horizontal = 16.dp)
                    )
                }
            } else {
                items(shown, key = { it.id }) { post ->
                    PostCard(post, state, viewModel)
                }
            }
            item { NotificationSettingsCard(viewModel, state) }
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(3.dp, RoundedCornerShape(20.dp))
                ) {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        ProfileMenuItem(
                            Icons.Outlined.Edit, "Ubah Profil",
                            "Nama, kecamatan, bio, favorit"
                        ) { editOpen = true }
                        ProfileMenuItem(
                            Icons.Outlined.Lock, "Ganti Kata Sandi", null
                        ) { passwordOpen = true }
                        if (me.isAdmin) {
                            ProfileMenuItem(
                                Icons.Outlined.AdminPanelSettings, "Panel Moderasi Admin",
                                "Setujui, sematkan, sembunyikan, kelola pengguna"
                            ) { viewModel.openAdmin() }
                        }
                        ProfileMenuItem(
                            Icons.Outlined.IosShare, "Export Data Saya (JSON)",
                            "Profil, postingan, dan bookmark"
                        ) {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "Data Temanggung Kita")
                                putExtra(Intent.EXTRA_TEXT, viewModel.exportJson())
                            }
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(intent, "Export data saya")
                                )
                            }
                        }
                        HorizontalDivider(
                            Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.DataSaverOn, contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Mode Hemat Data", fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Foto tidak dimuat otomatis",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.dataSaver,
                                onCheckedChange = { viewModel.setDataSaver(it) }
                            )
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.DarkMode, contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Tema Gelap", fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold)
                                Text(
                                    when (state.darkTheme) {
                                        null -> "Mengikuti perangkat"
                                        true -> "Selalu gelap"
                                        false -> "Selalu terang"
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            Modifier.padding(start = 52.dp, end = 16.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterPill("Sistem", state.darkTheme == null) {
                                viewModel.setDarkTheme(null)
                            }
                            FilterPill("Terang", state.darkTheme == false) {
                                viewModel.setDarkTheme(false)
                            }
                            FilterPill("Gelap", state.darkTheme == true) {
                                viewModel.setDarkTheme(true)
                            }
                        }
                        HorizontalDivider(
                            Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        ProfileMenuItem(
                            Icons.AutoMirrored.Filled.Logout, "Keluar", null
                        ) { logoutOpen = true }
                        ProfileMenuItem(
                            Icons.Outlined.DeleteForever, "Hapus Akun",
                            "Permanen, tidak bisa dibatalkan",
                            danger = true
                        ) { deleteOpen = true }
                    }
                }
            }
            item {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LogoPin(size = 40.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Temanggung Kita v1.2.0", fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                    Text(
                        "Pengembang: Thoriq Ichsani — Temanggung, Jawa Tengah, Indonesia",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }

    if (editOpen && state.me != null) {
        EditProfileDialog(
            me = state.me, busy = state.busy,
            onDismiss = { editOpen = false },
            onSubmit = { name, kecamatan, bio, fav ->
                viewModel.updateProfile(name, kecamatan, bio, fav)
                editOpen = false
            }
        )
    }
    if (passwordOpen) {
        ChangePasswordDialog(
            busy = state.busy,
            onDismiss = { passwordOpen = false },
            onSubmit = { old, new ->
                viewModel.changePassword(old, new) { passwordOpen = false }
            }
        )
    }
    if (logoutOpen) {
        ConfirmDialog(
            title = "Keluar dari akun?",
            body = "Kamu tetap bisa membaca kabar sebagai tamu.",
            confirmLabel = "Keluar",
            onDismiss = { logoutOpen = false },
            onConfirm = {
                logoutOpen = false
                viewModel.logout()
            }
        )
    }
    if (deleteOpen) {
        DeleteAccountDialog(
            busy = state.busy,
            onDismiss = { deleteOpen = false },
            onSubmit = { password ->
                deleteOpen = false
                viewModel.deleteAccount(password)
            }
        )
    }
}

@Composable
fun ProfileMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String, subtitle: String?, danger: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon, contentDescription = null,
            tint = if (danger) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                color = if (danger) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    subtitle, fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            Icons.Outlined.ChevronRight, contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileDialog(
    me: Me, busy: Boolean, onDismiss: () -> Unit,
    onSubmit: (String, String, String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf(me.name) }
    var kecamatan by remember { mutableStateOf(me.kecamatan.ifBlank { "Temanggung" }) }
    var bio by remember { mutableStateOf(me.bio) }
    var fav by remember { mutableStateOf(me.favKecamatan.toSet()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah Profil") },
        text = {
            Column(
                Modifier
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Nama") }, singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                DistrictDropdown(kecamatan) { kecamatan = it }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = bio, onValueChange = { bio = it },
                    label = { Text("Bio") },
                    placeholder = { Text("Ceritakan sedikit tentang dirimu") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                Text("Kecamatan favorit", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Districts.forEach { district ->
                        FilterPill(district, district in fav) {
                            fav = if (district in fav) fav - district else fav + district
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && name.isNotBlank(),
                onClick = { onSubmit(name, kecamatan, bio, fav.toList()) },
                shape = RoundedCornerShape(50)
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun ChangePasswordDialog(
    busy: Boolean, onDismiss: () -> Unit, onSubmit: (String, String) -> Unit
) {
    var old by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ganti Kata Sandi") },
        text = {
            Column {
                PasswordField(old, { old = it }, "Kata sandi lama")
                Spacer(Modifier.height(10.dp))
                PasswordField(new, { new = it }, "Kata sandi baru")
                Spacer(Modifier.height(10.dp))
                PasswordField(confirm, { confirm = it }, "Ulangi kata sandi baru")
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    error = when {
                        old.isBlank() -> "Isi kata sandi lama."
                        new.length < 6 -> "Kata sandi baru minimal 6 karakter."
                        new != confirm -> "Ulangi kata sandi tidak sama."
                        else -> null
                    }
                    if (error == null) onSubmit(old, new)
                },
                shape = RoundedCornerShape(50)
            ) { Text("Ganti") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun PasswordField(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun DeleteAccountDialog(
    busy: Boolean, onDismiss: () -> Unit, onSubmit: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Outlined.DeleteForever, contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(34.dp)
            )
        },
        title = { Text("Hapus akun permanen?") },
        text = {
            Column {
                Text(
                    "Akun, postingan, dan komentarmu akan dihapus dan tidak bisa dikembalikan. " +
                        "Masukkan kata sandi untuk konfirmasi.",
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(12.dp))
                PasswordField(password, { password = it }, "Kata sandi")
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && password.isNotBlank(),
                onClick = { onSubmit(password) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                shape = RoundedCornerShape(50)
            ) { Text("Hapus Akun") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

// ---------- Panel admin ----------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(viewModel: MainViewModel, state: UiState) {
    var tab by remember { mutableStateOf("posts") }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.closeAdmin() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Icon(
                Icons.Outlined.AdminPanelSettings, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Panel Moderasi", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { viewModel.loadAdmin() }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Segarkan")
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp)
        ) {
            listOf(
                "posts" to "Postingan (${state.adminPosts.size})",
                "users" to "Pengguna (${state.adminUsers.size})",
                "facilities" to "Fasilitas (${state.adminFacilities.size})"
            ).forEach { (key, label) ->
                val selected = tab == key
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else Color.Transparent
                        )
                        .clickable { tab = key }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (state.adminLoading) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@Column
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                "posts" -> {
                    if (state.adminPosts.isEmpty()) {
                        item { AdminEmpty("Belum ada postingan untuk dimoderasi.") }
                    }
                    items(state.adminPosts, key = { it.id }) { post ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val (bg, fg) = categoryColors(post.category, post.urgent)
                                    LabelPill(
                                        "${post.category.uppercase()} • ${post.kecamatan.uppercase()}",
                                        bg, fg
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    val sLabel = statusLabel(post.status)
                                    val (sBg, sFg) = statusColors(sLabel)
                                    LabelPill(sLabel, sBg, sFg)
                                    if (post.hidden) {
                                        Spacer(Modifier.width(6.dp))
                                        LabelPill(
                                            "DISEMBUNYIKAN",
                                            Color(0xFFE3E0D8), Color(0xFF5A574C)
                                        )
                                    }
                                    if (post.pinned) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Filled.PushPin, contentDescription = "Disematkan",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(post.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    "@${post.authorUsername} • ${relativeTime(post.created)}" +
                                        if (post.reports > 0) " • ${post.reports} laporan" else "",
                                    fontSize = 12.sp,
                                    color = if (post.reports > 0)
                                        MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (post.body.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        post.body, fontSize = 13.sp, maxLines = 2,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ActionPill(Icons.Outlined.Check, "Setujui", false) {
                                        viewModel.adminAction("approve", postId = post.id)
                                    }
                                    ActionPill(Icons.Outlined.VisibilityOff, "Sembunyikan", false) {
                                        viewModel.adminAction("reject", postId = post.id)
                                    }
                                    ActionPill(
                                        Icons.Outlined.PushPin,
                                        if (post.pinned) "Lepas Sematan" else "Sematkan",
                                        post.pinned
                                    ) {
                                        viewModel.adminAction(
                                            if (post.pinned) "unpin" else "pin",
                                            postId = post.id
                                        )
                                    }
                                    ActionPill(Icons.Outlined.Verified, "Verifikasi", false) {
                                        viewModel.adminAction("verifyPost", postId = post.id)
                                    }
                                    ActionPill(Icons.Outlined.OpenInNew, "Lihat", false) {
                                        viewModel.closeAdmin()
                                        viewModel.openDetail(post.id)
                                    }
                                }
                            }
                        }
                    }
                }
                "users" -> {
                    if (state.adminUsers.isEmpty()) {
                        item { AdminEmpty("Belum ada data pengguna.") }
                    }
                    items(state.adminUsers, key = { it.id }) { user ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AvatarCircle(user.name.ifBlank { user.username })
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            user.name.ifBlank { user.username },
                                            fontWeight = FontWeight.Bold, fontSize = 15.sp
                                        )
                                        if (user.isAdmin) {
                                            Spacer(Modifier.width(6.dp))
                                            LabelPill(
                                                "ADMIN",
                                                Color(0xFFF9DEDC), Color(0xFF8C1D18)
                                            )
                                        }
                                        if (user.suspended) {
                                            Spacer(Modifier.width(6.dp))
                                            LabelPill(
                                                "DITANGGUHKAN",
                                                Color(0xFFE3E0D8), Color(0xFF5A574C)
                                            )
                                        }
                                    }
                                    Text(
                                        "@${user.username} • ${user.kecamatan} • ${user.points} poin",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (user.email.isNotBlank()) {
                                        Text(
                                            user.email, fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (!user.isAdmin) {
                                    ActionPill(
                                        if (user.suspended) Icons.Outlined.LockOpen
                                        else Icons.Outlined.Block,
                                        if (user.suspended) "Aktifkan" else "Tangguhkan",
                                        user.suspended
                                    ) {
                                        viewModel.adminAction(
                                            if (user.suspended) "unsuspend" else "suspend",
                                            userId = user.id
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (state.adminFacilities.isEmpty()) {
                        item { AdminEmpty("Belum ada titik fasilitas.") }
                    }
                    items(state.adminFacilities, key = { it.id }) { facility ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        facilityIcon(facility.type), contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            facility.name, fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            "${facility.type} • ${facility.kecamatan}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (facility.verified) {
                                        LabelPill(
                                            "TERVERIFIKASI",
                                            Color(0xFFD3E8D2), Color(0xFF1E5B2E)
                                        )
                                    } else {
                                        LabelPill(
                                            "Belum terverifikasi",
                                            Color(0xFFFBE3C5), Color(0xFF7A4A08)
                                        )
                                    }
                                }
                                if (facility.address.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(facility.address, fontSize = 13.sp)
                                }
                                Text(
                                    "${facility.verifyOk} warga bilang masih sesuai • " +
                                        "${facility.verifyNo} bilang berubah",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!facility.verified) {
                                    Spacer(Modifier.height(10.dp))
                                    ActionPill(Icons.Outlined.Verified, "Verifikasi", false) {
                                        viewModel.adminAction(
                                            "verifyFacilityAdmin",
                                            facilityId = facility.id
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminEmpty(text: String) {
    Text(
        text, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 16.dp)
    )
}
