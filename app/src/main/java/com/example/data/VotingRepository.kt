package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class DeviceLockedByOtherAccountException(
    val boundEmailMasked: String,
    val boundNim: String,
    val boundDeviceModel: String
) : IllegalStateException(
    "Perangkat ini sudah terikat dengan akun ${boundEmailMasked.ifBlank { "mahasiswa lain" }}."
)

class AccountBoundToOtherDeviceException : IllegalStateException(
    "Akun mahasiswa Anda sudah terikat pada perangkat HP lain. Hubungi Panitia KPU jika perlu reset perangkat."
)

class VotingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan akun kampus terlebih dahulu.")

    private fun sanitizeId(raw: String): String =
        raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "")

    private fun normalizeName(raw: String): String =
        raw.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun isNameSimilar(ocrName: String, dptName: String): Boolean {
        val a = normalizeName(ocrName)
        val b = normalizeName(dptName)
        if (a.isBlank() || b.isBlank()) return false
        if (a == b || a.contains(b) || b.contains(a)) return true

        val tokensA = a.split(" ").filter { it.length >= 2 }.toSet()
        val tokensB = b.split(" ").filter { it.length >= 2 }.toSet()
        if (tokensA.isEmpty() || tokensB.isEmpty()) return false
        val intersection = tokensA.intersect(tokensB).size
        val ratio = intersection.toDouble() / maxOf(tokensA.size, tokensB.size).toDouble()
        return ratio >= 0.65
    }

    private fun <T> Flow<T>.guardFirestoreErrors(
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser != null) {
            handleFirestoreError(toLog, operationType, path)
        }
        throw error
    }

    fun observeElectionConfig(): Flow<ElectionConfig> =
        db.collection("electionConfig").document("current")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        ElectionConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: ElectionConfig()
                } else {
                    ElectionConfig()
                }
            }
            .guardFirestoreErrors(OperationType.GET, "electionConfig/current")

    fun observeVoterProfile(uid: String): Flow<VoterProfile?> =
        db.collection("voters").document(uid)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        VoterProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .guardFirestoreErrors(OperationType.GET, "voters/$uid")

    fun observeActiveCandidates(): Flow<List<Candidate>> =
        db.collection("candidates")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Candidate::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(compareBy({ it.category }, { it.faculty }, { it.ballotNumber }))
            }
            .guardFirestoreErrors(OperationType.LIST, "candidates")

    fun observeMyReceipts(uid: String): Flow<List<BallotReceipt>> =
        db.collection("ballotReceipts")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    BallotReceipt::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .guardFirestoreErrors(OperationType.LIST, "ballotReceipts")

    fun observeIsAdmin(uid: String, email: String?, emailVerified: Boolean): Flow<Boolean> {
        val cleanEmail = email?.trim()?.lowercase().orEmpty()
        val isBootstrapped = emailVerified &&
            cleanEmail.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)

        val adminUidFlow = db.collection("admins").document(uid)
            .snapshots()
            .map { snapshot -> snapshot.exists() }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(false)
            }

        val adminEmailFlow = if (emailVerified && cleanEmail.contains("@")) {
            db.collection("adminEmails").document(cleanEmail)
                .snapshots()
                .map { snapshot -> snapshot.exists() && (snapshot.getBoolean("active") == true) }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(false)
                }
        } else {
            kotlinx.coroutines.flow.flowOf(false)
        }

        return combine(adminUidFlow, adminEmailFlow) { byUid, byEmail ->
            isBootstrapped || byUid || byEmail
        }
    }

    fun observeAdminEmails(): Flow<List<AdminEmail>> =
        db.collection("adminEmails")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AdminEmail::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.email.lowercase() }
            }
            .guardFirestoreErrors(OperationType.LIST, "adminEmails")

    fun observeAllDpt(): Flow<List<DptEntry>> =
        db.collection("dpt")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    DptEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.nim }
            }
            .guardFirestoreErrors(OperationType.LIST, "dpt")

    fun observeAllClaims(): Flow<List<NimClaim>> =
        db.collection("nimClaims")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    NimClaim::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .guardFirestoreErrors(OperationType.LIST, "nimClaims")

    fun observeDeviceClaim(deviceHash: String): Flow<DeviceClaim?> =
        db.collection("deviceClaims").document(deviceHash)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        DeviceClaim::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .guardFirestoreErrors(OperationType.GET, "deviceClaims/$deviceHash")

    fun observeAllDeviceClaims(): Flow<List<DeviceClaim>> =
        db.collection("deviceClaims")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    DeviceClaim::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .guardFirestoreErrors(OperationType.LIST, "deviceClaims")

    fun observeAllVoters(): Flow<List<VoterProfile>> =
        db.collection("voters")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    VoterProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .guardFirestoreErrors(OperationType.LIST, "voters")

    fun observeAllCandidatesForAdmin(): Flow<List<Candidate>> =
        db.collection("candidates")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Candidate::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(compareBy({ it.category }, { it.faculty }, { it.ballotNumber }))
            }
            .guardFirestoreErrors(OperationType.LIST, "candidates")

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        db.collection("auditLogs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AuditLog::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .guardFirestoreErrors(OperationType.LIST, "auditLogs")

    fun observeDptClaimStats(isAdminFlow: Flow<Boolean>): Flow<Pair<Int, Int>> =
        combine(isAdminFlow, observeAllDpt(), observeAllClaims()) { admin, dpt, claims ->
            if (!admin) 0 to 0
            else dpt.count { it.eligible } to claims.size
        }

    suspend fun ensureVoterProfileExists(uid: String, email: String): Result<Unit> {
        val path = "voters/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Sesi pengguna berubah." }
            val docRef = db.collection("voters").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to email.take(150),
                        "nim" to "",
                        "fullName" to "",
                        "faculty" to "",
                        "studyProgram" to "",
                        "deviceHash" to "",
                        "verificationStatus" to VerificationStatus.UNVERIFIED.code,
                        "verificationMethod" to VerificationMethod.NONE.code,
                        "detectedCampusName" to "",
                        "ocrConfidence" to 0,
                        "ocrNotes" to "",
                        "votedCategories" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun bindDeviceToStudent(
        uid: String,
        email: String,
        deviceInfo: DeviceBindingInfo
    ): Result<DeviceClaim> {
        val deviceRef = db.collection("deviceClaims").document(deviceInfo.deviceHash)
        val voterRef = db.collection("voters").document(uid)
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Sesi pengguna berubah." }

            val deviceSnap = deviceRef.get().await()
            val voterSnap = voterRef.get().await()

            if (deviceSnap.exists()) {
                val existingClaim = deviceSnap.toObject(
                    DeviceClaim::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: DeviceClaim(
                    id = deviceInfo.deviceHash,
                    deviceHash = deviceInfo.deviceHash,
                    userId = deviceSnap.getString("userId").orEmpty(),
                    emailMasked = deviceSnap.getString("emailMasked").orEmpty(),
                    nim = deviceSnap.getString("nim").orEmpty(),
                    deviceModel = deviceSnap.getString("deviceModel").orEmpty()
                )
                if (existingClaim.userId != uid) {
                    return Result.failure(
                        DeviceLockedByOtherAccountException(
                            boundEmailMasked = existingClaim.emailMasked,
                            boundNim = existingClaim.nim,
                            boundDeviceModel = existingClaim.deviceModel
                        )
                    )
                }
                val existingVoterDevice = voterSnap.getString("deviceHash").orEmpty()
                if (!voterSnap.exists()) {
                    voterRef.set(
                        mapOf(
                            "userId" to uid,
                            "email" to email.take(150),
                            "nim" to "",
                            "fullName" to "",
                            "faculty" to "",
                            "studyProgram" to "",
                            "deviceHash" to deviceInfo.deviceHash,
                            "verificationStatus" to VerificationStatus.UNVERIFIED.code,
                            "verificationMethod" to VerificationMethod.NONE.code,
                            "detectedCampusName" to "",
                            "ocrConfidence" to 0,
                            "ocrNotes" to "",
                            "votedCategories" to emptyList<String>(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else if (existingVoterDevice.isBlank()) {
                    voterRef.update(
                        mapOf(
                            "deviceHash" to deviceInfo.deviceHash,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else if (existingVoterDevice != deviceInfo.deviceHash) {
                    return Result.failure(AccountBoundToOtherDeviceException())
                }
                return Result.success(existingClaim)
            }

            val existingVoterDevice = voterSnap.getString("deviceHash").orEmpty()
            if (existingVoterDevice.isNotBlank() && existingVoterDevice != deviceInfo.deviceHash) {
                return Result.failure(AccountBoundToOtherDeviceException())
            }

            val maskedEmail = DeviceIdentifier.maskEmail(email)
            val batch = db.batch()
            if (!voterSnap.exists()) {
                batch.set(
                    voterRef,
                    mapOf(
                        "userId" to uid,
                        "email" to email.take(150),
                        "nim" to "",
                        "fullName" to "",
                        "faculty" to "",
                        "studyProgram" to "",
                        "deviceHash" to deviceInfo.deviceHash,
                        "verificationStatus" to VerificationStatus.UNVERIFIED.code,
                        "verificationMethod" to VerificationMethod.NONE.code,
                        "detectedCampusName" to "",
                        "ocrConfidence" to 0,
                        "ocrNotes" to "",
                        "votedCategories" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (existingVoterDevice.isBlank()) {
                batch.update(
                    voterRef,
                    mapOf(
                        "deviceHash" to deviceInfo.deviceHash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                deviceRef,
                mapOf(
                    "deviceHash" to deviceInfo.deviceHash,
                    "userId" to uid,
                    "emailMasked" to maskedEmail,
                    "nim" to (voterSnap.getString("nim") ?: ""),
                    "deviceModel" to deviceInfo.deviceModel,
                    "claimedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                DeviceClaim(
                    id = deviceInfo.deviceHash,
                    deviceHash = deviceInfo.deviceHash,
                    userId = uid,
                    emailMasked = maskedEmail,
                    nim = voterSnap.getString("nim").orEmpty(),
                    deviceModel = deviceInfo.deviceModel
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "deviceClaims/${deviceInfo.deviceHash}")
            Result.failure(e)
        }
    }

    suspend fun verifyAndClaimNim(
        uid: String,
        email: String,
        ocr: KtmOcrResult,
        config: ElectionConfig,
        existingVoter: VoterProfile?,
        deviceInfo: DeviceBindingInfo
    ): Result<KtmVerificationOutcome> {
        val cleanNim = sanitizeId(ocr.nim)
        if (!ocr.isValidKtm) {
            return Result.success(
                KtmVerificationOutcome.Rejected(
                    ocr.notes.ifBlank {
                        "Gambar tidak dikenali sebagai Kartu Tanda Mahasiswa (KTM) yang sah."
                    }
                )
            )
        }
        if (!ocr.matchesTargetCampus) {
            return Result.success(
                KtmVerificationOutcome.Rejected(
                    "KTM terdeteksi berasal dari \"${ocr.detectedCampusName}\", bukan kampus resmi \"${config.campusName}\"."
                )
            )
        }
        if (cleanNim.length < 3 || cleanNim.length > 32) {
            return Result.success(
                KtmVerificationOutcome.NeedsReviewOrCorrection(
                    reason = "NIM tidak terbaca lengkap (${ocr.nim}). Silakan periksa NIM atau foto ulang.",
                    dptMatchFound = false,
                    suggestedFaculty = ocr.faculty
                )
            )
        }

        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Sesi akun berubah." }

            if (existingVoter?.statusEnum == VerificationStatus.VERIFIED) {
                return Result.success(
                    KtmVerificationOutcome.Verified(
                        existingVoter.nim,
                        existingVoter.fullName,
                        existingVoter.faculty
                    )
                )
            }

            val dptSnap = db.collection("dpt").document(cleanNim).get().await()
            if (!dptSnap.exists()) {
                return Result.success(
                    KtmVerificationOutcome.Rejected(
                        "NIM $cleanNim tidak terdaftar di Daftar Pemilih Tetap (DPT) ${config.campusName}."
                    )
                )
            }

            val dpt = dptSnap.toObject(
                DptEntry::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.success(
                KtmVerificationOutcome.Rejected("Data DPT untuk NIM $cleanNim tidak valid.")
            )

            if (!dpt.eligible) {
                return Result.success(
                    KtmVerificationOutcome.Rejected(
                        "NIM $cleanNim berstatus nonaktif / tidak memiliki hak pilih pada periode ini."
                    )
                )
            }

            val claimSnap = db.collection("nimClaims").document(cleanNim).get().await()
            if (claimSnap.exists()) {
                val claimedBy = claimSnap.getString("userId").orEmpty()
                if (claimedBy != uid) {
                    return Result.success(
                        KtmVerificationOutcome.Rejected(
                            "NIM $cleanNim sudah terhubung dengan akun kampus lain dan hanya boleh memilih 1 kali."
                        )
                    )
                }
            }

            val nameMatches = isNameSimilar(ocr.fullName, dpt.fullName)
            if (!nameMatches || ocr.confidenceScore < 60) {
                return Result.success(
                    KtmVerificationOutcome.NeedsReviewOrCorrection(
                        reason = if (!nameMatches) {
                            "NIM $cleanNim terdaftar atas nama ${dpt.fullName}, namun OCR membaca \"${ocr.fullName}\". Anda dapat mengajukan tinjauan Panitia atau memindai ulang."
                        } else {
                            "Skor kejelasan foto KTM (${ocr.confidenceScore}%) terlalu rendah. Pindai ulang di tempat terang atau ajukan tinjauan Panitia."
                        },
                        dptMatchFound = true,
                        suggestedFaculty = dpt.faculty
                    )
                )
            }

            val deviceRef = db.collection("deviceClaims").document(deviceInfo.deviceHash)
            val deviceSnap = deviceRef.get().await()
            if (config.enforceSingleDevicePerVoter) {
                if (deviceSnap.exists() && deviceSnap.getString("userId") != uid) {
                    val otherEmail = deviceSnap.getString("emailMasked").orEmpty()
                    return Result.success(
                        KtmVerificationOutcome.Rejected(
                            "Perangkat ini sudah terdaftar untuk akun $otherEmail. 1 perangkat hanya dapat digunakan untuk 1 NIM / 1 akun mahasiswa."
                        )
                    )
                }
                if (!existingVoter?.deviceHash.isNullOrBlank() && existingVoter?.deviceHash != deviceInfo.deviceHash) {
                    return Result.success(
                        KtmVerificationOutcome.Rejected(
                            "Akun Anda sudah terikat ke perangkat HP lain. Hubungi Panitia KPU jika perlu reset perangkat."
                        )
                    )
                }
            }

            val voterRef = db.collection("voters").document(uid)
            val claimRef = db.collection("nimClaims").document(cleanNim)
            val auditRef = db.collection("auditLogs").document()

            val batch = db.batch()
            val boundDeviceHash = existingVoter?.deviceHash?.ifBlank { deviceInfo.deviceHash } ?: deviceInfo.deviceHash
            val voterPayload = mapOf(
                "userId" to uid,
                "email" to email.take(150),
                "nim" to dpt.nim,
                "fullName" to dpt.fullName,
                "faculty" to dpt.faculty,
                "studyProgram" to dpt.studyProgram,
                "deviceHash" to boundDeviceHash,
                "verificationStatus" to VerificationStatus.VERIFIED.code,
                "verificationMethod" to VerificationMethod.KTM_OCR.code,
                "detectedCampusName" to ocr.detectedCampusName.take(120),
                "ocrConfidence" to ocr.confidenceScore,
                "ocrNotes" to "Verifikasi AI OCR otomatis cocok DPT (Skor ${ocr.confidenceScore}%).",
                "votedCategories" to (existingVoter?.votedCategories ?: emptyList()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingVoter == null) {
                batch.set(voterRef, voterPayload)
            } else {
                batch.update(
                    voterRef,
                    mapOf(
                        "nim" to dpt.nim,
                        "fullName" to dpt.fullName,
                        "faculty" to dpt.faculty,
                        "studyProgram" to dpt.studyProgram,
                        "deviceHash" to boundDeviceHash,
                        "verificationStatus" to VerificationStatus.VERIFIED.code,
                        "verificationMethod" to VerificationMethod.KTM_OCR.code,
                        "detectedCampusName" to ocr.detectedCampusName.take(120),
                        "ocrConfidence" to ocr.confidenceScore,
                        "ocrNotes" to "Verifikasi AI OCR otomatis cocok DPT (Skor ${ocr.confidenceScore}%).",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (!deviceSnap.exists()) {
                batch.set(
                    deviceRef,
                    mapOf(
                        "deviceHash" to boundDeviceHash,
                        "userId" to uid,
                        "emailMasked" to DeviceIdentifier.maskEmail(email),
                        "nim" to dpt.nim,
                        "deviceModel" to deviceInfo.deviceModel,
                        "claimedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (deviceSnap.getString("userId") == uid) {
                batch.update(
                    deviceRef,
                    mapOf(
                        "nim" to dpt.nim,
                        "deviceModel" to deviceInfo.deviceModel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (!claimSnap.exists()) {
                batch.set(
                    claimRef,
                    mapOf(
                        "nim" to dpt.nim,
                        "userId" to uid,
                        "faculty" to dpt.faculty,
                        "claimedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to uid,
                    "actorLabel" to dpt.nim,
                    "actionType" to "KTM_VERIFIED",
                    "summary" to "KTM NIM ${dpt.nim} (${dpt.faculty}) terverifikasi otomatis via AI OCR (${ocr.confidenceScore}%).",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(KtmVerificationOutcome.Verified(dpt.nim, dpt.fullName, dpt.faculty))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "voters/$uid & nimClaims/$cleanNim")
            Result.failure(e)
        }
    }

    suspend fun verifyWithCampusAccount(
        uid: String,
        email: String,
        emailVerified: Boolean,
        inputNim: String,
        config: ElectionConfig,
        existingVoter: VoterProfile?,
        deviceInfo: DeviceBindingInfo
    ): Result<CampusAccountOutcome> {
        val cleanNim = sanitizeId(inputNim)
        if (cleanNim.length < 3 || cleanNim.length > 32) {
            return Result.success(
                CampusAccountOutcome.Rejected("Masukkan NIM yang valid (3-32 karakter).")
            )
        }
        val cleanEmail = email.trim().lowercase()
        if (!emailVerified || cleanEmail.isBlank()) {
            return Result.success(
                CampusAccountOutcome.Rejected("Email akun kampus Anda belum terverifikasi.")
            )
        }

        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Sesi akun berubah." }

            if (existingVoter?.statusEnum == VerificationStatus.VERIFIED) {
                return Result.success(
                    CampusAccountOutcome.Verified(
                        existingVoter.nim,
                        existingVoter.fullName,
                        existingVoter.faculty
                    )
                )
            }

            val dptSnap = db.collection("dpt").document(cleanNim).get().await()
            if (!dptSnap.exists()) {
                return Result.success(
                    CampusAccountOutcome.Rejected(
                        "NIM $cleanNim tidak ditemukan dalam Daftar Pemilih Tetap (DPT) ${config.campusName}."
                    )
                )
            }

            val dpt = dptSnap.toObject(
                DptEntry::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.success(
                CampusAccountOutcome.Rejected("Data DPT untuk NIM $cleanNim tidak valid.")
            )

            if (!dpt.eligible) {
                return Result.success(
                    CampusAccountOutcome.Rejected(
                        "NIM $cleanNim berstatus nonaktif / tidak memiliki hak pilih."
                    )
                )
            }

            val claimSnap = db.collection("nimClaims").document(cleanNim).get().await()
            if (claimSnap.exists() && claimSnap.getString("userId") != uid) {
                return Result.success(
                    CampusAccountOutcome.Rejected(
                        "NIM $cleanNim sudah terhubung dengan akun lain dan hanya boleh memilih 1 kali."
                    )
                )
            }

            val dptCampusEmail = dpt.campusEmail.trim().lowercase()
            if (dptCampusEmail.isNotBlank() && dptCampusEmail == cleanEmail) {
                val deviceRef = db.collection("deviceClaims").document(deviceInfo.deviceHash)
                val deviceSnap = deviceRef.get().await()
                if (config.enforceSingleDevicePerVoter) {
                    if (deviceSnap.exists() && deviceSnap.getString("userId") != uid) {
                        val otherEmail = deviceSnap.getString("emailMasked").orEmpty()
                        return Result.success(
                            CampusAccountOutcome.Rejected(
                                "Perangkat ini sudah terdaftar untuk akun $otherEmail. 1 perangkat hanya boleh untuk 1 NIM / 1 akun mahasiswa."
                            )
                        )
                    }
                    if (!existingVoter?.deviceHash.isNullOrBlank() && existingVoter?.deviceHash != deviceInfo.deviceHash) {
                        return Result.success(
                            CampusAccountOutcome.Rejected(
                                "Akun Anda sudah terikat pada perangkat HP lain. Hubungi Panitia KPU jika perlu reset perangkat."
                            )
                        )
                    }
                }

                val voterRef = db.collection("voters").document(uid)
                val claimRef = db.collection("nimClaims").document(cleanNim)
                val auditRef = db.collection("auditLogs").document()

                val boundDeviceHash = existingVoter?.deviceHash?.ifBlank { deviceInfo.deviceHash } ?: deviceInfo.deviceHash
                val batch = db.batch()
                val note = "Verifikasi otomatis via Akun Email Kampus ($cleanEmail) tanpa KTM fisik."
                if (existingVoter == null) {
                    batch.set(
                        voterRef,
                        mapOf(
                            "userId" to uid,
                            "email" to cleanEmail.take(150),
                            "nim" to dpt.nim,
                            "fullName" to dpt.fullName,
                            "faculty" to dpt.faculty,
                            "studyProgram" to dpt.studyProgram,
                            "deviceHash" to boundDeviceHash,
                            "verificationStatus" to VerificationStatus.VERIFIED.code,
                            "verificationMethod" to VerificationMethod.CAMPUS_EMAIL.code,
                            "detectedCampusName" to "Akun Kampus ($cleanEmail)".take(120),
                            "ocrConfidence" to 100,
                            "ocrNotes" to note,
                            "votedCategories" to emptyList<String>(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.update(
                        voterRef,
                        mapOf(
                            "nim" to dpt.nim,
                            "fullName" to dpt.fullName,
                            "faculty" to dpt.faculty,
                            "studyProgram" to dpt.studyProgram,
                            "deviceHash" to boundDeviceHash,
                            "verificationStatus" to VerificationStatus.VERIFIED.code,
                            "verificationMethod" to VerificationMethod.CAMPUS_EMAIL.code,
                            "detectedCampusName" to "Akun Kampus ($cleanEmail)".take(120),
                            "ocrConfidence" to 100,
                            "ocrNotes" to note,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (!deviceSnap.exists()) {
                    batch.set(
                        deviceRef,
                        mapOf(
                            "deviceHash" to boundDeviceHash,
                            "userId" to uid,
                            "emailMasked" to DeviceIdentifier.maskEmail(cleanEmail),
                            "nim" to dpt.nim,
                            "deviceModel" to deviceInfo.deviceModel,
                            "claimedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else if (deviceSnap.getString("userId") == uid) {
                    batch.update(
                        deviceRef,
                        mapOf(
                            "nim" to dpt.nim,
                            "deviceModel" to deviceInfo.deviceModel,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (!claimSnap.exists()) {
                    batch.set(
                        claimRef,
                        mapOf(
                            "nim" to dpt.nim,
                            "userId" to uid,
                            "faculty" to dpt.faculty,
                            "claimedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                batch.set(
                    auditRef,
                    mapOf(
                        "actorUid" to uid,
                        "actorLabel" to dpt.nim,
                        "actionType" to "CAMPUS_EMAIL_VERIFIED",
                        "summary" to "NIM ${dpt.nim} (${dpt.faculty}) terverifikasi otomatis via akun kampus $cleanEmail tanpa KTM fisik.",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                return Result.success(CampusAccountOutcome.Verified(dpt.nim, dpt.fullName, dpt.faculty))
            }

            val reason = if (dptCampusEmail.isBlank()) {
                "NIM $cleanNim terdaftar atas nama ${dpt.fullName} (${dpt.faculty}), namun email kampus belum tertaut di DPT. Anda dapat mengunggah Screenshot SIAKAD/KTM Digital di tab AI OCR atau mengajukan verifikasi tanpa KTM ke Panitia."
            } else {
                "Email masuk Anda ($cleanEmail) berbeda dengan email kampus yang terdaftar pada NIM $cleanNim di DPT. Gunakan akun email kampus yang sesuai, unggah Screenshot SIAKAD di tab AI OCR, atau ajukan verifikasi ke Panitia."
            }
            Result.success(
                CampusAccountOutcome.NeedsAlternativeOrReview(
                    nim = dpt.nim,
                    fullName = dpt.fullName,
                    faculty = dpt.faculty,
                    reason = reason
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "voters/$uid & nimClaims/$cleanNim")
            Result.failure(e)
        }
    }

    suspend fun submitManualReview(
        uid: String,
        email: String,
        ocr: KtmOcrResult?,
        correctedNim: String,
        correctedName: String,
        correctedFaculty: String,
        note: String,
        existingVoter: VoterProfile?
    ): Result<Unit> {
        val cleanNim = sanitizeId(correctedNim)
        if (cleanNim.length < 3 || correctedName.trim().length < 2 || correctedFaculty.trim().length < 2) {
            return Result.failure(IllegalArgumentException("Lengkapi NIM, nama lengkap, dan fakultas sebelum mengajukan tinjauan."))
        }

        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)

            val voterRef = db.collection("voters").document(uid)
            val auditRef = db.collection("auditLogs").document()
            val batch = db.batch()
            val notesCombined = buildString {
                append("Pengajuan Verifikasi Tanpa KTM / Tinjauan: ")
                append(note.ifBlank { ocr?.notes ?: "Mahasiswa belum mengambil KTM fisik; akun login: $email" })
            }.take(500)

            if (existingVoter == null) {
                batch.set(
                    voterRef,
                    mapOf(
                        "userId" to uid,
                        "email" to email.take(150),
                        "nim" to cleanNim,
                        "fullName" to correctedName.trim().take(120),
                        "faculty" to correctedFaculty.trim().take(80),
                        "studyProgram" to (ocr?.studyProgram ?: "").take(80),
                        "verificationStatus" to VerificationStatus.PENDING_REVIEW.code,
                        "verificationMethod" to VerificationMethod.MANUAL_REVIEW.code,
                        "detectedCampusName" to (ocr?.detectedCampusName ?: "Pengajuan Akun Kampus").take(120),
                        "ocrConfidence" to (ocr?.confidenceScore ?: 0),
                        "ocrNotes" to notesCombined,
                        "votedCategories" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    voterRef,
                    mapOf(
                        "nim" to cleanNim,
                        "fullName" to correctedName.trim().take(120),
                        "faculty" to correctedFaculty.trim().take(80),
                        "studyProgram" to (ocr?.studyProgram ?: existingVoter.studyProgram).take(80),
                        "verificationStatus" to VerificationStatus.PENDING_REVIEW.code,
                        "verificationMethod" to VerificationMethod.MANUAL_REVIEW.code,
                        "detectedCampusName" to (ocr?.detectedCampusName ?: "Pengajuan Akun Kampus").take(120),
                        "ocrConfidence" to (ocr?.confidenceScore ?: existingVoter.ocrConfidence.toInt()),
                        "ocrNotes" to notesCombined,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to uid,
                    "actorLabel" to cleanNim,
                    "actionType" to "KTM_PENDING_REVIEW",
                    "summary" to "Pengajuan verifikasi NIM $cleanNim ($correctedFaculty) menunggu persetujuan Panitia.",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "voters/$uid")
            Result.failure(e)
        }
    }

    suspend fun castBallot(
        uid: String,
        voter: VoterProfile,
        config: ElectionConfig,
        candidate: Candidate,
        deviceInfo: DeviceBindingInfo
    ): Result<BallotReceipt> {
        val category = candidate.categoryEnum
        if (voter.statusEnum != VerificationStatus.VERIFIED) {
            return Result.failure(IllegalStateException("Verifikasi KTM harus disetujui terlebih dahulu."))
        }
        if (config.enforceSingleDevicePerVoter &&
            voter.deviceHash.isNotBlank() &&
            voter.deviceHash != deviceInfo.deviceHash
        ) {
            return Result.failure(
                IllegalStateException("Perangkat tidak cocok dengan perangkat awal yang terdaftar untuk akun ini.")
            )
        }
        val nowMillis = System.currentTimeMillis()
        when (config.votingWindowStatus(nowMillis)) {
            VotingWindowStatus.CLOSED_BY_ADMIN ->
                return Result.failure(IllegalStateException("Bilik suara sedang ditutup oleh Panitia."))
            VotingWindowStatus.UPCOMING ->
                return Result.failure(
                    IllegalStateException(
                        "Pemilihan belum dibuka. Jadwal dibuka pada ${formatElectionTimestamp(config.votingStartAt)}."
                    )
                )
            VotingWindowStatus.ENDED ->
                return Result.failure(
                    IllegalStateException(
                        "Waktu pemilihan telah berakhir pada ${formatElectionTimestamp(config.votingEndAt)}."
                    )
                )
            VotingWindowStatus.OPEN -> Unit
        }
        if (!config.isCategoryEnabledForVoter(category, voter.faculty, nowMillis)) {
            return Result.failure(IllegalStateException("Pemilihan ${category.title} sedang ditutup atau tidak berlaku untuk fakultas Anda."))
        }
        if (voter.hasVotedIn(config.electionCycleId, category)) {
            return Result.failure(IllegalStateException("Anda sudah menggunakan hak suara untuk ${category.title}."))
        }
        if (category == ElectionCategory.DPM_FAK && !candidate.faculty.equals(voter.faculty, ignoreCase = true)) {
            return Result.failure(IllegalStateException("Anda hanya dapat memilih calon DPM dari fakultas ${voter.faculty}."))
        }

        val receiptId = "${uid}_${config.electionCycleId}_${category.code}"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)

            val receiptHash = sha256Hex("$uid|${voter.nim}|${config.electionCycleId}|${category.code}|${System.nanoTime()}").take(24).uppercase()
            val receiptFaculty = if (category == ElectionCategory.DPM_FAK) voter.faculty else ""
            val votedKey = "${config.electionCycleId}_${category.code}"
            val boundDeviceHash = deviceInfo.deviceHash

            val receiptRef = db.collection("ballotReceipts").document(receiptId)
            val candidateRef = db.collection("candidates").document(candidate.id)
            val voterRef = db.collection("voters").document(uid)
            val auditRef = db.collection("auditLogs").document()

            val batch = db.batch()
            batch.set(
                receiptRef,
                mapOf(
                    "userId" to uid,
                    "nim" to voter.nim,
                    "electionCycleId" to config.electionCycleId,
                    "category" to category.code,
                    "faculty" to receiptFaculty,
                    "deviceHash" to boundDeviceHash,
                    "receiptHash" to receiptHash,
                    "votedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                candidateRef,
                mapOf(
                    "voteCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                voterRef,
                mapOf(
                    "votedCategories" to (voter.votedCategories + votedKey).distinct(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to uid,
                    "actorLabel" to voter.nim,
                    "actionType" to "BALLOT_CAST",
                    "summary" to "Suara sah masuk untuk ${category.title} (Resi: $receiptHash).",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                BallotReceipt(
                    id = receiptId,
                    userId = uid,
                    nim = voter.nim,
                    electionCycleId = config.electionCycleId,
                    category = category.code,
                    faculty = receiptFaculty,
                    deviceHash = boundDeviceHash,
                    receiptHash = receiptHash
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "ballotReceipts/$receiptId")
            Result.failure(e)
        }
    }

    // --- ADMIN PANITIA OPERATIONS ---

    suspend fun saveElectionConfig(config: ElectionConfig, actorLabel: String): Result<Unit> {
        val docPath = "electionConfig/current"
        return try {
            val uid = requireUserId()
            require(config.campusName.trim().isNotEmpty()) { "Nama kampus wajib diisi." }
            require(config.electionTitle.trim().isNotEmpty()) { "Judul pemilihan wajib diisi." }
            if (config.votingStartAt != null && config.votingEndAt != null) {
                require(config.votingEndAt.toDate().time > config.votingStartAt.toDate().time) {
                    "Tanggal & jam tutup pemilihan harus lebih akhir dari jadwal buka."
                }
            }
            val cleanCycle = sanitizeId(config.electionCycleId).ifBlank { DEFAULT_CYCLE_ID }

            val cleanDomains = config.allowedCampusEmailDomains
                .map { it.trim().lowercase().removePrefix("@") }
                .filter { it.contains('.') }
                .distinct()
                .take(15)

            val batch = db.batch()
            batch.set(
                db.collection("electionConfig").document("current"),
                mapOf(
                    "campusName" to config.campusName.trim().take(120),
                    "campusAliasKeywords" to config.campusAliasKeywords.trim().take(300),
                    "nimFormatHint" to config.nimFormatHint.trim().take(100),
                    "allowedCampusEmailDomains" to cleanDomains,
                    "requireCampusEmailDomain" to config.requireCampusEmailDomain,
                    "enforceSingleDevicePerVoter" to config.enforceSingleDevicePerVoter,
                    "supportedFaculties" to config.supportedFaculties.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(25),
                    "electionCycleId" to cleanCycle.take(64),
                    "electionTitle" to config.electionTitle.trim().take(120),
                    "votingOpen" to config.votingOpen,
                    "votingStartAt" to config.votingStartAt,
                    "votingEndAt" to config.votingEndAt,
                    "showLiveResultsToVoters" to config.showLiveResultsToVoters,
                    "enableBem" to config.enableBem,
                    "bemScheduleText" to config.bemScheduleText.trim().take(100),
                    "enableDpmUniv" to config.enableDpmUniv,
                    "dpmUnivScheduleText" to config.dpmUnivScheduleText.trim().take(100),
                    "enableDpmFak" to config.enableDpmFak,
                    "activeDpmFaculties" to config.activeDpmFaculties.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(25),
                    "dpmFakScheduleText" to config.dpmFakScheduleText.trim().take(100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorLabel" to actorLabel.take(120),
                    "actionType" to "CONFIG_UPDATED",
                    "summary" to "Panitia memperbarui pengaturan pemilu (BEM=${config.enableBem}, DPM-U=${config.enableDpmUniv}, DPM-F=${config.enableDpmFak}).",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCandidate(candidate: Candidate, isNew: Boolean, actorLabel: String): Result<Unit> {
        val docRef = if (isNew || candidate.id.isBlank()) {
            db.collection("candidates").document()
        } else {
            db.collection("candidates").document(candidate.id)
        }
        return try {
            val uid = requireUserId()
            require(candidate.leaderName.trim().length >= 2) { "Nama calon utama minimal 2 karakter." }
            require(candidate.vision.trim().length >= 5) { "Visi paslon minimal 5 karakter." }
            require(candidate.ballotNumber in 1..99) { "Nomor urut harus 1-99." }

            val facultyValue = if (candidate.categoryEnum == ElectionCategory.DPM_FAK) {
                candidate.faculty.trim().take(80)
            } else {
                ""
            }
            if (candidate.categoryEnum == ElectionCategory.DPM_FAK && facultyValue.length < 2) {
                return Result.failure(IllegalArgumentException("Fakultas wajib dipilih untuk kandidat DPM Fakultas."))
            }

            val cleanMissions = candidate.missions.map { it.trim() }.filter { it.isNotEmpty() }.take(12)
            val cleanPrograms = candidate.featuredPrograms
                .filter { it.title.trim().isNotEmpty() }
                .take(10)
                .map { mapOf("title" to it.title.trim().take(100), "description" to it.description.trim().take(300)) }

            val batch = db.batch()
            if (isNew || candidate.id.isBlank()) {
                batch.set(
                    docRef,
                    mapOf(
                        "category" to candidate.categoryEnum.code,
                        "faculty" to facultyValue,
                        "ballotNumber" to candidate.ballotNumber,
                        "leaderName" to candidate.leaderName.trim().take(100),
                        "deputyName" to candidate.deputyName.trim().take(100),
                        "tagline" to candidate.tagline.trim().take(160),
                        "vision" to candidate.vision.trim().take(1000),
                        "missions" to cleanMissions,
                        "featuredPrograms" to cleanPrograms,
                        "active" to candidate.active,
                        "voteCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    docRef,
                    mapOf(
                        "category" to candidate.categoryEnum.code,
                        "faculty" to facultyValue,
                        "ballotNumber" to candidate.ballotNumber,
                        "leaderName" to candidate.leaderName.trim().take(100),
                        "deputyName" to candidate.deputyName.trim().take(100),
                        "tagline" to candidate.tagline.trim().take(160),
                        "vision" to candidate.vision.trim().take(1000),
                        "missions" to cleanMissions,
                        "featuredPrograms" to cleanPrograms,
                        "active" to candidate.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorLabel" to actorLabel.take(120),
                    "actionType" to if (isNew) "CANDIDATE_ADDED" else "CANDIDATE_UPDATED",
                    "summary" to "${if (isNew) "Menambah" else "Memperbarui"} No.${candidate.ballotNumber} ${candidate.displayPairName} (${candidate.categoryEnum.title}).",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCandidate(candidate: Candidate, actorLabel: String): Result<Unit> {
        val docPath = "candidates/${candidate.id}"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.delete(db.collection("candidates").document(candidate.id))
            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorLabel" to actorLabel.take(120),
                    "actionType" to "CANDIDATE_DELETED",
                    "summary" to "Menghapus paslon ${candidate.displayPairName} (${candidate.categoryEnum.title}).",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertDptEntry(entry: DptEntry, actorLabel: String): Result<Unit> {
        val cleanNim = sanitizeId(entry.nim)
        if (cleanNim.length < 3 || cleanNim.length > 32) {
            return Result.failure(IllegalArgumentException("NIM harus terdiri dari 3-32 karakter alfanumerik."))
        }
        val docPath = "dpt/$cleanNim"
        return try {
            val uid = requireUserId()
            require(entry.fullName.trim().length >= 2) { "Nama lengkap mahasiswa minimal 2 karakter." }
            require(entry.faculty.trim().length >= 2) { "Fakultas wajib diisi." }
            require(entry.studyProgram.trim().length >= 2) { "Program studi wajib diisi." }

            val cleanCampusEmail = entry.campusEmail.trim().lowercase().take(150)

            val batch = db.batch()
            batch.set(
                db.collection("dpt").document(cleanNim),
                mapOf(
                    "nim" to cleanNim,
                    "fullName" to entry.fullName.trim().take(120),
                    "normalizedName" to normalizeName(entry.fullName).take(120),
                    "faculty" to entry.faculty.trim().take(80),
                    "studyProgram" to entry.studyProgram.trim().take(80),
                    "campusEmail" to cleanCampusEmail,
                    "eligible" to entry.eligible,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorLabel" to actorLabel.take(120),
                    "actionType" to "DPT_UPSERTED",
                    "summary" to "Menyimpan DPT NIM $cleanNim (${entry.fullName.trim()}, ${entry.faculty.trim()}).",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun batchImportDpt(rawText: String, actorLabel: String): Result<Int> {
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }

        val parsed = mutableListOf<DptEntry>()
        for (line in lines) {
            val delimiter = when {
                line.contains(';') -> ';'
                line.contains('\t') -> '\t'
                else -> ','
            }
            val parts = line.split(delimiter).map { it.trim() }
            if (parts.size < 4) continue
            val nim = sanitizeId(parts[0])
            if (nim.length < 3 || nim.equals("nim", ignoreCase = true)) continue
            val name = parts[1]
            val faculty = parts[2]
            val prodi = parts[3]
            val campusEmail = parts.getOrNull(4)?.trim()?.lowercase().orEmpty()
            if (name.length < 2 || faculty.length < 2 || prodi.length < 2) continue
            parsed.add(
                DptEntry(
                    id = nim,
                    nim = nim,
                    fullName = name,
                    normalizedName = normalizeName(name),
                    faculty = faculty,
                    studyProgram = prodi,
                    campusEmail = campusEmail,
                    eligible = true
                )
            )
        }

        if (parsed.isEmpty()) {
            return Result.failure(
                IllegalArgumentException("Tidak ada baris valid. Format: NIM;Nama Lengkap;Fakultas;Program Studi;Email Kampus (opsional)")
            )
        }

        return try {
            val uid = requireUserId()
            parsed.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { entry ->
                    batch.set(
                        db.collection("dpt").document(entry.nim),
                        mapOf(
                            "nim" to entry.nim,
                            "fullName" to entry.fullName.take(120),
                            "normalizedName" to entry.normalizedName.take(120),
                            "faculty" to entry.faculty.take(80),
                            "studyProgram" to entry.studyProgram.take(80),
                            "campusEmail" to entry.campusEmail.take(150),
                            "eligible" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            db.collection("auditLogs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorLabel" to actorLabel.take(120),
                    "actionType" to "DPT_BATCH_IMPORT",
                    "summary" to "Impor massal ${parsed.size} data mahasiswa DPT ke database kampus.",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(parsed.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "dpt/batch")
            Result.failure(e)
        }
    }

    suspend fun saveAdminEmail(
        email: String,
        displayName: String,
        roleLabel: String,
        active: Boolean,
        actorLabel: String
    ): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Masukkan format email panitia yang valid."))
        }
        val docPath = "adminEmails/$cleanEmail"
        return try {
            val uid = requireUserId()
            require(displayName.trim().isNotEmpty()) { "Nama petugas panitia wajib diisi." }
            require(roleLabel.trim().isNotEmpty()) { "Jabatan panitia wajib diisi." }

            val batch = db.batch()
            batch.set(
                db.collection("adminEmails").document(cleanEmail),
                mapOf(
                    "email" to cleanEmail.take(150),
                    "displayName" to displayName.trim().take(120),
                    "roleLabel" to roleLabel.trim().take(60),
                    "active" to active,
                    "addedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorLabel" to actorLabel.take(120),
                    "actionType" to "ADMIN_WHITELIST_UPDATED",
                    "summary" to "Mengatur akses Admin Panitia untuk $cleanEmail (${if (active) "Aktif" else "Nonaktif"}).",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAdminEmail(email: String, actorLabel: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail == BOOTSTRAPPED_ADMIN_EMAIL.lowercase()) {
            return Result.failure(IllegalArgumentException("Admin Utama tidak dapat dihapus."))
        }
        val docPath = "adminEmails/$cleanEmail"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.delete(db.collection("adminEmails").document(cleanEmail))
            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorLabel" to actorLabel.take(120),
                    "actionType" to "ADMIN_WHITELIST_REMOVED",
                    "summary" to "Mencabut akses Admin Panitia untuk $cleanEmail.",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDptEntry(nim: String, actorLabel: String): Result<Unit> {
        val cleanNim = sanitizeId(nim)
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.delete(db.collection("dpt").document(cleanNim))
            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorLabel" to actorLabel.take(120),
                    "actionType" to "DPT_DELETED",
                    "summary" to "Menghapus NIM $cleanNim dari daftar DPT.",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "dpt/$cleanNim")
            Result.failure(e)
        }
    }

    suspend fun reviewVoterSubmission(
        voter: VoterProfile,
        approve: Boolean,
        adminNote: String,
        actorLabel: String
    ): Result<Unit> {
        val cleanNim = sanitizeId(voter.nim)
        return try {
            val adminUid = requireUserId()
            val voterRef = db.collection("voters").document(voter.userId)
            val batch = db.batch()

            if (approve) {
                if (cleanNim.length < 3) {
                    return Result.failure(IllegalArgumentException("NIM pemilih tidak valid."))
                }
                val dptSnap = db.collection("dpt").document(cleanNim).get().await()
                if (!dptSnap.exists()) {
                    return Result.failure(IllegalStateException("NIM $cleanNim tidak ada di DPT. Tambahkan ke DPT terlebih dahulu."))
                }
                val dpt = dptSnap.toObject(DptEntry::class.java)
                    ?: return Result.failure(IllegalStateException("Data DPT rusak."))
                if (!dpt.eligible) {
                    return Result.failure(IllegalStateException("NIM $cleanNim berstatus tidak aktif di DPT."))
                }

                val existingClaim = db.collection("nimClaims").document(cleanNim).get().await()
                if (existingClaim.exists() && existingClaim.getString("userId") != voter.userId) {
                    return Result.failure(IllegalStateException("NIM $cleanNim sudah diklaim oleh akun lain."))
                }

                batch.update(
                    voterRef,
                    mapOf(
                        "nim" to dpt.nim,
                        "fullName" to dpt.fullName,
                        "faculty" to dpt.faculty,
                        "studyProgram" to dpt.studyProgram,
                        "verificationStatus" to VerificationStatus.VERIFIED.code,
                        "verificationMethod" to VerificationMethod.MANUAL_REVIEW.code,
                        "ocrNotes" to (adminNote.ifBlank { "Disetujui manual oleh Panitia." }).take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (!existingClaim.exists()) {
                    batch.set(
                        db.collection("nimClaims").document(cleanNim),
                        mapOf(
                            "nim" to dpt.nim,
                            "userId" to voter.userId,
                            "faculty" to dpt.faculty,
                            "claimedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                batch.update(
                    voterRef,
                    mapOf(
                        "verificationStatus" to VerificationStatus.REJECTED.code,
                        "ocrNotes" to (adminNote.ifBlank { "Ditolak Panitia. Pastikan foto KTM asli dan jelas." }).take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to adminUid,
                    "actorLabel" to actorLabel.take(120),
                    "actionType" to if (approve) "ADMIN_APPROVED_KTM" else "ADMIN_REJECTED_KTM",
                    "summary" to "${if (approve) "Menyetujui" else "Menolak"} verifikasi NIM ${voter.nim} (${voter.fullName}).",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "voters/${voter.userId}")
            Result.failure(e)
        }
    }

    suspend fun resetDeviceBinding(claim: DeviceClaim, actorLabel: String): Result<Unit> {
        val docPath = "deviceClaims/${claim.deviceHash}"
        return try {
            val adminUid = requireUserId()
            val voterRef = db.collection("voters").document(claim.userId)
            val voterSnap = voterRef.get().await()
            val batch = db.batch()
            batch.delete(db.collection("deviceClaims").document(claim.deviceHash))
            if (voterSnap.exists()) {
                batch.update(
                    voterRef,
                    mapOf(
                        "deviceHash" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to adminUid,
                    "actorLabel" to actorLabel.take(120),
                    "actionType" to "DEVICE_LOCK_RESET",
                    "summary" to "Panitia melepas kunci perangkat ${claim.deviceModel} (${claim.emailMasked}, NIM: ${claim.nim.ifBlank { "-" }}).",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resetAllDeviceBindings(
        excludeDeviceHash: String?,
        actorLabel: String
    ): Result<Int> {
        return try {
            val adminUid = requireUserId()
            val claimsSnap = db.collection("deviceClaims").get().await()
            val votersSnap = db.collection("voters").get().await()

            val operations = mutableListOf<(WriteBatch) -> Unit>()
            var unlockedCount = 0

            claimsSnap.documents.forEach { doc ->
                val hash = doc.id
                if (excludeDeviceHash.isNullOrBlank() || hash != excludeDeviceHash) {
                    unlockedCount++
                    operations += { batch -> batch.delete(doc.reference) }
                }
            }

            votersSnap.documents.forEach { doc ->
                val hash = doc.getString("deviceHash").orEmpty()
                if (hash.isNotBlank() && (excludeDeviceHash.isNullOrBlank() || hash != excludeDeviceHash)) {
                    operations += { batch ->
                        batch.update(
                            doc.reference,
                            mapOf(
                                "deviceHash" to "",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            if (operations.isEmpty()) {
                return Result.success(0)
            }

            operations += { batch ->
                batch.set(
                    db.collection("auditLogs").document(),
                    mapOf(
                        "actorUid" to adminUid,
                        "actorLabel" to actorLabel.take(120),
                        "actionType" to "DEVICE_LOCK_RESET_ALL",
                        "summary" to "Admin utama mereset seluruh kunci perangkat ($unlockedCount perangkat dilepas untuk periode baru).",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            operations.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { applyOp -> applyOp(batch) }
                batch.commit().await()
            }

            Result.success(unlockedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "deviceClaims/*")
            Result.failure(e)
        }
    }

    suspend fun seedSampleElectionData(actorLabel: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()

            // Default Election Config (Focus: BEM / Presma active; DPM U & F toggleable anytime)
            batch.set(
                db.collection("electionConfig").document("current"),
                mapOf(
                    "campusName" to "Universitas Islam Darul 'Ulum (UNISDA)",
                    "campusAliasKeywords" to "UNISDA, Univ Islam Darul Ulum, Lamongan",
                    "nimFormatHint" to "9-12 digit angka",
                    "allowedCampusEmailDomains" to listOf("mhs.unisda.ac.id"),
                    "requireCampusEmailDomain" to true,
                    "enforceSingleDevicePerVoter" to true,
                    "supportedFaculties" to DEFAULT_FACULTIES,
                    "electionCycleId" to DEFAULT_CYCLE_ID,
                    "electionTitle" to "Pemilu Raya Mahasiswa UNISDA 2026",
                    "votingOpen" to true,
                    "votingStartAt" to null,
                    "votingEndAt" to null,
                    "showLiveResultsToVoters" to true,
                    "enableBem" to true,
                    "bemScheduleText" to "Periode Berjalan — Pemilihan BEM / Presma",
                    "enableDpmUniv" to false,
                    "dpmUnivScheduleText" to "Jadwal Menyusul (Universitas)",
                    "enableDpmFak" to false,
                    "activeDpmFaculties" to listOf("Teknik", "Ilmu Komputer"),
                    "dpmFakScheduleText" to "Jadwal Menyusul (Fakultas)",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Sample Candidates (2 BEM/Presma, 1 DPM Univ, 1 DPM Fakultas Teknik)
            val c1 = db.collection("candidates").document("sample_bem_01")
            batch.set(
                c1,
                mapOf(
                    "category" to ElectionCategory.BEM_UNIV.code,
                    "faculty" to "",
                    "ballotNumber" to 1L,
                    "leaderName" to "Raka Mahendra",
                    "deputyName" to "Dina Kartika",
                    "tagline" to "Kampus Transparan, Inklusif, & Berprestasi",
                    "vision" to "Mewujudkan BEM Universitas yang akuntabel, responsif terhadap advokasi mahasiswa, dan progresif dalam inovasi digital.",
                    "missions" to listOf(
                        "Membangun sistem transparansi anggaran ormawa berbasis terbuka.",
                        "Memperkuat layanan advokasi UKT, beasiswa, dan kesehatan mental mahasiswa.",
                        "Mendorong kolaborasi riset dan kewirausahaan lintas fakultas."
                    ),
                    "featuredPrograms" to listOf(
                        mapOf("title" to "Satu Pintu Advokasi", "description" to "Kanal pengaduan akademik & UKT dengan SLA respons maksimal 24 jam."),
                        mapOf("title" to "Dana Abadi Karya Mahasiswa", "description" to "Pendampingan dan pendanaan hibah kompetisi nasional bagi UKM dan komunitas.")
                    ),
                    "active" to true,
                    "voteCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val c2 = db.collection("candidates").document("sample_bem_02")
            batch.set(
                c2,
                mapOf(
                    "category" to ElectionCategory.BEM_UNIV.code,
                    "faculty" to "",
                    "ballotNumber" to 2L,
                    "leaderName" to "Fajar Nugroho",
                    "deputyName" to "Laras Putri",
                    "tagline" to "Sinergi Aksi Nyata untuk Mahasiswa",
                    "vision" to "Menghadirkan pemerintahan mahasiswa yang kolaboratif, berintegritas, dan berdampak langsung bagi kesejahteraan kampus.",
                    "missions" to listOf(
                        "Mengoptimalkan inkubator karier dan magang industri sejak semester 5.",
                        "Memperluas ruang diskusi kritis dan pengawalan kebijakan kampus.",
                        "Digitalisasi administrasi kegiatan kemahasiswaan tanpa birokrasi berbelit."
                    ),
                    "featuredPrograms" to listOf(
                        mapOf("title" to "Campus Career Bridge", "description" to "Bursa magang dan mentoring CV bersama alumni di 50+ perusahaan mitra."),
                        mapOf("title" to "Ruang Aman Kampus", "description" to "Satgas pendampingan aktif dan pusat konseling sebaya terlatih.")
                    ),
                    "active" to true,
                    "voteCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val c3 = db.collection("candidates").document("sample_dpm_univ_01")
            batch.set(
                c3,
                mapOf(
                    "category" to ElectionCategory.DPM_UNIV.code,
                    "faculty" to "",
                    "ballotNumber" to 1L,
                    "leaderName" to "Ahmad Fauzan",
                    "deputyName" to "",
                    "tagline" to "Legislasi Tegas, Anggaran Terawasi",
                    "vision" to "Mengokohkan fungsi legislasi, anggaran, dan pengawasan DPM Universitas secara independen.",
                    "missions" to listOf(
                        "Publikasi laporan audit serapan anggaran eksekutif tiap triwulan.",
                        "Harmonisasi AD/ART organisasi kemahasiswaan tingkat universitas."
                    ),
                    "featuredPrograms" to listOf(
                        mapOf("title" to "Parlemen Terbuka", "description" to "Siaran langsung sidang paripurna dan dengar pendapat aspirasi mahasiswa.")
                    ),
                    "active" to true,
                    "voteCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val c4 = db.collection("candidates").document("sample_dpm_fak_teknik_01")
            batch.set(
                c4,
                mapOf(
                    "category" to ElectionCategory.DPM_FAK.code,
                    "faculty" to "Teknik",
                    "ballotNumber" to 1L,
                    "leaderName" to "Bagus Setiawan",
                    "deputyName" to "",
                    "tagline" to "Suara Teknik Terukur & Akuntabel",
                    "vision" to "Menjembatani aspirasi mahasiswa Teknik menuju tata kelola fasilitas laboratorium yang lebih baik.",
                    "missions" to listOf(
                        "Evaluasi rutin ketersediaan alat praktikum dan ruang belajar.",
                        "Pengawasan dana kegiatan himpunan jurusan."
                    ),
                    "featuredPrograms" to listOf(
                        mapOf("title" to "Reses Teknik", "description" to "Serap aspirasi bulanan langsung di tiap program studi teknik.")
                    ),
                    "active" to true,
                    "voteCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Sample DPT Records
            val sampleDpt = listOf(
                listOf("210401001", "Andi Pratama", "Teknik", "Teknik Informatika", "andi.2024@mhs.unisda.ac.id"),
                listOf("210401002", "Siti Rahmawati", "Ekonomi dan Bisnis", "Manajemen", "siti.2024@mhs.unisda.ac.id"),
                listOf("210401003", "Budi Santoso", "Ilmu Komputer", "Sistem Informasi", "budi.2023@mhs.unisda.ac.id"),
                listOf("210401004", "Citra Lestari", "Hukum", "Ilmu Hukum", "citra.2024@mhs.unisda.ac.id")
            )
            sampleDpt.forEach { row ->
                val nim = row[0]
                val name = row[1]
                val fac = row[2]
                val prodi = row[3]
                val campusEmail = row[4]
                batch.set(
                    db.collection("dpt").document(nim),
                    mapOf(
                        "nim" to nim,
                        "fullName" to name,
                        "normalizedName" to normalizeName(name),
                        "faculty" to fac,
                        "studyProgram" to prodi,
                        "campusEmail" to campusEmail,
                        "eligible" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorLabel" to actorLabel.take(120),
                    "actionType" to "DEMO_DATA_SEEDED",
                    "summary" to "Panitia memuat data contoh paslon (BEM, DPM Univ, DPM Fak) dan DPT awal.",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seedSampleElectionData")
            Result.failure(e)
        }
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
