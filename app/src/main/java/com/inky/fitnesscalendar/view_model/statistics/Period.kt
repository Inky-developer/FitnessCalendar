package com.inky.fitnesscalendar.view_model.statistics

import android.text.format.DateFormat
import com.inky.fitnesscalendar.R
import com.inky.fitnesscalendar.data.ActivityStatistics
import com.inky.fitnesscalendar.data.LocalDateRange
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalUnit
import java.util.Locale

/**
 * A time period for the statistics view.
 *
 * This decides by what time span values should be displayed (E.g. show individual days or group activities by week)
 */
enum class Period(
    val nameId: Int,
    val xLabelId: Int,
    val numVisibleDays: Double,
    private val temporalUnit: TemporalUnit
) {
    Day(R.string.days, R.string.day, 7.0, ChronoUnit.DAYS),
    Week(R.string.weeks, R.string.week, 5.0, ChronoUnit.WEEKS),
    Month(R.string.months, R.string.month, 6.0, ChronoUnit.MONTHS),
    Year(R.string.years, R.string.year, 4.0, ChronoUnit.YEARS);

    /**
     * Groups the given statistics to a list of value and x-axis label for that group
     */
    fun filter(statistics: ActivityStatistics): Map<Long, StatisticsEntry> {
        // TODO: Filter out older statistics already in the db query
        val today = LocalDate.now()

        val result = mutableMapOf<Long, StatisticsEntry>()
        val activityMap = groupStats(statistics).toSortedMap(LocalDateRange.COMPARATOR)
        // Make sure there are at least two data points
        // Otherwise, the graph might not render correctly
        val currentRange = rangeOf(today)
        val prevRange = rangeOf(today.minus(1, temporalUnit))
        activityMap.putIfAbsent(currentRange, ActivityStatistics(emptyList()))
        activityMap.putIfAbsent(prevRange, ActivityStatistics(emptyList()))

        var index = 0L
        for ((range, stats) in activityMap) {
            val start = range.start
            if (start.toLocalDate().isAfter(today)) {
                break
            }
            result[index] = StatisticsEntry(
                statistics = stats,
                entryName = format(start.toLocalDate(), today)
            )
            index += 1

            if (LocalDateRange.COMPARATOR.compare(range, currentRange) < 0) {
                var nextRange = rangeOf(range.endExclusive.toLocalDate())
                while (!activityMap.contains(nextRange)) {
                    result[index] = StatisticsEntry(
                        statistics = ActivityStatistics(emptyList()),
                        entryName = format(nextRange.start.toLocalDate(), today)
                    )
                    index += 1
                    nextRange = rangeOf(nextRange.endExclusive.toLocalDate())
                }
            }
        }

        return result
    }

    private fun groupStats(statistics: ActivityStatistics) = when (this) {
        Day -> statistics.activitiesByDay()
        Week -> statistics.activitiesByWeek()
        Month -> statistics.activitiesByMonth()
        Year -> statistics.activitiesByYear()
    }

    private fun rangeOf(date: LocalDate) = when (this) {
        Day -> LocalDateRange.dayOf(date)
        Week -> LocalDateRange.weekOf(date)
        Month -> LocalDateRange.monthOf(date)
        Year -> LocalDateRange.yearOf(date)
    }

    fun format(date: LocalDate, today: LocalDate): String = when (this) {
        Day -> formatRelativeDay(date, today)
        Week -> date.format(dateFormatter)
        Month -> formatRelativeMonth(date, today)
        Year -> date.year.toString()
    }

    private fun formatRelativeDay(day: LocalDate, today: LocalDate): String {
        return if (today.minusWeeks(1).isBefore(day)) {
            day.dayOfWeek.getDisplayName(
                TextStyle.SHORT,
                Locale.getDefault()
            )
        } else {
            day.format(dateFormatter)
        }
    }

    private fun formatRelativeMonth(date: LocalDate, today: LocalDate): String {
        val locale = Locale.getDefault()
        val skeleton = if (today.minusMonths(12).isBefore(date)) "MMM" else "MMMyy"
        val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
        return date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    data class StatisticsEntry(val statistics: ActivityStatistics, val entryName: String)

    companion object {
        private val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
    }
}