package com.islamic.tasbih.data.local

import com.islamic.tasbih.data.local.entity.Dhikr

object BuiltInAdhkar {
    fun defaults(): List<Dhikr> {
        val baseTime = 1_700_000_000_000L
        return listOf(
            // General
            Dhikr(
                text = "سُبْحَانَ اللَّهِ",
                targetCount = 33,
                category = "general",
                isBuiltIn = true,
                createdAt = baseTime + 1
            ),
            Dhikr(
                text = "الْحَمْدُ لِلَّهِ",
                targetCount = 33,
                category = "general",
                isBuiltIn = true,
                createdAt = baseTime + 2
            ),
            Dhikr(
                text = "اللَّهُ أَكْبَرُ",
                targetCount = 33,
                category = "general",
                isBuiltIn = true,
                createdAt = baseTime + 3
            ),
            Dhikr(
                text = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
                targetCount = 10,
                category = "general",
                isBuiltIn = true,
                createdAt = baseTime + 4
            ),
            Dhikr(
                text = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ",
                targetCount = 100,
                category = "general",
                isBuiltIn = true,
                createdAt = baseTime + 5
            ),
            Dhikr(
                text = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
                targetCount = 10,
                category = "general",
                isBuiltIn = true,
                createdAt = baseTime + 6
            ),
            // Morning
            Dhikr(
                text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                targetCount = 100,
                category = "morning",
                isBuiltIn = true,
                createdAt = baseTime + 7
            ),
            Dhikr(
                text = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
                targetCount = 7,
                category = "morning",
                isBuiltIn = true,
                createdAt = baseTime + 8
            ),
            Dhikr(
                text = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
                targetCount = 3,
                category = "morning",
                isBuiltIn = true,
                createdAt = baseTime + 9
            ),
            // Evening
            Dhikr(
                text = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
                targetCount = 3,
                category = "evening",
                isBuiltIn = true,
                createdAt = baseTime + 10
            ),
            Dhikr(
                text = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
                targetCount = 3,
                category = "evening",
                isBuiltIn = true,
                createdAt = baseTime + 11
            ),
            Dhikr(
                text = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ",
                targetCount = 1,
                category = "evening",
                isBuiltIn = true,
                createdAt = baseTime + 12
            )
        )
    }
}

