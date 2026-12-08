package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "soni.2024@mhs.unisda.ac.id"
const val DEFAULT_CYCLE_ID = "2026-bem-dpm"
private val UNISDA_STUDENT_EMAIL_REGEX =
    Regex("^[a-z0-9._-]+\\.(19|20)\\d{2}@mhs\\.unisda\\.ac\\.id$")

val DEFAULT_FACULTIES = listOf(
    "Teknik",
    "Ekonomi dan Bisnis",
    "Ilmu Komputer",
    "Hukum",
    "Ilmu Sosial dan Politik",
    "Kedokteran"
)

enum class ElectionCategory(
    val code: String,
    val title: String,
    val subtitle: String
) {
    BEM_UNIV(
        code = "BEM_UNIV",
        title = "BEM / Presma",
        subtitle = "Presiden & Wakil Presiden Mahasiswa Universitas"
    ),
    DPM_UNIV(
        code = "DPM_UNIV",
        title = "DPM Universitas",
        subtitle = "Dewan Perwakilan Mahasiswa Tingkat Universitas"
    ),
    DPM_FAK(
        code = "DPM_FAK",
        title = "DPM Fakultas",
        subtitle = "Dewan Perwakilan Mahasiswa Tingkat Fakultas"
    );

    companion object {
        fun fromCode(raw: String?): ElectionCategory =
            entries.firstOrNull { it.code == raw } ?: BEM_UNIV
    }
}

enum class VerificationStatus(val code: String, val label: String) {
    UNVERIFIED("unverified", "Belum Verifikasi Identitas"),
    PENDING_REVIEW("pending_review", "Menunggu Tinjauan Panitia"),
    VERIFIED("verified", "Terverifikasi DPT"),
    REJECTED("rejected", "Verifikasi Ditolak");

    companion object {
        fun fromCode(raw: String?): VerificationStatus =
            entries.firstOrNull { it.code == raw } ?: UNVERIFIED
    }
}

enum class VerificationMethod(val code: String, val label: String) {
    NONE("none", "Belum Ada"),
    KTM_OCR("ktm_ocr", "AI OCR KTM / SIAKAD"),
    CAMPUS_EMAIL("campus_email", "Akun Email Kampus"),
    MANUAL_REVIEW("manual_review", "Persetujuan Panitia");

    companion object {
        fun fromCode(raw: String?): VerificationMethod =
            entries.firstOrNull { it.code == raw } ?: NONE
    }
}

enum class VotingWindowStatus {
    OPEN,
    UPCOMING,
    ENDED,
    CLOSED_BY_ADMIN
}

@Keep
@IgnoreExtraProperties
data class ElectionConfig(
    @DocumentId val id: String = "current",
    val campusName: String = "Universitas Islam Darul 'Ulum (UNISDA)",
    val campusAliasKeywords: String = "UNISDA, Universitas Islam Darul Ulum, Lamongan",
    val nimFormatHint: String = "8-12 digit angka",
    val allowedCampusEmailDomains: List<String> = listOf("mhs.unisda.ac.id"),
    val requireCampusEmailDomain: Boolean = true,
    val enforceSingleDevicePerVoter: Boolean = true,
    val supportedFaculties: List<String> = DEFAULT_FACULTIES,
    val electionCycleId: String = DEFAULT_CYCLE_ID,
    val electionTitle: String = "Pemilu Raya Mahasiswa UNISDA 2026",
    val votingOpen: Boolean = true,
    val votingStartAt: Timestamp? = null,
    val votingEndAt: Timestamp? = null,
    val showLiveResultsToVoters: Boolean = true,
    val enableBem: Boolean = true,
    val bemScheduleText: String = "Periode Berjalan — Pemilihan BEM / Presma",
    val enableDpmUniv: Boolean = false,
    val dpmUnivScheduleText: String = "Menunggu Jadwal Universitas",
    val enableDpmFak: Boolean = false,
    val activeDpmFaculties: List<String> = listOf("Teknik", "Ilmu Komputer"),
    val dpmFakScheduleText: String = "Menunggu Jadwal Fakultas",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isEmailFromCampusDomain(email: String): Boolean {
        val cleaned = email.trim().lowercase()
        val domain = cleaned.substringAfter("@", "")
        if (domain.isBlank()) return false
        if (allowedCampusEmailDomains.isEmpty()) return true
        val domainAllowed = allowedCampusEmailDomains.any { allowed ->
            val norm = allowed.trim().lowercase().removePrefix("@")
            norm.isNotEmpty() && (domain == norm || domain.endsWith(".$norm"))
        }
        if (!domainAllowed) return false
        if (domain == "mhs.unisda.ac.id") {
            return UNISDA_STUDENT_EMAIL_REGEX.matches(cleaned)
        }
        return true
    }

    fun extractAngkatanFromEmail(email: String): String? {
        val match = UNISDA_STUDENT_EMAIL_REGEX.matchEntire(email.trim().lowercase()) ?: return null
        return match.groupValues.getOrNull(1)
    }

    fun votingWindowStatus(nowMillis: Long = System.currentTimeMillis()): VotingWindowStatus {
        if (!votingOpen) return VotingWindowStatus.CLOSED_BY_ADMIN
        val startMs = votingStartAt?.toDate()?.time
        if (startMs != null && nowMillis < startMs) return VotingWindowStatus.UPCOMING
        val endMs = votingEndAt?.toDate()?.time
        if (endMs != null && nowMillis > endMs) return VotingWindowStatus.ENDED
        return VotingWindowStatus.OPEN
    }

    fun isVotingCurrentlyOpen(nowMillis: Long = System.currentTimeMillis()): Boolean =
        votingWindowStatus(nowMillis) == VotingWindowStatus.OPEN

    fun isCategoryEnabledForVoter(
        category: ElectionCategory,
        voterFaculty: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!isVotingCurrentlyOpen(nowMillis)) return false
        return when (category) {
            ElectionCategory.BEM_UNIV -> enableBem
            ElectionCategory.DPM_UNIV -> enableDpmUniv
            ElectionCategory.DPM_FAK -> enableDpmFak && activeDpmFaculties.any {
                it.equals(voterFaculty.trim(), ignoreCase = true)
            }
        }
    }

    fun activeCategoriesForVoter(voterFaculty: String): List<ElectionCategory> = buildList {
        if (enableBem) add(ElectionCategory.BEM_UNIV)
        if (enableDpmUniv) add(ElectionCategory.DPM_UNIV)
        if (enableDpmFak && (voterFaculty.isBlank() || activeDpmFaculties.any {
                it.equals(voterFaculty.trim(), ignoreCase = true)
            })
        ) {
            add(ElectionCategory.DPM_FAK)
        }
    }

    fun scheduleLabel(category: ElectionCategory): String = when (category) {
        ElectionCategory.BEM_UNIV -> bemScheduleText.ifBlank { "Jadwal BEM / Presma" }
        ElectionCategory.DPM_UNIV -> dpmUnivScheduleText.ifBlank { "Jadwal DPM Universitas" }
        ElectionCategory.DPM_FAK -> dpmFakScheduleText.ifBlank { "Jadwal DPM Fakultas" }
    }
}

fun formatElectionTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "Belum diatur"
    val localeId = java.util.Locale.forLanguageTag("id-ID")
    val formatter = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", localeId)
    return formatter.format(timestamp.toDate())
}

@Keep
@IgnoreExtraProperties
data class AdminEmail(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val roleLabel: String = "Panitia KPU",
    val active: Boolean = true,
    val addedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DptEntry(
    @DocumentId val id: String = "",
    val nim: String = "",
    val fullName: String = "",
    val normalizedName: String = "",
    val faculty: String = "",
    val studyProgram: String = "",
    val campusEmail: String = "",
    val eligible: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NimClaim(
    @DocumentId val id: String = "",
    val nim: String = "",
    val userId: String = "",
    val faculty: String = "",
    @ServerTimestamp val claimedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeviceClaim(
    @DocumentId val id: String = "",
    val deviceHash: String = "",
    val userId: String = "",
    val emailMasked: String = "",
    val nim: String = "",
    val deviceModel: String = "",
    @ServerTimestamp val claimedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoterProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val nim: String = "",
    val fullName: String = "",
    val faculty: String = "",
    val studyProgram: String = "",
    val deviceHash: String = "",
    val verificationStatus: String = VerificationStatus.UNVERIFIED.code,
    val verificationMethod: String = VerificationMethod.NONE.code,
    val detectedCampusName: String = "",
    val ocrConfidence: Double = 0.0,
    val ocrNotes: String = "",
    val votedCategories: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: VerificationStatus
        get() = VerificationStatus.fromCode(verificationStatus)

    val methodEnum: VerificationMethod
        get() = VerificationMethod.fromCode(verificationMethod)

    fun hasVotedIn(cycleId: String, category: ElectionCategory): Boolean =
        votedCategories.contains("${cycleId}_${category.code}")
}

@Keep
@IgnoreExtraProperties
data class FeaturedProgram(
    val title: String = "",
    val description: String = ""
)

@Keep
@IgnoreExtraProperties
data class Candidate(
    @DocumentId val id: String = "",
    val category: String = ElectionCategory.BEM_UNIV.code,
    val faculty: String = "",
    val ballotNumber: Long = 1L,
    val leaderName: String = "",
    val deputyName: String = "",
    val tagline: String = "",
    val vision: String = "",
    val missions: List<String> = emptyList(),
    val featuredPrograms: List<FeaturedProgram> = emptyList(),
    val active: Boolean = true,
    val voteCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ElectionCategory
        get() = ElectionCategory.fromCode(category)

    val displayPairName: String
        get() = if (deputyName.isBlank()) leaderName else "$leaderName & $deputyName"
}

@Keep
@IgnoreExtraProperties
data class BallotReceipt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nim: String = "",
    val electionCycleId: String = "",
    val category: String = ElectionCategory.BEM_UNIV.code,
    val faculty: String = "",
    val deviceHash: String = "",
    val receiptHash: String = "",
    @ServerTimestamp val votedAt: Timestamp? = null
) {
    val categoryEnum: ElectionCategory
        get() = ElectionCategory.fromCode(category)
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorLabel: String = "",
    val actionType: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class KtmOcrResult(
    val isValidKtm: Boolean,
    val matchesTargetCampus: Boolean,
    val detectedCampusName: String,
    val nim: String,
    val fullName: String,
    val faculty: String,
    val studyProgram: String,
    val confidenceScore: Int,
    val notes: String
)

sealed interface KtmVerificationOutcome {
    data class Verified(val nim: String, val fullName: String, val faculty: String) : KtmVerificationOutcome
    data class NeedsReviewOrCorrection(val reason: String, val dptMatchFound: Boolean, val suggestedFaculty: String) : KtmVerificationOutcome
    data class Rejected(val reason: String) : KtmVerificationOutcome
}

sealed interface CampusAccountOutcome {
    data class Verified(val nim: String, val fullName: String, val faculty: String) : CampusAccountOutcome
    data class NeedsAlternativeOrReview(
        val nim: String,
        val fullName: String,
        val faculty: String,
        val reason: String
    ) : CampusAccountOutcome
    data class Rejected(val reason: String) : CampusAccountOutcome
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
