package com.islamic.tasbih.data.remote.dto

import com.google.gson.annotations.SerializedName

data class AlAdhanTimingsResponse(
    @SerializedName("code") val code: Int,
    @SerializedName("status") val status: String,
    @SerializedName("data") val data: TimingsDataDto?
)

data class TimingsDataDto(
    @SerializedName("timings") val timings: TimingsDto,
    @SerializedName("date") val date: DateInfoDto,
    @SerializedName("meta") val meta: MetaDto
)

data class TimingsDto(
    @SerializedName("Fajr") val fajr: String,
    @SerializedName("Sunrise") val sunrise: String,
    @SerializedName("Dhuhr") val dhuhr: String,
    @SerializedName("Asr") val asr: String,
    @SerializedName("Maghrib") val maghrib: String,
    @SerializedName("Isha") val isha: String
)

data class DateInfoDto(
    @SerializedName("readable") val readable: String?,
    @SerializedName("hijri") val hijri: HijriDateDto?
)

data class HijriDateDto(
    @SerializedName("date") val date: String?,
    @SerializedName("day") val day: String?,
    @SerializedName("year") val year: String?,
    @SerializedName("month") val month: HijriMonthDto?
)

data class HijriMonthDto(
    @SerializedName("number") val number: Int?,
    @SerializedName("en") val en: String?,
    @SerializedName("ar") val ar: String?
)

data class MetaDto(
    @SerializedName("timezone") val timezone: String?,
    @SerializedName("method") val method: MethodDto?
)

data class MethodDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("name") val name: String?
)

data class AlAdhanGToHResponse(
    @SerializedName("code") val code: Int,
    @SerializedName("status") val status: String,
    @SerializedName("data") val data: GToHDataDto?
)

data class GToHDataDto(
    @SerializedName("hijri") val hijri: HijriDateDto?
)

