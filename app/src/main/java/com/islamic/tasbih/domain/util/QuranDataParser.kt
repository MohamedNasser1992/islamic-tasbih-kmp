package com.islamic.tasbih.domain.util

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import com.islamic.tasbih.domain.model.QuranAuthorityMetadata
import com.islamic.tasbih.domain.model.QuranAyah
import com.islamic.tasbih.domain.model.QuranJuzMeta
import com.islamic.tasbih.domain.model.QuranSurahMeta
import com.islamic.tasbih.domain.model.QuranSurahPageSection
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

data class KfgqpcRawAyahDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("jozz") val jozz: Int = 1,
    @SerializedName("sora") val sora: Int = 1,
    @SerializedName("sora_name_en") val soraNameEn: String = "",
    @SerializedName("sora_name_ar") val soraNameAr: String = "",
    @SerializedName("page") val page: Int = 1,
    @SerializedName("line_start") val lineStart: Int = 1,
    @SerializedName("line_end") val lineEnd: Int = 1,
    @SerializedName("aya_no") val ayaNo: Int = 1,
    @SerializedName("aya_text") val ayaText: String = "",
    @SerializedName("aya_text_emlaey") val ayaTextEmlaey: String = ""
)

data class ParsedQuranCatalog(
    val ayahs: List<QuranAyah>,
    val surahs: List<QuranSurahMeta>,
    val juzs: List<QuranJuzMeta>,
    val byPage: Map<Int, List<QuranAyah>>,
    val bySurah: Map<Int, List<QuranAyah>>,
    val authority: QuranAuthorityMetadata
)

object QuranDataParser {

    const val EXPECTED_KFGQPC_JSON_SHA256 =
        "5d8bb91726e482839d0057633cb1973031e4d706fa9604eea5e08892f20ba140"

    const val KFGQPC_AUTHORITY_URL = "https://qurancomplex.gov.sa/"
    const val KFGQPC_AUTHORITY_NAME_AR = "مجمع الملك فهد لطباعة المصحف الشريف بالمدينة المنورة"
    const val KFGQPC_AUTHORITY_NAME_EN = "King Fahd Glorious Quran Printing Complex, Al-Madinah"
    const val KFGQPC_EDITION_AR = "مصحف المدينة النبوية — برواية حفص عن عاصم (الإصدار ١٨)"
    const val KFGQPC_EDITION_EN = "Madinah Mushaf — Hafs 'an 'Asim (Ver. 18)"

    // Canonical Meccan ('1') vs Medinan ('0') classification for all 114 Surahs (1-indexed)
    private const val MECCAN_FLAGS =
        "100001100111011111111010111111110111111111111100011111010000000000111111111011111111111111111111100111111111101111"

    private val tashkeelRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")

    fun isMeccanSurah(surahNumber: Int): Boolean {
        val index = surahNumber - 1
        return index in MECCAN_FLAGS.indices && MECCAN_FLAGS[index] == '1'
    }

    fun parseGzipStream(
        inputStream: InputStream,
        gson: Gson = Gson()
    ): ParsedQuranCatalog {
        val rawBytes = GZIPInputStream(inputStream).use { it.readBytes() }
        return parseRawBytes(rawBytes, gson)
    }

    fun parseJsonStream(
        inputStream: InputStream,
        gson: Gson = Gson()
    ): ParsedQuranCatalog {
        val rawBytes = inputStream.use { it.readBytes() }
        return parseRawBytes(rawBytes, gson)
    }

    fun parseRawBytes(
        rawBytes: ByteArray,
        gson: Gson = Gson()
    ): ParsedQuranCatalog {
        val sha256 = sha256Hex(rawBytes)
        val rawJson = rawBytes.toString(Charsets.UTF_8)

        val listType = object : TypeToken<List<KfgqpcRawAyahDto>>() {}.type
        val rawList: List<KfgqpcRawAyahDto> = gson.fromJson(rawJson, listType)

        val ayahs = rawList.map { dto ->
            QuranAyah(
                id = dto.id,
                juz = dto.jozz,
                surahNumber = dto.sora,
                surahNameAr = dto.soraNameAr,
                surahNameEn = dto.soraNameEn,
                page = dto.page,
                lineStart = dto.lineStart,
                lineEnd = dto.lineEnd,
                ayahNumber = dto.ayaNo,
                // Certified KFGQPC text preserved verbatim without character edits
                uthmaniText = dto.ayaText,
                imlaeiText = dto.ayaTextEmlaey
            )
        }

        val bySurah = ayahs.groupBy { it.surahNumber }
        val byPage = ayahs.groupBy { it.page }

        val surahs = bySurah.entries
            .sortedBy { it.key }
            .map { (surahNo, list) ->
                val first = list.first()
                val last = list.last()
                QuranSurahMeta(
                    number = surahNo,
                    nameAr = first.surahNameAr,
                    nameEn = first.surahNameEn,
                    ayahCount = list.size,
                    startPage = first.page,
                    endPage = last.page,
                    startJuz = first.juz,
                    isMeccan = isMeccanSurah(surahNo)
                )
            }

        val byJuz = ayahs.groupBy { it.juz }
        val juzs = byJuz.entries
            .sortedBy { it.key }
            .map { (juzNo, list) ->
                val first = list.first()
                val last = list.last()
                QuranJuzMeta(
                    number = juzNo,
                    startPage = first.page,
                    endPage = last.page,
                    startSurahNumber = first.surahNumber,
                    startSurahNameAr = first.surahNameAr,
                    startAyahNumber = first.ayahNumber
                )
            }

        val authority = QuranAuthorityMetadata(
            authorityNameAr = KFGQPC_AUTHORITY_NAME_AR,
            authorityNameEn = KFGQPC_AUTHORITY_NAME_EN,
            editionLabelAr = KFGQPC_EDITION_AR,
            editionLabelEn = KFGQPC_EDITION_EN,
            authorityUrl = KFGQPC_AUTHORITY_URL,
            expectedSha256 = EXPECTED_KFGQPC_JSON_SHA256,
            actualSha256 = sha256,
            isIntegrityVerified = sha256.equals(EXPECTED_KFGQPC_JSON_SHA256, ignoreCase = true),
            totalSurahs = surahs.size,
            totalPages = byPage.size,
            totalAyahs = ayahs.size
        )

        return ParsedQuranCatalog(
            ayahs = ayahs,
            surahs = surahs,
            juzs = juzs,
            byPage = byPage,
            bySurah = bySurah,
            authority = authority
        )
    }

    /**
     * Groups ayahs belonging to a single Mushaf page into ordered Surah sections.
     * Displays Bismillah at Surah start for all Surahs except Al-Fatihah (1) where it is Ayah 1
     * and At-Tawbah (9) which has no opening Bismillah.
     */
    fun buildPageSections(pageAyahs: List<QuranAyah>): List<QuranSurahPageSection> {
        if (pageAyahs.isEmpty()) return emptyList()
        val sections = mutableListOf<QuranSurahPageSection>()
        var currentList = mutableListOf<QuranAyah>()
        var currentSurah = pageAyahs.first().surahNumber

        for (ayah in pageAyahs) {
            if (ayah.surahNumber != currentSurah) {
                sections.add(createSection(currentList))
                currentList = mutableListOf()
                currentSurah = ayah.surahNumber
            }
            currentList.add(ayah)
        }
        if (currentList.isNotEmpty()) {
            sections.add(createSection(currentList))
        }
        return sections
    }

    private fun createSection(list: List<QuranAyah>): QuranSurahPageSection {
        val first = list.first()
        val startsAtAyahOne = first.ayahNumber == 1
        return QuranSurahPageSection(
            surahNumber = first.surahNumber,
            surahNameAr = first.surahNameAr,
            surahNameEn = first.surahNameEn,
            showSurahHeader = startsAtAyahOne,
            showBismillah = startsAtAyahOne && first.surahNumber != 1 && first.surahNumber != 9,
            ayahs = list
        )
    }

    fun normalizeArabicSearch(input: String): String {
        return input.trim()
            .replace(tashkeelRegex, "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .lowercase()
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString(separator = "") { "%02x".format(it) }
    }
}
