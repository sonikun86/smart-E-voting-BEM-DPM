package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DptEntry
import com.example.data.ElectionConfig
import com.example.data.NimClaim
import com.example.ui.theme.CivicNavy
import com.example.ui.theme.CivicNavyContainer
import com.example.ui.theme.CrimsonRejected
import com.example.ui.theme.CrimsonRejectedBg
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.EmeraldVerifiedBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDptTab(
    config: ElectionConfig,
    dptList: List<DptEntry>,
    claimsList: List<NimClaim>,
    isMutating: Boolean,
    onUpsertDpt: (DptEntry) -> Unit,
    onBatchImportDpt: (String, () -> Unit) -> Unit,
    onDeleteDpt: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showBatchDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<DptEntry?>(null) }

    val claimedNims = remember(claimsList) { claimsList.map { it.nim }.toSet() }
    val filtered = remember(dptList, searchQuery) {
        if (searchQuery.isBlank()) dptList
        else {
            val q = searchQuery.trim().lowercase()
            dptList.filter {
                it.nim.lowercase().contains(q) ||
                    it.fullName.lowercase().contains(q) ||
                    it.faculty.lowercase().contains(q) ||
                    it.studyProgram.lowercase().contains(q)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Summary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DptSummaryBox("Total DPT", "${dptList.size}", Modifier.weight(1f))
            DptSummaryBox("Berhak Pilih", "${dptList.count { it.eligible }}", Modifier.weight(1f))
            DptSummaryBox("Sudah Klaim", "${claimedNims.size}", Modifier.weight(1f))
        }

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    editingEntry = DptEntry(
                        faculty = config.supportedFaculties.firstOrNull().orEmpty(),
                        eligible = true
                    )
                    showAddDialog = true
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CivicNavy),
                modifier = Modifier
                    .weight(1f)
                    .testTag("add_dpt_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tambah NIM")
            }

            OutlinedButton(
                onClick = { showBatchDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("import_dpt_button")
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Impor Massal")
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Cari NIM, Nama, atau Fakultas") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (filtered.isEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Belum ada data DPT yang cocok.", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Masukkan NIM mahasiswa aktif kampus satu per satu atau gunakan Impor Massal CSV untuk memvalidasi verifikasi KTM.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            filtered.forEach { entry ->
                val isClaimed = claimedNims.contains(entry.nim)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = entry.nim,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CivicNavy
                                )
                                Surface(
                                    color = if (entry.eligible) EmeraldVerifiedBg else CrimsonRejectedBg,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = if (entry.eligible) "Aktif" else "Nonaktif",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.eligible) EmeraldVerified else CrimsonRejected,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                if (isClaimed) {
                                    Surface(
                                        color = CivicNavyContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "Diklaim",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CivicNavy,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = entry.fullName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${entry.faculty} • ${entry.studyProgram}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (entry.campusEmail.isNotBlank()) {
                                Text(
                                    text = "Email Kampus: ${entry.campusEmail}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CivicNavy
                                )
                            }
                        }
                        Switch(
                            checked = entry.eligible,
                            onCheckedChange = { newState ->
                                onUpsertDpt(entry.copy(eligible = newState))
                            }
                        )
                        IconButton(onClick = { onDeleteDpt(entry.nim) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Hapus DPT",
                                tint = CrimsonRejected
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog && editingEntry != null) {
        val initial = editingEntry!!
        var nim by remember { mutableStateOf(initial.nim) }
        var fullName by remember { mutableStateOf(initial.fullName) }
        var faculty by remember { mutableStateOf(initial.faculty) }
        var studyProgram by remember { mutableStateOf(initial.studyProgram) }
        var campusEmail by remember { mutableStateOf(initial.campusEmail) }
        var eligible by remember { mutableStateOf(initial.eligible) }
        var facultyExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isMutating) showAddDialog = false },
            title = { Text("Tambah Data Mahasiswa DPT") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nim,
                        onValueChange = { nim = it },
                        label = { Text("NIM") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Nama Lengkap") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ExposedDropdownMenuBox(
                        expanded = facultyExpanded,
                        onExpandedChange = { facultyExpanded = !facultyExpanded }
                    ) {
                        OutlinedTextField(
                            value = faculty,
                            onValueChange = { faculty = it },
                            label = { Text("Fakultas") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = facultyExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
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
                                        faculty = fac
                                        facultyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = studyProgram,
                        onValueChange = { studyProgram = it },
                        label = { Text("Program Studi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = campusEmail,
                        onValueChange = { campusEmail = it },
                        label = { Text("Email Akun Kampus (nama.angkatan@mhs.unisda.ac.id)") },
                        placeholder = { Text("nama.2024@mhs.unisda.ac.id") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Status Memiliki Hak Pilih")
                        Switch(checked = eligible, onCheckedChange = { eligible = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpsertDpt(
                            DptEntry(
                                id = nim.trim(),
                                nim = nim.trim(),
                                fullName = fullName.trim(),
                                faculty = faculty.trim(),
                                studyProgram = studyProgram.trim(),
                                campusEmail = campusEmail.trim().lowercase(),
                                eligible = eligible
                            )
                        )
                        showAddDialog = false
                    },
                    enabled = !isMutating
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }, enabled = !isMutating) {
                    Text("Batal")
                }
            }
        )
    }

    if (showBatchDialog) {
        var rawCsv by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!isMutating) showBatchDialog = false },
            title = { Text("Impor Massal DPT Kampus") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tempel daftar mahasiswa dari Excel/CSV (1 baris per mahasiswa). Kolom Email Kampus opsional untuk verifikasi otomatis tanpa KTM fisik:\nNIM;Nama Lengkap;Fakultas;Program Studi;Email Kampus",
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(
                        onClick = {
                            rawCsv = """
                                240401010;Salsa Amanda;Teknik;Teknik Sipil;salsa.2024@mhs.unisda.ac.id
                                240401011;Gilang Ramadhan;Ekonomi dan Bisnis;Akuntansi;gilang.2024@mhs.unisda.ac.id
                                230401012;Putri Maharani;Ilmu Komputer;Informatika;putri.2023@mhs.unisda.ac.id
                            """.trimIndent()
                        }
                    ) {
                        Text("Tempel Contoh Format")
                    }
                    OutlinedTextField(
                        value = rawCsv,
                        onValueChange = { rawCsv = it },
                        label = { Text("Data DPT (CSV / Titik Koma)") },
                        minLines = 6,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBatchImportDpt(rawCsv) {
                            showBatchDialog = false
                        }
                    },
                    enabled = !isMutating && rawCsv.isNotBlank()
                ) {
                    Text("Impor ke Cloud Firestore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDialog = false }, enabled = !isMutating) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun DptSummaryBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = CivicNavy)
        }
    }
}
