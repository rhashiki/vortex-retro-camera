package com.vortex.retrocamera.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import com.vortex.retrocamera.film.CameraKit
import com.vortex.retrocamera.film.FilmCounter
import android.widget.ImageView
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.vortex.retrocamera.film.PhotoGrade
import com.vortex.retrocamera.video.VideoPhase
import com.vortex.retrocamera.CameraLevelView

internal val Violet = Color(0xFFA461FF)
internal val Ember = Color(0xFFFFC289)
internal val Surface = Color(0xFF17161C)
internal val Graphite = Color(0xFF0D0C10)
internal val Rim = Color(0xFF36343F)
internal val VioletLight = Color(0xFFD1ABFF)
internal val Pearl = Color(0xFFF8F4FB)
internal val Muted = Color(0xFFB5B1BF)
internal val BlackGlass = Color(0xCE101015)

data class HistogramRgb(
    val red: List<Int> = emptyList(),
    val green: List<Int> = emptyList(),
    val blue: List<Int> = emptyList()
)

data class CameraUiSnapshot(
    val mode: String = "Foto",
    val night: Boolean = false,
    val flash: String = "OFF",
    val kit: CameraKit = CameraKit(),
    val favorites: Set<String> = emptySet(),
    val focusDistance: Float = 0f,
    val soundEnabled: Boolean = true,
    val reveal: Bitmap? = null,
    val revealKit: CameraKit? = null,
    val zoom: Float = 1f,
    val zoomLevels: List<Float> = listOf(1f),
    val grade: PhotoGrade = PhotoGrade(),
    val manualFocus: Boolean = false,
    val manualFocusAvailable: Boolean = false,
    val manualExposure: Boolean = false,
    val manualExposureAvailable: Boolean = false,
    val iso: Int = 400,
    val shutterMs: Long = 8L,
    val busy: Boolean = false,
    val filmPreviews: Map<Int, Bitmap> = emptyMap(),
    val histogram: HistogramRgb = HistogramRgb(),
    val count: Int = 0,
    val videoPhase: VideoPhase = VideoPhase.IDLE,
    val videoElapsedMs: Long = 0,
    val videoAudioEnabled: Boolean = false,
    val videoReady: Boolean = false,
    val grainStrength: Float = 1.6f,
    val burnChance: Float = .16f,
    val dateStamp: Boolean = false,
    val focusX: Float? = null,
    val focusY: Float? = null,
    val photosRendering: Int = 0
)

/**
 * No simulated functionality: all callbacks are backed by the existing
 * MainActivity/CameraX/FilmProcessor code, or explicitly report unsupported.
 */
data class CameraUiActions(
    val takePhoto: () -> Unit,
    val switchLens: () -> Unit,
    val openGallery: () -> Unit,
    val cycleFlash: () -> Unit,
    val toggleNight: () -> Unit,
    val chooseMode: (String) -> Unit,
    val setZoom: (Float) -> Unit,
    val selectKit: (CameraKit) -> Unit,
    val favorite: (String) -> Unit,
    val filtersVisible: (Boolean) -> Unit,
    val setGrade: (String, Float) -> Unit,
    val chooseFocus: (Boolean) -> Unit,
    val setFocusDistance: (Float) -> Unit,
    val proManual: (Boolean) -> Unit,
    val setIso: (Int) -> Unit,
    val setShutter: (Long) -> Unit,
    val showInfo: (String) -> Unit,
    val toggleVideoRecording: () -> Unit,
    val pauseResumeVideo: () -> Unit,
    val toggleVideoAudio: () -> Unit,
    val setFilmFx: (String, Float) -> Unit
)

internal enum class CameraPanel(val title: String) {
    BODY("Câmera"), LENS("Lente"), FILTERS("Filme"), ADJUST("Cor"), FOCUS("Foco"),
    PRO("Exposição"), EFFECTS("Efeitos"), OPTIONS("Preferências"), WB("Balanço de branco")
}

@Composable
fun VortexCameraScreen(
    preview: PreviewView, gallery: ImageView, snapshot: CameraUiSnapshot, actions: CameraUiActions
) {
    var panel by rememberSaveable { mutableStateOf<CameraPanel?>(null) }
    var grid by rememberSaveable { mutableStateOf(true) }
    var meters by rememberSaveable { mutableStateOf(true) }
    val video = snapshot.mode == "Vídeo"
    val active = video && snapshot.videoPhase in setOf(VideoPhase.RECORDING, VideoPhase.PAUSED,
        VideoPhase.PREPARING, VideoPhase.FINALIZING)
    val showFilms = panel == CameraPanel.FILTERS && !video
    DisposableEffect(showFilms) {
        if (showFilms) actions.filtersVisible(true)
        onDispose { if (showFilms) actions.filtersVisible(false) }
    }
    fun toggle(next: CameraPanel) {
        panel = if (panel == next) null else next
    }
    BackHandler(enabled = panel != null) { panel = null }
    BoxWithConstraints(Modifier.fillMaxSize().background(Graphite).safeDrawingPadding()) {
        val landscape = maxWidth > maxHeight
        val small = if (landscape) maxHeight < 365.dp else maxHeight < 700.dp
        val gap = if (small) 4.dp else 10.dp
        val railWidth = if (landscape) minOf(336.dp, maxWidth * .47f) else 0.dp
        val dockHeight = (if (small) 176.dp else 202.dp)
        val header = 50.dp
        val finger = LocalHapticFeedback.current
        val onMode: (String) -> Unit = { name ->
            if (!snapshot.busy && !active) {
                when (name) {
                    "Retrô" -> {
                        if (video) actions.chooseMode("Foto")
                        toggle(CameraPanel.FILTERS)
                    }
                    "Pro" -> {
                        actions.chooseMode(name)
                        toggle(CameraPanel.PRO)
                    }
                    else -> {
                        panel = null
                        actions.chooseMode(name)
                    }
                }
            }
        }
        // The camera surface never moves when opening or closing a selector.
        Box(Modifier.fillMaxSize().padding(
            top = header, bottom = if (landscape) gap else dockHeight,
            start = gap, end = gap + railWidth
        ), contentAlignment = Alignment.Center) {
            val aspect = if (video) { if (landscape) 16f / 9 else 9f / 16 }
                else snapshot.kit.body.aspect(landscape)
            Box(Modifier.aspectRatio(aspect).clip(RoundedCornerShape(13.dp)).background(Color.Black)
                .border(1.dp, Rim, RoundedCornerShape(13.dp))) {
                AndroidView(factory = { preview }, modifier = Modifier.fillMaxSize().testTag("camera_preview"))
                if (grid) CameraGrid(Modifier.fillMaxSize())
                Canvas(Modifier.fillMaxSize()) {
                    val fx = snapshot.focusX
                    val fy = snapshot.focusY
                    if (fx != null && fy != null) {
                        val p = Offset(size.width * fx, size.height * fy)
                        drawCircle(Color.Black.copy(alpha = .32f), 24.dp.toPx(), p, style = Stroke(3.dp.toPx()))
                        drawCircle(VioletLight, 24.dp.toPx(), p, style = Stroke(1.7.dp.toPx()))
                        drawCircle(Pearl, 2.dp.toPx(), p)
                    } else {
                        val arm = 6.dp.toPx()
                        val color = Color.White.copy(alpha = .66f)
                        drawLine(color, center - Offset(arm, 0f), center + Offset(arm, 0f), 1.dp.toPx())
                        drawLine(color, center - Offset(0f, arm), center + Offset(0f, arm), 1.dp.toPx())
                    }
                }
                Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Row(Modifier.background(BlackGlass, RoundedCornerShape(9.dp))
                        .clickable { toggle(CameraPanel.FOCUS) }.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        VortexGlyph("Foco", 16.dp, color = VioletLight)
                        Text(if (snapshot.manualFocus) " MF" else " AF", color = Pearl, fontSize = 11.sp,
                            fontWeight = FontWeight.Bold)
                    }
                    if (!video && meters) RgbHistogram(snapshot.histogram)
                }
                if (meters && snapshot.mode == "Pro") AndroidView(factory = { CameraLevelView(it) },
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp).size(49.dp))
                if (snapshot.photosRendering > 0 || snapshot.busy) {
                    Text(if (snapshot.busy && snapshot.night) "Segure firme" else if (snapshot.busy)
                        "Capturando" else "Revelando · ${snapshot.photosRendering}",
                        Modifier.align(Alignment.TopCenter).padding(top = 54.dp)
                            .background(BlackGlass, CircleShape).padding(horizontal = 13.dp, vertical = 6.dp)
                            .testTag("photo_processing_status"), fontSize = 11.sp, color = Ember)
                }
                ZoomStrip(snapshot, actions, Modifier.align(Alignment.BottomCenter).padding(10.dp))
                val print = snapshot.reveal
                val kit = snapshot.revealKit
                if (!video && print != null && kit != null && panel == null) {
                    key(print) {
                        var entered by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) { entered = true }
                        val size by animateFloatAsState(if (entered) 1f else .70f, tween(230), label = "print")
                        Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 60.dp)
                            .scale(size).rotate(-5f).shadow(6.dp).background(Color(0xFFF8F5EC))
                            .clickable { actions.openGallery() }.padding(5.dp).width(92.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(print.asImageBitmap(), "Foto salva", Modifier.fillMaxWidth().height(96.dp),
                                contentScale = ContentScale.Crop)
                            Text(kit.film, Modifier.padding(top = 4.dp), color = Graphite, fontSize = 9.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(header).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            VortexMark(Modifier.size(27.dp))
            Text("VORTEX", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Pearl,
                letterSpacing = 1.8.sp, maxLines = 1)
            Spacer(Modifier.weight(1f))
            if (!video) {
                RollMeter(snapshot.count)
                Spacer(Modifier.weight(1f))
                IconKey("Flash", "Flash ${snapshot.flash}", actions.cycleFlash,
                    if (snapshot.flash != "OFF") Ember else Pearl, badge = when(snapshot.flash) {
                        "AUTO" -> "A"
                        "ON" -> "+"
                        else -> "×"
                    })
            } else {
                Text("MP4", color = Ember, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.weight(1f))
            }
            IconKey("Grade", "Grade de composição", { grid = !grid }, if (grid) VioletLight else Muted)
            IconKey("Ajustes", "Ajustes da câmera", {
                toggle(if (video) CameraPanel.FOCUS else CameraPanel.OPTIONS)
            }, if (panel == CameraPanel.OPTIONS) VioletLight else Pearl)
        }
        Column(
            (if (landscape) Modifier.align(Alignment.CenterEnd).width(railWidth).padding(top = header)
                else Modifier.align(Alignment.BottomCenter).fillMaxWidth())
                .height(dockHeight).padding(horizontal = if (small) 6.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly
        ) {
            if (video) VideoTools(snapshot, actions, active) else
                KitStrip(snapshot, panel, small, ::toggle)
            Row(Modifier.fillMaxWidth().height(if (small) 72.dp else 86.dp).testTag("shutter_dock"),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Surface)
                    .border(1.dp, Rim, RoundedCornerShape(12.dp)).clickable(enabled = !active && !snapshot.busy,
                        onClick = actions.openGallery).testTag("open_gallery")) {
                    AndroidView(factory = { gallery }, modifier = Modifier.fillMaxSize().padding(3.dp))
                }
                IconKey("Foco", "Foco", { toggle(CameraPanel.FOCUS) },
                    if (snapshot.manualFocus || panel == CameraPanel.FOCUS) VioletLight else Muted)
                Shutter(video, active, !snapshot.busy && snapshot.videoPhase != VideoPhase.PREPARING &&
                    snapshot.videoPhase != VideoPhase.FINALIZING, small) {
                    panel = null
                    finger.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (video) actions.toggleVideoRecording() else actions.takePhoto()
                }
                if (video) {
                    IconKey(if (snapshot.videoPhase == VideoPhase.PAUSED) "Retomar" else "Pausar",
                        "Pausar ou retomar", actions.pauseResumeVideo, if (active) Pearl else Rim,
                        enabled = snapshot.videoPhase == VideoPhase.PAUSED || snapshot.videoPhase == VideoPhase.RECORDING)
                } else {
                    IconKey("Retrô", "Efeitos do filme", { toggle(CameraPanel.EFFECTS) },
                        if (panel == CameraPanel.EFFECTS) VioletLight else Muted)
                }
                Box(Modifier.size(48.dp).background(Surface, CircleShape).border(1.dp, Rim, CircleShape),
                    contentAlignment = Alignment.Center) {
                    IconKey("Virar", "Alternar câmera", actions.switchLens, if (active) Rim else Pearl,
                        enabled = !active && !snapshot.busy)
                }
            }
            Row(Modifier.fillMaxWidth().height(if (small) 44.dp else 48.dp).testTag("mode_navigation"),
                verticalAlignment = Alignment.CenterVertically) {
                listOf("Retrô", "Vídeo", "Foto", "Pro", "Noite").forEach { name ->
                    val chosen = when {
                        panel == CameraPanel.FILTERS -> name == "Retrô"
                        snapshot.night -> name == "Noite"
                        else -> name == snapshot.mode
                    }
                    Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp))
                        .testTag("mode_" + name.lowercase())
                        .semantics {
                            selected = chosen
                            if (name == "Retrô") contentDescription = "Abrir filtros retrô"
                        }.clickable(enabled = !active && !snapshot.busy, role = Role.Tab) { onMode(name) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        Text(name, color = if (chosen) VioletLight else Muted,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp, maxLines = 1)
                        Spacer(Modifier.height(5.dp))
                        Box(Modifier.width(16.dp).height(2.dp).background(
                            if (chosen) Violet else Color.Transparent, CircleShape))
                    }
                }
            }
        }
        val open = panel
        if (open != null) {
            val available = if (landscape) maxHeight - header else maxHeight - header - dockHeight
            val limit = minOf(available - 8.dp, if (landscape) 290.dp else maxHeight * .43f)
            Box(Modifier.align(Alignment.BottomCenter).padding(start = gap, end = gap + railWidth,
                bottom = if (landscape) gap else dockHeight + 2.dp)
                .widthIn(max = 530.dp).fillMaxWidth().heightIn(max = limit.coerceAtLeast(60.dp))
                .testTag("expanded_panel")) {
                KitPanel(open, snapshot, actions, landscape, meters, { meters = !meters },
                    change = { panel = it }, close = { panel = null })
            }
        }
    }
}

@Composable private fun RollMeter(total: Int) {
    val counter = FilmCounter(total)
    Column(Modifier.width(73.dp).semantics {
        contentDescription = "Rolo ${counter.roll}, ${counter.exposed} de 36, $total fotos salvas"
    }.testTag("roll_meter"), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("%02d / 36".format(counter.exposed), color = Ember, fontSize = 12.sp,
            fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = .8.sp, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Canvas(Modifier.fillMaxWidth().height(4.dp)) {
            val step = size.width / 36
            repeat(36) { i ->
                drawRect(if (i < counter.exposed) Ember else Color(0xFF5B5157),
                    Offset(step * i, 0f), Size(step * .55f, size.height * if (i % 6 == 0) 1f else .65f))
            }
        }
    }
}

@Composable internal fun IconKey(icon: String, label: String, action: () -> Unit,
    tint: Color = Pearl, badge: String = "", enabled: Boolean = true) {
    Box(Modifier.size(40.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = action)
        .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        VortexGlyph(icon, 23.dp, color = tint)
        if (badge.isNotEmpty()) Text(badge, Modifier.align(Alignment.TopEnd).padding(end = 1.dp),
            color = tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable private fun Shutter(video: Boolean, active: Boolean, enabled: Boolean, compact: Boolean, shoot: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .91f else 1f, tween(85), label = "shutter")
    val accent = if (video) Color(0xFFFF465F) else Violet
    Box(Modifier.size(if (compact) 71.dp else 82.dp).clip(CircleShape)
        .clickable(interactionSource = interaction, indication = null, role = Role.Button, enabled = enabled, onClick = shoot)
        .semantics { contentDescription = if (!video) "Fotografar" else if (active) "Finalizar vídeo" else "Gravar vídeo" }
        .testTag(if (video) "video_record_button" else "shutter_button"), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            repeat(72) { i ->
                rotate(i * 5f) {
                    drawLine(if (i % 3 == 0) Color(0xFF928B9F) else Rim,
                        Offset(center.x, 0f), Offset(center.x, radius * .075f), .9.dp.toPx())
                }
            }
            drawCircle(accent, radius * .86f, style = Stroke(2.6.dp.toPx()))
            drawCircle(Brush.verticalGradient(listOf(Color(0xFF26232D), Color(0xFF0D0B11))), radius * .8f)
        }
        val button = if (active) RoundedCornerShape(6.dp) else CircleShape
        Box(Modifier.fillMaxSize(if (active) .34f else .68f).scale(scale).clip(button)
            .background(Brush.verticalGradient(if (video) listOf(Color(0xFFFF7A80), accent)
                else listOf(Color.White, if (enabled) Color(0xFFDCD9E5) else Muted))))
    }
}

private fun zoomLabel(value: Float): String = (if (value % 1f == 0f) value.toInt().toString()
    else "%.1f".format(value).replace('.', ',')) + "×"

@Composable private fun ZoomStrip(s: CameraUiSnapshot, a: CameraUiActions, modifier: Modifier) {
    if (s.zoomLevels.size <= 1) return
    val nearest = s.zoomLevels.minByOrNull { kotlin.math.abs(it - s.zoom) }
    Row(modifier.clip(CircleShape).background(BlackGlass).horizontalScroll(rememberScrollState()).padding(3.dp)) {
        s.zoomLevels.forEach { ratio ->
            val active = ratio == nearest
            Box(Modifier.height(35.dp).widthIn(min = 38.dp).clip(CircleShape)
                .background(if (active) Color(0xFF4A3262) else Color.Transparent)
                .clickable { a.setZoom(ratio) }.padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                Text(zoomLabel(if (active) s.zoom else ratio), color = if (active) VioletLight else Pearl,
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable private fun VideoTools(s: CameraUiSnapshot, a: CameraUiActions, active: Boolean) {
    val seconds = s.videoElapsedMs / 1000L
    Row(Modifier.fillMaxWidth().height(52.dp).background(Surface, RoundedCornerShape(14.dp))
        .padding(horizontal = 14.dp).testTag("floating_controls"), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(when (s.videoPhase) {
            VideoPhase.PREPARING -> "Preparando…"
            VideoPhase.RECORDING -> "REC  %02d:%02d".format(seconds / 60, seconds % 60)
            VideoPhase.PAUSED -> "Pausa  %02d:%02d".format(seconds / 60, seconds % 60)
            VideoPhase.FINALIZING -> "Salvando…"
            else -> "Vídeo sem filtro"
        }, Modifier.testTag("video_status"), color = if (active) Color(0xFFFF7C85) else Pearl, fontSize = 13.sp)
        Text(if (s.videoAudioEnabled) "Com áudio" else "Sem áudio",
            Modifier.clip(CircleShape).background(Graphite).clickable(enabled = !active, onClick = a.toggleVideoAudio)
                .padding(horizontal = 12.dp, vertical = 10.dp), color = VioletLight, fontSize = 12.sp)
    }
}

@Composable private fun VortexMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val outer = size.minDimension * .49f
        // Six optical blades produce the rotating iris logo of the approved reference.
        repeat(6) { i ->
            rotate(i * 60f, center) {
                val p = Path().apply {
                    moveTo(center.x + outer * .09f, center.y + outer * .13f)
                    cubicTo(
                        center.x - outer * .50f, center.y - outer * .05f,
                        center.x - outer * .67f, center.y - outer * .60f,
                        center.x - outer * .25f, center.y - outer * .98f
                    )
                    cubicTo(
                        center.x + outer * .22f, center.y - outer * 1.12f,
                        center.x + outer * .80f, center.y - outer * .59f,
                        center.x + outer * .59f, center.y - outer * .35f
                    )
                    cubicTo(
                        center.x + outer * .40f, center.y - outer * .12f,
                        center.x + outer * .20f, center.y - outer * .01f,
                        center.x + outer * .09f, center.y + outer * .13f
                    )
                    close()
                }
                drawPath(p,
                    Brush.linearGradient(
                        listOf(Color(0xFFE7A8FF), Color(0xFF9C14EB), Color(0xFF41006F))
                    )
                )
            }
        }
        drawCircle(Color(0xFF120419), outer * .16f)
    }
}

@Composable private fun RgbHistogram(rgb: HistogramRgb) {
    Box(
        Modifier.size(72.dp, 38.dp).background(BlackGlass, RoundedCornerShape(9.dp)).testTag("rgb_histogram")
            .padding(7.dp)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val triples = listOf(
                rgb.red to Color(0x99FF4444),
                rgb.green to Color(0x990AFF77),
                rgb.blue to Color(0xAA3D72FF)
            )
            triples.forEach { (hist, color) ->
                if (hist.isEmpty()) return@forEach
                val maximum = hist.maxOrNull()?.coerceAtLeast(1)?.toFloat() ?: 1f
                val step = size.width / hist.size
                val p = Path().apply {
                    moveTo(0f, size.height)
                    hist.forEachIndexed { i, value ->
                        lineTo(i * step, size.height * (1f - value / maximum))
                    }
                    lineTo(size.width, size.height); close()
                }
                drawPath(p, color)
            }
        }
        if (rgb.red.isEmpty()) Text("RGB", Modifier.align(Alignment.Center),
            fontSize = 10.sp, color = Muted)
    }
}

@Composable private fun CameraGrid(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val line = Color(0x45FFFFFF)
        for (n in 1..2) {
            drawLine(line, Offset(size.width * n / 3f, 0f),
                Offset(size.width * n / 3f, size.height), .8.dp.toPx())
            drawLine(line, Offset(0f, size.height * n / 3f),
                Offset(size.width, size.height * n / 3f), .8.dp.toPx())
        }
    }
}
