package com.inky.fitnesscalendar.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.inky.fitnesscalendar.R
import com.inky.fitnesscalendar.data.gpx.TrackSvg
import com.inky.fitnesscalendar.preferences.Preference
import com.inky.fitnesscalendar.ui.util.Icons
import com.inky.fitnesscalendar.ui.util.SharedContentKey
import com.inky.fitnesscalendar.ui.util.sharedElement
import com.inky.fitnesscalendar.ui.util.skipToLookaheadSize
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.camera.DpPadding
import org.maplibre.compose.expression.dsl.const
import org.maplibre.compose.expression.dsl.image
import org.maplibre.compose.expression.dsl.offset
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.GestureOptions
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.layer.BackgroundLayer
import org.maplibre.compose.layer.LineLayer
import org.maplibre.compose.layer.SymbolLayer
import org.maplibre.compose.map.LocalMapState
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.BasicDisappearingCompassButton
import org.maplibre.compose.overlay.BasicDisappearingScaleBar
import org.maplibre.compose.overlay.LocalViewportInsets
import org.maplibre.compose.overlay.MapOverlay
import org.maplibre.compose.source.GeoJsonData
import org.maplibre.compose.source.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.LineString
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position


@Composable
fun Map(
    trackSvg: TrackSvg,
    modifier: Modifier = Modifier,
    allowInteractions: Boolean = true,
    onClick: () -> ClickResult = { ClickResult.Pass }
) {
    val lineFeature = remember(trackSvg) {
        val geometry = LineString(trackSvg.points.map {
            Position(
                latitude = it.latitude,
                longitude = it.longitude
            )
        })
        Feature(geometry, null)
    }
    val startPoint = remember(trackSvg) {
        val point = trackSvg.points.first()
        Feature(Point(latitude = point.latitude, longitude = point.longitude), null)
    }
    val endPoint = remember(trackSvg) {
        val point = trackSvg.points.last()
        Feature(Point(latitude = point.latitude, longitude = point.longitude), null)
    }

    val uri = Preference.PREF_MAP_PROVIDER.current.takeIf { it.isNotBlank() }
    val baseStyle = uri?.let { BaseStyle.Uri(it) } ?: BaseStyle.Empty
    val mapState = rememberMapState(baseStyle = baseStyle) {
        if (uri == null) {
            val backgroundColor = MaterialTheme.colorScheme.primary
            BackgroundLayer(id = "background") {
                color = const(backgroundColor)
            }
        }

        val lineSource = rememberGeoJsonSource(GeoJsonData.Features(lineFeature))
        LineLayer(id = "track-path", source = lineSource) {
            color = const(Color.Blue)
            width = const(4.dp)
        }

        val locationIcon = image(painterResource(Icons.Location.resourceId), drawAsSdf = true)
        // This hardcoded offset has the purpose of putting the tip of the pin on the coordinate,
        // instead of its center
        val locationIconOffset = offset(0.dp, (-12).dp)

        val startSource = rememberGeoJsonSource(GeoJsonData.Features(startPoint))
        val startColor = colorResource(R.color.start_point)
        SymbolLayer(id = "start-point", source = startSource) {
            iconImage = locationIcon
            iconOffset = locationIconOffset
            iconColor = const(startColor)
        }

        val endSource = rememberGeoJsonSource(GeoJsonData.Features(endPoint))
        val endColor = colorResource(R.color.end_point)
        SymbolLayer(id = "end-point", source = endSource) {
            iconImage = locationIcon
            iconOffset = locationIconOffset
            iconColor = const(endColor)
        }
    }

    LaunchedEffect(trackSvg) {
        val boundingBox = trackSvg.bounds.toMapLibreBoundingBox()
        mapState.cameraForBounds(
            boundingBox,
            fit = CameraFit(
                margin = DpPadding(32.dp, 32.dp, 32.dp, 32.dp)
            )
        )?.let { mapState.moveCamera(it.toCameraUpdate()) }
    }

    MaplibreMap(
        state = mapState,
        gestureOptions = if (allowInteractions) GestureOptions.Standard else GestureOptions.None,
        interactions = MapInteractions {
            this.onClick { _ -> onClick() }
        },
        modifier = Modifier
            .sharedElement(SharedContentKey.Map)
            .skipToLookaheadSize() then modifier
    ) {
        val mapState = checkNotNull(LocalMapState.current)
        Box(
            Modifier
                .fillMaxSize()
                .padding(LocalViewportInsets.current)
                .consumeWindowInsets(LocalViewportInsets.current)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(MapOverlay.Spacing),
        ) {
            BasicDisappearingScaleBar(
                metersPerDp = { mapState.viewport?.metersPerDpAtCenter() ?: 0.0 },
                zoom = { mapState.cameraPosition.zoom },
                modifier = Modifier.align(Alignment.TopStart),
            )

            BasicDisappearingCompassButton(modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}