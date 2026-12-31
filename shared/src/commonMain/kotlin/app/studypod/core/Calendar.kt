package app.studypod.core

/** Days since 1970 on the user's own clock. */
fun localDay(ms: Long, utcOffset: (Long) -> Long): Long = (ms + utcOffset(ms)).floorDiv(24 * 60 * 60 * 1000L)

/** A day as one number that reads like a date: 20261031 is 31 October 2026. */
fun dateNumber(day: Long): Int {
    // Counts in years that begin in March, so the leap day is the last one. Howard Hinnant's civil_from_days.
    val shifted = day + 719_468
    val era = shifted.floorDiv(146_097L)
    val dayOfEra = shifted - era * 146_097
    val yearOfEra = (dayOfEra - dayOfEra / 1_460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
    val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
    val shiftedMonth = (5 * dayOfYear + 2) / 153
    val dayOfMonth = dayOfYear - (153 * shiftedMonth + 2) / 5 + 1
    val month = if (shiftedMonth < 10) shiftedMonth + 3 else shiftedMonth - 9
    val year = yearOfEra + era * 400 + if (month <= 2) 1 else 0
    return (year * 10_000 + month * 100 + dayOfMonth).toInt()
}
