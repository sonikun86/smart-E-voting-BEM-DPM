package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Candidate
import com.example.data.ElectionCategory
import com.example.data.ElectionConfig
import com.example.data.FeaturedProgram
import com.example.ui.theme.CivicNavy
import com.example.ui.theme.CivicNavyContainer
import com.example.ui.theme.CrimsonRejected
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.SovereignGoldContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminCandidatesTab(
    config: ElectionConfig,
    candidates: List<Candidate>,
    isMutating: Boolean,
    onSaveCandidate: (Candidate, Boolean) -> Unit,
    onDeleteCandidate: (Candidate) -> Unit
) {
    var filterCategory by remember { mutableStateOf<ElectionCategory?>(null) }
    var editingCandidate by remember { mutableStateOf<Candidate?>(null) }
    var isNewCandidate by remember { mutableStateOf(false) }
    var deleteConfirmCandidate by remember { mutableStateOf<Candidate?>(null) }

    val filtered = remember(candidates, filterCategory) {
        if (filterCategory == null) candidates
        else candidates.filter { it.categoryEnum == filterCategory }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daftar Paslon & Calon (${filtered.size})",
                style = MaterialTheme.typography.titleMedium
            )
            Button(
                onClick = {
                    val nextNum = (candidates.maxOfOrNull { it.ballotNumber } ?: 0L) + 1L
                    editingCandidate = Candidate(
                        category = (filterCategory ?: ElectionCategory.BEM_UNIV).code,
                        faculty = config.supportedFaculties.firstOrNull().orEmpty(),
                        ballotNumber = nextNum.coerceAtMost(99L),
                        missions = listOf(""),
                        featuredPrograms = listOf(FeaturedProgram("", ""))
                    )
                    isNewCandidate = true
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CivicNavy),
                modifier = Modifier.testTag("add_candidate_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tambah Paslon")
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filterCategory == null,
                onClick = { filterCategory = null },
                label = { Text("Semua") }
            )
            ElectionCategory.entries.forEach { cat ->
                FilterChip(
                    selected = filterCategory == cat,
                    onClick = { filterCategory = cat },
                    label = { Text(cat.title) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Belum ada paslon pada kategori ini.",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tekan tombol + Tambah Paslon untuk mengisi Nama Calon, Visi, Misi, dan Program Unggulan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            filtered.forEach { candidate ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                                    color = SovereignGoldContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "No. ${candidate.ballotNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CivicNavy,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = CivicNavyContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = candidate.categoryEnum.title +
                                            if (candidate.faculty.isNotBlank()) " • ${candidate.faculty}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CivicNavy,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        editingCandidate = candidate
                                        isNewCandidate = false
                                    }
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit paslon")
                                }
                                IconButton(
                                    onClick = { deleteConfirmCandidate = candidate }
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Hapus paslon",
                                        tint = CrimsonRejected
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = candidate.displayPairName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (candidate.tagline.isNotBlank()) {
                            Text(
                                text = "\"${candidate.tagline}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = SovereignGold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Visi: ${candidate.vision}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "${candidate.missions.size} Misi",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${candidate.featuredPrograms.size} Program Unggulan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${candidate.voteCount} Suara",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    editingCandidate?.let { initial ->
        CandidateEditorDialog(
            initial = initial,
            isNew = isNewCandidate,
            supportedFaculties = config.supportedFaculties,
            isMutating = isMutating,
            onDismiss = { editingCandidate = null },
            onSave = { updated ->
                onSaveCandidate(updated, isNewCandidate)
                editingCandidate = null
            }
        )
    }

    deleteConfirmCandidate?.let { cand ->
        AlertDialog(
            onDismissRequest = { deleteConfirmCandidate = null },
            title = { Text("Hapus Paslon?") },
            text = { Text("Hapus No. ${cand.ballotNumber} ${cand.displayPairName} dari ${cand.categoryEnum.title}?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCandidate(cand)
                        deleteConfirmCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRejected)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmCandidate = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CandidateEditorDialog(
    initial: Candidate,
    isNew: Boolean,
    supportedFaculties: List<String>,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onSave: (Candidate) -> Unit
) {
    var category by remember { mutableStateOf(initial.categoryEnum) }
    var faculty by remember { mutableStateOf(initial.faculty.ifBlank { supportedFaculties.firstOrNull().orEmpty() }) }
    var facultyExpanded by remember { mutableStateOf(false) }
    var ballotNumberText by remember { mutableStateOf(initial.ballotNumber.toString()) }
    var leaderName by remember { mutableStateOf(initial.leaderName) }
    var deputyName by remember { mutableStateOf(initial.deputyName) }
    var tagline by remember { mutableStateOf(initial.tagline) }
    var vision by remember { mutableStateOf(initial.vision) }
    var active by remember { mutableStateOf(initial.active) }

    val missions = remember {
        mutableStateListOf<String>().apply {
            if (initial.missions.isEmpty()) add("") else addAll(initial.missions)
        }
    }
    val programs = remember {
        mutableStateListOf<FeaturedProgram>().apply {
            if (initial.featuredPrograms.isEmpty()) add(FeaturedProgram("", ""))
            else addAll(initial.featuredPrograms)
        }
    }

    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isMutating) onDismiss() },
        title = {
            Text(if (isNew) "Tambah Paslon / Calon" else "Edit Paslon No. ${initial.ballotNumber}")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Kategori Pemilihan", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ElectionCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.title) }
                        )
                    }
                }

                if (category == ElectionCategory.DPM_FAK) {
                    ExposedDropdownMenuBox(
                        expanded = facultyExpanded,
                        onExpandedChange = { facultyExpanded = !facultyExpanded }
                    ) {
                        OutlinedTextField(
                            value = faculty,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Fakultas DPM") },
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
                                        faculty = fac
                                        facultyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = ballotNumberText,
                    onValueChange = { ballotNumberText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Nomor Urut (1-99)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = leaderName,
                    onValueChange = { leaderName = it },
                    label = { Text(if (category == ElectionCategory.BEM_UNIV) "Nama Calon Presiden Mahasiswa / Ketua" else "Nama Calon Anggota DPM") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = deputyName,
                    onValueChange = { deputyName = it },
                    label = { Text("Nama Calon Wakil (Opsional untuk DPM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Slogan / Tagline Paslon") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = vision,
                    onValueChange = { vision = it },
                    label = { Text("Visi") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Misi Paslon", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { if (missions.size < 12) missions.add("") }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Tambah Misi")
                    }
                }

                missions.forEachIndexed { idx, item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = item,
                            onValueChange = { missions[idx] = it },
                            label = { Text("Misi ${idx + 1}") },
                            modifier = Modifier.weight(1f)
                        )
                        if (missions.size > 1) {
                            IconButton(onClick = { missions.removeAt(idx) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus misi", tint = CrimsonRejected)
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = SovereignGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Program Unggulan", style = MaterialTheme.typography.titleSmall)
                    }
                    TextButton(onClick = { if (programs.size < 10) programs.add(FeaturedProgram("", "")) }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Tambah Program")
                    }
                }

                programs.forEachIndexed { idx, prog ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Program #${idx + 1}", style = MaterialTheme.typography.labelMedium)
                                if (programs.size > 1) {
                                    TextButton(onClick = { programs.removeAt(idx) }) {
                                        Text("Hapus", color = CrimsonRejected)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = prog.title,
                                onValueChange = { programs[idx] = prog.copy(title = it) },
                                label = { Text("Judul Program Unggulan") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = prog.description,
                                onValueChange = { programs[idx] = prog.copy(description = it) },
                                label = { Text("Deskripsi Program") },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tampilkan di Surat Suara", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }

                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError.orEmpty(),
                        color = CrimsonRejected,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val num = ballotNumberText.toLongOrNull() ?: 0L
                    if (num !in 1..99) {
                        localError = "Nomor urut harus 1 sampai 99."
                        return@Button
                    }
                    if (leaderName.trim().length < 2) {
                        localError = "Nama calon utama wajib diisi (minimal 2 huruf)."
                        return@Button
                    }
                    if (vision.trim().length < 5) {
                        localError = "Visi paslon minimal 5 karakter."
                        return@Button
                    }
                    onSave(
                        initial.copy(
                            category = category.code,
                            faculty = if (category == ElectionCategory.DPM_FAK) faculty else "",
                            ballotNumber = num,
                            leaderName = leaderName.trim(),
                            deputyName = deputyName.trim(),
                            tagline = tagline.trim(),
                            vision = vision.trim(),
                            missions = missions.map { it.trim() }.filter { it.isNotEmpty() },
                            featuredPrograms = programs.filter { it.title.trim().isNotEmpty() },
                            active = active
                        )
                    )
                },
                enabled = !isMutating
            ) {
                Text("Simpan Paslon")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isMutating) {
                Text("Batal")
            }
        }
    )
}
