package com.inky.fitnesscalendar.view_model.statistics

import com.inky.fitnesscalendar.data.EpochDay

data class GroupedSteps(
    val period: EpochDay,
    val totalSteps: Int
)
