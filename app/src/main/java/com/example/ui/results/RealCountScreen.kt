package com.example.ui.results

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RealCountScreen(
    config: ElectionConfig,
    candidates: List<Candidate>,
    isAdmin: Boolean,
    totalEligibleDpt: Int = 0
) {
    val defaultCategory = remember(config) {
        when {
            config.enableBem -> ElectionCategory.BEM_UNIV
            config.enableDpmUniv -> ElectionCategory.DPM_UNIV
            config.enableDpmFak -> ElectionCategory.DPM_FAK
            else -> ElectionCategory.BEM_UNIV
        }
    }
    var selectedCategory by remember(defaultCategory) { mutableStateOf(defaultCategory) }
    var selectedFaculty by remember(config.supportedFaculties) {
        mutableStateOf(
            config.activeDpmFaculties.firstOrNull()
                ?: config.supportedFaculties.firstOrNull().orEmpty()
        )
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Header Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CivicNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.BarChart,
                                contentDescription = null,
                                tint = SovereignGoldBright
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Real Count Resmi",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                        }
                        Surface(
                            color = EmeraldVerifiedBg,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldVerified)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "LIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldVerified,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${config.electionTitle} • ${config.campusName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            if (!config.showLiveResultsToVoters && !isAdmin) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SovereignGoldContainer),
                    border = BorderStroke(1.dp, SovereignGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = null,
                            tint = CivicNavy,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Real Count Disembunyikan Sementara",
                            style = MaterialTheme.typography.titleMedium,
                            color = CivicNavy
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Panitia saat ini menonaktifkan publikasi hasil langsung untuk menjaga netralitas hingga pemungutan suara selesai.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF3E2D04)
                        )
                    }
                }
                return@Column
            }

            // Category Filter Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ElectionCategory.entries.forEach { cat ->
                    val activeInConfig = when (cat) {
                        ElectionCategory.BEM_UNIV -> config.enableBem
                        ElectionCategory.DPM_UNIV -> config.enableDpmUniv
                        ElectionCategory.DPM_FAK -> config.enableDpmFak
                    }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = {
                            Text(if (activeInConfig) "${cat.title} (Aktif)" else cat.title)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CivicNavy,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            if (selectedCategory == ElectionCategory.DPM_FAK) {
                val facultyChoices = (config.activeDpmFaculties + config.supportedFaculties).distinct()
                if (facultyChoices.isNotEmpty()) {
                    Text(
                        text = "Filter Fakultas",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        facultyChoices.forEach { fac ->
                            FilterChip(
                                selected = selectedFaculty.equals(fac, ignoreCase = true),
                                onClick = { selectedFaculty = fac },
                                label = { Text(fac) }
                            )
                        }
                    }
                }
            }

            val filtered = remember(candidates, selectedCategory, selectedFaculty) {
                candidates.filter { cand ->
                    cand.categoryEnum == selectedCategory &&
                        (selectedCategory != ElectionCategory.DPM_FAK ||
                            cand.faculty.equals(selectedFaculty, ignoreCase = true))
                }.sortedByDescending { it.voteCount }
            }

            val totalVotes = remember(filtered) { filtered.sumOf { it.voteCount } }

            // Summary Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    label = "Total Suara Masuk",
                    value = "$totalVotes",
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Jumlah Paslon",
                    value = "${filtered.size}",
                    modifier = Modifier.weight(1f)
                )
                if (isAdmin && totalEligibleDpt > 0) {
                    val turnout = (totalVotes * 100.0) / totalEligibleDpt.toDouble()
                    StatTile(
                        label = "Partisipasi DPT",
                        value = String.format(Locale.US, "%.1f%%", turnout.coerceAtMost(100.0)),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (filtered.isEmpty()) {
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
                            text = "Belum Ada Data Kandidat",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Belum ada kandidat aktif untuk kategori ${selectedCategory.title}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                filtered.forEachIndexed { index, candidate ->
                    val fraction = if (totalVotes > 0L) {
                        candidate.voteCount.toFloat() / totalVotes.toFloat()
                    } else {
                        0f
                    }
                    val pctText = String.format(Locale.US, "%.1f%%", fraction * 100f)
                    val isLeader = index == 0 && candidate.voteCount > 0

                    RealCountCandidateCard(
                        candidate = candidate,
                        rank = index + 1,
                        isLeader = isLeader,
                        fraction = fraction,
                        percentageText = pctText
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun RealCountCandidateCard(
    candidate: Candidate,
    rank: Int,
    isLeader: Boolean,
    fraction: Float,
    percentageText: String
) {
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "barProgress"
    )

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isLeader) 2.dp else 1.dp,
            color = if (isLeader) SovereignGold else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = if (isLeader) SovereignGoldContainer else CivicNavyContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "No. ${candidate.ballotNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CivicNavy,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = candidate.displayPairName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (isLeader) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    Icons.Filled.EmojiEvents,
                                    contentDescription = "Peringkat 1",
                                    tint = SovereignGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (candidate.tagline.isNotBlank()) {
                            Text(
                                text = candidate.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = percentageText,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isLeader) SovereignGold else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${candidate.voteCount} suara",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction.coerceAtLeast(0.02f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(if (isLeader) SovereignGold else CivicNavy)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Peringkat #$rank",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
