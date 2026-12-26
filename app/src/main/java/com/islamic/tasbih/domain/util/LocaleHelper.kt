package com.islamic.tasbih.domain.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.text.TextUtils
import android.view.View
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.model.AppLanguage
import java.util.Locale

/**
 * Resolves localized Resources contexts, Locales, RTL flags, and dynamic location labels
 * consistently across Compose screens, Background Services, BroadcastReceivers,
 * NotificationChannels, and Home Screen AppWidgets regardless of OS system locale.
 */
object LocaleHelper {

    fun resolveLocale(language: AppLanguage, context: Context? = null): Locale = when (language) {
        AppLanguage.ARABIC -> Locale("ar")
        AppLanguage.ENGLISH -> Locale.ENGLISH
        AppLanguage.SYSTEM -> {
            val sysLocales = Resources.getSystem().configuration.locales
            if (!sysLocales.isEmpty) {
                sysLocales[0]
            } else {
                context?.resources?.configuration?.locales?.get(0) ?: Locale.getDefault()
            }
        }
    }

    fun localizedContextAndLocale(
        context: Context,
        language: AppLanguage
    ): Pair<Context, Locale> {
        val targetLocale = resolveLocale(language, context)
        val config = Configuration(context.resources.configuration).apply {
            setLocale(targetLocale)
            setLayoutDirection(targetLocale)
        }
        return context.createConfigurationContext(config) to targetLocale
    }

    fun isRtl(locale: Locale): Boolean {
        return TextUtils.getLayoutDirectionFromLocale(locale) == View.LAYOUT_DIRECTION_RTL
    }

    fun resolveLocationLabel(
        resContext: Context,
        cachedLocationLabel: String?,
        fallbackCityId: String?,
        locale: Locale
    ): String {
        val isArabic = ArabicFormatter.isArabicLocale(locale)
        val manualCity = PresetCities.findById(fallbackCityId)
        if (manualCity != null) {
            return if (isArabic) manualCity.nameAr else manualCity.nameEn
        }
        val trimmed = cachedLocationLabel?.trim().orEmpty()
        if (trimmed.isEmpty() ||
            trimmed == "موقعك الحالي" ||
            trimmed.equals("Current location", ignoreCase = true)
        ) {
            return resContext.getString(R.string.prayer_location_current)
        }
        return trimmed
    }
}
