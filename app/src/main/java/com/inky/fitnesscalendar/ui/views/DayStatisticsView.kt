package com.inky.fitnesscalendar.ui.views

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.inky.fitnesscalendar.R
import com.inky.fitnesscalendar.data.EpochDay
import com.inky.fitnesscalendar.di.AppRepository
import com.inky.fitnesscalendar.ui.components.defaultTopAppBarColors
import com.inky.fitnesscalendar.ui.util.Icons
import com.inky.fitnesscalendar.ui.util.SharedContentKey
import com.inky.fitnesscalendar.ui.util.defaultAreaFill
import com.inky.fitnesscalendar.ui.util.sharedBounds
import com.inky.fitnesscalendar.view_model.statistics.GroupedSteps
import com.inky.fitnesscalendar.view_model.statistics.Period
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.Scroll
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisGuidelineComponent
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate


private val xToLabelKey = ExtraStore.Key<Map<Int, Long>>()

@Composable
context(app: AppRepository)
fun DayStatisticsView(onOpenDrawer: () -> Unit) {
    val resources = LocalResources.current
    var period by rememberSaveable { mutableStateOf(Period.Month) }
    val modelProducer = remember { CartesianChartModelProducer() }

    LaunchedEffect(period) {
        withContext(Dispatchers.Default) {
            val groupedSteps = app.db.getStepsByPeriod(period)
                .ifEmpty { listOf(GroupedSteps(period = EpochDay.today(), totalSteps = 0)) }
            val xs = groupedSteps.mapIndexed { index, steps -> index to steps.period.day }.toMap()
            val ys = groupedSteps.map { it.totalSteps }

            modelProducer.runTransaction {
                lineModel {
                    series(y = ys)
                    extras { it[xToLabelKey] = xs }
                }
            }
        }
    }

    val layer = rememberLineCartesianLayer(
        lineProvider = LineCartesianLayer.LineProvider.series(
            LineCartesianLayer.rememberLine(
                fill = LineCartesianLayer.LineFill.single(Fill(colorResource(R.color.graph_speed))),
                areaFill = defaultAreaFill(colorResource(R.color.graph_speed)),
                stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 1.dp),
            )
        )
    )

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.days)) },
                colors = defaultTopAppBarColors(),
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icons.Menu(contentDescription = stringResource(R.string.Menu))
                    }
                },
                scrollBehavior = scrollBehavior,
                modifier = Modifier.sharedBounds(SharedContentKey.AppBar)
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .padding(contentPadding)
                .padding(horizontal = 8.dp)
        ) {
            SingleChoiceSegmentedButtonRow {
                Period.entries.withIndex().forEach { (index, entry) ->
                    SegmentedButton(
                        selected = entry == period,
                        onClick = { period = entry },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = Period.entries.size
                        )
                    ) {
                        Text(stringResource(entry.nameId))
                    }
                }
            }

            CartesianChartHost(
                chart = rememberCartesianChart(
                    layer,
                    startAxis = VerticalAxis.rememberStart(
                        title = { resources.getString(R.string.steps) },
                        titleComponent = legendComponent(),
                        horizontalLabelPosition = VerticalAxis.HorizontalLabelPosition.Inside
                    ),
                    bottomAxis = HorizontalAxis.rememberBottom(
                        guideline = null,
                        titleComponent = rememberTextComponent(
                            style = TextStyle(
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontFamily = FontFamily.Monospace
                            ),
                            background = rememberShapeComponent(
                                fill = Fill(MaterialTheme.colorScheme.secondaryContainer),
                                shape = RoundedCornerShape(percent = 33),
                            ),
                            padding = Insets(horizontal = 8.dp, vertical = 2.dp),
                            margins = Insets(top = 4.dp),
                        ),
                        valueFormatter = { ctx, value, _ ->
                            val localDate =
                                LocalDate.ofEpochDay(ctx.model.extraStore[xToLabelKey][value.toInt()]!!)
                            period.format(localDate, LocalDate.now())
                        },
                        itemPlacer = HorizontalAxis.ItemPlacer.aligned()
                    ),
                    marker = rememberDefaultCartesianMarker(
                        label = rememberTextComponent(
                            style = TextStyle(color = MaterialTheme.colorScheme.onPrimaryContainer),
                        ),
                        guideline = rememberAxisGuidelineComponent(),
                    )
                ),
                modelProducer = modelProducer,
                scrollState = rememberVicoScrollState(
                    initialScroll = Scroll.Absolute.End,
                    autoScrollCondition = { _, _ -> true }
                ),
                zoomState = rememberVicoZoomState(initialZoom = Zoom.x(8.0)),
            )
        }
    }
}

@Composable
private fun legendComponent() = rememberTextComponent(
    background = rememberShapeComponent(
        fill = Fill(MaterialTheme.colorScheme.secondaryContainer),
        shape = RoundedCornerShape(percent = 33),
        margins = Insets(all = 2.dp)
    ),
    style = TextStyle(
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        fontFamily = FontFamily.Monospace
    ),
    padding = Insets(horizontal = 8.dp, vertical = 4.dp),
)