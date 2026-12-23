package com.vortex.retrocamera.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vortex.retrocamera.film.*
import kotlin.math.roundToInt

private fun shortFilm(name: String) = name.removePrefix("KODAK ").removePrefix("VORTEX ")
    .removePrefix("FUJI ").replace("FUJICOLOR ", "").removePrefix("SONY ")

@Composable internal fun KitStrip(
    s: CameraUiSnapshot, panel: CameraPanel?, toggle: (CameraPanel) -> Unit
) {
    val kit = s.kit
    val parts = listOf(
        Triple(CameraPanel.BODY, kit.body.label, kit.body.ordinal),
        Triple(CameraPanel.LENS, kit.lens.label, kit.lens.ordinal),
        Triple(CameraPanel.FILTERS, shortFilm(kit.film), kit.index)
    )
    BoxWithConstraints(Modifier.fillMaxSize().testTag("floating_controls")) {
        val w=maxWidth
        val h=maxHeight
        parts.forEachIndexed { i,(part,label,index) ->
            val current=part==panel
            val shape=RoundedCornerShape(8.dp)
            Box(Modifier.offset(x=w*(i*253f/736f)).fillMaxHeight().width(w*(230f/736f))
                .drawBehind {
                    val rim=3.dp.toPx()
                    drawRoundRect(Brush.verticalGradient(listOf(Color(0xff5c564f),Color.Black,Color(0xff49463e))),
                        Offset(-rim,-rim),Size(size.width+rim*2,size.height+rim*2),CornerRadius(10.dp.toPx()))
                    drawRoundRect(Color.Black,Offset(1-rim,1-rim),Size(size.width+rim*2-2,size.height+rim*2-2),
                        CornerRadius(9.dp.toPx()))
                }.clip(shape).background(Brush.verticalGradient(listOf(Color(0xff211f1d),Color(0xff181715))))
                .border(.8.dp,if (current) Gold else Color(0xff393632),shape)
                .testTag("kit_"+part.name.lowercase())
                .semantics { contentDescription="${part.title}, $label"; selected=current }
                .clickable(role=Role.Button) { toggle(part) },contentAlignment=Alignment.Center) {
                val tight=h<108.dp
                Text(part.title.uppercase(),Modifier.offset(y=-h*.375f),
                    color=Pearl,letterSpacing=1.45.sp,fontWeight=FontWeight.Medium,
                    fontSize=if(tight) 8.sp else 9.sp,maxLines=1)
                Text(label,Modifier.offset(y=-h*.229f).padding(horizontal=3.dp),
                    color=GoldSoft,fontSize=if(tight) 10.sp else 11.sp,fontWeight=FontWeight.Bold,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
                Canvas(Modifier.offset(y=-h*.081f).size(7.dp,4.dp)) {
                    drawPath(Path().apply {
                        moveTo(0f,0f);lineTo(size.width,0f);lineTo(center.x,size.height);close()
                    },if(current) Gold else Color(0xff847970))
                }
                Box(Modifier.offset(y=h*.218f),contentAlignment=Alignment.Center) {
                    Hardware(part,index,minOf(w*.226f,h*when(i) {0->.595f;1->.53f;else->.493f}))
                }
            }
        }
    }
}

@Composable private fun ShelfTitle(part:CameraPanel,number:Int,total:Int,focused:Boolean) {
    Row(Modifier.fillMaxWidth().height(22.dp),verticalAlignment=Alignment.CenterVertically) {
        Text(part.title.uppercase(),fontSize=9.sp,letterSpacing=1.6.sp,
            color=if(focused) Pearl else Muted,fontFamily=FontFamily.Monospace)
        Spacer(Modifier.width(9.dp))
        Spacer(Modifier.weight(1f).height(.7.dp).background(Rim))
        Spacer(Modifier.width(9.dp))
        Text("%02d".format(number+1),fontSize=12.sp,color=GoldSoft,fontWeight=FontWeight.Bold)
        Text(" / %02d".format(total),fontSize=10.sp,color=Muted)
    }
}

@Composable private fun Selection(
    part:CameraPanel, index:Int, caption:String, chosen:Boolean, modifier:Modifier,
    sample:android.graphics.Bitmap?=null, favorite:Boolean=false
) {
    Box(modifier.height(67.dp).padding(1.dp),contentAlignment=Alignment.TopCenter) {
        Box(Modifier.fillMaxWidth().height(55.dp).clip(RoundedCornerShape(8.dp))
            .border(if(chosen) 1.3.dp else .5.dp,if(chosen) Gold else Color.Transparent,
                RoundedCornerShape(8.dp)).background(if(chosen) Color(0xff26231f) else Color.Transparent),
            contentAlignment=Alignment.Center) {
            if(sample!=null && !sample.isRecycled)
                Image(sample.asImageBitmap(),null,Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(5.dp)),
                    contentScale=ContentScale.Crop)
            else Box(Modifier.alpha(if(chosen) 1f else .64f)) {
                Hardware(part,index,if(part==CameraPanel.BODY) 56.dp else 44.dp)
            }
            if (favorite) Text("★",Modifier.align(Alignment.TopEnd).background(BlackGlass,CircleShape)
                .padding(horizontal=3.dp),color=Ember,fontSize=10.sp)
        }
        Text(caption,Modifier.align(Alignment.BottomCenter).clip(RoundedCornerShape(7.dp))
            .background(if(chosen) Gold else Color.Transparent).padding(horizontal=4.dp,vertical=2.dp),
            color=if(chosen) Color.Black else Muted,fontWeight=if(chosen) FontWeight.Bold else FontWeight.Normal,
            maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=9.sp,lineHeight=11.sp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable internal fun KitCatalog(
    s:CameraUiSnapshot, a:CameraUiActions, open:CameraPanel, samples:Boolean,
    toggleSamples:()->Unit, focus:(CameraPanel)->Unit, close:()->Unit
) {
    val kit=s.kit
    val order=remember(s.favorites) { orderedFilms(s.favorites) }
    val haptic=LocalHapticFeedback.current
    val first=(order.indexOf(kit.index)-1).coerceAtLeast(0)
    val list=rememberLazyListState(initialFirstVisibleItemIndex=first)
    LaunchedEffect(order) { list.scrollToItem(first) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xfa10100f))
        .border(.7.dp,Rim,RoundedCornerShape(10.dp)).padding(start=10.dp,end=10.dp,bottom=10.dp)) {
        Row(Modifier.fillMaxWidth().height(41.dp),verticalAlignment=Alignment.CenterVertically) {
            Text("VORTEX  /  35",Modifier.weight(1f).testTag("panel_title"),
                fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp,color=Pearl,maxLines=1)
            Box(Modifier.height(40.dp).clickable(onClick=toggleSamples).padding(horizontal=7.dp)
                .testTag("show_samples").semantics { selected=samples },contentAlignment=Alignment.Center) {
                Text(if(samples) "Rolos" else "Prévia",color=GoldSoft,fontSize=12.sp)
            }
            val liked=kit.film in s.favorites
            Box(Modifier.size(40.dp).testTag("favorite_current").semantics {
                contentDescription=if(liked) "Remover dos favoritos" else "Favoritar filme"
                selected=liked
            }.clickable { a.favorite(kit.film) },contentAlignment=Alignment.Center) {
                Text(if(liked) "★" else "☆",color=if(liked) Gold else Pearl,fontSize=20.sp)
            }
            IconKey("Fechar","Fechar painel",close)
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement=Arrangement.spacedBy(2.dp)) {
            for (part in listOf(CameraPanel.BODY,CameraPanel.LENS)) {
                val body=part==CameraPanel.BODY
                val labels=if(body) CameraBody.entries.map { it.label } else LensProfile.entries.map { it.label }
                val current=if(body) kit.body.ordinal else kit.lens.ordinal
                ShelfTitle(part,current,labels.size,open==part)
                Row(Modifier.fillMaxWidth().testTag(if(body) "body_panel" else "lens_panel"),
                    horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    labels.forEachIndexed { i,label ->
                        val chosen=i==current
                        Selection(part,i,label,chosen,Modifier.weight(1f).testTag(part.name.lowercase()+"_$i")
                            .semantics { selected=chosen;contentDescription=label }
                            .clickable {
                                focus(part)
                                a.selectKit(if(body) kit.copy(body=CameraBody.entries[i])
                                    else kit.copy(lens=LensProfile.entries[i]))
                            })
                    }
                }
            }
            ShelfTitle(CameraPanel.FILTERS,order.indexOf(kit.index),order.size,open==CameraPanel.FILTERS)
            LazyRow(Modifier.fillMaxWidth().testTag("filter_panel"),state=list,
                horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                items(order,key={it}) { i ->
                    val stock=FilmCatalog.presets[i]
                    val chosen=kit.index==i
                    val liked=stock.name in s.favorites
                    Selection(CameraPanel.FILTERS,i,shortFilm(stock.name),chosen,
                        Modifier.width(if(samples) 78.dp else 61.dp).testTag("stock_$i")
                            .semantics { selected=chosen;contentDescription=stock.name }
                            .combinedClickable(onClick={
                                focus(CameraPanel.FILTERS)
                                a.selectKit(kit.copy(film=stock.name))
                            },onLongClickLabel=if(liked) "Remover dos favoritos" else "Favoritar",
                                onLongClick={
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    a.favorite(stock.name)
                                }),if(samples) s.filmPreviews[i] else null,liked)
                }
            }
            val caption=when(open) {
                CameraPanel.BODY -> kit.body.hint
                CameraPanel.LENS -> kit.lens.hint
                else -> kit.film+"  ·  "+FilmCatalog.presets[kit.index].tagline
            }
            Text(caption,Modifier.padding(top=4.dp),fontSize=11.sp,color=Muted,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
}


@Composable private fun Chip(text: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.clip(CircleShape).background(if (selected) Color(0xFF4A3517) else Surface)
        .border(1.dp, if (selected) Gold else Rim, CircleShape)
        .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center) {
        Text(text, fontSize = 12.sp, color = if (selected) GoldSoft else Pearl, maxLines = 1)
    }
}

@Composable internal fun KitPanel(
    open: CameraPanel, snapshot: CameraUiSnapshot, actions: CameraUiActions, landscape: Boolean,
    meters: Boolean, toggleMeters: () -> Unit, grid: Boolean, toggleGrid: () -> Unit,
    choose: (String) -> Unit, change: (CameraPanel) -> Unit, close: () -> Unit
) {
    val frame = RoundedCornerShape(10.dp)
    val kit = snapshot.kit
    val title = if (open==CameraPanel.OPTIONS) "Modos e ajustes" else open.title
    Column(Modifier.fillMaxWidth().clip(frame).background(Color(0xFC121110)).border(1.dp, Rim, frame)
        .padding(start = 13.dp, end = 10.dp, top = 3.dp, bottom = 11.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f).testTag("panel_title"),
                maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp,
                color = Pearl, fontWeight = FontWeight.SemiBold)
            IconKey("Fechar", "Fechar painel", close)
        }
        key(open) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (open) {
                    CameraPanel.BODY, CameraPanel.LENS, CameraPanel.FILTERS -> Unit
                    CameraPanel.OPTIONS -> {
                        val mode=if(snapshot.night) "Noite" else snapshot.mode
                        Row(Modifier.fillMaxWidth().testTag("mode_navigation"),
                            horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                            listOf("Foto","Vídeo","Pro","Noite").forEach { name ->
                                val active=name==mode
                                Box(Modifier.weight(1f).height(43.dp).clip(RoundedCornerShape(6.dp))
                                    .background(if(active) Gold else Surface)
                                    .testTag("mode_"+name.lowercase()).semantics { selected=active }
                                    .clickable(role=Role.Tab) { choose(name) },
                                    contentAlignment=Alignment.Center) {
                                    Text(name,color=if(active) Graphite else Pearl,fontSize=12.sp,
                                        fontWeight=FontWeight.Bold,maxLines=1)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                            Chip("Foco") { change(CameraPanel.FOCUS) }
                            if(snapshot.mode!="Vídeo") {
                                Chip("Cor") { change(CameraPanel.ADJUST) }
                                Chip("Efeitos") { change(CameraPanel.EFFECTS) }
                                Chip("Balanço de branco") { change(CameraPanel.WB) }
                            }
                        }
                        if(snapshot.zoomLevels.size>1) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                                snapshot.zoomLevels.forEach { z ->
                                    val label=if(z%1f==0f) z.toInt().toString() else "%.1f".format(z)
                                    Chip(label+"×",kotlin.math.abs(z-snapshot.zoom)<.05f) { actions.setZoom(z) }
                                }
                            }
                        }
                        if(snapshot.mode!="Vídeo") {
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                                horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                                Text("Timer",Modifier.weight(1f),fontSize=12.sp,color=Pearl)
                                listOf(0,3,10).forEach { n ->
                                    Chip(if(n==0) "Off" else "${n}s",snapshot.timerSeconds==n) {
                                        actions.setFilmFx("timer",n.toFloat())
                                    }
                                }
                            }
                        }
                        ToggleLine("Grade de composição",grid,toggleGrid)
                        if(snapshot.mode!="Vídeo") {
                        ToggleLine("Histograma e nível Pro", meters, toggleMeters)
                        ToggleLine("Som do obturador", snapshot.soundEnabled) {
                            actions.setFilmFx("sound", if (snapshot.soundEnabled) 0f else 1f)
                        }
                        ToggleLine("Imprimir data", snapshot.dateStamp) {
                            actions.setFilmFx("date", if (snapshot.dateStamp) 0f else 1f)
                        }
                        }
                        val counter = FilmCounter(snapshot.count)
                        Text("Rolo ${counter.roll}  ·  ${snapshot.count} fotos salvas no total",
                            color = Ember, fontSize = 11.sp)
                    }
                    CameraPanel.EFFECTS -> {
                        val stock = FilmCatalog.presets[kit.index]
                        if (stock.grain > 0f) {
                            Text("Grão  ·  ${(snapshot.grainStrength * 100).roundToInt()}%", color = Pearl, fontSize = 12.sp)
                            ControlSlider(snapshot.grainStrength, 0f..3f) { actions.setFilmFx("grain", it) }
                        }
                        if (!stock.isDigitalCcd) {
                            Text("Chance de luz vazada  ·  ${(snapshot.burnChance * 100).roundToInt()}%",
                                color = Pearl, fontSize = 12.sp)
                            ControlSlider(snapshot.burnChance, 0f..1f) { actions.setFilmFx("burn", it) }
                        } else {
                            Chip("Escolher filme analógico") { change(CameraPanel.FILTERS) }
                        }
                        ToggleLine("Imprimir data", snapshot.dateStamp) {
                            actions.setFilmFx("date", if (snapshot.dateStamp) 0f else 1f)
                        }
                        Text("A textura e a data aparecem na foto salva.", color = Muted, fontSize = 11.sp)
                    }
                    CameraPanel.WB -> {
                        Text("Temperatura digital do visor e da fotografia.",
                            color = Muted, fontSize = 11.sp)
                        Row(Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Auto" to 0f, "Sol" to .15f, "Nublado" to .3f,
                                "Sombra" to .5f, "Tungstênio" to -.50f, "Frio" to -.3f
                            ).forEach { (name, warmth) ->
                                Chip(name, kotlin.math.abs(snapshot.grade.warmth - warmth) < .04f) {
                                    actions.setGrade("warmth", warmth)
                                }
                            }
                        }
                        Text("Temperatura criativa", color = Pearl, fontSize = 11.sp)
                        ControlSlider(snapshot.grade.warmth, -1f..1f) {
                            actions.setGrade("warmth", it)
                        }
                    }
                    CameraPanel.ADJUST -> {
                        listOf(
                            Triple("Brilho", "brightness", snapshot.grade.brightness),
                            Triple("Contraste", "contrast", snapshot.grade.contrast),
                            Triple("Saturação", "saturation", snapshot.grade.saturation),
                            Triple("Sombras", "shadows", snapshot.grade.shadows),
                            Triple("Realces", "highlights", snapshot.grade.highlights),
                            Triple("Temperatura", "warmth", snapshot.grade.warmth)
                        ).forEach { (name, key, value) ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(name, Modifier.width(94.dp), color = Pearl, fontSize = 12.sp)
                                ControlSlider(value, -1f..1f, Modifier.weight(1f)) {
                                    actions.setGrade(key, it)
                                }
                                Text("${(value * 100).roundToInt()}", color = Muted,
                                    fontSize = 10.sp, modifier = Modifier.width(30.dp), textAlign = TextAlign.End)
                            }
                        }
                    }
                    CameraPanel.FOCUS -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip("AF", !snapshot.manualFocus) { actions.chooseFocus(false) }
                            Chip("MF", snapshot.manualFocus) {
                                if (snapshot.manualFocusAvailable) actions.chooseFocus(true)
                                else actions.showInfo("Esta lente não suporta foco manual.")
                            }
                        }
                        if (snapshot.manualFocus) {
                            Text("Distância óptica", color = Muted, fontSize = 11.sp)
                            ControlSlider(snapshot.focusDistance, 0f..1f) { actions.setFocusDistance(it) }
                        }
                        Text("Toque no visor para foco e medição automáticos.", color = Muted, fontSize = 11.sp)
                    }
                    CameraPanel.PRO -> {
                        Text(if (snapshot.manualExposure) "Exposição física manual" else "AE automática",
                            color = Muted, fontSize = 12.sp)
                        Chip(if (snapshot.manualExposure) "Voltar ao Auto" else "Ativar ISO/obturador",
                            snapshot.manualExposure) {
                            if (snapshot.manualExposureAvailable)
                                actions.proManual(!snapshot.manualExposure)
                            else actions.showInfo("Sensor sem controle manual de ISO/obturador.")
                        }
                        if (snapshot.manualExposure && snapshot.manualExposureAvailable) {
                            Text("ISO ${snapshot.iso}", color = Pearl, fontSize = 12.sp)
                            ControlSlider(snapshot.iso.toFloat(), 100f..1600f) {
                                actions.setIso((it / 100).roundToInt() * 100)
                            }
                            Text("Obturador • ${snapshot.shutterMs} ms", color = Pearl, fontSize = 12.sp)
                            ControlSlider(snapshot.shutterMs.toFloat(), 1f..500f) {
                                actions.setShutter(it.toLong())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun ToggleLine(label: String, on: Boolean, toggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Surface)
        .clickable(role = Role.Switch, onClick = toggle)
        .semantics { stateDescription = if (on) "Ativado" else "Desativado" }
        .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 12.sp, color = Pearl)
        Box(Modifier.size(34.dp, 20.dp).background(if (on) Gold else Rim, CircleShape).padding(3.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.size(14.dp).background(Pearl, CircleShape))
        }
    }
}

@Composable private fun ControlSlider(
    value: Float, range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier, changed: (Float) -> Unit
) {
    Slider(
        value = value.coerceIn(range.start, range.endInclusive),
        onValueChange = changed,
        valueRange = range, modifier = modifier.height(35.dp),
        colors = SliderDefaults.colors(
            thumbColor = GoldSoft, activeTrackColor = Gold,
            inactiveTrackColor = Color(0xFF453F37)
        )
    )
}
