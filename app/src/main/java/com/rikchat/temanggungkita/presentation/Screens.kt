package com.rikchat.temanggungkita.presentation

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rikchat.temanggungkita.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

// ---------- Layar masuk / daftar ----------
@Composable
fun AuthScreen(viewModel: MainViewModel, state: UiState) {
    var mode by remember { mutableStateOf("login") } // login | register
    var identifier by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var kecamatan by remember { mutableStateOf(state.me?.kecamatan?.ifBlank { "Temanggung" } ?: "Temanggung") }
    var showPassword by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (state.guest || state.loggedIn) {
            Row(Modifier.fillMaxWidth()) {
                IconButton(onClick = { viewModel.closeAuth() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .size(104.dp)
                .shadow(6.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(CreamSurface),
            contentAlignment = Alignment.Center
        ) { LogoPin(size = 76.dp) }
        Spacer(Modifier.height(18.dp))
        Text("Temanggung Kita", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Kabar kejadian, info warga, dan fasilitas\nse-Kabupaten Temanggung, dari warga untuk warga.",
            fontSize = 14.sp, lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(26.dp))
        // Tab Masuk | Daftar
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp)
        ) {
            listOf("login" to "Masuk", "register" to "Daftar").forEach { (key, label) ->
                val selected = mode == key
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                        .clickable { mode = key; localError = null }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label, fontWeight = FontWeight.Bold,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        if (mode == "register") {
            AuthField(username, { username = it }, "Username", Icons.Outlined.AlternateEmail)
            Spacer(Modifier.height(12.dp))
            AuthField(name, { name = it }, "Nama lengkap", Icons.Outlined.Person)
            Spacer(Modifier.height(12.dp))
            AuthField(
                email, { email = it }, "Email", Icons.Outlined.Email,
                keyboardType = KeyboardType.Email
            )
            Spacer(Modifier.height(12.dp))
            DistrictDropdown(kecamatan) { kecamatan = it }
            Spacer(Modifier.height(12.dp))
        } else {
            AuthField(identifier, { identifier = it }, "Username atau email", Icons.Outlined.Person)
            Spacer(Modifier.height(12.dp))
        }
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Kata sandi") },
            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        if (showPassword) Icons.Outlined.VisibilityOff
                        else Icons.Outlined.Visibility,
                        contentDescription = if (showPassword) "Sembunyikan" else "Lihat"
                    )
                }
            },
            visualTransformation = if (showPassword) VisualTransformation.None
            else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (localError != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                localError!!, color = MaterialTheme.colorScheme.error, fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                localError = when {
                    mode == "login" && identifier.isBlank() -> "Isi username atau email dulu ya."
                    mode == "register" && username.isBlank() -> "Username wajib diisi."
                    mode == "register" && name.isBlank() -> "Nama wajib diisi."
                    mode == "register" && !email.contains("@") -> "Email sepertinya belum benar."
                    password.length < 6 -> "Kata sandi minimal 6 karakter."
                    else -> null
                }
                if (localError == null) {
                    if (mode == "login") viewModel.login(identifier, password)
                    else viewModel.register(username, name, email, password, kecamatan)
                }
            },
            enabled = !state.busy,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            if (state.busy) {
                CircularProgressIndicator(
                    Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.5.dp
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                if (mode == "login") "Masuk" else "Buat Akun",
                fontSize = 16.sp, fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { viewModel.continueAsGuest() },
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Lihat sebagai Tamu")
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Tamu bisa membaca semua kabar. Untuk posting, komentar, dan konfirmasi, masuk dengan akun ya.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        Text(
            "Pengembang: Thoriq Ichsani — Temanggung, Jawa Tengah, Indonesia",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun AuthField(
    value: String, onChange: (String) -> Unit, label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DistrictDropdown(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text("Kecamatan domisili") },
            leadingIcon = { Icon(Icons.Outlined.Place, contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Districts.sorted().forEach { district ->
                DropdownMenuItem(
                    text = { Text(district) },
                    onClick = {
                        onSelect(district)
                        expanded = false
                    }
                )
            }
        }
    }
}

// ---------- Detail postingan + komentar berjenjang ----------
@Composable
fun DetailScreen(viewModel: MainViewModel, state: UiState) {
    val post = state.detailPost
    var commentText by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<Comment?>(null) }
    var reportOpen by remember { mutableStateOf(false) }
    var deleteOpen by remember { mutableStateOf(false) }
    val isMine = post != null && state.me != null &&
        (post.authorId == state.me.id || post.authorUsername == state.me.username)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.closeDetail() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
                Text(
                    "Detail Postingan", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (post != null) {
                    IconButton(onClick = { viewModel.toggleBookmark(post.id) }) {
                        Icon(
                            if (post.bookmarked) Icons.Filled.Bookmark
                            else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (post.bookmarked) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = {
                        if (viewModel.requireLogin()) reportOpen = true
                    }) {
                        Icon(Icons.Outlined.Flag, contentDescription = "Laporkan")
                    }
                    if (isMine) {
                        IconButton(onClick = { deleteOpen = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Hapus postingan")
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (post != null) {
                Column(
                    Modifier
                        .background(MaterialTheme.colorScheme.background)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    if (replyTo != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.AutoMirrored.Filled.Reply, contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Membalas ${replyTo!!.authorName.ifBlank { replyTo!!.authorUsername }}",
                                fontSize = 13.sp, color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { replyTo = null },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Batal membalas")
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = commentText,
                            onValueChange = { commentText = it },
                            placeholder = {
                                Text(
                                    if (state.loggedIn) "Tulis komentar…"
                                    else "Masuk untuk berkomentar"
                                )
                            },
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f),
                            maxLines = 4
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    if (commentText.isNotBlank() && !state.busy)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable(enabled = commentText.isNotBlank() && !state.busy) {
                                    if (viewModel.requireLogin()) {
                                        viewModel.addComment(
                                            post.id, replyTo?.id, commentText
                                        ) {
                                            commentText = ""
                                            replyTo = null
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.busy) {
                                CircularProgressIndicator(
                                    Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Kirim komentar",
                                    tint = if (commentText.isNotBlank())
                                        MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when {
                post == null && state.detailLoading -> Box(
                    Modifier.fillMaxSize(), Alignment.Center
                ) { CircularProgressIndicator(color = MaterialTheme.colorScheme.primary) }
                post == null -> ErrorState(
                    message = state.feedError ?: "Postingan tidak ditemukan.",
                    onRetry = { state.detailId?.let { viewModel.openDetail(it) } }
                )
                else -> {
                    val ordered = remember(state.detailComments) {
                        orderComments(state.detailComments)
                    }
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.shadow(3.dp, RoundedCornerShape(20.dp))
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    val (bg, fg) = categoryColors(post.category, post.urgent)
                                    LabelPill(
                                        buildString {
                                            if (post.urgent) append("DARURAT")
                                            else append(post.category.ifBlank { "INFO" }.uppercase())
                                            if (post.kecamatan.isNotBlank())
                                                append(" • ${post.kecamatan.uppercase()}")
                                            val time = relativeTime(post.created)
                                            if (time.isNotBlank()) append(" • $time")
                                        }, bg, fg
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (post.urgent) {
                                            Icon(
                                                Icons.Filled.Warning, contentDescription = null,
                                                tint = Color(0xFFB3261E),
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Text(
                                            post.title, fontSize = 21.sp,
                                            fontWeight = FontWeight.Bold, lineHeight = 27.sp
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AvatarCircle(
                                            post.authorName.ifBlank { post.authorUsername }
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                post.authorName.ifBlank { post.authorUsername },
                                                fontWeight = FontWeight.Bold, fontSize = 14.sp
                                            )
                                            Text(
                                                "@${post.authorUsername} • ${post.kecamatan}",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (!post.photoUrl.isNullOrBlank()) {
                                        Spacer(Modifier.height(12.dp))
                                        RemotePhoto(
                                            url = post.photoUrl,
                                            dataSaver = state.dataSaver,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(240.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    val sLabel = statusLabel(post.status)
                                    val (sBg, sFg) = statusColors(sLabel)
                                    LabelPill(sLabel, sBg, sFg)
                                    if (post.body.isNotBlank()) {
                                        Spacer(Modifier.height(10.dp))
                                        Text(post.body, fontSize = 15.sp, lineHeight = 22.sp)
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    Text(
                                        "Bantu konfirmasi kondisi terkini:",
                                        fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ActionPill(
                                            Icons.Outlined.ThumbUp,
                                            "Masih Terjadi (${post.confirmStill})",
                                            post.myConfirm == "still",
                                            Modifier.weight(1f)
                                        ) { viewModel.confirm(post.id, "still") }
                                        ActionPill(
                                            Icons.Outlined.Check,
                                            "Sudah Beres (${post.confirmDone})",
                                            post.myConfirm == "done",
                                            Modifier.weight(1f)
                                        ) { viewModel.confirm(post.id, "done") }
                                    }
                                }
                            }
                        }
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Comment, contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Komentar (${state.detailComments.size})",
                                    fontSize = 17.sp, fontWeight = FontWeight.Bold
                                )
                                if (state.detailLoading) {
                                    Spacer(Modifier.width(10.dp))
                                    CircularProgressIndicator(
                                        Modifier.size(16.dp), strokeWidth = 2.dp
                                    )
                                }
                            }
                        }
                        if (ordered.isEmpty() && !state.detailLoading) {
                            item {
                                Text(
                                    "Belum ada komentar. Jadilah yang pertama menanggapi.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        }
                        items(ordered, key = { it.id }) { comment ->
                            CommentRow(
                                comment = comment,
                                onUpvote = { viewModel.upvoteComment(comment.id) },
                                onReply = {
                                    if (comment.depth >= 2) {
                                        viewModel.showMessage(
                                            "Balasan maksimal 3 tingkat. Balas komentar induknya ya."
                                        )
                                    } else if (viewModel.requireLogin()) {
                                        replyTo = comment
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    if (reportOpen && post != null) {
        ReportDialog(
            onDismiss = { reportOpen = false },
            onReport = { reason ->
                reportOpen = false
                viewModel.report(post.id, reason)
            }
        )
    }
    if (deleteOpen && post != null) {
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

/** Urutkan komentar berjenjang: induk lalu balasannya (maks 3 tingkat). */
fun orderComments(comments: List<Comment>): List<Comment> {
    val byParent = comments.groupBy { it.parentId }
    val result = mutableListOf<Comment>()
    fun walk(parentId: String?, depth: Int) {
        val children = byParent[parentId].orEmpty()
            .sortedBy { it.created }
        for (child in children) {
            result.add(child.copy(depth = depth.coerceAtMost(2)))
            if (depth < 2) walk(child.id, depth + 1)
            else {
                // Tingkat lebih dalam diratakan di tingkat 3.
                fun flatten(id: String) {
                    byParent[id].orEmpty().sortedBy { it.created }.forEach {
                        result.add(it.copy(depth = 2))
                        flatten(it.id)
                    }
                }
                flatten(child.id)
            }
        }
    }
    walk(null, 0)
    // Komentar yatim (induk tidak ada di daftar) tetap ditampilkan.
    val seen = result.map { it.id }.toSet()
    result.addAll(comments.filter { it.id !in seen }.map { it.copy(depth = 0) })
    return result
}

@Composable
fun AvatarCircle(name: String, size: androidx.compose.ui.unit.Dp = 38.dp) {
    val initial = name.trim().firstOrNull()?.uppercase() ?: "W"
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initial, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontSize = (size.value * 0.42f).sp
        )
    }
}

@Composable
fun CommentRow(comment: Comment, onUpvote: () -> Unit, onReply: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = (comment.depth * 28).dp)
    ) {
        AvatarCircle(
            comment.authorName.ifBlank { comment.authorUsername },
            size = if (comment.depth == 0) 38.dp else 32.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            comment.authorName.ifBlank { comment.authorUsername },
                            fontWeight = FontWeight.Bold, fontSize = 14.sp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "@${comment.authorUsername} • ${relativeTime(comment.created)}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(comment.body, fontSize = 14.sp, lineHeight = 20.sp)
                }
            }
            Row(
                Modifier.padding(start = 6.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onUpvote)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (comment.myUpvote) Icons.Filled.ThumbUp
                        else Icons.Outlined.ThumbUp,
                        contentDescription = "Dukung komentar",
                        modifier = Modifier.size(16.dp),
                        tint = if (comment.myUpvote) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        comment.upvotes.toString(), fontSize = 13.sp,
                        color = if (comment.myUpvote) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (comment.myUpvote) FontWeight.Bold
                        else FontWeight.Normal
                    )
                }
                if (comment.depth < 2) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onReply)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Reply, contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Balas", fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ---------- Buat postingan ----------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePostScreen(viewModel: MainViewModel, state: UiState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Kejadian") }
    var kecamatan by remember {
        mutableStateOf(state.me?.kecamatan?.ifBlank { "Temanggung" } ?: "Temanggung")
    }
    var urgent by remember { mutableStateOf(false) }
    var photoBase64 by remember { mutableStateOf<String?>(null) }
    var photoPreview by remember { mutableStateOf<Bitmap?>(null) }
    var photoBusy by remember { mutableStateOf(false) }
    var ethicsOpen by remember { mutableStateOf(!state.ethicsAccepted) }
    var localError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            photoBusy = true
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    compressPhoto(context, uri)
                }
                photoBusy = false
                if (result != null) {
                    photoBase64 = result.first
                    photoPreview = result.second
                } else {
                    viewModel.showMessage("Foto gagal diproses. Coba foto lain ya.")
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.closeCreate() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
                Text("Buat Postingan", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text("Kategori", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Categories.forEach { cat ->
                    FilterPill(cat, category == cat, categoryIcon(cat)) { category = cat }
                }
            }
            Spacer(Modifier.height(16.dp))
            DistrictDropdown(kecamatan) { kecamatan = it }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Judul") },
                placeholder = { Text("Mis. Pohon tumbang di jalur Bulu – Parakan") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Isi kabar") },
                placeholder = {
                    Text("Ceritakan kejadiannya: di mana persisnya, kondisi terkini, dan yang perlu diwaspadai warga.")
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 130.dp)
            )
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (urgent) Color(0xFFF9DEDC)
                        else MaterialTheme.colorScheme.surface
                    )
                    .border(
                        1.dp,
                        if (urgent) Color(0xFFB3261E) else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.WarningAmber, contentDescription = null,
                    tint = if (urgent) Color(0xFFB3261E)
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Darurat", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        "Untuk kejadian yang butuh perhatian segera (kecelakaan, bencana, jalan tertutup).",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = urgent, onCheckedChange = { urgent = it })
            }
            Spacer(Modifier.height(14.dp))
            if (photoPreview != null) {
                Box {
                    Image(
                        bitmap = photoPreview!!.asImageBitmap(),
                        contentDescription = "Foto terpilih",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    IconButton(
                        onClick = {
                            photoPreview = null
                            photoBase64 = null
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                    ) {
                        Icon(
                            Icons.Filled.Close, contentDescription = "Hapus foto",
                            tint = Color.White
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.CheckCircle, contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Foto terkompresi, siap kirim (${(photoBase64?.length ?: 0) / 1024} KB).",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                OutlinedButton(
                    onClick = { picker.launch("image/*") },
                    enabled = !photoBusy,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                ) {
                    if (photoBusy) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Mengompresi foto…")
                    } else {
                        Icon(Icons.Outlined.AddAPhoto, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text("Tambah Foto (opsional)")
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Outlined.PrivacyTip, contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.tertiary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Jaga privasi: hindari memotret wajah korban/orang lain dan plat nomor kendaraan secara jelas. " +
                        "Pastikan kabar yang dibagikan benar dan bukan hoaks.",
                    fontSize = 12.sp, lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (localError != null) {
                Spacer(Modifier.height(10.dp))
                Text(localError!!, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    localError = when {
                        title.trim().length < 5 -> "Judul minimal 5 karakter ya."
                        body.trim().length < 10 -> "Isi kabar minimal 10 karakter ya."
                        else -> null
                    }
                    if (localError == null) {
                        viewModel.createPost(title, body, category, kecamatan, urgent, photoBase64)
                    }
                },
                enabled = !state.busy && !photoBusy,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                if (state.busy) {
                    CircularProgressIndicator(
                        Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.5.dp
                    )
                    Spacer(Modifier.width(10.dp))
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null,
                        modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text("Kirim Postingan", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Sedang offline? Postingan otomatis masuk antrean dan terkirim saat koneksi kembali.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(28.dp))
        }
    }

    if (ethicsOpen) {
        AlertDialog(
            onDismissRequest = { },
            icon = {
                Icon(
                    Icons.Outlined.Handshake, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            },
            title = { Text("Etika Berbagi Kabar") },
            text = {
                Column {
                    listOf(
                        "Bagikan hanya kabar yang kamu yakini benar — jangan menyebar hoaks.",
                        "Jangan unggah foto wajah korban, anak, atau plat nomor secara jelas.",
                        "Tulis lokasi dan waktu sejelas mungkin agar warga bisa memverifikasi.",
                        "Hindari SARA, provokasi, iklan, dan menyebar data pribadi orang lain.",
                        "Postingan yang melanggar dapat dilaporkan dan dihapus moderator."
                    ).forEach { rule ->
                        Row(Modifier.padding(vertical = 4.dp)) {
                            Icon(
                                Icons.Outlined.CheckCircle, contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(rule, fontSize = 14.sp, lineHeight = 19.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.acceptEthics()
                        ethicsOpen = false
                    },
                    shape = RoundedCornerShape(50)
                ) { Text("Saya Setuju") }
            },
            dismissButton = {
                TextButton(onClick = {
                    ethicsOpen = false
                    viewModel.closeCreate()
                }) { Text("Nanti Saja") }
            }
        )
    }
}

/**
 * Kompresi foto: lebar maks 1080px, JPEG kualitas ~70,
 * hasil base64 maks 400KB. Mengembalikan (base64, bitmap pratinjau).
 */
fun compressPhoto(context: android.content.Context, uri: Uri): Pair<String, Bitmap>? {
    return try {
        val original = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it)
        } ?: return null
        var bitmap = original
        if (bitmap.width > 1080) {
            val scale = 1080f / bitmap.width
            bitmap = Bitmap.createScaledBitmap(
                bitmap, 1080, (bitmap.height * scale).toInt().coerceAtLeast(1), true
            )
        }
        var quality = 70
        var bytes: ByteArray
        while (true) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            // base64 ≈ 4/3 ukuran byte; target base64 <= 400KB
            if (bytes.size <= 300 * 1024 || quality <= 30) break
            quality -= 10
            if (quality < 50 && bitmap.width > 720) {
                bitmap = Bitmap.createScaledBitmap(
                    bitmap, (bitmap.width * 0.8f).toInt(), (bitmap.height * 0.8f).toInt(), true
                )
            }
        }
        val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        base64 to bitmap
    } catch (_: Exception) {
        null
    }
}
