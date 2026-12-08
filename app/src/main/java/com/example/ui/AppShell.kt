package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DomainVerification
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.PhoneLocked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ElectionConfig
import com.example.data.UiState
import com.example.data.VerificationStatus
import com.example.ui.admin.AdminDashboardScreen
import com.example.ui.auth.signOut
import com.example.ui.theme.CivicNavy
import com.example.ui.theme.CrimsonRejected
import com.example.ui.theme.CrimsonRejectedBg
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.SovereignGoldBright
import com.example.ui.voter.BallotBoothScreen
import com.example.ui.voter.CandidateCampaignScreen

private enum class AppTab(
    val label: String,
    val icon: ImageVector,
    val tag: String
) {
    CAMPAIGN("Profil Calon", Icons.Filled.Groups, "nav_campaign"),
    BALLOT("Bilik Suara", Icons.Filled.HowToVote, "nav_ballot"),
    ADMIN("Admin", Icons.Filled.AdminPanelSettings, "nav_admin")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isPrimaryAdmin by viewModel.isPrimaryAdmin.collectAsStateWithLifecycle()
    val configState by viewModel.electionConfigState.collectAsStateWithLifecycle()
    val voterState by viewModel.voterProfileState.collectAsStateWithLifecycle()
    val candidatesState by viewModel.candidatesState.collectAsStateWithLifecycle()
    val receiptsState by viewModel.myReceiptsState.collectAsStateWithLifecycle()

    val ocrState by viewModel.ocrState.collectAsStateWithLifecycle()
    val campusOutcome by viewModel.campusOutcome.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val lastReceipt by viewModel.lastReceipt.collectAsStateWithLifecycle()

    val adminDpt by viewModel.adminDptList.collectAsStateWithLifecycle()
    val adminClaims by viewModel.adminClaimsList.collectAsStateWithLifecycle()
    val adminVoters by viewModel.adminVotersList.collectAsStateWithLifecycle()
    val adminCandidates by viewModel.adminAllCandidates.collectAsStateWithLifecycle()
    val adminAuditLogs by viewModel.adminAuditLogs.collectAsStateWithLifecycle()
    val adminEmails by viewModel.adminEmailsList.collectAsStateWithLifecycle()
    val adminDeviceClaims by viewModel.adminDeviceClaims.collectAsStateWithLifecycle()
    val deviceGateState by viewModel.deviceBindingGateState.collectAsStateWithLifecycle()

    // Strict UI isolation: Admin tab is completely absent from student navigation
    val tabs = remember(isAdmin) {
        if (isAdmin) AppTab.entries
        else listOf(AppTab.CAMPAIGN, AppTab.BALLOT)
    }

    var currentTabName by rememberSaveable { mutableStateOf(AppTab.CAMPAIGN.name) }
    val currentTab = remember(currentTabName, tabs) {
        tabs.firstOrNull { it.name == currentTabName } ?: tabs.first()
    }

    val voterProfile = (voterState as? UiState.Success)?.data
    val config = (configState as? UiState.Success)?.data ?: ElectionConfig()
    val candidates = (candidatesState as? UiState.Success)?.data ?: emptyList()
    val myReceipts = (receiptsState as? UiState.Success)?.data ?: emptyList()

    val isBlockedByCampusDomain = remember(config, isAdmin, viewModel.currentUserEmail) {
        !isAdmin &&
            config.requireCampusEmailDomain &&
            config.allowedCampusEmailDomains.isNotEmpty() &&
            !config.isEmailFromCampusDomain(viewModel.currentUserEmail)
    }

    val isBlockedByDeviceLock = remember(deviceGateState) {
        deviceGateState != DeviceBindingGateState.Allowed
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let { msg ->
            snackbarHostState.showSnackbar(
                message = msg.message,
                duration = SnackbarDuration.Short
            )
            viewModel.clearFeedback()
        }
    }

    BackHandler(enabled = currentTab != AppTab.CAMPAIGN) {
        currentTabName = AppTab.CAMPAIGN.name
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = if (feedback?.isError == true) CrimsonRejected else CivicNavy,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CivicNavy,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Column {
                        Text(
                            text = "E-Voting BEM & DPM",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = viewModel.currentUserEmail.ifBlank { "Akun Terverifikasi" },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = if (isAdmin) SovereignGoldBright else EmeraldVerified,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (isAdmin) "PANITIA" else if (voterProfile?.statusEnum == VerificationStatus.VERIFIED) "DPT AKTIF" else "PEMILIH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isAdmin) CivicNavy else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { signOut(credentialManager, scope) },
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Keluar akun"
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (!isBlockedByCampusDomain && !isBlockedByDeviceLock) {
                BoxWithConstraints {
                    if (maxWidth < 600.dp) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            tabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTabName = tab.name },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isBlockedByCampusDomain) {
                CampusDomainGateScreen(
                    currentEmail = viewModel.currentUserEmail,
                    allowedDomains = config.allowedCampusEmailDomains,
                    campusName = config.campusName,
                    onSwitchAccount = { signOut(credentialManager, scope) }
                )
            } else if (isBlockedByDeviceLock) {
                when (val gate = deviceGateState) {
                    DeviceBindingGateState.Checking -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(modifier = Modifier.size(36.dp))
                                Text(
                                    text = "Memeriksa keamanan perangkat (1 HP = 1 NIM)...",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                        }
                    }

                    is DeviceBindingGateState.LockedToOtherAccount -> {
                        DeviceLockedGateScreen(
                            title = "Perangkat Terkunci untuk 1 Akun",
                            subtitle = "Aturan 1 HP = 1 Akun & 1 NIM berlaku untuk seluruh pemilih dan panitia. Jika Anda pengguna iPhone yang meminjam HP ini atau berganti HP, konfirmasi ke Panitia/Admin dengan menyebutkan NIM pemilik HP atau Kode Perangkat di bawah.",
                            detailLine1 = "Akun Terdaftar: ${gate.boundEmailMasked.ifBlank { "Pengguna Terdaftar" }}",
                            detailLine2 = "NIM: ${gate.boundNim.ifBlank { "Belum/proses verifikasi" }} • ${gate.boundDeviceModel}",
                            deviceCode = viewModel.deviceInfo.deviceHash.take(12).uppercase(),
                            currentEmail = viewModel.currentUserEmail,
                            onRetry = viewModel::retryDeviceBinding,
                            onSwitchAccount = { signOut(credentialManager, scope) }
                        )
                    }

                    DeviceBindingGateState.AccountBoundToOtherDevice -> {
                        DeviceLockedGateScreen(
                            title = "Akun Terikat di Perangkat Lain",
                            subtitle = "Akun kampus dan NIM Anda sudah terdaftar pada perangkat HP sebelumnya. Hubungi Panitia/Admin dengan menyebutkan Kode Perangkat di bawah jika HP lama rusak/hilang atau Anda meminjam perangkat ini.",
                            detailLine1 = "Perangkat saat ini: ${viewModel.deviceInfo.deviceModel}",
                            detailLine2 = "Setelah kunci perangkat dibuka oleh Admin utama, ketuk Muat Ulang.",
                            deviceCode = viewModel.deviceInfo.deviceHash.take(12).uppercase(),
                            currentEmail = viewModel.currentUserEmail,
                            onRetry = viewModel::retryDeviceBinding,
                            onSwitchAccount = { signOut(credentialManager, scope) }
                        )
                    }

                    is DeviceBindingGateState.Error -> {
                        DeviceLockedGateScreen(
                            title = "Gagal Verifikasi Perangkat",
                            subtitle = gate.message,
                            detailLine1 = "Perangkat: ${viewModel.deviceInfo.deviceModel}",
                            detailLine2 = "Pastikan koneksi internet stabil lalu coba muat ulang.",
                            deviceCode = viewModel.deviceInfo.deviceHash.take(12).uppercase(),
                            currentEmail = viewModel.currentUserEmail,
                            onRetry = viewModel::retryDeviceBinding,
                            onSwitchAccount = { signOut(credentialManager, scope) }
                        )
                    }

                    DeviceBindingGateState.Allowed -> Unit
                }
            } else {
                val useRail = maxWidth >= 600.dp
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail {
                            tabs.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTabName = tab.name },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        if (configState is UiState.Loading && voterState is UiState.Loading) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(modifier = Modifier.size(36.dp))
                                    Text(
                                        text = "Memuat data pemilihan...",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(top = 12.dp)
                                    )
                                }
                            }
                        } else {
                            val streamError = (configState as? UiState.Error)?.message
                                ?: (voterState as? UiState.Error)?.message
                                ?: (candidatesState as? UiState.Error)?.message

                            Column(modifier = Modifier.fillMaxSize()) {
                                if (!streamError.isNullOrBlank()) {
                                    Surface(
                                        color = Color(0xFFFEE2E2),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = streamError,
                                            color = Color(0xFF991B1B),
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                    }
                                }

                                when (currentTab) {
                                    AppTab.CAMPAIGN -> CandidateCampaignScreen(
                                        config = config,
                                        candidates = candidates
                                    )

                                    AppTab.BALLOT -> BallotBoothScreen(
                                        config = config,
                                        voter = voterProfile,
                                        currentUserEmail = viewModel.currentUserEmail,
                                        candidates = candidates,
                                        myReceipts = myReceipts,
                                        lastReceipt = lastReceipt,
                                        ocrState = ocrState,
                                        campusOutcome = campusOutcome,
                                        isAdmin = isAdmin,
                                        totalEligibleDpt = adminDpt.count { it.eligible },
                                        isMutating = isMutating,
                                        onVerifyByCampusAccount = viewModel::verifyByCampusAccount,
                                        onClearCampusOutcome = viewModel::clearCampusOutcome,
                                        onAnalyzeImage = { uri ->
                                            viewModel.analyzeAndVerifyKtm(context, uri)
                                        },
                                        onResetOcr = viewModel::resetOcr,
                                        onSubmitManualReview = viewModel::submitManualReview,
                                        onDismissLastReceipt = viewModel::clearLastReceipt,
                                        onCastVote = viewModel::castVote
                                    )

                                    AppTab.ADMIN -> {
                                        if (isAdmin) {
                                            AdminDashboardScreen(
                                                config = config,
                                                allCandidates = adminCandidates,
                                                dptList = adminDpt,
                                                claimsList = adminClaims,
                                                votersList = adminVoters,
                                                auditLogs = adminAuditLogs,
                                                adminEmails = adminEmails,
                                                deviceClaims = adminDeviceClaims,
                                                currentAdminEmail = viewModel.currentUserEmail,
                                                isPrimaryAdmin = isPrimaryAdmin,
                                                currentDeviceHash = viewModel.deviceInfo.deviceHash,
                                                isMutating = isMutating,
                                                onSaveConfig = viewModel::saveElectionConfig,
                                                onSaveCandidate = viewModel::saveCandidate,
                                                onDeleteCandidate = viewModel::deleteCandidate,
                                                onUpsertDpt = viewModel::upsertDptEntry,
                                                onBatchImportDpt = viewModel::batchImportDpt,
                                                onDeleteDpt = viewModel::deleteDptEntry,
                                                onReviewVoter = viewModel::reviewVoter,
                                                onSaveAdminEmail = viewModel::saveAdminEmail,
                                                onDeleteAdminEmail = viewModel::deleteAdminEmail,
                                                onResetDeviceBinding = viewModel::resetDeviceBinding,
                                                onResetAllDeviceBindings = viewModel::resetAllDeviceBindings,
                                                onSeedSampleData = viewModel::seedSampleData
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
}

@Composable
private fun CampusDomainGateScreen(
    currentEmail: String,
    allowedDomains: List<String>,
    campusName: String,
    onSwitchAccount: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, CrimsonRejected.copy(alpha = 0.45f)),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = CrimsonRejectedBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.DomainVerification,
                            contentDescription = null,
                            tint = CrimsonRejected,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = "Khusus Akun Resmi Kampus",
                    style = MaterialTheme.typography.titleLarge,
                    color = CivicNavy,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Pemilihan $campusName hanya menerima akun resmi yang diberikan kampus dengan format:\nnama.angkatan@mhs.unisda.ac.id\n(Contoh: budi.2024@mhs.unisda.ac.id)\n\nDomain aktif: ${allowedDomains.joinToString(", ") { "@$it" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = CrimsonRejectedBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Akun saat ini ditolak: $currentEmail",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonRejected,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onSwitchAccount,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CivicNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("switch_campus_account_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = SovereignGoldBright)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Masuk Ulang dengan Akun Kampus")
                }
            }
        }
    }
}

@Composable
private fun DeviceLockedGateScreen(
    title: String,
    subtitle: String,
    detailLine1: String,
    detailLine2: String,
    deviceCode: String,
    currentEmail: String,
    onRetry: () -> Unit,
    onSwitchAccount: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, CrimsonRejected.copy(alpha = 0.45f)),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = CrimsonRejectedBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PhoneLocked,
                            contentDescription = null,
                            tint = CrimsonRejected,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = CivicNavy,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = CrimsonRejectedBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = detailLine1,
                            style = MaterialTheme.typography.labelLarge,
                            color = CrimsonRejected
                        )
                        Text(
                            text = detailLine2,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF7F1D1D)
                        )
                        Text(
                            text = "Kode Perangkat: $deviceCode",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CivicNavy
                        )
                        Text(
                            text = "Login saat ini: $currentEmail",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF7F1D1D)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("retry_device_binding_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Muat Ulang")
                    }
                    Button(
                        onClick = onSwitchAccount,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CivicNavy),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(50.dp)
                            .testTag("device_lock_switch_account_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = SovereignGoldBright)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Keluar Akun")
                    }
                }
            }
        }
    }
}

