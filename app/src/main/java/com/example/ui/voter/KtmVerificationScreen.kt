package com.example.ui.voter

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.CampusAccountOutcome
import com.example.data.ElectionConfig
import com.example.data.KtmVerificationOutcome
import com.example.data.VerificationStatus
import com.example.data.VoterProfile
import com.example.ui.OcrUiState
import com.example.ui.theme.AmberPending
import com.example.ui.theme.AmberPendingBg
import com.example.ui.theme.CivicNavy
import com.example.ui.theme.CivicNavyContainer
import com.example.ui.theme.CivicNavyLight
import com.example.ui.theme.CrimsonRejected
import com.example.ui.theme.CrimsonRejectedBg
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.EmeraldVerifiedBg
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.SovereignGoldBright
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KtmVerificationScreen(
    config: ElectionConfig,
    voter: VoterProfile?,
    currentUserEmail: String,
    ocrState: OcrUiState,
    campusOutcome: CampusAccountOutcome?,
    isMutating: Boolean,
    onVerifyByCampusAccount: (String) -> Unit,
    onClearCampusOutcome: () -> Unit,
    onAnalyzeImage: (Uri) -> Unit,
    onResetOcr: () -> Unit,
    onSubmitManualReview: (nim: String, name: String, faculty: String, note: String) -> Unit,
    onGoToBallot: () -> Unit
) {
    val context = LocalContext.current
    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Akun Kampus (Tanpa KTM), 1 = AI OCR KTM / SIAKAD
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var cameraPermissionDeniedMsg by remember { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            pendingCameraUri?.let { onAnalyzeImage(it) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionDeniedMsg = null
            val uri = createTempKtmImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionDeniedMsg =
                "Izin kamera ditolak. Anda tetap dapat memilih foto KTM atau screenshot SIAKAD dari Galeri."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            cameraPermissionDeniedMsg = null
            onAnalyzeImage(uri)
        }
    }

    fun launchCameraCapture() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            cameraPermissionDeniedMsg = null
            val uri = createTempKtmImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Campus Identity Header Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CivicNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = null,
                            tint = SovereignGoldBright,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Verifikasi Identitas Pemilih",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Kampus Resmi: ${config.campusName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = SovereignGoldBright
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Belum mengambil KTM fisik dari biro administrasi? Gunakan Email Akun Kampus yang terdaftar di DPT, unggah screenshot portal SIAKAD/KTM Digital ke AI OCR, atau pindai KTM fisik.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            // Status Cards for Verified / Pending Review
            val status = voter?.statusEnum ?: VerificationStatus.UNVERIFIED
            if (status == VerificationStatus.VERIFIED && voter != null) {
                VerifiedVoterCard(voter = voter, onGoToBallot = onGoToBallot)
                return@Column
            }

            if (status == VerificationStatus.PENDING_REVIEW && voter != null) {
                PendingReviewCard(voter = voter)
            } else if (status == VerificationStatus.REJECTED && voter != null) {
                RejectedNoticeCard(voter = voter)
            }

            // Mode Switcher: Campus Account (No KTM) vs AI OCR (KTM / SIAKAD Screenshot)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                TabRow(selectedTabIndex = selectedMode) {
                    Tab(
                        selected = selectedMode == 0,
                        onClick = { selectedMode = 0 },
                        text = { Text("Akun Kampus (Tanpa KTM)") },
                        modifier = Modifier.testTag("mode_campus_account_tab")
                    )
                    Tab(
                        selected = selectedMode == 1,
                        onClick = { selectedMode = 1 },
                        text = { Text("AI OCR KTM / SIAKAD") },
                        modifier = Modifier.testTag("mode_ai_ocr_tab")
                    )
                }
            }

            if (selectedMode == 0) {
                CampusAccountVerificationSection(
                    config = config,
                    currentUserEmail = currentUserEmail,
                    campusOutcome = campusOutcome,
                    isMutating = isMutating,
                    onVerifyByCampusAccount = onVerifyByCampusAccount,
                    onClearOutcome = onClearCampusOutcome,
                    onSubmitNoKtmReview = onSubmitManualReview,
                    onSwitchToOcrTab = { selectedMode = 1 }
                )
            } else {
                if (!cameraPermissionDeniedMsg.isNullOrBlank()) {
                    Surface(
                        color = AmberPendingBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = cameraPermissionDeniedMsg.orEmpty(),
                            color = AmberPending,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Capture Controls Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Pindai KTM Fisik atau Screenshot Portal SIAKAD",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "AI OCR menerima foto KTM fisik, KTM digital, maupun tangkapan layar profil SIAKAD/KRS yang menampilkan nama ${config.campusName}, NIM (${config.nimFormatHint}), dan nama lengkap Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { launchCameraCapture() },
                                enabled = ocrState !is OcrUiState.Analyzing,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("capture_ktm_camera_button")
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Kamera")
                            }

                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = ocrState !is OcrUiState.Analyzing,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, CivicNavy),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("pick_ktm_gallery_button")
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Galeri / Screenshot")
                            }
                        }
                    }
                }

                // OCR State Section
                when (ocrState) {
                    OcrUiState.Idle -> Unit

                    is OcrUiState.Analyzing -> {
                        AnalyzingKtmCard(imageUri = ocrState.imageUri)
                    }

                    is OcrUiState.Error -> {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = CrimsonRejectedBg),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = CrimsonRejected
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Analisis AI OCR Gagal",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CrimsonRejected
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = ocrState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF7F1D1D)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = onResetOcr,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Coba Foto Ulang")
                                }
                            }
                        }
                    }

                    is OcrUiState.ResultReady -> {
                        OcrResultReviewCard(
                            state = ocrState,
                            supportedFaculties = config.supportedFaculties,
                            isMutating = isMutating,
                            onResetOcr = onResetOcr,
                            onSubmitManualReview = onSubmitManualReview
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampusAccountVerificationSection(
    config: ElectionConfig,
    currentUserEmail: String,
    campusOutcome: CampusAccountOutcome?,
    isMutating: Boolean,
    onVerifyByCampusAccount: (String) -> Unit,
    onClearOutcome: () -> Unit,
    onSubmitNoKtmReview: (nim: String, name: String, faculty: String, note: String) -> Unit,
    onSwitchToOcrTab: () -> Unit
) {
    var nimInput by remember { mutableStateOf("") }
    var showNoKtmForm by remember { mutableStateOf(false) }
    var manualName by remember { mutableStateOf("") }
    var manualFaculty by remember(config.supportedFaculties) {
        mutableStateOf(config.supportedFaculties.firstOrNull().orEmpty())
    }
    var manualNote by remember { mutableStateOf("Belum mengambil KTM fisik di biro administrasi") }
    var facultyExpanded by remember { mutableStateOf(false) }

    val matchesCampusDomain = config.allowedCampusEmailDomains.isNotEmpty() &&
        config.isEmailFromCampusDomain(currentUserEmail)
    val detectedAngkatan = config.extractAngkatanFromEmail(currentUserEmail)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AlternateEmail,
                    contentDescription = null,
                    tint = CivicNavy
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Verifikasi via Akun Kampus",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Surface(
                color = if (matchesCampusDomain) EmeraldVerifiedBg else CivicNavyContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Akun Kampus Anda:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!detectedAngkatan.isNullOrBlank()) {
                            Surface(
                                color = EmeraldVerified,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Angkatan $detectedAngkatan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = currentUserEmail,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (matchesCampusDomain) EmeraldVerified else CivicNavy
                    )
                    if (config.allowedCampusEmailDomains.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (matchesCampusDomain) {
                                if (!detectedAngkatan.isNullOrBlank()) {
                                    "Akun Kampus UNISDA Angkatan $detectedAngkatan terverifikasi! Masukkan NIM untuk aktivasi otomatis tanpa KTM fisik."
                                } else {
                                    "Akun kampus resmi terdeteksi! Masukkan NIM untuk aktivasi otomatis tanpa KTM fisik."
                                }
                            } else {
                                "Format akun mahasiswa resmi: nama.angkatan@mhs.unisda.ac.id"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = nimInput,
                onValueChange = {
                    nimInput = it
                    if (campusOutcome != null) onClearOutcome()
                },
                label = { Text("Masukkan NIM Anda") },
                placeholder = { Text("Contoh: 210401001") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campus_nim_input")
            )

            Button(
                onClick = { onVerifyByCampusAccount(nimInput) },
                enabled = !isMutating && nimInput.trim().length >= 3,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CivicNavy),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("verify_campus_account_button")
            ) {
                if (isMutating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = SovereignGoldBright,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Verifikasi Otomatis dengan Akun Kampus")
                }
            }

            when (campusOutcome) {
                is CampusAccountOutcome.Verified -> {
                    Surface(
                        color = EmeraldVerifiedBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Berhasil! NIM ${campusOutcome.nim} (${campusOutcome.fullName}) terverifikasi lewat Akun Kampus.",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldVerified,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                is CampusAccountOutcome.Rejected -> {
                    Surface(
                        color = CrimsonRejectedBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = campusOutcome.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonRejected,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                is CampusAccountOutcome.NeedsAlternativeOrReview -> {
                    Surface(
                        color = AmberPendingBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = campusOutcome.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF78350F)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onSwitchToOcrTab,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Upload SIAKAD")
                                }
                                Button(
                                    onClick = {
                                        manualName = campusOutcome.fullName
                                        manualFaculty = campusOutcome.faculty
                                        showNoKtmForm = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CivicNavy),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Ajukan ke Panitia")
                                }
                            }
                        }
                    }
                }

                null -> Unit
            }

            if (!showNoKtmForm) {
                OutlinedButton(
                    onClick = { showNoKtmForm = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Belum punya KTM & email belum tertaut? Ajukan Manual")
                }
            } else {
                HorizontalDivider()
                Text(
                    text = "Pengajuan Verifikasi Tanpa KTM ke Panitia",
                    style = MaterialTheme.typography.titleSmall
                )
                OutlinedTextField(
                    value = manualName,
                    onValueChange = { manualName = it },
                    label = { Text("Nama Lengkap Sesuai DPT / SIAKAD") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = facultyExpanded,
                    onExpandedChange = { facultyExpanded = !facultyExpanded }
                ) {
                    OutlinedTextField(
                        value = manualFaculty,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Fakultas") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = facultyExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = facultyExpanded,
                        onDismissRequest = { facultyExpanded = false }
                    ) {
                        config.supportedFaculties.forEach { fac ->
                            DropdownMenuItem(
                                text = { Text(fac) },
                                onClick = {
                                    manualFaculty = fac
                                    facultyExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = manualNote,
                    onValueChange = { manualNote = it },
                    label = { Text("Keterangan (mis. Belum ambil KTM di Biro)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSubmitNoKtmReview(nimInput, manualName, manualFaculty, manualNote)
                    },
                    enabled = !isMutating && nimInput.trim().length >= 3 && manualName.trim().length >= 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Kirim Pengajuan Tanpa KTM ke Panitia")
                }
            }
        }
    }
}

@Composable
private fun VerifiedVoterCard(
    voter: VoterProfile,
    onGoToBallot: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(2.dp, EmeraldVerified),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = EmeraldVerifiedBg,
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = EmeraldVerified,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "TERVERIFIKASI DPT",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldVerified
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = voter.methodEnum.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = SovereignGold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = voter.fullName,
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "NIM: ${voter.nim}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            InfoPairRow("Fakultas", voter.faculty)
            InfoPairRow("Program Studi", voter.studyProgram.ifBlank { "-" })
            InfoPairRow("Metode Verifikasi", voter.methodEnum.label)
            InfoPairRow("Sumber Validasi", voter.detectedCampusName.ifBlank { "Resmi Terdaftar" })

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onGoToBallot,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CivicNavy),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("go_to_ballot_button")
            ) {
                Icon(Icons.Filled.HowToVote, contentDescription = null, tint = SovereignGoldBright)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Masuk ke Bilik Suara")
            }
        }
    }
}

@Composable
private fun PendingReviewCard(voter: VoterProfile) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AmberPendingBg),
        border = BorderStroke(1.dp, AmberPending.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.HourglassTop, contentDescription = null, tint = AmberPending)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Menunggu Tinjauan Panitia",
                    style = MaterialTheme.typography.titleMedium,
                    color = AmberPending
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Pengajuan untuk NIM ${voter.nim} (${voter.fullName} - ${voter.faculty}) sedang diperiksa oleh Panitia KPU. Anda dapat langsung memilih setelah Panitia menyetujui, atau menggunakan mode lain jika diperlukan.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF78350F)
            )
        }
    }
}

@Composable
private fun RejectedNoticeCard(voter: VoterProfile) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CrimsonRejectedBg),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CrimsonRejected)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Verifikasi Sebelumnya Ditolak",
                    style = MaterialTheme.typography.titleSmall,
                    color = CrimsonRejected
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = voter.ocrNotes.ifBlank { "Silakan verifikasi ulang lewat Akun Kampus atau unggah foto KTM / screenshot SIAKAD yang jelas." },
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF7F1D1D)
            )
        }
    }
}

@Composable
private fun AnalyzingKtmCard(imageUri: Uri) {
    val infiniteTransition = rememberInfiniteTransition(label = "scanner")
    val scanOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanLine"
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, SovereignGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CivicNavyLight)
            ) {
                AsyncImage(
                    model = imageUri,
                    contentDescription = "Pratinjau bukti mahasiswa yang sedang dianalisis",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .align(Alignment.TopCenter)
                        .padding(top = (195 * scanOffset).dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, SovereignGoldBright, Color.Transparent)
                            )
                        )
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = SovereignGold
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "AI OCR Memverifikasi Identitas...",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Membaca NIM, nama, fakultas, dan kecocokan kampus di DPT.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OcrResultReviewCard(
    state: OcrUiState.ResultReady,
    supportedFaculties: List<String>,
    isMutating: Boolean,
    onResetOcr: () -> Unit,
    onSubmitManualReview: (nim: String, name: String, faculty: String, note: String) -> Unit
) {
    val ocr = state.ocrResult
    val outcome = state.outcome

    var editedNim by remember(ocr.nim) { mutableStateOf(ocr.nim) }
    var editedName by remember(ocr.fullName) { mutableStateOf(ocr.fullName) }
    var editedFaculty by remember(ocr.faculty, outcome) {
        val suggested = (outcome as? KtmVerificationOutcome.NeedsReviewOrCorrection)?.suggestedFaculty
        mutableStateOf(
            suggested?.ifBlank { ocr.faculty }
                ?: ocr.faculty.ifBlank { supportedFaculties.firstOrNull().orEmpty() }
        )
    }
    var facultyExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            AsyncImage(
                model = state.imageUri,
                contentDescription = "Foto KTM atau SIAKAD yang dianalisis",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(14.dp))
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hasil Pembacaan AI OCR",
                    style = MaterialTheme.typography.titleMedium
                )
                Surface(
                    color = if (ocr.matchesTargetCampus && ocr.isValidKtm) EmeraldVerifiedBg else CrimsonRejectedBg,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Skor ${ocr.confidenceScore}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (ocr.matchesTargetCampus && ocr.isValidKtm) EmeraldVerified else CrimsonRejected,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            InfoPairRow("Kampus Terbaca", ocr.detectedCampusName)
            InfoPairRow("NIM Terbaca", ocr.nim.ifBlank { "-" })
            InfoPairRow("Nama Terbaca", ocr.fullName.ifBlank { "-" })
            InfoPairRow("Fakultas", ocr.faculty.ifBlank { "-" })
            InfoPairRow("Program Studi", ocr.studyProgram.ifBlank { "-" })

            Spacer(modifier = Modifier.height(10.dp))
            when (outcome) {
                is KtmVerificationOutcome.Verified -> {
                    Surface(
                        color = EmeraldVerifiedBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldVerified)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Identitas mahasiswa cocok dengan DPT! Hak suara aktif.",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldVerified,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                is KtmVerificationOutcome.Rejected -> {
                    Surface(
                        color = CrimsonRejectedBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Verifikasi Ditolak",
                                style = MaterialTheme.typography.titleSmall,
                                color = CrimsonRejected
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = outcome.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF7F1D1D)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onResetOcr,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Unggah / Foto Ulang")
                    }
                }

                is KtmVerificationOutcome.NeedsReviewOrCorrection -> {
                    Surface(
                        color = AmberPendingBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = outcome.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF78350F),
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Koreksi Data & Ajukan Tinjauan Panitia",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = editedNim,
                        onValueChange = { editedNim = it },
                        label = { Text("NIM") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text("Nama Lengkap") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    ExposedDropdownMenuBox(
                        expanded = facultyExpanded,
                        onExpandedChange = { facultyExpanded = !facultyExpanded }
                    ) {
                        OutlinedTextField(
                            value = editedFaculty,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Fakultas") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = facultyExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = facultyExpanded,
                            onDismissRequest = { facultyExpanded = false }
                        ) {
                            supportedFaculties.forEach { fac ->
                                DropdownMenuItem(
                                    text = { Text(fac) },
                                    onClick = {
                                        editedFaculty = fac
                                        facultyExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onResetOcr,
                            enabled = !isMutating,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Pindai Ulang")
                        }
                        Button(
                            onClick = {
                                onSubmitManualReview(
                                    editedNim,
                                    editedName,
                                    editedFaculty,
                                    ocr.notes
                                )
                            },
                            enabled = !isMutating,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("submit_manual_review_button")
                        ) {
                            if (isMutating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Ajukan ke Panitia")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoPairRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun createTempKtmImageUri(context: Context): Uri {
    val dir = File(context.cacheDir, "ktm_captures").apply { mkdirs() }
    val file = File(dir, "ktm_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
}
