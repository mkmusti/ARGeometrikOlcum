package com.karaosman.argeometrikolcum.feature.measure

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.google.ar.core.Anchor
import com.google.ar.core.Frame
import com.google.ar.core.HitResult
import com.google.ar.core.Plane
import com.google.ar.core.Point
import com.karaosman.argeometrikolcum.core.permissions.CameraPermissionHelper
import com.karaosman.argeometrikolcum.core.utils.ArCoreAvailabilityHelper
import io.github.sceneview.ar.ARScene
import io.github.sceneview.ar.node.AnchorNode
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Size
import io.github.sceneview.node.CubeNode
import io.github.sceneview.node.CylinderNode
import io.github.sceneview.node.Node
import io.github.sceneview.node.SphereNode
import kotlin.math.atan2
import kotlin.math.pow
import kotlin.math.sqrt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasureScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    var statusText by remember { mutableStateOf("Kontrol ediliyor...") }
    var hasCameraPermission by remember { mutableStateOf(false) }
    var arReady by remember { mutableStateOf(false) }

    var latestFrame by remember { mutableStateOf<Frame?>(null) }
    var measurementText by remember { mutableStateOf("Henüz ölçüm yok") }
    var showPlaneRenderer by remember { mutableStateOf(true) }
    var centerHitValid by remember { mutableStateOf(false) }

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    val anchors = remember { mutableStateListOf<Anchor>() }
    val overlayPoints = remember { mutableStateListOf<Offset>() }

    val pointCounter = remember { mutableIntStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        statusText = if (granted) {
            "Kamera izni verildi."
        } else {
            "Kamera izni verilmedi."
        }
    }

    LaunchedEffect(Unit) {
        if (activity == null) {
            statusText = "Activity alınamadı."
            return@LaunchedEffect
        }

        statusText = ArCoreAvailabilityHelper.checkAvailability(activity)

        hasCameraPermission = CameraPermissionHelper.hasCameraPermission(activity)
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AR Ölçüm") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Geri")
                    }
                }
            )
        }
    ) { padding ->
        if (activity != null && hasCameraPermission && arReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .onSizeChanged { viewportSize = it }
            ) {
                val centerX = viewportSize.width / 2f
                val centerY = viewportSize.height / 2f

                ARScene(
                    modifier = Modifier.fillMaxSize(),
                    planeRenderer = showPlaneRenderer,
                    onSessionCreated = {
                        statusText = "AR oturumu oluşturuldu. Crosshair'i zemine hizala."
                    },
                    onSessionFailed = { exception ->
                        statusText = "AR oturumu başarısız: ${exception.message ?: "Bilinmeyen hata"}"
                    },
                    onTrackingFailureChanged = { failureReason ->
                        statusText = trackingMessage(failureReason?.name)
                    },
                    onSessionUpdated = { _, frame ->
                        latestFrame = frame

                        if (viewportSize.width > 0 && viewportSize.height > 0) {
                            centerHitValid = findValidHit(frame, centerX, centerY) != null
                        }

                        if (anchors.isEmpty() && centerHitValid) {
                            statusText = "Hazır. İlk noktayı koyabilirsin."
                        } else if (anchors.size == 1 && centerHitValid) {
                            statusText = "Hazır. İkinci noktayı koyabilirsin."
                        } else if (!centerHitValid) {
                            statusText = "Uygun yüzey yok. Zemine veya düz bir yüzeye hizala."
                        }
                    }
                ) {
                    anchors.getOrNull(0)?.let { anchor ->
                        AnchorNode(anchor = anchor) {
                            SphereNode(radius = 0.014f)
                        }
                    }

                    anchors.getOrNull(1)?.let { anchor ->
                        AnchorNode(anchor = anchor) {
                            CubeNode(size = Size(0.022f))
                        }
                    }

                    if (anchors.size >= 2) {
                        val p1 = anchors[0].pose
                        val p2 = anchors[1].pose

                        val start = Position(p1.tx(), p1.ty(), p1.tz())
                        val end = Position(p2.tx(), p2.ty(), p2.tz())

                        val lineLength = distanceBetween(anchors[0], anchors[1]).toFloat()
                        val mid = midpoint(start, end)
                        val yawDeg = yawBetween(start, end)

                        Node(
                            position = mid,
                            rotation = Rotation(x = 90f, y = -yawDeg, z = 0f)
                        ) {
                            CylinderNode(
                                radius = 0.004f,
                                height = lineLength
                            )
                        }
                    }
                }

                OverlayMeasurementLayer(
                    modifier = Modifier.fillMaxSize(),
                    points = overlayPoints,
                    measurementText = if (anchors.size >= 2) measurementText else null
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    StrongCrosshair(
                        color = if (centerHitValid) Color(0xFF43A047) else Color(0xFFE53935)
                    )
                }

                Card(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = measurementText,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Nokta sayısı: ${anchors.size}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val frame = latestFrame
                            if (frame == null) {
                                statusText = "Henüz kamera verisi alınmadı."
                                return@Button
                            }

                            if (viewportSize.width == 0 || viewportSize.height == 0) {
                                statusText = "Görünüm boyutu henüz hazır değil."
                                return@Button
                            }

                            val hitResult = findValidHit(frame, centerX, centerY)
                            if (hitResult == null) {
                                statusText = "Crosshair altında uygun yüzey bulunamadı."
                                return@Button
                            }

                            if (anchors.size >= 2) {
                                anchors.forEach { it.detach() }
                                anchors.clear()
                                overlayPoints.clear()
                                measurementText = "Yeni ölçüm başladı"
                                showPlaneRenderer = true
                                pointCounter.intValue = 0
                            }

                            val anchor = hitResult.createAnchor()
                            anchors.add(anchor)
                            overlayPoints.add(Offset(centerX, centerY))
                            pointCounter.intValue = anchors.size

                            when (anchors.size) {
                                1 -> {
                                    showPlaneRenderer = false
                                    measurementText = "1 nokta seçildi"
                                    statusText = "1. nokta yerleştirildi. Şimdi 2. noktayı hedefle."
                                }

                                2 -> {
                                    val distanceMeters = distanceBetween(anchors[0], anchors[1])
                                    val distanceCm = distanceMeters * 100.0

                                    measurementText = if (distanceMeters < 1.0) {
                                        "Mesafe: %.1f cm".format(distanceCm)
                                    } else {
                                        "Mesafe: %.3f m".format(distanceMeters)
                                    }

                                    statusText = "Ölçüm tamamlandı. Yeni ölçüm için tekrar Nokta Koy."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = centerHitValid
                    ) {
                        Text(
                            when (anchors.size) {
                                0 -> "1. Noktayı Koy"
                                1 -> "2. Noktayı Koy"
                                else -> "Yeni Ölçüm Başlat"
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (anchors.isNotEmpty()) {
                                    val last = anchors[anchors.size - 1]
                                    last.detach()
                                    anchors.removeAt(anchors.size - 1)

                                    if (overlayPoints.isNotEmpty()) {
                                        overlayPoints.removeAt(overlayPoints.size - 1)
                                    }

                                    measurementText = when (anchors.size) {
                                        0 -> "Henüz ölçüm yok"
                                        1 -> "1 nokta seçildi"
                                        else -> measurementText
                                    }

                                    statusText = when (anchors.size) {
                                        0 -> "İlk noktayı tekrar koy."
                                        1 -> "İkinci noktayı tekrar koy."
                                        else -> statusText
                                    }

                                    pointCounter.intValue = anchors.size
                                    showPlaneRenderer = anchors.isEmpty()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled = anchors.isNotEmpty()
                        ) {
                            Text("Geri Al")
                        }

                        Button(
                            onClick = {
                                anchors.forEach { it.detach() }
                                anchors.clear()
                                overlayPoints.clear()
                                measurementText = "Henüz ölçüm yok"
                                statusText = "Sıfırlandı. Crosshair'i zemine hizala."
                                showPlaneRenderer = true
                                pointCounter.intValue = 0
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Sıfırla")
                        }
                    }

                    Button(
                        onClick = {
                            showPlaneRenderer = !showPlaneRenderer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (showPlaneRenderer) {
                                "Beyaz Noktaları Gizle"
                            } else {
                                "Beyaz Noktaları Göster"
                            }
                        )
                    }

                    Text(
                        text = "Crosshair'i hedef noktaya getir ve butona bas.",
                        color = Color.White,
                        modifier = Modifier
                            .background(Color(0x66000000))
                            .padding(10.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "AR V1 Hazırlık Ekranı",
                    style = MaterialTheme.typography.headlineSmall
                )

                Text(text = statusText)

                Button(
                    onClick = {
                        if (activity != null) {
                            statusText = ArCoreAvailabilityHelper.requestArInstallIfNeeded(activity)
                            arReady = statusText.contains("hazır", ignoreCase = true) ||
                                    statusText.contains("oluşturulabilir", ignoreCase = true) ||
                                    statusText.contains("kurulum", ignoreCase = true)
                        } else {
                            statusText = "Activity bulunamadı."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("AR Servisini Kontrol Et")
                }

                Button(
                    onClick = {
                        if (hasCameraPermission) {
                            arReady = true
                            statusText = "AR kamera başlatılıyor..."
                        } else {
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("AR Kamerayı Başlat")
                }
            }
        }
    }
}

@Composable
private fun OverlayMeasurementLayer(
    modifier: Modifier = Modifier,
    points: List<Offset>,
    measurementText: String?
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (points.size >= 2) {
                drawLine(
                    color = Color(0xFF00E5FF),
                    start = points[0],
                    end = points[1],
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }

            points.forEachIndexed { index, point ->
                drawCircle(
                    color = Color.Black.copy(alpha = 0.55f),
                    radius = 13f,
                    center = point
                )
                drawCircle(
                    color = if (index == 0) Color(0xFFFFC107) else Color(0xFF00E676),
                    radius = 9f,
                    center = point
                )
            }
        }

        points.getOrNull(0)?.let { p1 ->
            PointBadge(text = "P1", center = p1)
        }

        points.getOrNull(1)?.let { p2 ->
            PointBadge(text = "P2", center = p2)
        }

        if (points.size >= 2 && measurementText != null) {
            val mid = Offset(
                (points[0].x + points[1].x) / 2f,
                (points[0].y + points[1].y) / 2f
            )

            PointBadge(
                text = measurementText,
                center = Offset(mid.x, mid.y - 28f),
                wide = true
            )
        }
    }
}

@Composable
private fun PointBadge(
    text: String,
    center: Offset,
    wide: Boolean = false
) {
    val density = LocalDensity.current
    val widthDp = if (wide) 120.dp else 36.dp
    val heightDp = 24.dp

    val xDp = with(density) { center.x.toDp() } - (widthDp / 2)
    val yDp = with(density) { center.y.toDp() } - (heightDp / 2)

    Box(
        modifier = Modifier
            .padding(start = xDp, top = yDp)
            .width(widthDp)
            .height(heightDp)
            .background(Color(0xCC101010)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun StrongCrosshair(
    color: Color
) {
    Canvas(modifier = Modifier.size(76.dp)) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f

        val lineLength = size.minDimension * 0.26f
        val gap = size.minDimension * 0.09f

        val shadowColor = Color.Black.copy(alpha = 0.62f)
        val ringRadius = size.minDimension * 0.18f

        drawCircle(
            color = shadowColor,
            radius = ringRadius + 2f,
            center = Offset(centerX, centerY),
            style = Stroke(width = 4f)
        )

        drawCircle(
            color = color.copy(alpha = 0.98f),
            radius = ringRadius,
            center = Offset(centerX, centerY),
            style = Stroke(width = 2.8f)
        )

        drawLine(
            color = shadowColor,
            start = Offset(centerX - lineLength, centerY),
            end = Offset(centerX - gap, centerY),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = shadowColor,
            start = Offset(centerX + gap, centerY),
            end = Offset(centerX + lineLength, centerY),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = shadowColor,
            start = Offset(centerX, centerY - lineLength),
            end = Offset(centerX, centerY - gap),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = shadowColor,
            start = Offset(centerX, centerY + gap),
            end = Offset(centerX, centerY + lineLength),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )

        drawLine(
            color = color,
            start = Offset(centerX - lineLength, centerY),
            end = Offset(centerX - gap, centerY),
            strokeWidth = 2.8f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(centerX + gap, centerY),
            end = Offset(centerX + lineLength, centerY),
            strokeWidth = 2.8f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(centerX, centerY - lineLength),
            end = Offset(centerX, centerY - gap),
            strokeWidth = 2.8f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(centerX, centerY + gap),
            end = Offset(centerX, centerY + lineLength),
            strokeWidth = 2.8f,
            cap = StrokeCap.Round
        )

        drawCircle(
            color = shadowColor,
            radius = 5.5f,
            center = Offset(centerX, centerY)
        )
        drawCircle(
            color = color,
            radius = 2.8f,
            center = Offset(centerX, centerY)
        )
    }
}

private fun trackingMessage(reasonName: String?): String {
    return when (reasonName) {
        null, "NONE" -> "Takip aktif"
        "BAD_STATE" -> "AR durumu uygun değil"
        "CAMERA_UNAVAILABLE" -> "Kamera şu anda kullanılamıyor"
        "EXCESSIVE_MOTION" -> "Telefon çok hızlı hareket ediyor"
        "INSUFFICIENT_FEATURES" -> "Yüzeyde yeterli detay yok"
        "INSUFFICIENT_LIGHT" -> "Yetersiz ışık"
        else -> "Takip sorunu: $reasonName"
    }
}

private fun findValidHit(frame: Frame, x: Float, y: Float): HitResult? {
    val hitResults = frame.hitTest(x, y)

    return hitResults.firstOrNull { hit ->
        val trackable = hit.trackable
        when (trackable) {
            is Plane -> trackable.isPoseInPolygon(hit.hitPose)
            is Point -> trackable.orientationMode == Point.OrientationMode.ESTIMATED_SURFACE_NORMAL
            else -> false
        }
    }
}

private fun distanceBetween(first: Anchor, second: Anchor): Double {
    val p1 = first.pose
    val p2 = second.pose

    val dx = (p2.tx() - p1.tx()).toDouble()
    val dy = (p2.ty() - p1.ty()).toDouble()
    val dz = (p2.tz() - p1.tz()).toDouble()

    return sqrt(dx.pow(2) + dy.pow(2) + dz.pow(2))
}

private fun midpoint(start: Position, end: Position): Position {
    return Position(
        x = (start.x + end.x) / 2f,
        y = (start.y + end.y) / 2f,
        z = (start.z + end.z) / 2f
    )
}

private fun yawBetween(start: Position, end: Position): Float {
    val dx = end.x - start.x
    val dz = end.z - start.z
    return Math.toDegrees(atan2(dz, dx).toDouble()).toFloat()
}