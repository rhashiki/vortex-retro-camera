package com.vortex.retrocamera.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import com.vortex.retrocamera.film.CameraKit
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import kotlin.math.roundToInt
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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

internal val Gold = Color(0xFFFFB006)
internal val Ember = Color(0xFFFFB706)
internal val Surface = Color(0xFF1A1918)
internal val Graphite = Color(0xFF090908)
internal val Rim = Color(0xFF37332F)
internal val GoldSoft = Color(0xFFFFCB66)
internal val Pearl = Color(0xFFF2EEE5)
internal val Muted = Color(0xFFB9B3AB)
internal val BlackGlass = Color(0xAD12110F)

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
    val timerSeconds: Int = 0,
    val timerRemaining: Int = 0,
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

@Composable fun VortexCameraScreen(
    preview: PreviewView, snapshot: CameraUiSnapshot, actions: CameraUiActions
) {
    var panel by rememberSaveable { mutableStateOf<CameraPanel?>(null) }
    var grid by rememberSaveable { mutableStateOf(true) }
    var meters by rememberSaveable { mutableStateOf(false) }
    var samples by rememberSaveable { mutableStateOf(false) }
    val video = snapshot.mode == "Vídeo"
    val active = video && snapshot.videoPhase in setOf(VideoPhase.RECORDING, VideoPhase.PAUSED,
        VideoPhase.PREPARING, VideoPhase.FINALIZING)
    val kitOpen = panel in listOf(CameraPanel.BODY,CameraPanel.LENS,CameraPanel.FILTERS)
    val liveSamples = kitOpen && samples && !video
    DisposableEffect(liveSamples) {
        if (liveSamples) actions.filtersVisible(true)
        onDispose { if (liveSamples) actions.filtersVisible(false) }
    }
    fun toggle(next: CameraPanel) { panel = if (panel == next) null else next }
    val choose: (String) -> Unit = { name ->
        if (!active && !snapshot.busy) {
            if (name != "Noite" || !snapshot.night) actions.chooseMode(name)
            panel = if (name == "Pro") CameraPanel.PRO else null
        }
    }
    val feedback = LocalHapticFeedback.current
    val shoot = {
        panel = null
        feedback.performHapticFeedback(HapticFeedbackType.LongPress)
        if (video) actions.toggleVideoRecording() else actions.takePhoto()
    }
    BackHandler(enabled = panel != null) { panel = null }
    BoxWithConstraints(Modifier.fillMaxSize().background(Graphite).safeDrawingPadding(),
        contentAlignment = Alignment.Center) {
        val wide = maxWidth > maxHeight
        val h = maxHeight
        val w = if(wide) maxWidth else minOf(maxWidth,h*.635f)
        val unit = minOf(w/852f,h/1710f)
        val crown = if(wide) minOf(75.dp,h*.2f) else unit*227f
        val base = if(wide) minOf(121.dp,h*.32f) else unit*292f
        val shelf = if(wide) minOf(141.dp,h*.38f) else unit*288f
        val margin = if(wide) 12.dp else w*(60f/852f)
        val deck = if(wide) minOf(348.dp,w*.415f) else w*(736f/852f)
        val bottom = if(wide) 9.dp else base+shelf+unit*37f
        val right = if(wide) deck+24.dp else margin
        val glassW = (w-margin-right).coerceAtLeast(40.dp)
        val glassH = (h-crown-bottom).coerceAtLeast(40.dp)
        val mode = if(snapshot.night) "Noite" else snapshot.mode
        Box(Modifier.size(w,h).testTag("analog_body")) {
            CameraShell(crown,base,wide)
            CameraCrown(snapshot.count,mode,!active && !snapshot.busy,
                { toggle(CameraPanel.OPTIONS) },Modifier.align(Alignment.TopCenter)
                    .width(if(wide) minOf(w,415.dp) else w).height(crown))
            Box(Modifier.offset(x=margin,y=crown).size(glassW,glassH),contentAlignment=Alignment.Center) {
                val ratio = if(video) { if(wide) 16f/9f else 9f/16f } else snapshot.kit.body.aspect(wide)
                val radius = RoundedCornerShape(13.dp)
                Box(Modifier.aspectRatio(ratio).drawBehind {
                    val pad=5.dp.toPx()
                    drawRoundRect(Brush.verticalGradient(listOf(Color(0xff4b4742),Color.Black,
                        Color(0xff45413e))),Offset(-pad,-pad),
                        Size(size.width+2*pad,size.height+2*pad),CornerRadius(17.dp.toPx()))
                    drawRoundRect(Color(0xff0a0909),Offset(1-pad,1-pad),
                        Size(size.width+2*pad-2,size.height+2*pad-2),CornerRadius(16.dp.toPx()))
                }.clip(radius).background(Color.Black)) {
                    AndroidView(factory={preview},modifier=Modifier.fillMaxSize().testTag("camera_preview"))
                    Finder(snapshot,actions,grid,meters,video,::toggle)
                }
            }
            val deckX=if(wide) w-deck-10.dp else (w-deck)/2f
            val deckY=if(wide) crown+(h-crown-base-shelf)/2f else h-base-shelf
            Box(Modifier.offset(x=deckX,y=deckY).size(deck,shelf)) {
                if (video) VideoTools(snapshot,actions,active)
                else KitStrip(snapshot,panel,::toggle)
            }
            val dockW=if(wide) deck else w
            val side=minOf(base*.525f,dockW*.151f).coerceAtLeast(44.dp)
            val shutter=minOf(base*.833f,dockW*.268f)
            Box(Modifier.offset(x=if(wide) deckX else 0.dp, y=if(wide) deckY+shelf else h-base)
                .size(dockW,base).testTag("shutter_dock"), contentAlignment=Alignment.Center) {
                val dx = dockW*.345f
                RoundKey("Album","Abrir galeria","open_gallery",!active && !snapshot.busy,
                    Modifier.offset(x=-dx).size(side),actions.openGallery)
                Shutter(video,active,!snapshot.busy && snapshot.videoPhase != VideoPhase.PREPARING &&
                    snapshot.videoPhase != VideoPhase.FINALIZING,Modifier.size(shutter),shoot)
                if (active) {
                    RoundKey(if(snapshot.videoPhase==VideoPhase.PAUSED) "Retomar" else "Pausar",
                        "Pausar ou retomar","video_pause",snapshot.videoPhase==VideoPhase.RECORDING ||
                            snapshot.videoPhase==VideoPhase.PAUSED,Modifier.offset(x=dx).size(side),
                        actions.pauseResumeVideo)
                } else {
                    RoundKey("Foto","Alternar câmera","flip_camera",!snapshot.busy,
                        Modifier.offset(x=dx).size(side),actions.switchLens)
                }
            }
            val open = panel
            if (open != null) {
                val room = if(wide) glassH else glassH+unit*19f
                Box(Modifier.offset(x=margin,y=crown).size(glassW,room),contentAlignment=Alignment.BottomCenter) {
                    Box(Modifier.fillMaxWidth().heightIn(max=minOf(room,410.dp)).testTag("expanded_panel")) {
                        if(kitOpen) KitCatalog(snapshot,actions,open,samples,
                            { samples=!samples },{ panel=it },{ panel=null })
                        else KitPanel(open,snapshot,actions,meters,{ meters=!meters },
                            grid,{ grid=!grid },choose,{panel=it},{panel=null})
                    }
                }
            }
        }
    }
}

@Composable private fun Finder(s:CameraUiSnapshot,a:CameraUiActions,grid:Boolean,meters:Boolean,
    video:Boolean,toggle:(CameraPanel)->Unit) {
    Box(Modifier.fillMaxSize()) {
        if(grid) CameraGrid(Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) {
            val margin=10.dp.toPx()
            val arm=minOf(18.dp.toPx(),size.minDimension*.065f)
            for(i in listOf(-1,1)) for(j in listOf(-1,1)) {
                val origin=Offset(if(i>0) margin else size.width-margin,
                    if(j>0) margin else size.height-margin)
                for(end in listOf(origin+Offset(i*arm,0f),origin+Offset(0f,j*arm))) {
                    drawLine(Color(0x52000000),origin,end,2.6.dp.toPx())
                    drawLine(Pearl,origin,end,1.4.dp.toPx())
                }
            }
            val x=s.focusX
            val y=s.focusY
            if (x!=null && y!=null) {
                val p=Offset(size.width*x,size.height*y)
                drawCircle(Color(0x66000000),27.dp.toPx(),p,style=Stroke(3.dp.toPx()))
                drawCircle(Ember,27.dp.toPx(),p,style=Stroke(1.4.dp.toPx()))
                drawLine(Ember,p-Offset(6.dp.toPx(),0f),p+Offset(6.dp.toPx(),0f),1.dp.toPx())
                drawLine(Ember,p-Offset(0f,6.dp.toPx()),p+Offset(0f,6.dp.toPx()),1.dp.toPx())
            }
        }
        if (!video) {
            FinderScale(s,a,Modifier.align(Alignment.TopCenter).padding(top=6.dp))
            Text("%.1f".format(java.util.Locale.US,s.grade.brightness*2f),
                Modifier.align(Alignment.TopEnd).padding(top=14.dp,end=16.dp),
                color=Pearl,style=engraved,fontSize=10.sp)
            Column(Modifier.align(Alignment.TopStart).padding(top=25.dp,start=2.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                Box(Modifier.size(40.dp).clip(CircleShape).testTag("flash_control")
                    .clickable(onClick=a.cycleFlash).semantics { contentDescription="Flash "+s.flash },
                    contentAlignment=Alignment.Center) {
                    val tint=if(s.flash=="OFF") Pearl else Ember
                    Box(Modifier.size(22.dp).background(BlackGlass,CircleShape)
                        .border(1.dp,tint,CircleShape),contentAlignment=Alignment.Center) {
                        VortexGlyph("Flash",15.dp,color=tint)
                        if(s.flash=="OFF") Canvas(Modifier.fillMaxSize()) {
                            drawLine(Pearl,Offset(2.dp.toPx(),3.dp.toPx()),
                                Offset(size.width-2.dp.toPx(),size.height-3.dp.toPx()),1.3.dp.toPx())
                        }
                    }
                    if(s.flash=="AUTO") Text("A",Modifier.align(Alignment.TopEnd),style=engraved,color=Ember,fontSize=10.sp)
                }
                Box(Modifier.size(44.dp,36.dp).testTag("date_control")
                    .clickable { a.setFilmFx("date",if(s.dateStamp) 0f else 1f) }
                    .semantics { contentDescription="Imprimir data";selected=s.dateStamp },
                    contentAlignment=Alignment.Center) {
                    val c=if(s.dateStamp) Ember else Pearl
                    Text("DATA",Modifier.background(BlackGlass,RoundedCornerShape(4.dp))
                        .border(.7.dp,c,RoundedCornerShape(4.dp)).padding(horizontal=4.dp,vertical=2.dp),
                        color=c,fontSize=9.sp,lineHeight=11.sp,fontWeight=FontWeight.Bold)
                }
            }
            if (meters || s.mode=="Pro") Box(Modifier.align(Alignment.TopEnd).padding(top=48.dp,end=12.dp)) {
                RgbHistogram(s.histogram)
            }
            if(s.mode=="Pro" && meters) AndroidView(factory={CameraLevelView(it)},
                modifier=Modifier.align(Alignment.CenterStart).padding(start=8.dp).size(49.dp))
            if(s.timerSeconds>0 || s.manualFocus || s.night || s.mode=="Pro") {
                val label=listOfNotNull(if(s.night) "NOITE" else if(s.mode=="Pro") "PRO" else null,
                    if(s.manualFocus) "MF" else null,if(s.timerSeconds>0) "${s.timerSeconds}s" else null)
                Text(label.joinToString(" · "),Modifier.align(Alignment.BottomStart).padding(17.dp)
                    .background(BlackGlass,CircleShape).clickable { toggle(CameraPanel.OPTIONS) }
                    .padding(horizontal=10.dp,vertical=5.dp),color=Ember,fontSize=11.sp)
            }
        }
        if(s.zoom!=1f) Text(zoomLabel(s.zoom),Modifier.align(Alignment.BottomCenter).padding(14.dp)
            .background(BlackGlass,CircleShape).clickable { a.setZoom(1f) }.padding(horizontal=10.dp,vertical=4.dp),
            color=Pearl,fontSize=12.sp)
        if (s.photosRendering>0 || s.busy) {
            Text(when {
                s.timerRemaining>0 -> s.timerRemaining.toString()
                s.busy && s.night -> "Segure firme"
                s.busy -> "Capturando"
                else -> "Revelando · ${s.photosRendering}"
            },Modifier.align(Alignment.Center).background(BlackGlass,CircleShape)
                .padding(horizontal=16.dp,vertical=8.dp).testTag("photo_processing_status"),
                fontSize=if(s.timerRemaining>0) 27.sp else 13.sp,color=Ember)
        }
        val print=s.reveal
        val kit=s.revealKit
        if (print!=null && kit!=null && !video && !print.isRecycled) {
            key(print) {
                var entered by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { entered=true }
                val scale by animateFloatAsState(if(entered) 1f else .72f,tween(225),label="reveal")
                Column(Modifier.align(Alignment.BottomStart).padding(start=20.dp,bottom=41.dp)
                    .scale(scale).rotate(-5f).shadow(6.dp).background(Pearl)
                    .clickable { a.openGallery() }.padding(5.dp).width(92.dp),
                    horizontalAlignment=Alignment.CenterHorizontally) {
                    Image(print.asImageBitmap(),"Foto salva",Modifier.fillMaxWidth().height(96.dp),contentScale=ContentScale.Crop)
                    Text(kit.film,Modifier.padding(top=4.dp),color=Graphite,fontSize=9.sp,
                        maxLines=1,overflow=TextOverflow.Ellipsis,fontFamily=FontFamily.Monospace)
                }
            }
        }
    }
}

private val engraved = TextStyle(fontFamily=FontFamily.Monospace,fontWeight=FontWeight.Bold,
    shadow=Shadow(Color.Black,Offset(0f,1f),3f))

@Composable private fun FinderScale(s:CameraUiSnapshot,a:CameraUiActions,modifier:Modifier) {
    val action by rememberUpdatedState(a.setGrade)
    Box(modifier.fillMaxWidth(.542f).height(42.dp).testTag("light_meter")
        .semantics {
            contentDescription="Brilho da fotografia"
            progressBarRangeInfo=ProgressBarRangeInfo(s.grade.brightness,-1f..1f,11)
            setProgress { action("brightness",it.coerceIn(-1f,1f)); true }
        }.pointerInput(Unit) {
            awaitEachGesture {
                val down=awaitFirstDown()
                down.consume()
                fun adjust(x:Float) {
                    val step=(((x/size.width-.5f)/.375f)*6).roundToInt().coerceIn(-6,6)
                    action("brightness",step/6f)
                }
                adjust(down.position.x)
                do {
                    val event=awaitPointerEvent()
                    val pointer=event.changes.firstOrNull { it.id==down.id } ?: break
                    if (pointer.pressed && pointer.position!=pointer.previousPosition) {
                        pointer.consume()
                        adjust(pointer.position.x)
                    }
                } while(pointer.pressed)
            }
        }) {
        Canvas(Modifier.fillMaxSize()) {
            val dx=size.width/16f
            repeat(13) { i ->
                val x=center.x+dx*(i-6)
                val p=Offset(x,6.dp.toPx())
                val q=Offset(x,if(i%3==0) 13.dp.toPx() else 9.dp.toPx())
                drawLine(Color(0x7a000000),p,q,2.dp.toPx())
                drawLine(Pearl,p,q,.9.dp.toPx())
            }
            val x=center.x+dx*s.grade.brightness*6
            drawLine(Ember,Offset(x,4.dp.toPx()),Offset(x,15.dp.toPx()),2.3.dp.toPx())
        }
        Row(Modifier.fillMaxWidth(.9375f).align(Alignment.TopCenter).padding(top=15.dp)) {
            for (i in -2..2) Text(if(i>0) "+$i" else i.toString(),Modifier.weight(1f),
                color=if (i==0 && s.grade.brightness==0f) Ember else Pearl,style=engraved,
                textAlign=TextAlign.Center,fontSize=9.sp,maxLines=1)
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

private fun zoomLabel(value: Float): String = (if (value % 1f == 0f) value.toInt().toString()
    else "%.1f".format(value).replace('.', ',')) + "×"

@Composable private fun VideoTools(s: CameraUiSnapshot, a: CameraUiActions, active: Boolean) {
    val seconds = s.videoElapsedMs / 1000L
    Row(Modifier.fillMaxSize().background(Surface, RoundedCornerShape(9.dp))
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
                .padding(horizontal = 12.dp, vertical = 10.dp), color = GoldSoft, fontSize = 12.sp)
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
        val line = Color(0x38FFFFFF)
        for (n in 1..2) {
            drawLine(line, Offset(size.width * n / 3f, 0f),
                Offset(size.width * n / 3f, size.height), .8.dp.toPx())
            drawLine(line, Offset(0f, size.height * n / 3f),
                Offset(size.width, size.height * n / 3f), .8.dp.toPx())
        }
    }
}
