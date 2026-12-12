package com.sakuku.app.domain

import java.time.LocalDate
import java.time.YearMonth

enum class HolidayKind(val label: String) {
    NATIONAL("Libur nasional"),
    JOINT_LEAVE("Cuti bersama"),
    OBSERVANCE("Perayaan")
}

data class IndonesianHoliday(
    val date: LocalDate,
    val name: String,
    val kind: HolidayKind
)

object IndonesianHolidays {
    private val allHolidays: List<IndonesianHoliday> = listOf(
        // 2025
        IndonesianHoliday(LocalDate.of(2025, 1, 1), "Tahun Baru 2025 Masehi", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 1, 27), "Isra Mikraj Nabi Muhammad SAW", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 1, 28), "Cuti Bersama Tahun Baru Imlek", HolidayKind.JOINT_LEAVE),
        IndonesianHoliday(LocalDate.of(2025, 1, 29), "Tahun Baru Imlek 2576 Kongzili", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 3, 29), "Hari Suci Nyepi Tahun Baru Saka 1947", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 3, 31), "Hari Raya Idul Fitri 1446 Hijriah", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 4, 1), "Hari Raya Idul Fitri 1446 Hijriah", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 4, 18), "Wafat Yesus Kristus", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 5, 1), "Hari Buruh Internasional", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 5, 12), "Hari Raya Waisak 2569 BE", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 5, 29), "Kenaikan Yesus Kristus", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 6, 1), "Hari Lahir Pancasila", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 6, 6), "Hari Raya Idul Adha 1446 Hijriah", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 6, 27), "Tahun Baru Islam 1447 Hijriah", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 8, 17), "Hari Kemerdekaan Republik Indonesia", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 9, 5), "Maulid Nabi Muhammad SAW", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 12, 25), "Hari Raya Natal", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2025, 12, 26), "Cuti Bersama Hari Raya Natal", HolidayKind.JOINT_LEAVE),
        IndonesianHoliday(LocalDate.of(2025, 12, 31), "Malam Tahun Baru", HolidayKind.OBSERVANCE),

        // 2026
        IndonesianHoliday(LocalDate.of(2026, 1, 1), "Tahun Baru 2026 Masehi", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 1, 16), "Isra Mikraj Nabi Muhammad SAW", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 2, 16), "Cuti Bersama Tahun Baru Imlek", HolidayKind.JOINT_LEAVE),
        IndonesianHoliday(LocalDate.of(2026, 2, 17), "Tahun Baru Imlek 2577 Kongzili", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 3, 18), "Cuti Bersama Hari Suci Nyepi", HolidayKind.JOINT_LEAVE),
        IndonesianHoliday(LocalDate.of(2026, 3, 19), "Hari Suci Nyepi Tahun Baru Saka 1948", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 3, 20), "Cuti Bersama Idul Fitri 1447 H", HolidayKind.JOINT_LEAVE),
        IndonesianHoliday(LocalDate.of(2026, 3, 21), "Hari Raya Idul Fitri 1447 Hijriah", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 3, 22), "Hari Raya Idul Fitri 1447 Hijriah", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 3, 23), "Cuti Bersama Idul Fitri 1447 H", HolidayKind.JOINT_LEAVE),
        IndonesianHoliday(LocalDate.of(2026, 3, 24), "Cuti Bersama Idul Fitri 1447 H", HolidayKind.JOINT_LEAVE),
        IndonesianHoliday(LocalDate.of(2026, 4, 3), "Wafat Yesus Kristus", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 4, 5), "Kebangkitan Yesus Kristus (Paskah)", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 5, 1), "Hari Buruh Internasional", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 5, 14), "Kenaikan Yesus Kristus", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 5, 15), "Cuti Bersama Kenaikan Yesus Kristus", HolidayKind.JOINT_LEAVE),
        IndonesianHoliday(LocalDate.of(2026, 5, 27), "Hari Raya Idul Adha 1447 Hijriah", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 5, 28), "Cuti Bersama Idul Adha 1447 H", HolidayKind.JOINT_LEAVE),
        IndonesianHoliday(LocalDate.of(2026, 5, 31), "Hari Raya Waisak 2570 BE", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 6, 1), "Hari Lahir Pancasila", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 6, 16), "Tahun Baru Islam 1448 Hijriah", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 8, 17), "Hari Kemerdekaan Republik Indonesia", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 8, 25), "Maulid Nabi Muhammad SAW", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 12, 24), "Cuti Bersama Natal (Malam Natal)", HolidayKind.JOINT_LEAVE),
        IndonesianHoliday(LocalDate.of(2026, 12, 25), "Hari Raya Natal", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2026, 12, 31), "Malam Tahun Baru", HolidayKind.OBSERVANCE),

        // 2027
        IndonesianHoliday(LocalDate.of(2027, 1, 1), "Tahun Baru 2027 Masehi", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 1, 5), "Isra Mikraj Nabi Muhammad SAW", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 2, 6), "Tahun Baru Imlek 2578 Kongzili", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 3, 9), "Hari Suci Nyepi Tahun Baru Saka 1949", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 3, 10), "Hari Raya Idul Fitri 1448 Hijriah", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 3, 11), "Hari Raya Idul Fitri 1448 Hijriah", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 3, 26), "Wafat Yesus Kristus", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 5, 1), "Hari Buruh Internasional", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 5, 6), "Kenaikan Yesus Kristus", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 5, 17), "Hari Raya Idul Adha 1448 Hijriah", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 5, 20), "Hari Raya Waisak 2571 BE", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 6, 1), "Hari Lahir Pancasila", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 6, 6), "Tahun Baru Islam 1449 Hijriah", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 8, 17), "Hari Kemerdekaan Republik Indonesia", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 8, 15), "Maulid Nabi Muhammad SAW", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 12, 24), "Cuti Bersama Natal (Malam Natal)", HolidayKind.JOINT_LEAVE),
        IndonesianHoliday(LocalDate.of(2027, 12, 25), "Hari Raya Natal", HolidayKind.NATIONAL),
        IndonesianHoliday(LocalDate.of(2027, 12, 31), "Malam Tahun Baru", HolidayKind.OBSERVANCE)
    )

    fun forMonth(month: YearMonth): List<IndonesianHoliday> {
        return allHolidays
            .filter { it.date.year == month.year && it.date.monthValue == month.monthValue }
            .sortedBy { it.date }
    }

    fun byDateMap(month: YearMonth): Map<LocalDate, IndonesianHoliday> {
        return forMonth(month).associateBy { it.date }
    }
}
