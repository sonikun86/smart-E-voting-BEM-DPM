package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

class KtmOcrService {

    private val ktmResponseSchema = Schema.obj(
        properties = mapOf(
            "isValidKtm" to Schema.boolean(
                description = "True jika gambar menampilkan Kartu Tanda Mahasiswa (KTM) fisik, KTM digital, atau screenshot resmi profil mahasiswa di portal SIAKAD/KRS yang terbaca jelas (bukan KTP/SIM/foto acak)."
            ),
            "matchesTargetCampus" to Schema.boolean(
                description = "True jika nama universitas/kampus, logo, domain portal, atau singkatan pada dokumen sesuai dengan kampus target penyelenggara."
            ),
            "detectedCampusName" to Schema.string(
                description = "Nama universitas/kampus yang terbaca pada KTM atau portal SIAKAD, atau 'Tidak Terdeteksi' jika tidak ada."
            ),
            "nim" to Schema.string(
                description = "Nomor Induk Mahasiswa (NIM) tanpa spasi berlebih, hanya karakter alfanumerik/strip jika ada."
            ),
            "fullName" to Schema.string(
                description = "Nama lengkap mahasiswa sesuai yang tertera pada KTM atau portal SIAKAD."
            ),
            "faculty" to Schema.string(
                description = "Nama fakultas yang tertera, dipetakan ke daftar fakultas resmi bila cocok."
            ),
            "studyProgram" to Schema.string(
                description = "Nama program studi / jurusan yang tertera."
            ),
            "confidenceScore" to Schema.integer(
                description = "Skor keyakinan pembacaan dan keaslian bukti mahasiswa dari 0 sampai 100."
            ),
            "notes" to Schema.string(
                description = "Ringkasan singkat dalam Bahasa Indonesia mengenai jenis bukti (KTM fisik/KTM digital/SIAKAD), kualitas foto, dan hasil pembacaan."
            )
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = ktmResponseSchema
                temperature = 0.1f
            }
        )
    }

    suspend fun analyzeKtmUri(
        context: Context,
        imageUri: Uri,
        config: ElectionConfig
    ): Result<KtmOcrResult> {
        return try {
            val bitmap = withContext(Dispatchers.IO) {
                decodeScaledBitmap(context, imageUri, maxDimension = 1280)
            } ?: return Result.failure(
                IllegalStateException("Gagal membaca berkas gambar. Silakan pilih foto lain.")
            )

            val facultiesList = config.supportedFaculties.joinToString(", ")
            val prompt = buildString {
                appendLine("Anda adalah sistem AI OCR & verifikator identitas mahasiswa untuk e-voting kampus.")
                appendLine("Kampus penyelenggara resmi: \"${config.campusName}\"")
                if (config.campusAliasKeywords.isNotBlank()) {
                    appendLine("Kata kunci/singkatan kampus resmi: ${config.campusAliasKeywords}")
                }
                if (config.nimFormatHint.isNotBlank()) {
                    appendLine("Petunjuk format NIM kampus: ${config.nimFormatHint}")
                }
                appendLine("Daftar fakultas resmi: [$facultiesList]")
                appendLine()
                appendLine("Tugas Anda:")
                appendLine("1. Periksa apakah gambar ini adalah Kartu Tanda Mahasiswa (KTM) fisik, KTM digital, atau screenshot resmi profil mahasiswa/KRS dari portal akademik (SIAKAD) kampus (bukan KTP, kartu bank, foto acak, atau buram parah).")
                appendLine("2. Periksa apakah nama/logo/header/domain institusi pada bukti tersebut sesuai dengan kampus penyelenggara resmi di atas (matchesTargetCampus).")
                appendLine("3. Ekstrak NIM (bersihkan spasi atau label 'NIM:'), Nama Lengkap, Fakultas (pilih nama terdekat dari daftar fakultas resmi bila cocok), dan Program Studi.")
                appendLine("4. Berikan confidenceScore (0-100) dan catatan singkat dalam Bahasa Indonesia.")
            }

            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        image(bitmap)
                        text(prompt)
                    }
                )
            }

            val rawJson = response.text
                ?: return Result.failure(IllegalStateException("AI OCR mengembalikan respons kosong."))

            val json = JSONObject(rawJson)
            val rawNim = json.optString("nim", "")
                .trim()
                .replace(Regex("[^a-zA-Z0-9_-]"), "")

            val result = KtmOcrResult(
                isValidKtm = json.optBoolean("isValidKtm", false),
                matchesTargetCampus = json.optBoolean("matchesTargetCampus", false),
                detectedCampusName = json.optString("detectedCampusName", "Tidak Terdeteksi").trim(),
                nim = rawNim,
                fullName = json.optString("fullName", "").trim(),
                faculty = json.optString("faculty", "").trim(),
                studyProgram = json.optString("studyProgram", "").trim(),
                confidenceScore = json.optInt("confidenceScore", 0).coerceIn(0, 100),
                notes = json.optString("notes", "").trim()
            )
            Result.success(result)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI OCR KTM timed out", e)
            Result.failure(
                IllegalStateException("Analisis KTM AI OCR melebihi batas waktu 60 detik. Periksa koneksi lalu coba lagi.")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI OCR KTM failed", e)
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "Gagal menganalisis KTM menggunakan AI OCR."
                )
            )
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val origW = boundsOptions.outWidth
        val origH = boundsOptions.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (max(origW / sampleSize, origH / sampleSize) > maxDimension * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val currentMax = max(decoded.width, decoded.height)
        if (currentMax <= maxDimension) return decoded

        val scale = maxDimension.toFloat() / currentMax.toFloat()
        val matrix = Matrix().apply { postScale(scale, scale) }
        val resized = Bitmap.createBitmap(
            decoded,
            0,
            0,
            decoded.width,
            decoded.height,
            matrix,
            true
        )
        if (resized != decoded) {
            decoded.recycle()
        }
        return resized
    }

    private companion object {
        const val TAG = "KtmOcrService"
    }
}
