package com.example.ui.voter

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BallotReceipt
import com.example.data.CampusAccountOutcome
import com.example.data.Candidate
import com.example.data.ElectionCategory
import com.example.data.ElectionConfig
import com.example.data.VerificationStatus
import com.example.data.VoterProfile
import com.example.data.VotingWindowStatus
import com.example.data.formatElectionTimestamp
import com.example.ui.OcrUiState
import com.example.ui.results.RealCountScreen
import com.example.ui.theme.AmberPending
import com.example.ui.theme.AmberPendingBg
import com.example.ui.theme.CivicNavy
import com.example.ui.theme.CivicNavyContainer
import com.example.ui.theme.CrimsonRejected
import com.example.ui.theme.CrimsonRejectedBg
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.EmeraldVerifiedBg
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.SovereignGoldBright
import com.example.ui.theme.SovereignGoldContainer
import kotlinx.coroutines.delay

private enum class BoothSection(
    val label: String,
    val icon: ImageVector,
    val tag: String
) {
    BALLOT("Bilik Pilih", Icons.Filled.HowToVote, "booth_tab_ballot"),
    VERIFICATION("Verifikasi", Icons.Filled.Badge, "booth_tab_verification"),
    REAL_COUNT("Real Count", Icons.Filled.BarChart, "booth_tab_real_count")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BallotBoothScreen(
    config: ElectionConfig,
    voter: VoterProfile?,
    currentUserEmail: String,
    candidates: List<Candidate>,
    myReceipts: List<BallotReceipt>,
    lastReceipt: BallotReceipt?,
    ocrState: OcrUiState,
    campusOutcome: CampusAccountOutcome?,
    isAdmin: Boolean,
    totalEligibleDpt: Int,
    isMutating: Boolean,
    onVerifyByCampusAccount: (String) -> Unit,
    onClearCampusOutcome: () -> Unit,
    onAnalyzeImage: (Uri) -> Unit,
    onResetOcr: () -> Unit,
    onSubmitManualReview: (nim: String, name: String, faculty: String, note: String) -> Unit,
    onDismissLastReceipt: () -> Unit,
    onCastVote: (Candidate) -> Unit
) {
    var activeSectionName by rememberSaveable { mutableStateOf(BoothSection.BALLOT.name) }
    val activeSection = remember(activeSectionName) {
        BoothSection.entries.firstOrNull { it.name == activeSectionName } ?: BoothSection.BALLOT
    }

    BackHandler(enabled = activeSection != BoothSection.BALLOT) {
        activeSectionName = BoothSection.BALLOT.name
    }

    val isVerified = voter?.statusEnum == VerificationStatus.VERIFIED

    Column(modifier = Modifier.fillMaxSize()) {
        // Unified Section Bar inside Bilik Suara (Bilik Pilih | Verifikasi | Real Count)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BoothSection.entries.forEach { section ->
                    val selected = activeSection == section
                    val containerColor = if (selected) CivicNavy else MaterialTheme.colorScheme.surfaceVariant
                    val contentColor = if (selected) Color.White else CivicNavy
                    Surface(
                        color = containerColor,
                        shape = RoundedCornerShape(12.dp),
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { activeSectionName = section.name }
                            .testTag(section.tag)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = section.icon,
                                contentDescription = null,
                                tint = if (selected) SovereignGoldBright else contentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = section.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (section == BoothSection.VERIFICATION) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = if (isVerified) "Terverifikasi" else "Belum verifikasi",
                                    tint = if (isVerified) EmeraldVerified else AmberPending,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeSection) {
            BoothSection.BALLOT -> BallotSelectionBody(
                config = config,
                voter = voter,
                candidates = candidates,
                myReceipts = myReceipts,
                lastReceipt = lastReceipt,
                isMutating = isMutating,
                onDismissLastReceipt = onDismissLastReceipt,
                onCastVote = onCastVote,
                onOpenVerification = { activeSectionName = BoothSection.VERIFICATION.name },
                onOpenRealCount = { activeSectionName = BoothSection.REAL_COUNT.name }
            )

            BoothSection.VERIFICATION -> KtmVerificationScreen(
                config = config,
                voter = voter,
                currentUserEmail = currentUserEmail,
                ocrState = ocrState,
                campusOutcome = campusOutcome,
                isMutating = isMutating,
                onVerifyByCampusAccount = onVerifyByCampusAccount,
                onClearCampusOutcome = onClearCampusOutcome,
                onAnalyzeImage = onAnalyzeImage,
                onResetOcr = onResetOcr,
                onSubmitManualReview = onSubmitManualReview,
                onGoToBallot = { activeSectionName = BoothSection.BALLOT.name }
            )

            BoothSection.REAL_COUNT -> RealCountScreen(
                config = config,
                candidates = candidates,
                isAdmin = isAdmin,
                totalEligibleDpt = totalEligibleDpt
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BallotSelectionBody(
    config: ElectionConfig,
    voter: VoterProfile?,
    candidates: List<Candidate>,
    myReceipts: List<BallotReceipt>,
    lastReceipt: BallotReceipt?,
    isMutating: Boolean,
    onDismissLastReceipt: () -> Unit,
    onCastVote: (Candidate) -> Unit,
    onOpenVerification: () -> Unit,
    onOpenRealCount: () -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val windowStatus = remember(config, nowMillis) {
        config.votingWindowStatus(nowMillis)
    }
    val isWindowOpen = windowStatus == VotingWindowStatus.OPEN

    val voterFaculty = voter?.faculty.orEmpty()
    val activeCategories = remember(config, voterFaculty) {
        config.activeCategoriesForVoter(voterFaculty)
    }

    var selectedCategory by remember(activeCategories) {
        mutableStateOf(activeCategories.firstOrNull() ?: ElectionCategory.BEM_UNIV)
    }
    LaunchedEffect(activeCategories) {
        if (activeCategories.isNotEmpty() && selectedCategory !in activeCategories) {
            selectedCategory = activeCategories.first()
        }
    }

    var detailCandidate by remember { mutableStateOf<Candidate?>(null) }
    var confirmCandidate by remember { mutableStateOf<Candidate?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Election Banner with Schedule Window Status & Quick Buttons
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CivicNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = config.electionTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = config.campusName,
                        style = MaterialTheme.typography.titleSmall,
                        color = SovereignGoldBright
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val (badgeBg, badgeFg, badgeText) = when (windowStatus) {
                        VotingWindowStatus.OPEN -> Triple(EmeraldVerifiedBg, EmeraldVerified, "BILIK SUARA DIBUKA")
                        VotingWindowStatus.UPCOMING -> Triple(AmberPendingBg, AmberPending, "PEMILIHAN BELUM DIBUKA")
                        VotingWindowStatus.ENDED -> Triple(CrimsonRejectedBg, CrimsonRejected, "WAKTU PEMILIHAN SELESAI")
                        VotingWindowStatus.CLOSED_BY_ADMIN -> Triple(CrimsonRejectedBg, CrimsonRejected, "BILIK SUARA DITUTUP")
                    }
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    if (config.votingStartAt != null || config.votingEndAt != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (config.votingStartAt != null) {
                                    Text(
                                        text = "Dibuka: ${formatElectionTimestamp(config.votingStartAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White
                                    )
                                }
                                if (config.votingEndAt != null) {
                                    Text(
                                        text = "Ditutup: ${formatElectionTimestamp(config.votingEndAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SovereignGoldBright,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isVerified = voter?.statusEnum == VerificationStatus.VERIFIED
                        Button(
                            onClick = onOpenVerification,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isVerified) EmeraldVerified else SovereignGoldBright,
                                contentColor = if (isVerified) Color.White else CivicNavy
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("booth_open_verification_button")
                        ) {
                            Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isVerified) "Status DPT" else "Verifikasi",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenRealCount,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, SovereignGoldBright),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("booth_open_real_count_button")
                        ) {
                            Icon(Icons.Filled.BarChart, contentDescription = null, tint = SovereignGoldBright, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Real Count",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (!isWindowOpen) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (windowStatus == VotingWindowStatus.UPCOMING) AmberPendingBg else CrimsonRejectedBg
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (windowStatus == VotingWindowStatus.UPCOMING) AmberPending else CrimsonRejected
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = when (windowStatus) {
                                VotingWindowStatus.UPCOMING -> "Pemungutan Suara Belum Dibuka"
                                VotingWindowStatus.ENDED -> "Waktu Pemungutan Suara Sudah Berakhir"
                                VotingWindowStatus.CLOSED_BY_ADMIN -> "Bilik Suara Ditutup oleh Panitia"
                                VotingWindowStatus.OPEN -> ""
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (windowStatus == VotingWindowStatus.UPCOMING) AmberPending else CrimsonRejected
                        )
                        Text(
                            text = when (windowStatus) {
                                VotingWindowStatus.UPCOMING ->
                                    "Bilik pemilihan dijadwalkan dibuka pada ${formatElectionTimestamp(config.votingStartAt)}. Anda tetap dapat menyelesaikan verifikasi identitas dari tombol Verifikasi di atas."
                                VotingWindowStatus.ENDED ->
                                    "Jadwal pemilihan ditutup pada ${formatElectionTimestamp(config.votingEndAt)}. Pengiriman suara telah dikunci otomatis oleh sistem, namun Anda tetap dapat memantau Real Count."
                                VotingWindowStatus.CLOSED_BY_ADMIN ->
                                    "Panitia menutup sementara pemungutan suara. Anda masih dapat melihat status verifikasi atau Real Count."
                                VotingWindowStatus.OPEN -> ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CivicNavy
                        )
                    }
                }
            }

            // Verification Gate inside Ballot Screen
            if (voter == null || voter.statusEnum != VerificationStatus.VERIFIED) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SovereignGoldContainer),
                    border = BorderStroke(1.dp, SovereignGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Badge, contentDescription = null, tint = CivicNavy)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Verifikasi Identitas Diperlukan",
                                style = MaterialTheme.typography.titleMedium,
                                color = CivicNavy
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Untuk menjaga keamanan 1 NIM = 1 Hak Suara, silakan selesaikan verifikasi akun kampus atau AI OCR KTM langsung di halaman Verifikasi dalam Bilik Suara ini sebelum memilih.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF3E2D04)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onOpenVerification,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CivicNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("verify_before_vote_button")
                        ) {
                            Text("Verifikasi Identitas Sekarang")
                        }
                    }
                }
                return@Column
            }

            // Active Category Switcher (Driven strictly by Panitia settings)
            if (activeCategories.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = SovereignGold,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Belum Ada Pemilihan Dibuka",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Panitia belum mengaktifkan kategori pemilihan (BEM/Presma, DPM Univ, atau DPM Fakultas ${voter.faculty}) untuk periode saat ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(
                    text = "Pemilihan Aktif Saat Ini",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeCategories.forEach { category ->
                        val alreadyVoted = voter.hasVotedIn(config.electionCycleId, category)
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = {
                                Text(
                                    text = if (alreadyVoted) "${category.title} (Selesai)" else category.title,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (alreadyVoted) Icons.Filled.CheckCircle else Icons.Filled.HowToVote,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CivicNavy,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = SovereignGoldBright
                            )
                        )
                    }
                }

                // Category Schedule Subtitle
                Surface(
                    color = CivicNavyContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = CivicNavy, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = selectedCategory.subtitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = CivicNavy
                            )
                            Text(
                                text = config.scheduleLabel(selectedCategory) +
                                    if (selectedCategory == ElectionCategory.DPM_FAK) " • Fakultas ${voter.faculty}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = CivicNavy.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                val existingReceipt = myReceipts.firstOrNull {
                    it.electionCycleId == config.electionCycleId && it.categoryEnum == selectedCategory
                }

                if (voter.hasVotedIn(config.electionCycleId, selectedCategory) || existingReceipt != null) {
                    VotedReceiptCard(
                        category = selectedCategory,
                        voter = voter,
                        receipt = existingReceipt
                    )
                } else {
                    val categoryCandidates = candidates.filter { cand ->
                        cand.categoryEnum == selectedCategory &&
                            (selectedCategory != ElectionCategory.DPM_FAK ||
                                cand.faculty.equals(voter.faculty, ignoreCase = true))
                    }

                    if (categoryCandidates.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Belum Ada Paslon Terdaftar",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Panitia belum menambahkan kandidat untuk kategori ${selectedCategory.title}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        categoryCandidates.forEach { candidate ->
                            CandidateBallotCard(
                                candidate = candidate,
                                votingEnabled = isWindowOpen && !isMutating,
                                onViewDetails = { detailCandidate = candidate },
                                onSelectVote = { confirmCandidate = candidate }
                            )
                        }
                    }
                }
            }

            // Upcoming / Inactive Category Summary
            val inactiveCategories = ElectionCategory.entries.filter { it !in activeCategories }
            if (inactiveCategories.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Jadwal Pemilihan Lainnya",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        inactiveCategories.forEach { cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = cat.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Belum dibuka oleh Panitia",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Detail Visi, Misi & Program Unggulan Bottom Sheet
    detailCandidate?.let { cand ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { detailCandidate = null },
            sheetState = sheetState
        ) {
            CandidateDetailSheetContent(
                candidate = cand,
                votingEnabled = isWindowOpen &&
                    voter?.hasVotedIn(config.electionCycleId, cand.categoryEnum) != true &&
                    !isMutating,
                onVoteClick = {
                    detailCandidate = null
                    confirmCandidate = cand
                }
            )
        }
    }

    // Final Confirmation Dialog
    confirmCandidate?.let { cand ->
        AlertDialog(
            onDismissRequest = { if (!isMutating) confirmCandidate = null },
            icon = {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = SovereignGold)
            },
            title = {
                Text("Konfirmasi Pilihan Anda")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Anda akan mengirimkan suara sah untuk ${cand.categoryEnum.title}:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        color = CivicNavyContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Nomor Urut ${cand.ballotNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SovereignGold
                            )
                            Text(
                                text = cand.displayPairName,
                                style = MaterialTheme.typography.titleMedium,
                                color = CivicNavy
                            )
                        }
                    }
                    Text(
                        text = "Suara bersifat rahasia, terkunci permanen oleh sistem, dan tidak dapat diubah setelah dikirim.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmCandidate = null
                        onCastVote(cand)
                    },
                    enabled = !isMutating,
                    modifier = Modifier.testTag("confirm_cast_vote_button")
                ) {
                    if (isMutating) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Kirim Suara Sah")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmCandidate = null },
                    enabled = !isMutating
                ) {
                    Text("Batal")
                }
            }
        )
    }

    // Celebratory Digital Receipt Dialog
    lastReceipt?.let { receipt ->
        AlertDialog(
            onDismissRequest = onDismissLastReceipt,
            icon = {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(36.dp))
            },
            title = {
                Text("Suara Sah Tercatat!")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Terima kasih telah berpartisipasi dalam ${receipt.categoryEnum.title}.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        color = EmeraldVerifiedBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "KODE RESI VERIFIKASI",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldVerified
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = receipt.receiptHash,
                                style = MaterialTheme.typography.titleSmall,
                                color = CivicNavy
                            )
                        }
                    }
                    Text(
                        text = "Pilihan kandidat Anda dirahasiakan sesuai asas Luber & Jurdil.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = onDismissLastReceipt) {
                    Text("Selesai")
                }
            }
        )
    }
}

@Composable
private fun CandidateBallotCard(
    candidate: Candidate,
    votingEnabled: Boolean,
    onViewDetails: () -> Unit,
    onSelectVote: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onViewDetails)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = CivicNavy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, SovereignGoldBright),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = candidate.ballotNumber.toString().padStart(2, '0'),
                            style = MaterialTheme.typography.titleLarge,
                            color = SovereignGoldBright
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = candidate.displayPairName,
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (candidate.tagline.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "\"${candidate.tagline}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = SovereignGold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Visi",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = candidate.vision,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3
            )

            if (candidate.featuredPrograms.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Program Unggulan (${candidate.featuredPrograms.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                candidate.featuredPrograms.take(2).forEach { prog ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.RocketLaunch,
                                contentDescription = null,
                                tint = SovereignGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = prog.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onViewDetails,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Visi & Program")
                }
                Button(
                    onClick = onSelectVote,
                    enabled = votingEnabled,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CivicNavy),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("vote_candidate_${candidate.ballotNumber}")
                ) {
                    Text("Pilih Paslon")
                }
            }
        }
    }
}

@Composable
private fun CandidateDetailSheetContent(
    candidate: Candidate,
    votingEnabled: Boolean,
    onVoteClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = CivicNavy,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, SovereignGoldBright)
            ) {
                Text(
                    text = "NO. ${candidate.ballotNumber}",
                    style = MaterialTheme.typography.labelLarge,
                    color = SovereignGoldBright,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = candidate.categoryEnum.title +
                    if (candidate.faculty.isNotBlank()) " • ${candidate.faculty}" else "",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = candidate.displayPairName,
            style = MaterialTheme.typography.headlineSmall
        )
        if (candidate.tagline.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "\"${candidate.tagline}\"",
                style = MaterialTheme.typography.titleSmall,
                color = SovereignGold
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(14.dp))

        Text("Visi", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(candidate.vision, style = MaterialTheme.typography.bodyMedium)

        if (candidate.missions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Misi", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            candidate.missions.forEachIndexed { idx, mission ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "${idx + 1}.",
                        style = MaterialTheme.typography.labelLarge,
                        color = SovereignGold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(mission, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (candidate.featuredPrograms.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Program Unggulan", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            candidate.featuredPrograms.forEach { prog ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.RocketLaunch,
                                contentDescription = null,
                                tint = SovereignGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = prog.title,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        if (prog.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = prog.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = onVoteClick,
            enabled = votingEnabled,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CivicNavy),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(Icons.Filled.HowToVote, contentDescription = null, tint = SovereignGoldBright)
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (votingEnabled) "Pilih Paslon Ini" else "Sudah Memilih / Bilik Ditutup")
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun VotedReceiptCard(
    category: ElectionCategory,
    voter: VoterProfile,
    receipt: BallotReceipt?
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldVerifiedBg),
        border = BorderStroke(1.5.dp, EmeraldVerified),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Hak Suara ${category.title} Terpakai",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldVerified
                    )
                    Text(
                        text = "NIM ${voter.nim} tercatat sudah memilih.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF14532D)
                    )
                }
            }
            if (receipt != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "RESI AUDIT DIGITAL (LUBER & JURDIL)",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldVerified
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = receipt.receiptHash,
                            style = MaterialTheme.typography.titleSmall,
                            color = CivicNavy
                        )
                    }
                }
            }
        }
    }
}
