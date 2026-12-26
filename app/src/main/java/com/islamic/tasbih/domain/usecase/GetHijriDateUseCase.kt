package com.islamic.tasbih.domain.usecase

import com.islamic.tasbih.data.repository.SettingsRepository
import com.islamic.tasbih.domain.model.HijriDateInfo
import com.islamic.tasbih.domain.util.HijriConverter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GetHijriDateUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    fun observeCurrentHijriDate(): Flow<HijriDateInfo> {
        return settingsRepository.settingsFlow.map { settings ->
            HijriConverter.convert(
                gregorianDate = LocalDate.now(),
                dayOffset = settings.hijriDayOffset
            )
        }
    }

    fun getForDate(gregorianDate: LocalDate, dayOffset: Int): HijriDateInfo {
        return HijriConverter.convert(gregorianDate = gregorianDate, dayOffset = dayOffset)
    }
}

