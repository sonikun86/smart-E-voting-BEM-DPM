package com.example.ui.voter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Candidate
import com.example.data.ElectionCategory
import com.example.data.ElectionConfig
import com.example.ui.theme.CivicNavy
import com.example.ui.theme.CivicNavyContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.EmeraldVerifiedBg
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.SovereignGoldBright
import com.example.ui.theme.SovereignGoldContainer

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CandidateCampaignScreen(
    config: ElectionConfig,
    candidates: List<Candidate>
) {
    var selectedCategory by remember { mutableStateOf<ElectionCategory?>(null) }
    var selectedFaculty by remember { mutableStateOf<String?>(null) }
    var detailCandidate by remember { mutableStateOf<Candidate?>(null) }

    val availableFaculties = remember(candidates, config.supportedFaculties) {
        (candidates.filter { it.categoryEnum == ElectionCategory.DPM_FAK && it.faculty.isNotBlank() }
            .map { it.faculty } + config.supportedFaculties)
            .distinct()
    }

    val filteredCandidates = remember(candidates, selectedCategory, selectedFaculty) {
        candidates.filter { cand ->
            val matchCat = selectedCategory == null || cand.categoryEnum == selectedCategory
            val matchFac = if (selectedCategory == ElectionCategory.DPM_FAK && !selectedFaculty.isNullOrBlank()) {
                cand.faculty.equals(selectedFaculty, ignoreCase = true)
            } else {
                true
            }
            matchCat && matchFac
        }.sortedWith(compareBy({ it.category }, { it.faculty }, { it.ballotNumber }))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Campaign Hero Card (Strictly Read-Only Showcase)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CivicNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = null,
                            tint = SovereignGoldBright
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Profil & Kampanye Calon",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Pelajari visi, misi, serta program unggulan seluruh pasangan calon ${config.campusName} sebelum memberikan suara di Bilik Suara.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = SovereignGoldContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "INFORMASI KAMPANYE CALON • ${candidates.size} PASLON TERDAFTAR",
                            style = MaterialTheme.typography.labelSmall,
                            color = CivicNavy,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Category Filter Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = {
                        selectedCategory = null
                        selectedFaculty = null
                    },
                    label = { Text("Semua (${candidates.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CivicNavy,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("campaign_filter_all")
                )
                ElectionCategory.entries.forEach { category ->
                    val count = candidates.count { it.categoryEnum == category }
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = category
                            if (category != ElectionCategory.DPM_FAK) {
                                selectedFaculty = null
                            }
                        },
                        label = { Text("${category.title} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CivicNavy,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("campaign_filter_${category.code.lowercase()}")
                    )
                }
            }

            if (selectedCategory == ElectionCategory.DPM_FAK && availableFaculties.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFaculty == null,
                        onClick = { selectedFaculty = null },
                        label = { Text("Semua Fakultas") }
                    )
                    availableFaculties.forEach { fac ->
                        FilterChip(
                            selected = selectedFaculty.equals(fac, ignoreCase = true),
                            onClick = { selectedFaculty = fac },
                            label = { Text(fac) }
                        )
                    }
                }
            }

            if (filteredCandidates.isEmpty()) {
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
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = SovereignGold,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Belum Ada Profil Calon",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Panitia belum mempublikasikan data profil calon untuk kategori ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                filteredCandidates.forEach { candidate ->
                    val isCategoryActive = when (candidate.categoryEnum) {
                        ElectionCategory.BEM_UNIV -> config.enableBem
                        ElectionCategory.DPM_UNIV -> config.enableDpmUniv
                        ElectionCategory.DPM_FAK -> config.enableDpmFak &&
                            config.activeDpmFaculties.any { it.equals(candidate.faculty, ignoreCase = true) }
                    }
                    CampaignCandidateCard(
                        candidate = candidate,
                        isCategoryActive = isCategoryActive,
                        onOpenFullProfile = { detailCandidate = candidate }
                    )
                }
            }
        }
    }

    detailCandidate?.let { cand ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { detailCandidate = null },
            sheetState = sheetState
        ) {
            CampaignCandidateSheetContent(
                candidate = cand,
                onClose = { detailCandidate = null }
            )
        }
    }
}

@Composable
private fun CampaignCandidateCard(
    candidate: Candidate,
    isCategoryActive: Boolean,
    onOpenFullProfile: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenFullProfile)
            .testTag("campaign_card_${candidate.id}")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = CivicNavyContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = candidate.categoryEnum.title +
                            if (candidate.faculty.isNotBlank()) " • ${candidate.faculty}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = CivicNavy,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = if (isCategoryActive) EmeraldVerifiedBg else SovereignGoldContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (isCategoryActive) "PEMILIHAN AKTIF" else "KAMPANYE / MENDATANG",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCategoryActive) EmeraldVerified else CivicNavy,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = CivicNavy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, SovereignGoldBright),
                    modifier = Modifier.size(54.dp)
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

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Visi",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = candidate.vision,
                style = MaterialTheme.typography.bodyMedium
            )

            if (candidate.missions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Misi (${candidate.missions.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                candidate.missions.forEachIndexed { idx, mission ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${idx + 1}.",
                            style = MaterialTheme.typography.labelMedium,
                            color = SovereignGold,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = mission,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (candidate.featuredPrograms.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Program Unggulan (${candidate.featuredPrograms.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                candidate.featuredPrograms.forEach { prog ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.RocketLaunch,
                                    contentDescription = null,
                                    tint = SovereignGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = prog.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CivicNavy
                                )
                            }
                            if (prog.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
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

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onOpenFullProfile,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Baca Profil & Kampanye Lengkap")
            }
        }
    }
}

@Composable
private fun CampaignCandidateSheetContent(
    candidate: Candidate,
    onClose: () -> Unit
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
        OutlinedButton(
            onClick = onClose,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Tutup Profil Calon")
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
