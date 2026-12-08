package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminEmail
import com.example.data.AuditLog
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.Candidate
import com.example.data.DeviceClaim
import com.example.data.DptEntry
import com.example.data.ElectionConfig
import com.example.data.NimClaim
import com.example.data.VerificationStatus
import com.example.data.VoterProfile
import com.example.data.VotingWindowStatus
import com.example.data.formatElectionTimestamp
import com.example.ui.theme.AmberPending
import com.example.ui.theme.AmberPendingBg
import com.example.ui.theme.CivicNavy
import com.example.ui.theme.CrimsonRejected
import com.example.ui.theme.CrimsonRejectedBg
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.EmeraldVerifiedBg
import com.example.ui.theme.SovereignGoldBright
import com.example.ui.theme.SovereignGoldContainer
import com.google.firebase.Timestamp
import java.util.Calendar
import java.util.TimeZone

private enum class AdminSubTab {
    CONTROL,
    CANDIDATES,
    DPT,
    REVIEW_AUDIT,
    DEVICES,
    ADMIN_ACCESS
}

@Composable
fun AdminDashboardScreen(
    config: ElectionConfig,
    allCandidates: List<Candidate>,
    dptList: List<DptEntry>,
    claimsList: List<NimClaim>,
    votersList: List<VoterProfile>,
    auditLogs: List<AuditLog>,
    adminEmails: List<AdminEmail>,
    deviceClaims: List<DeviceClaim>,
    currentAdminEmail: String,
    isPrimaryAdmin: Boolean,
    currentDeviceHash: String,
    isMutating: Boolean,
    onSaveConfig: (ElectionConfig) -> Unit,
    onSaveCandidate: (Candidate, Boolean) -> Unit,
    onDeleteCandidate: (Candidate) -> Unit,
    onUpsertDpt: (DptEntry) -> Unit,
    onBatchImportDpt: (String, () -> Unit) -> Unit,
    onDeleteDpt: (String) -> Unit,
    onReviewVoter: (VoterProfile, Boolean, String) -> Unit,
    onSaveAdminEmail: (email: String, displayName: String, roleLabel: String, active: Boolean) -> Unit,
    onDeleteAdminEmail: (email: String) -> Unit,
    onResetDeviceBinding: (DeviceClaim) -> Unit,
    onResetAllDeviceBindings: () -> Unit,
    onSeedSampleData: () -> Unit
) {
    val pendingReviewCount = remember(votersList) {
        votersList.count { it.statusEnum == VerificationStatus.PENDING_REVIEW }
    }
    val subTabs = remember(isPrimaryAdmin, pendingReviewCount, deviceClaims.size) {
        buildList {
            add(AdminSubTab.CONTROL to "Kontrol Pemilu")
            add(AdminSubTab.CANDIDATES to "Paslon & Visi-Misi")
            add(AdminSubTab.DPT to "DPT Kampus")
            add(
                AdminSubTab.REVIEW_AUDIT to if (pendingReviewCount > 0) {
                    "Tinjauan ($pendingReviewCount)"
                } else {
                    "Tinjauan & Audit"
                }
            )
            if (isPrimaryAdmin) {
                add(AdminSubTab.DEVICES to "Perangkat (${deviceClaims.size})")
            }
            add(AdminSubTab.ADMIN_ACCESS to "Akses Admin")
        }
    }
    var selectedSubTab by remember { mutableStateOf(AdminSubTab.CONTROL) }
    val activeSubTab = remember(selectedSubTab, subTabs) {
        if (subTabs.any { it.first == selectedSubTab }) selectedSubTab else AdminSubTab.CONTROL
    }
    val activeIndex = subTabs.indexOfFirst { it.first == activeSubTab }.coerceAtLeast(0)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(color = CivicNavy, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = SovereignGoldBright
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Panel Admin Panitia (KPU)",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Eksklusif untuk akun Panitia terdaftar ($currentAdminEmail). Tersembunyi dari mahasiswa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        ScrollableTabRow(
            selectedTabIndex = activeIndex,
            edgePadding = 12.dp
        ) {
            subTabs.forEach { (tabKey, title) ->
                Tab(
                    selected = activeSubTab == tabKey,
                    onClick = { selectedSubTab = tabKey },
                    text = { Text(title, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 720.dp)) {
                when (activeSubTab) {
                    AdminSubTab.CONTROL -> AdminElectionControlTab(
                        config = config,
                        isPrimaryAdmin = isPrimaryAdmin,
                        isEmptyDatabase = allCandidates.isEmpty() && dptList.isEmpty(),
                        isMutating = isMutating,
                        onSaveConfig = onSaveConfig,
                        onSeedSampleData = onSeedSampleData
                    )

                    AdminSubTab.CANDIDATES -> AdminCandidatesTab(
                        config = config,
                        candidates = allCandidates,
                        isMutating = isMutating,
                        onSaveCandidate = onSaveCandidate,
                        onDeleteCandidate = onDeleteCandidate
                    )

                    AdminSubTab.DPT -> AdminDptTab(
                        config = config,
                        dptList = dptList,
                        claimsList = claimsList,
                        isMutating = isMutating,
                        onUpsertDpt = onUpsertDpt,
                        onBatchImportDpt = onBatchImportDpt,
                        onDeleteDpt = onDeleteDpt
                    )

                    AdminSubTab.REVIEW_AUDIT -> AdminReviewAndAuditTab(
                        votersList = votersList,
                        auditLogs = auditLogs,
                        isMutating = isMutating,
                        onReviewVoter = onReviewVoter
                    )

                    AdminSubTab.DEVICES -> AdminDeviceClaimsTab(
                        deviceClaims = deviceClaims,
                        currentDeviceHash = currentDeviceHash,
                        enforceSingleDevice = config.enforceSingleDevicePerVoter,
                        isMutating = isMutating,
                        onResetDeviceBinding = onResetDeviceBinding,
                        onResetAllDeviceBindings = onResetAllDeviceBindings
                    )

                    AdminSubTab.ADMIN_ACCESS -> AdminAccessTab(
                        adminEmails = adminEmails,
                        currentAdminEmail = currentAdminEmail,
                        isMutating = isMutating,
                        onSaveAdminEmail = onSaveAdminEmail,
                        onDeleteAdminEmail = onDeleteAdminEmail
                    )
                }
            }
        }
    }
}

private enum class ScheduleTarget {
    START,
    END
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AdminElectionControlTab(
    config: ElectionConfig,
    isPrimaryAdmin: Boolean,
    isEmptyDatabase: Boolean,
    isMutating: Boolean,
    onSaveConfig: (ElectionConfig) -> Unit,
    onSeedSampleData: () -> Unit
) {
    var campusName by remember(config.campusName) { mutableStateOf(config.campusName) }
    var campusAliases by remember(config.campusAliasKeywords) { mutableStateOf(config.campusAliasKeywords) }
    var nimHint by remember(config.nimFormatHint) { mutableStateOf(config.nimFormatHint) }
    var domainsCsv by remember(config.allowedCampusEmailDomains) {
        mutableStateOf(config.allowedCampusEmailDomains.joinToString(", "))
    }
    var requireCampusDomain by remember(config.requireCampusEmailDomain) {
        mutableStateOf(config.requireCampusEmailDomain)
    }
    var enforceSingleDevice by remember(config.enforceSingleDevicePerVoter) {
        mutableStateOf(config.enforceSingleDevicePerVoter)
    }
    var facultiesCsv by remember(config.supportedFaculties) {
        mutableStateOf(config.supportedFaculties.joinToString(", "))
    }
    var electionTitle by remember(config.electionTitle) { mutableStateOf(config.electionTitle) }
    var cycleId by remember(config.electionCycleId) { mutableStateOf(config.electionCycleId) }
    var votingOpen by remember(config.votingOpen) { mutableStateOf(config.votingOpen) }
    var votingStartAt by remember(config.votingStartAt) { mutableStateOf(config.votingStartAt) }
    var votingEndAt by remember(config.votingEndAt) { mutableStateOf(config.votingEndAt) }
    var pickingDateFor by remember { mutableStateOf<ScheduleTarget?>(null) }
    var pickingTimeFor by remember { mutableStateOf<Pair<ScheduleTarget, Long>?>(null) }
    var showLiveResults by remember(config.showLiveResultsToVoters) { mutableStateOf(config.showLiveResultsToVoters) }

    var enableBem by remember(config.enableBem) { mutableStateOf(config.enableBem) }
    var bemSchedule by remember(config.bemScheduleText) { mutableStateOf(config.bemScheduleText) }

    var enableDpmUniv by remember(config.enableDpmUniv) { mutableStateOf(config.enableDpmUniv) }
    var dpmUnivSchedule by remember(config.dpmUnivScheduleText) { mutableStateOf(config.dpmUnivScheduleText) }

    var enableDpmFak by remember(config.enableDpmFak) { mutableStateOf(config.enableDpmFak) }
    var dpmFakSchedule by remember(config.dpmFakScheduleText) { mutableStateOf(config.dpmFakScheduleText) }
    val selectedDpmFaculties = remember(config.activeDpmFaculties) {
        mutableStateListOf<String>().apply { addAll(config.activeDpmFaculties) }
    }

    val isScheduleInvalid = remember(votingStartAt, votingEndAt) {
        votingStartAt != null && votingEndAt != null &&
            votingEndAt!!.toDate().time <= votingStartAt!!.toDate().time
    }

    val draftScheduleStatus = remember(votingOpen, votingStartAt, votingEndAt) {
        config.copy(
            votingOpen = votingOpen,
            votingStartAt = votingStartAt,
            votingEndAt = votingEndAt
        ).votingWindowStatus()
    }

    val parsedFaculties = remember(facultiesCsv) {
        facultiesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }
    val parsedDomains = remember(domainsCsv) {
        domainsCsv.split(",")
            .map { it.trim().lowercase().removePrefix("@") }
            .filter { it.contains('.') }
            .distinct()
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (isEmptyDatabase) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SovereignGoldContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CivicNavy)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Inisialisasi Cepat Basis Data Kampus",
                            style = MaterialTheme.typography.titleSmall,
                            color = CivicNavy
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Database paslon & DPT masih kosong. Muat contoh paslon (BEM, DPM Univ, DPM Fak) dan DPT awal agar alur aplikasi dapat langsung diuji.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CivicNavy
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onSeedSampleData,
                        enabled = !isMutating,
                        colors = ButtonDefaults.buttonColors(containerColor = CivicNavy),
                        modifier = Modifier.testTag("seed_sample_data_button")
                    ) {
                        Text("Muat Data Contoh Kampus")
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Pengaturan Kategori yang Dipilih Mahasiswa",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Aktifkan hanya pemilihan yang sedang berlangsung sesuai jadwal universitas dan fakultas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("1. BEM / Presma (Universitas)", style = MaterialTheme.typography.titleSmall)
                        Text("Fokus pemilihan eksekutif mahasiswa", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = enableBem, onCheckedChange = { enableBem = it })
                }
                OutlinedTextField(
                    value = bemSchedule,
                    onValueChange = { bemSchedule = it },
                    label = { Text("Keterangan Jadwal BEM / Presma") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("2. DPM Universitas", style = MaterialTheme.typography.titleSmall)
                        Text("Legislatif mahasiswa tingkat universitas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = enableDpmUniv, onCheckedChange = { enableDpmUniv = it })
                }
                OutlinedTextField(
                    value = dpmUnivSchedule,
                    onValueChange = { dpmUnivSchedule = it },
                    label = { Text("Keterangan Jadwal DPM Universitas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("3. DPM Fakultas", style = MaterialTheme.typography.titleSmall)
                        Text("Pilih fakultas mana saja yang membuka pemilihan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = enableDpmFak, onCheckedChange = { enableDpmFak = it })
                }
                if (enableDpmFak) {
                    Text(
                        text = "Fakultas Aktif untuk DPM Fakultas:",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        parsedFaculties.forEach { fac ->
                            val isSelected = selectedDpmFaculties.contains(fac)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) selectedDpmFaculties.remove(fac)
                                    else selectedDpmFaculties.add(fac)
                                },
                                label = { Text(fac) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = dpmFakSchedule,
                    onValueChange = { dpmFakSchedule = it },
                    label = { Text("Keterangan Jadwal DPM Fakultas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Identitas Kampus, Kebijakan Email Kampus & Status Bilik",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = campusName,
                    onValueChange = { campusName = it },
                    label = { Text("Nama Resmi Kampus (Dipakai AI OCR)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = campusAliases,
                    onValueChange = { campusAliases = it },
                    label = { Text("Singkatan / Kata Kunci Kampus (pisahkan koma)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = domainsCsv,
                    onValueChange = { domainsCsv = it },
                    label = { Text("Domain Email Resmi Kampus (pisahkan koma)") },
                    placeholder = { Text("mhs.unisda.ac.id") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Wajibkan Login Akun Kampus", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Jika aktif, mahasiswa wajib masuk memakai format nama.angkatan@mhs.unisda.ac.id (akun Panitia dikecualikan).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = requireCampusDomain, onCheckedChange = { requireCampusDomain = it })
                }

                if (isPrimaryAdmin) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Kunci 1 Perangkat = 1 Akun / 1 NIM", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Mencegah 1 HP dipakai bergantian oleh banyak akun/NIM (berlaku untuk pemilih dan seluruh panitia).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = enforceSingleDevice, onCheckedChange = { enforceSingleDevice = it })
                    }
                } else {
                    Surface(
                        color = EmeraldVerifiedBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Kunci Integritas 1 Perangkat = 1 Akun / 1 NIM aktif di tingkat server.",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldVerified,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = nimHint,
                    onValueChange = { nimHint = it },
                    label = { Text("Petunjuk Format NIM") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = facultiesCsv,
                    onValueChange = { facultiesCsv = it },
                    label = { Text("Daftar Fakultas Resmi (pisahkan koma)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = electionTitle,
                    onValueChange = { electionTitle = it },
                    label = { Text("Judul Pemilu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cycleId,
                    onValueChange = { cycleId = it },
                    label = { Text("ID Periode / Siklus Pemilu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Buka Bilik Suara (Sakelar Utama)")
                    Switch(checked = votingOpen, onCheckedChange = { votingOpen = it })
                }

                HorizontalDivider()

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = CivicNavy)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Penjadwalan Tanggal & Jam Pemilihan",
                        style = MaterialTheme.typography.titleSmall,
                        color = CivicNavy
                    )
                }
                Text(
                    text = "Di luar rentang tanggal dan jam ini, tombol pilih dikunci otomatis baik di aplikasi maupun di server sehingga mahasiswa tidak bisa memilih setelah waktu pemilihan berakhir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ScheduleTimestampRow(
                    label = "Tanggal & Jam Dibuka",
                    valueText = formatElectionTimestamp(votingStartAt),
                    isSet = votingStartAt != null,
                    pickButtonTag = "pick_voting_start_button",
                    onPick = { pickingDateFor = ScheduleTarget.START },
                    onClear = { votingStartAt = null }
                )

                ScheduleTimestampRow(
                    label = "Tanggal & Jam Ditutup",
                    valueText = formatElectionTimestamp(votingEndAt),
                    isSet = votingEndAt != null,
                    pickButtonTag = "pick_voting_end_button",
                    onPick = { pickingDateFor = ScheduleTarget.END },
                    onClear = { votingEndAt = null }
                )

                if (isScheduleInvalid) {
                    Surface(
                        color = CrimsonRejectedBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Tanggal & jam tutup pemilihan harus lebih akhir dari jadwal buka pemilihan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonRejected,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    val (statusBg, statusFg, statusText) = when (draftScheduleStatus) {
                        VotingWindowStatus.OPEN -> Triple(
                            EmeraldVerifiedBg,
                            EmeraldVerified,
                            "Status Jadwal: AKTIF DIBUKA — Mahasiswa dapat memilih dalam rentang waktu ini."
                        )
                        VotingWindowStatus.UPCOMING -> Triple(
                            AmberPendingBg,
                            AmberPending,
                            "Status Jadwal: BELUM DIBUKA — Tombol pilih terkunci hingga ${formatElectionTimestamp(votingStartAt)}."
                        )
                        VotingWindowStatus.ENDED -> Triple(
                            CrimsonRejectedBg,
                            CrimsonRejected,
                            "Status Jadwal: SUDAH BERAKHIR — Waktu memilih selesai, hak pilih terkunci otomatis."
                        )
                        VotingWindowStatus.CLOSED_BY_ADMIN -> Triple(
                            CrimsonRejectedBg,
                            CrimsonRejected,
                            "Status Jadwal: DITUTUP MANUAL — Sakelar utama bilik suara sedang nonaktif."
                        )
                    }
                    Surface(
                        color = statusBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusFg,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tampilkan Real Count ke Mahasiswa")
                    Switch(checked = showLiveResults, onCheckedChange = { showLiveResults = it })
                }

                Button(
                    onClick = {
                        onSaveConfig(
                            config.copy(
                                campusName = campusName,
                                campusAliasKeywords = campusAliases,
                                nimFormatHint = nimHint,
                                allowedCampusEmailDomains = parsedDomains,
                                requireCampusEmailDomain = requireCampusDomain,
                                enforceSingleDevicePerVoter = enforceSingleDevice,
                                supportedFaculties = parsedFaculties,
                                electionTitle = electionTitle,
                                electionCycleId = cycleId,
                                votingOpen = votingOpen,
                                votingStartAt = votingStartAt,
                                votingEndAt = votingEndAt,
                                showLiveResultsToVoters = showLiveResults,
                                enableBem = enableBem,
                                bemScheduleText = bemSchedule,
                                enableDpmUniv = enableDpmUniv,
                                dpmUnivScheduleText = dpmUnivSchedule,
                                enableDpmFak = enableDpmFak,
                                activeDpmFaculties = selectedDpmFaculties.toList(),
                                dpmFakScheduleText = dpmFakSchedule
                            )
                        )
                    },
                    enabled = !isMutating && !isScheduleInvalid,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CivicNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_config_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, tint = SovereignGoldBright)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simpan Pengaturan Pemilu")
                }
            }
        }
    }

    // Step 1: DatePickerDialog
    pickingDateFor?.let { target ->
        val existingTs = if (target == ScheduleTarget.START) votingStartAt else votingEndAt
        val initialUtcMillis = remember(existingTs) {
            val localCal = Calendar.getInstance()
            if (existingTs != null) {
                localCal.time = existingTs.toDate()
            }
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    localCal.get(Calendar.YEAR),
                    localCal.get(Calendar.MONTH),
                    localCal.get(Calendar.DAY_OF_MONTH),
                    0,
                    0,
                    0
                )
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { pickingDateFor = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val chosenMillis = datePickerState.selectedDateMillis ?: initialUtcMillis
                        pickingDateFor = null
                        pickingTimeFor = target to chosenMillis
                    }
                ) {
                    Text("Lanjut Pilih Jam")
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingDateFor = null }) {
                    Text("Batal")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Step 2: TimePicker Dialog
    pickingTimeFor?.let { (target, utcDateMillis) ->
        val existingTs = if (target == ScheduleTarget.START) votingStartAt else votingEndAt
        val (initHour, initMinute) = remember(existingTs, target) {
            if (existingTs != null) {
                val cal = Calendar.getInstance().apply { time = existingTs.toDate() }
                cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
            } else if (target == ScheduleTarget.START) {
                8 to 0
            } else {
                17 to 0
            }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = initHour,
            initialMinute = initMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { pickingTimeFor = null },
            title = {
                Text(
                    if (target == ScheduleTarget.START) "Atur Jam Dibuka Pemilihan"
                    else "Atur Jam Ditutup Pemilihan"
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = utcDateMillis
                        }
                        val localCal = Calendar.getInstance().apply {
                            set(
                                utcCal.get(Calendar.YEAR),
                                utcCal.get(Calendar.MONTH),
                                utcCal.get(Calendar.DAY_OF_MONTH),
                                timePickerState.hour,
                                timePickerState.minute,
                                0
                            )
                            set(Calendar.MILLISECOND, 0)
                        }
                        val combined = Timestamp(localCal.time)
                        if (target == ScheduleTarget.START) {
                            votingStartAt = combined
                        } else {
                            votingEndAt = combined
                        }
                        pickingTimeFor = null
                    }
                ) {
                    Text("Tetapkan Jadwal")
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingTimeFor = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ScheduleTimestampRow(
    label: String,
    valueText: String,
    isSet: Boolean,
    pickButtonTag: String,
    onPick: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = CivicNavy
                    )
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSet) CivicNavy else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isSet) {
                    IconButton(onClick = onClear) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Hapus $label",
                            tint = CrimsonRejected
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = onPick,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(pickButtonTag)
            ) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isSet) "Ubah Tanggal & Jam" else "Atur Tanggal & Jam")
            }
        }
    }
}

@Composable
private fun AdminReviewAndAuditTab(
    votersList: List<VoterProfile>,
    auditLogs: List<AuditLog>,
    isMutating: Boolean,
    onReviewVoter: (VoterProfile, Boolean, String) -> Unit
) {
    val pendingList = remember(votersList) {
        votersList.filter { it.statusEnum == VerificationStatus.PENDING_REVIEW }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Antrean Tinjauan Verifikasi (${pendingList.size})",
            style = MaterialTheme.typography.titleMedium
        )

        if (pendingList.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tidak ada pengajuan verifikasi KTM atau verifikasi tanpa KTM yang menunggu persetujuan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            pendingList.forEach { voter ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = AmberPendingBg),
                    border = BorderStroke(1.dp, AmberPending.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${voter.fullName} (NIM: ${voter.nim})",
                            style = MaterialTheme.typography.titleSmall,
                            color = CivicNavy
                        )
                        Text(
                            text = "${voter.faculty} • ${voter.email}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (voter.ocrNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = voter.ocrNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF78350F)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    onReviewVoter(voter, true, "Disetujui Panitia KPU")
                                },
                                enabled = !isMutating,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldVerified),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Setujui")
                            }
                            OutlinedButton(
                                onClick = {
                                    onReviewVoter(voter, false, "Data tidak sesuai DPT atau bukti belum valid.")
                                },
                                enabled = !isMutating,
                                border = BorderStroke(1.dp, CrimsonRejected),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null, tint = CrimsonRejected)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tolak", color = CrimsonRejected)
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()
        Text(
            text = "Log Audit Terbaru (${auditLogs.size})",
            style = MaterialTheme.typography.titleMedium
        )

        if (auditLogs.isEmpty()) {
            Text(
                text = "Belum ada aktivitas tercatat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            auditLogs.forEach { log ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = log.actionType,
                                style = MaterialTheme.typography.labelSmall,
                                color = CivicNavy,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = log.actorLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = log.summary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAccessTab(
    adminEmails: List<AdminEmail>,
    currentAdminEmail: String,
    isMutating: Boolean,
    onSaveAdminEmail: (email: String, displayName: String, roleLabel: String, active: Boolean) -> Unit,
    onDeleteAdminEmail: (email: String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldVerifiedBg),
            border = BorderStroke(1.dp, EmeraldVerified.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = EmeraldVerified)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Perlindungan Ganda Panel Admin",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldVerified
                    )
                }
                Text(
                    text = "1. Di aplikasi mahasiswa, menu/tab Panel Admin tidak ditampilkan sama sekali.\n2. Di server Cloud Firestore Rules, seluruh aksi pengaturan pemilu, DPT, dan paslon ditolak otomatis kecuali akun terverifikasi yang terdaftar pada daftar Panitia di bawah ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF065F46)
                )
            }
        }

        Button(
            onClick = { showAddDialog = true },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CivicNavy),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_admin_email_button")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = SovereignGoldBright)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tambah Akun Panitia KPU")
        }

        // Bootstrapped Primary Admin Card (Always active & protected)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SovereignGoldContainer),
            border = BorderStroke(1.dp, SovereignGoldBright),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = BOOTSTRAPPED_ADMIN_EMAIL,
                        style = MaterialTheme.typography.titleSmall,
                        color = CivicNavy,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(color = CivicNavy, shape = RoundedCornerShape(50)) {
                        Text(
                            text = "ADMIN UTAMA",
                            style = MaterialTheme.typography.labelSmall,
                            color = SovereignGoldBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Akun pemilik sistem (permanen & terkunci di Firestore Security Rules).",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF4A3706)
                )
            }
        }

        if (adminEmails.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Belum ada anggota Panitia tambahan yang didaftarkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            adminEmails.forEach { admin ->
                val isSelf = admin.email.equals(currentAdminEmail, ignoreCase = true)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = admin.displayName,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = admin.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = CivicNavy
                            )
                            Text(
                                text = admin.roleLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = admin.active,
                            enabled = !isMutating && !isSelf,
                            onCheckedChange = { newState ->
                                onSaveAdminEmail(
                                    admin.email,
                                    admin.displayName,
                                    admin.roleLabel,
                                    newState
                                )
                            }
                        )
                        if (!isSelf && !admin.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
                            IconButton(
                                onClick = { onDeleteAdminEmail(admin.email) },
                                enabled = !isMutating
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Cabut akses admin",
                                    tint = CrimsonRejected
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var email by remember { mutableStateOf("") }
        var displayName by remember { mutableStateOf("") }
        var roleLabel by remember { mutableStateOf("Anggota Panitia KPU") }

        AlertDialog(
            onDismissRequest = { if (!isMutating) showAddDialog = false },
            title = { Text("Tambah Email Panitia KPU") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Hanya akun terverifikasi yang didaftarkan di sini yang dapat membuka Panel Admin.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Petugas Panitia") },
                        placeholder = { Text("kpu.panitia@unisda.ac.id") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Nama Petugas") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = roleLabel,
                        onValueChange = { roleLabel = it },
                        label = { Text("Jabatan (mis. Ketua KPU / Verifikator)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAdminEmail(email, displayName, roleLabel, true)
                        showAddDialog = false
                    },
                    enabled = !isMutating && email.contains("@") && displayName.isNotBlank()
                ) {
                    Text("Berikan Akses")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }, enabled = !isMutating) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun AdminDeviceClaimsTab(
    deviceClaims: List<DeviceClaim>,
    currentDeviceHash: String,
    enforceSingleDevice: Boolean,
    isMutating: Boolean,
    onResetDeviceBinding: (DeviceClaim) -> Unit,
    onResetAllDeviceBindings: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var pendingSelfUnlockClaim by remember { mutableStateOf<DeviceClaim?>(null) }
    var showResetAllDialog by remember { mutableStateOf(false) }

    val otherDevicesCount = remember(deviceClaims, currentDeviceHash) {
        deviceClaims.count { it.deviceHash != currentDeviceHash }
    }

    val filtered = remember(deviceClaims, searchQuery) {
        if (searchQuery.isBlank()) deviceClaims
        else {
            val q = searchQuery.trim().lowercase()
            deviceClaims.filter {
                it.nim.lowercase().contains(q) ||
                    it.emailMasked.lowercase().contains(q) ||
                    it.deviceModel.lowercase().contains(q) ||
                    it.deviceHash.lowercase().contains(q)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (enforceSingleDevice) EmeraldVerifiedBg else AmberPendingBg
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.PhoneAndroid,
                        contentDescription = null,
                        tint = if (enforceSingleDevice) EmeraldVerified else AmberPending
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (enforceSingleDevice) {
                            "Proteksi 1 Perangkat = 1 Akun Aktif (${deviceClaims.size} HP)"
                        } else {
                            "Proteksi 1 Perangkat = 1 Akun Nonaktif"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (enforceSingleDevice) EmeraldVerified else AmberPending
                    )
                }
                Text(
                    text = "Panel ini hanya terlihat oleh Administrator Utama ($BOOTSTRAPPED_ADMIN_EMAIL). Ketuk \"Lepas Kunci\" untuk membuka perangkat pengguna iPhone yang meminjam HP, panitia/peserta yang HP-nya rusak/hilang, atau gunakan Reset Massal saat memulai periode pemilihan baru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CivicNavy
                )
            }
        }

        Button(
            onClick = { showResetAllDialog = true },
            enabled = !isMutating && otherDevicesCount > 0,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRejected),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("reset_all_devices_button")
        ) {
            Icon(Icons.Filled.LockOpen, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (otherDevicesCount > 0) {
                    "Reset Semua Kunci Perangkat ($otherDevicesCount HP) — Periode Baru"
                } else {
                    "Reset Semua Kunci Perangkat (Belum Ada Perangkat Lain)"
                }
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Cari NIM, Email, Tipe HP, atau Kode Perangkat") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (filtered.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Belum ada perangkat yang terdaftar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filtered.forEach { claim ->
                val isOwnDevice = claim.deviceHash == currentDeviceHash
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (isOwnDevice) 1.5.dp else 1.dp,
                        color = if (isOwnDevice) SovereignGoldBright else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = claim.deviceModel.ifBlank { "Perangkat Android" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CivicNavy
                                )
                                if (isOwnDevice) {
                                    Surface(color = CivicNavy, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = "HP ANDA",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SovereignGoldBright,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Akun: ${claim.emailMasked} • NIM: ${claim.nim.ifBlank { "Belum verifikasi" }}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Kode Perangkat: ${claim.deviceHash.take(12).uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (isOwnDevice) {
                                    pendingSelfUnlockClaim = claim
                                } else {
                                    // Instant 1-click unlock for other committee/voter devices
                                    onResetDeviceBinding(claim)
                                }
                            },
                            enabled = !isMutating,
                            border = BorderStroke(1.dp, CrimsonRejected),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("unlock_device_${claim.deviceHash.take(8)}")
                        ) {
                            Icon(
                                Icons.Filled.LockOpen,
                                contentDescription = null,
                                tint = CrimsonRejected
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lepas Kunci", color = CrimsonRejected)
                        }
                    }
                }
            }
        }
    }

    if (showResetAllDialog) {
        AlertDialog(
            onDismissRequest = { if (!isMutating) showResetAllDialog = false },
            title = { Text("Reset Semua Kunci Perangkat?") },
            text = {
                Text(
                    text = "Sebanyak $otherDevicesCount perangkat pemilih dan panitia lain akan dilepas kuncinya agar dapat digunakan kembali pada periode pemilihan baru.\n\nKunci HP Anda saat ini tetap dipertahankan, dan seluruh riwayat klaim NIM serta surat suara periode sebelumnya tetap tersimpan aman."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllDeviceBindings()
                        showResetAllDialog = false
                    },
                    enabled = !isMutating,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRejected)
                ) {
                    Text("Ya, Reset Semua")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetAllDialog = false },
                    enabled = !isMutating
                ) {
                    Text("Batal")
                }
            }
        )
    }

    pendingSelfUnlockClaim?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!isMutating) pendingSelfUnlockClaim = null },
            title = { Text("Lepas Kunci Perangkat Anda Sendiri?") },
            text = {
                Text(
                    text = "Anda memilih perangkat yang sedang Anda gunakan (${target.deviceModel}). Lanjutkan melepas kunci perangkat ini?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetDeviceBinding(target)
                        pendingSelfUnlockClaim = null
                    },
                    enabled = !isMutating,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRejected)
                ) {
                    Text("Ya, Lepas Kunci")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingSelfUnlockClaim = null },
                    enabled = !isMutating
                ) {
                    Text("Batal")
                }
            }
        )
    }
}

