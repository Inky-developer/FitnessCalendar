package com.inky.fitnesscalendar.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.MapColumn
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.inky.fitnesscalendar.data.EpochDay
import com.inky.fitnesscalendar.data.Feel
import com.inky.fitnesscalendar.data.ImageName
import com.inky.fitnesscalendar.db.entities.Day
import com.inky.fitnesscalendar.db.entities.RichDay
import com.inky.fitnesscalendar.db.entities.Steps
import com.inky.fitnesscalendar.view_model.statistics.GroupedSteps
import kotlinx.coroutines.flow.Flow

@Dao
interface DayDao {
    @Query("SELECT image_name FROM Day WHERE image_name IS NOT NULL")
    suspend fun getImages(): List<ImageName>

    @Transaction
    @Query("SELECT * FROM AllDaysView ORDER BY epoch_day DESC")
    fun getDays(): Flow<Map<@MapColumn(columnName = "epoch_day") EpochDay, RichDay>>

    @Query(
        "SELECT day FROM Day WHERE " +
                "(description LIKE :search OR :search IS NULL) AND" +
                "(feel IN (:feels) OR :isFeelEmpty) AND" +
                "(day >= :start OR :start IS NULL) AND" +
                "(day <= :end OR :end IS NULL) AND" +
                "(image_name IS NOT NULL == :hasImage OR :hasImage IS NULL)"
    )
    fun getDaysFiltered(
        search: String?,
        feels: List<Feel>,
        isFeelEmpty: Boolean,
        start: EpochDay?,
        end: EpochDay?,
        hasImage: Boolean?
    ): Flow<List<EpochDay>>

    @Transaction
    @Query("SELECT * FROM AllDaysView WHERE epoch_day = :day")
    fun get(day: EpochDay): Flow<RichDay?>

    @Transaction
    suspend fun upsertOrDelete(day: Day) {
        if (day.isDefault()) {
            internalDelete(day)
        } else {
            internalUpsert(day)
        }
    }

    @Upsert
    suspend fun upsertSteps(steps: List<Steps>)

    @Query("SELECT SUM(steps) AS totalSteps, day AS period FROM Steps GROUP BY period ORDER BY period")
    suspend fun groupStepsByDay(): List<GroupedSteps>

    @Query("SELECT SUM(steps) as totalSteps, (day - (day + 3) % 7) AS period FROM Steps GROUP BY period ORDER BY period")
    suspend fun groupStepsByWeek(): List<GroupedSteps>

    @Query("SELECT SUM(steps) AS totalSteps, CAST(strftime('%s', day * 86400, 'unixepoch', 'start of month') AS INTEGER) / 86400 AS period FROM Steps GROUP BY period ORDER BY period")
    suspend fun groupStepsMonth(): List<GroupedSteps>

    @Query("SELECT SUM(steps) AS totalSteps, CAST(strftime('%s', day * 86400, 'unixepoch', 'start of year') AS INTEGER) / 86400 AS period FROM Steps GROUP BY period ORDER BY period")
    suspend fun groupStepsByYear(): List<GroupedSteps>

    @Upsert
    suspend fun internalUpsert(day: Day)

    @Delete
    suspend fun internalDelete(day: Day)
}