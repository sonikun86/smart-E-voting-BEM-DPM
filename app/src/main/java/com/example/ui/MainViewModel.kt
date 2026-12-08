package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountBoundToOtherDeviceException
import com.example.data.AdminEmail
import com.example.data.AuditLog
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.BallotReceipt
import com.example.data.CampusAccountOutcome
import com.example.data.Candidate
import com.example.data.DeviceBindingInfo
import com.example.data.DeviceClaim
import com.example.data.DeviceLockedByOtherAccountException
import com.example.data.DptEntry
import com.example.data.ElectionConfig
import com.example.data.KtmOcrResult
import com.example.data.KtmOcrService
import com.example.data.KtmVerificationOutcome
import com.example.data.NimClaim
import com.example.data.UiState
import com.example.data.VoterProfile
import com.example.data.VotingRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface OcrUiState {
    data object Idle : OcrUiState
    data class Analyzing(val imageUri: Uri) : OcrUiState
    data class ResultReady(
        val imageUri: Uri,
        val ocrResult: KtmOcrResult,
        val outcome: KtmVerificationOutcome
    ) : OcrUiState
    data class Error(val message: String, val imageUri: Uri? = null) : OcrUiState
}

sealed interface DeviceBindingGateState {
    data object Checking : DeviceBindingGateState
    data object Allowed : DeviceBindingGateState
    data class LockedToOtherAccount(
        val boundEmailMasked: String,
        val boundNim: String,
        val boundDeviceModel: String
    ) : DeviceBindingGateState
    data object AccountBoundToOtherDevice : DeviceBindingGateState
    data class Error(val message: String) : DeviceBindingGateState
}

data class FeedbackBanner(
    val message: String,
    val isError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: VotingRepository,
    private val ocrService: KtmOcrService,
    val deviceInfo: DeviceBindingInfo,
    val currentUserId: String,
    val currentUserEmail: String,
    private val isEmailVerified: Boolean
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Stream error", root)
                emit(UiState.Error(root.localizedMessage ?: "Gagal memuat data dari server."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial
            )

    private val isAdminState: StateFlow<Boolean?> =
        repository.observeIsAdmin(currentUserId, currentUserEmail, isEmailVerified)
            .map<Boolean, Boolean?> { it }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = null
            )

    val isAdmin: StateFlow<Boolean> = isAdminState
        .map { it == true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = false
        )

    val isPrimaryAdmin: StateFlow<Boolean> = isAdmin
        .map { admin ->
            admin &&
                isEmailVerified &&
                currentUserEmail.trim().equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = false
        )

    val electionConfigState: StateFlow<UiState<ElectionConfig>> =
        repository.observeElectionConfig().toUiStateFlow()

    val voterProfileState: StateFlow<UiState<VoterProfile?>> =
        repository.observeVoterProfile(currentUserId).toUiStateFlow()

    val deviceClaimState: StateFlow<UiState<DeviceClaim?>> =
        repository.observeDeviceClaim(deviceInfo.deviceHash).toUiStateFlow()

    val candidatesState: StateFlow<UiState<List<Candidate>>> =
        repository.observeActiveCandidates().toUiStateFlow()

    val myReceiptsState: StateFlow<UiState<List<BallotReceipt>>> =
        repository.observeMyReceipts(currentUserId).toUiStateFlow()

    // Admin-only reactive streams (never subscribed unless isAdmin == true)
    val adminDptList: StateFlow<List<DptEntry>> = isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAllDpt() else flowOf(emptyList()) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Admin DPT stream error", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminClaimsList: StateFlow<List<NimClaim>> = isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAllClaims() else flowOf(emptyList()) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminDeviceClaims: StateFlow<List<DeviceClaim>> = isPrimaryAdmin
        .flatMapLatest { primary -> if (primary) repository.observeAllDeviceClaims() else flowOf(emptyList()) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminVotersList: StateFlow<List<VoterProfile>> = isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAllVoters() else flowOf(emptyList()) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllCandidates: StateFlow<List<Candidate>> = isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAllCandidatesForAdmin() else flowOf(emptyList()) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAuditLogs: StateFlow<List<AuditLog>> = isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAuditLogs() else flowOf(emptyList()) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminEmailsList: StateFlow<List<AdminEmail>> = isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAdminEmails() else flowOf(emptyList()) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _deviceBindOverrideState = MutableStateFlow<DeviceBindingGateState?>(null)
    private var attemptedAutoBind = false

    val deviceBindingGateState: StateFlow<DeviceBindingGateState> = combine(
        isAdminState,
        electionConfigState,
        voterProfileState,
        deviceClaimState,
        _deviceBindOverrideState
    ) { adminFlag, cfgState, vtrState, devState, overrideState ->
        if (adminFlag == null) return@combine DeviceBindingGateState.Checking

        if (cfgState is UiState.Error) {
            return@combine DeviceBindingGateState.Error(cfgState.message)
        }
        if (devState is UiState.Error) {
            return@combine DeviceBindingGateState.Error(devState.message)
        }
        if (cfgState !is UiState.Success || vtrState !is UiState.Success || devState !is UiState.Success) {
            return@combine DeviceBindingGateState.Checking
        }

        val config = cfgState.data
        val blockedByDomain = !adminFlag &&
            config.requireCampusEmailDomain &&
            config.allowedCampusEmailDomains.isNotEmpty() &&
            !config.isEmailFromCampusDomain(currentUserEmail)
        if (blockedByDomain || !config.enforceSingleDevicePerVoter) {
            return@combine DeviceBindingGateState.Allowed
        }

        val claim = devState.data
        val voter = vtrState.data

        if (claim != null && claim.userId != currentUserId) {
            return@combine DeviceBindingGateState.LockedToOtherAccount(
                boundEmailMasked = claim.emailMasked,
                boundNim = claim.nim,
                boundDeviceModel = claim.deviceModel
            )
        }
        if (voter != null && voter.deviceHash.isNotBlank() && voter.deviceHash != deviceInfo.deviceHash) {
            return@combine DeviceBindingGateState.AccountBoundToOtherDevice
        }
        if (overrideState != null) {
            return@combine overrideState
        }
        if (claim == null || voter == null || voter.deviceHash.isBlank()) {
            return@combine DeviceBindingGateState.Checking
        }
        DeviceBindingGateState.Allowed
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DeviceBindingGateState.Checking
    )

    private val _ocrState = MutableStateFlow<OcrUiState>(OcrUiState.Idle)
    val ocrState: StateFlow<OcrUiState> = _ocrState.asStateFlow()

    private val _campusOutcome = MutableStateFlow<CampusAccountOutcome?>(null)
    val campusOutcome: StateFlow<CampusAccountOutcome?> = _campusOutcome.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _feedback = MutableStateFlow<FeedbackBanner?>(null)
    val feedback: StateFlow<FeedbackBanner?> = _feedback.asStateFlow()

    private val _lastReceipt = MutableStateFlow<BallotReceipt?>(null)
    val lastReceipt: StateFlow<BallotReceipt?> = _lastReceipt.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureVoterProfileExists(currentUserId, currentUserEmail)
        }
        viewModelScope.launch {
            combine(
                isAdminState,
                electionConfigState,
                voterProfileState,
                deviceClaimState
            ) { adminFlag, cfgState, vtrState, devState ->
                if (adminFlag == null) return@combine false
                val config = (cfgState as? UiState.Success)?.data ?: return@combine false
                if (vtrState !is UiState.Success || devState !is UiState.Success) return@combine false
                val blockedByDomain = !adminFlag &&
                    config.requireCampusEmailDomain &&
                    config.allowedCampusEmailDomains.isNotEmpty() &&
                    !config.isEmailFromCampusDomain(currentUserEmail)
                if (blockedByDomain || !config.enforceSingleDevicePerVoter) return@combine false
                val claim = devState.data
                val voter = vtrState.data
                if (claim != null && claim.userId != currentUserId) return@combine false
                if (voter != null && voter.deviceHash.isNotBlank() && voter.deviceHash != deviceInfo.deviceHash) {
                    return@combine false
                }
                claim == null || voter == null || voter.deviceHash.isBlank()
            }.collect { needsBind ->
                if (needsBind && !attemptedAutoBind) {
                    attemptedAutoBind = true
                    performDeviceBinding()
                }
            }
        }
    }

    private suspend fun performDeviceBinding() {
        val result = repository.bindDeviceToStudent(
            uid = currentUserId,
            email = currentUserEmail,
            deviceInfo = deviceInfo
        )
        result.onSuccess {
            _deviceBindOverrideState.value = null
        }.onFailure { err ->
            _deviceBindOverrideState.value = when (err) {
                is DeviceLockedByOtherAccountException -> DeviceBindingGateState.LockedToOtherAccount(
                    boundEmailMasked = err.boundEmailMasked,
                    boundNim = err.boundNim,
                    boundDeviceModel = err.boundDeviceModel
                )
                is AccountBoundToOtherDeviceException -> DeviceBindingGateState.AccountBoundToOtherDevice
                else -> DeviceBindingGateState.Error(
                    err.localizedMessage ?: "Gagal memverifikasi ikatan perangkat."
                )
            }
        }
    }

    fun retryDeviceBinding() {
        viewModelScope.launch {
            _deviceBindOverrideState.value = null
            attemptedAutoBind = true
            performDeviceBinding()
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun clearLastReceipt() {
        _lastReceipt.value = null
    }

    fun clearCampusOutcome() {
        _campusOutcome.value = null
    }

    fun resetOcr() {
        _ocrState.value = OcrUiState.Idle
    }

    fun verifyByCampusAccount(nim: String) {
        val config = (electionConfigState.value as? UiState.Success)?.data ?: ElectionConfig()
        val existingVoter = (voterProfileState.value as? UiState.Success)?.data

        viewModelScope.launch {
            _isMutating.value = true
            _campusOutcome.value = null
            val res = repository.verifyWithCampusAccount(
                uid = currentUserId,
                email = currentUserEmail,
                emailVerified = isEmailVerified,
                inputNim = nim,
                config = config,
                existingVoter = existingVoter,
                deviceInfo = deviceInfo
            )
            _isMutating.value = false
            res.onSuccess { outcome ->
                _campusOutcome.value = outcome
                if (outcome is CampusAccountOutcome.Verified) {
                    _feedback.value = FeedbackBanner(
                        "Akun kampus NIM ${outcome.nim} terverifikasi! Tidak perlu KTM fisik."
                    )
                }
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal memverifikasi akun kampus.",
                    isError = true
                )
            }
        }
    }

    fun analyzeAndVerifyKtm(context: Context, imageUri: Uri) {
        val config = (electionConfigState.value as? UiState.Success)?.data ?: ElectionConfig()
        val existingVoter = (voterProfileState.value as? UiState.Success)?.data

        viewModelScope.launch {
            _ocrState.value = OcrUiState.Analyzing(imageUri)
            val ocrResult = ocrService.analyzeKtmUri(context, imageUri, config)
            ocrResult.onFailure { err ->
                _ocrState.value = OcrUiState.Error(
                    err.localizedMessage ?: "Gagal menganalisis bukti KTM / SIAKAD.",
                    imageUri
                )
                return@launch
            }

            val parsed = ocrResult.getOrThrow()
            val verifyRes = repository.verifyAndClaimNim(
                uid = currentUserId,
                email = currentUserEmail,
                ocr = parsed,
                config = config,
                existingVoter = existingVoter,
                deviceInfo = deviceInfo
            )
            verifyRes.onSuccess { outcome ->
                _ocrState.value = OcrUiState.ResultReady(imageUri, parsed, outcome)
                if (outcome is KtmVerificationOutcome.Verified) {
                    _feedback.value = FeedbackBanner(
                        "NIM ${outcome.nim} terverifikasi! Bilik suara kini terbuka."
                    )
                }
            }.onFailure { err ->
                _ocrState.value = OcrUiState.Error(
                    err.localizedMessage ?: "Gagal memverifikasi terhadap database DPT.",
                    imageUri
                )
            }
        }
    }

    fun submitManualReview(
        correctedNim: String,
        correctedName: String,
        correctedFaculty: String,
        note: String
    ) {
        val currentOcr = (_ocrState.value as? OcrUiState.ResultReady)?.ocrResult
        val existingVoter = (voterProfileState.value as? UiState.Success)?.data

        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.submitManualReview(
                uid = currentUserId,
                email = currentUserEmail,
                ocr = currentOcr,
                correctedNim = correctedNim,
                correctedName = correctedName,
                correctedFaculty = correctedFaculty,
                note = note,
                existingVoter = existingVoter
            )
            _isMutating.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner(
                    "Pengajuan verifikasi dikirim ke Panitia. Tunggu persetujuan."
                )
                _ocrState.value = OcrUiState.Idle
                _campusOutcome.value = null
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal mengirim pengajuan verifikasi.",
                    isError = true
                )
            }
        }
    }

    fun castVote(candidate: Candidate) {
        val voter = (voterProfileState.value as? UiState.Success)?.data ?: return
        val config = (electionConfigState.value as? UiState.Success)?.data ?: return

        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.castBallot(
                uid = currentUserId,
                voter = voter,
                config = config,
                candidate = candidate,
                deviceInfo = deviceInfo
            )
            _isMutating.value = false
            res.onSuccess { receipt ->
                _lastReceipt.value = receipt
                _feedback.value = FeedbackBanner(
                    "Suara sah untuk ${candidate.categoryEnum.title} berhasil dicatat!"
                )
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal mengirim suara.",
                    isError = true
                )
            }
        }
    }

    // --- Admin Actions ---

    fun saveElectionConfig(config: ElectionConfig) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.saveElectionConfig(config, currentUserEmail.ifBlank { currentUserId })
            _isMutating.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner("Pengaturan pemilu & kebijakan perangkat berhasil disimpan.")
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal menyimpan pengaturan.",
                    isError = true
                )
            }
        }
    }

    fun saveCandidate(candidate: Candidate, isNew: Boolean) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.saveCandidate(candidate, isNew, currentUserEmail.ifBlank { currentUserId })
            _isMutating.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner(
                    if (isNew) "Paslon baru berhasil ditambahkan." else "Data paslon berhasil diperbarui."
                )
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal menyimpan paslon.",
                    isError = true
                )
            }
        }
    }

    fun deleteCandidate(candidate: Candidate) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteCandidate(candidate, currentUserEmail.ifBlank { currentUserId })
            _isMutating.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner("Paslon berhasil dihapus.")
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal menghapus paslon.",
                    isError = true
                )
            }
        }
    }

    fun upsertDptEntry(entry: DptEntry) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.upsertDptEntry(entry, currentUserEmail.ifBlank { currentUserId })
            _isMutating.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner("Data DPT NIM ${entry.nim} tersimpan.")
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal menyimpan DPT.",
                    isError = true
                )
            }
        }
    }

    fun batchImportDpt(rawText: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.batchImportDpt(rawText, currentUserEmail.ifBlank { currentUserId })
            _isMutating.value = false
            res.onSuccess { count ->
                _feedback.value = FeedbackBanner("$count data mahasiswa berhasil diimpor ke DPT.")
                onComplete()
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal impor massal DPT.",
                    isError = true
                )
            }
        }
    }

    fun deleteDptEntry(nim: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteDptEntry(nim, currentUserEmail.ifBlank { currentUserId })
            _isMutating.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner("NIM $nim dihapus dari DPT.")
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal menghapus NIM.",
                    isError = true
                )
            }
        }
    }

    fun reviewVoter(voter: VoterProfile, approve: Boolean, note: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.reviewVoterSubmission(
                voter = voter,
                approve = approve,
                adminNote = note,
                actorLabel = currentUserEmail.ifBlank { currentUserId }
            )
            _isMutating.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner(
                    if (approve) "Verifikasi NIM ${voter.nim} disetujui."
                    else "Verifikasi NIM ${voter.nim} ditolak."
                )
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal memproses tinjauan.",
                    isError = true
                )
            }
        }
    }

    fun saveAdminEmail(
        email: String,
        displayName: String,
        roleLabel: String,
        active: Boolean
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.saveAdminEmail(
                email = email,
                displayName = displayName,
                roleLabel = roleLabel,
                active = active,
                actorLabel = currentUserEmail.ifBlank { currentUserId }
            )
            _isMutating.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner("Akses admin Panitia untuk $email diperbarui.")
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal memperbarui akses admin.",
                    isError = true
                )
            }
        }
    }

    fun deleteAdminEmail(email: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteAdminEmail(email, currentUserEmail.ifBlank { currentUserId })
            _isMutating.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner("Akses admin untuk $email dicabut.")
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal mencabut akses admin.",
                    isError = true
                )
            }
        }
    }

    fun resetDeviceBinding(claim: DeviceClaim) {
        if (!isPrimaryAdmin.value) {
            _feedback.value = FeedbackBanner(
                "Hanya akun administrator utama yang dapat membuka kunci perangkat.",
                isError = true
            )
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.resetDeviceBinding(claim, currentUserEmail.ifBlank { currentUserId })
            _isMutating.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner(
                    "Kunci perangkat ${claim.deviceModel} (${claim.emailMasked}) telah dilepas."
                )
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal melepas kunci perangkat.",
                    isError = true
                )
            }
        }
    }

    fun resetAllDeviceBindings() {
        if (!isPrimaryAdmin.value) {
            _feedback.value = FeedbackBanner(
                "Hanya akun administrator utama yang dapat mereset seluruh kunci perangkat.",
                isError = true
            )
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.resetAllDeviceBindings(
                excludeDeviceHash = deviceInfo.deviceHash,
                actorLabel = currentUserEmail.ifBlank { currentUserId }
            )
            _isMutating.value = false
            res.onSuccess { count ->
                _feedback.value = FeedbackBanner(
                    if (count > 0) "$count kunci perangkat telah dilepas untuk periode baru."
                    else "Tidak ada kunci perangkat lain yang perlu direset."
                )
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal mereset seluruh kunci perangkat.",
                    isError = true
                )
            }
        }
    }

    fun seedSampleData() {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.seedSampleElectionData(currentUserEmail.ifBlank { currentUserId })
            _isMutating.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner("Data contoh paslon & DPT berhasil dimuat ke Firestore.")
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.localizedMessage ?: "Gagal memuat data contoh.",
                    isError = true
                )
            }
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}
