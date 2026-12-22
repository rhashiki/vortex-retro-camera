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
    s: CameraUiSnapshot, panel: CameraPanel?, compact: Boolean, toggle: (CameraPanel) -> Unit
) {
    val kit = s.kit
    val parts = listOf(
        Triple(CameraPanel.BODY, kit.body.label, kit.body.ordinal),
        Triple(CameraPanel.LENS, kit.lens.label, kit.lens.ordinal),
        Triple(CameraPanel.FILTERS, shortFilm(kit.film), kit.index)
    )
    Row(Modifier.fillMaxWidth().height(if (compact) 53.dp else 61.dp)
        .clip(RoundedCornerShape(15.dp)).background(Brush.verticalGradient(listOf(Color(0xFF242329), Surface)))
        .border(1.dp, Rim, RoundedCornerShape(15.dp)).padding(3.dp).testTag("floating_controls"),
        verticalAlignment = Alignment.CenterVertically) {
        parts.forEachIndexed { i, (part, label, index) ->
            if (i != 0) Spacer(Modifier.width(1.dp).height(28.dp).background(Rim))
            val current = part == panel
            Row(Modifier.weight(if (i == 2) 1.16f else 1f).fillMaxHeight().clip(RoundedCornerShape(11.dp))
                .background(if (current) Color(0xFF402956) else Color.Transparent)
                .testTag("kit_" + part.name.lowercase())
                .semantics { contentDescription = "${part.title}, $label"; selected = current }
                .clickable(role = Role.Button) { toggle(part) }
                .padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center) {
                Hardware(part, index, if (compact) 25.dp else 30.dp)
                Spacer(Modifier.width(5.dp))
                Column(Modifier.widthIn(min = 40.dp)) {
                    Text(part.title.uppercase(), maxLines = 1, fontSize = 9.sp,
                        letterSpacing = .7.sp, color = if (current) VioletLight else Muted)
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Pearl,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable private fun Chip(text: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.clip(CircleShape).background(if (selected) Color(0xFF422D5B) else Surface)
        .border(1.dp, if (selected) Violet else Rim, CircleShape)
        .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center) {
        Text(text, fontSize = 12.sp, color = if (selected) VioletLight else Pearl, maxLines = 1)
    }
}

@Composable internal fun KitPanel(
    open: CameraPanel, snapshot: CameraUiSnapshot, actions: CameraUiActions, landscape: Boolean,
    meters: Boolean, toggleMeters: () -> Unit, change: (CameraPanel) -> Unit, close: () -> Unit
) {
    val frame = RoundedCornerShape(19.dp)
    val kit = snapshot.kit
    val title = when (open) {
        CameraPanel.BODY -> "Câmera  ·  ${kit.body.ratio(landscape)}"
        CameraPanel.LENS -> "Lente  ·  ${kit.lens.label}"
        CameraPanel.FILTERS -> kit.film
        else -> open.title
    }
    Column(Modifier.fillMaxWidth().clip(frame).background(Color(0xFA121117)).border(1.dp, Rim, frame)
        .padding(start = 13.dp, end = 10.dp, top = 3.dp, bottom = 11.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f).testTag("panel_title"),
                maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp,
                color = Pearl, fontWeight = FontWeight.SemiBold)
            if (open == CameraPanel.FILTERS) {
                val liked = kit.film in snapshot.favorites
                Text(if (liked) "★" else "☆", Modifier.clip(CircleShape)
                    .testTag("favorite_current").semantics {
                        contentDescription = if (liked) "Remover dos favoritos" else "Favoritar filme"
                        selected = liked
                    }.clickable { actions.favorite(kit.film) }.padding(8.dp),
                    color = if (liked) Ember else Muted, fontSize = 21.sp)
            }
            IconKey("Fechar", "Fechar painel", close)
        }
        key(open) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (open) {
                    CameraPanel.BODY, CameraPanel.LENS -> {
                        val body = open == CameraPanel.BODY
                        val labels = if (body) CameraBody.entries.map { it.label } else LensProfile.entries.map { it.label }
                        val selectedIndex = if (body) kit.body.ordinal else kit.lens.ordinal
                        Row(Modifier.fillMaxWidth().testTag(if (body) "body_panel" else "lens_panel"),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            labels.forEachIndexed { i, label ->
                                val chosen = selectedIndex == i
                                Column(Modifier.weight(1f).tile(chosen).testTag(open.name.lowercase() + "_$i")
                                    .semantics { selected = chosen }
                                    .clickable {
                                        actions.selectKit(if (body) kit.copy(body = CameraBody.entries[i])
                                            else kit.copy(lens = LensProfile.entries[i]))
                                    }.padding(vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    Hardware(open, i, 44.dp)
                                    Text(label, color = if (chosen) VioletLight else Pearl, fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    if (body) Text(CameraBody.entries[i].ratio(landscape),
                                        color = Muted, fontSize = 11.sp)
                                }
                            }
                        }
                        Text(if (body) kit.body.hint else "Efeito digital · ${kit.lens.hint}",
                            color = Muted, fontSize = 12.sp)
                    }
                    CameraPanel.FILTERS -> FilmShelf(snapshot, actions)
                    CameraPanel.OPTIONS -> {
                        Row(Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Chip("Cor") { change(CameraPanel.ADJUST) }
                            Chip("Balanço de branco") { change(CameraPanel.WB) }
                            Chip("Efeitos") { change(CameraPanel.EFFECTS) }
                        }
                        ToggleLine("Histograma e nível Pro", meters, toggleMeters)
                        ToggleLine("Som do obturador", snapshot.soundEnabled) {
                            actions.setFilmFx("sound", if (snapshot.soundEnabled) 0f else 1f)
                        }
                        ToggleLine("Imprimir data", snapshot.dateStamp) {
                            actions.setFilmFx("date", if (snapshot.dateStamp) 0f else 1f)
                        }
                        val counter = FilmCounter(snapshot.count)
                        Text("Rolo ${counter.roll}  ·  ${snapshot.count} fotos salvas no total",
                            color = Ember, fontSize = 11.sp)
                    }
                    CameraPanel.EFFECTS -> {
                        val stock = FilmCatalog.presets[kit.index]
                        if (stock.grain > 0f) {
                            Text("Grão  ·  ${(snapshot.grainStrength * 100).roundToInt()}%", color = Pearl, fontSize = 12.sp)
                            PurpleSlider(snapshot.grainStrength, 0f..3f) { actions.setFilmFx("grain", it) }
                        }
                        if (!stock.isDigitalCcd) {
                            Text("Chance de luz vazada  ·  ${(snapshot.burnChance * 100).roundToInt()}%",
                                color = Pearl, fontSize = 12.sp)
                            PurpleSlider(snapshot.burnChance, 0f..1f) { actions.setFilmFx("burn", it) }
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
                        PurpleSlider(snapshot.grade.warmth, -1f..1f) {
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
                                PurpleSlider(value, -1f..1f, Modifier.weight(1f)) {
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
                            PurpleSlider(snapshot.focusDistance, 0f..1f) { actions.setFocusDistance(it) }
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
                            PurpleSlider(snapshot.iso.toFloat(), 100f..1600f) {
                                actions.setIso((it / 100).roundToInt() * 100)
                            }
                            Text("Obturador • ${snapshot.shutterMs} ms", color = Pearl, fontSize = 12.sp)
                            PurpleSlider(snapshot.shutterMs.toFloat(), 1f..500f) {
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
        Box(Modifier.size(34.dp, 20.dp).background(if (on) Violet else Rim, CircleShape).padding(3.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.size(14.dp).background(Pearl, CircleShape))
        }
    }
}

private fun Modifier.tile(chosen: Boolean): Modifier {
    val corners = RoundedCornerShape(11.dp)
    return clip(corners).background(if (chosen) Color(0xFF342342) else Surface)
        .border(if (chosen) 1.5.dp else .7.dp, if (chosen) Violet else Rim, corners)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable private fun FilmShelf(s: CameraUiSnapshot, a: CameraUiActions) {
    val order = remember(s.favorites) { orderedFilms(s.favorites) }
    val selectedIndex = s.kit.index
    // Leave one previous film in view when returning from the camera or lens tab.
    // Ordinary taps must not shift the row under the user's finger.
    val first = (order.indexOf(selectedIndex) - 1).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = first)
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(order) {
        listState.scrollToItem(first)
    }
    Text(FilmCatalog.presets[selectedIndex].tagline, color = Muted, fontSize = 12.sp,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
    LazyRow(Modifier.fillMaxWidth().testTag("filter_panel"), state = listState,
        horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        items(order, key = { it }) { index ->
            val stock = FilmCatalog.presets[index]
            val chosen = index == selectedIndex
            val favorite = stock.name in s.favorites
            Column(Modifier.width(88.dp).tile(chosen).testTag("stock_$index")
                .semantics { selected = chosen; contentDescription = stock.name }
                .combinedClickable(
                    onClick = { a.selectKit(s.kit.copy(film = stock.name)) },
                    onLongClickLabel = if (favorite) "Remover dos favoritos" else "Favoritar",
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        a.favorite(stock.name)
                    }
                ).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val bmp = s.filmPreviews[index]
                Box(Modifier.fillMaxWidth().height(68.dp).clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(listOf(Rim, Graphite))), contentAlignment = Alignment.Center) {
                    if (bmp != null && !bmp.isRecycled) {
                        Image(bmp.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                    Box(Modifier.align(if (bmp == null) Alignment.Center else Alignment.BottomStart)) {
                        Hardware(CameraPanel.FILTERS, index, if (bmp == null) 46.dp else 31.dp)
                    }
                    if (favorite) Text("★", Modifier.align(Alignment.TopEnd)
                        .background(BlackGlass, CircleShape).padding(horizontal = 4.dp),
                        color = Ember, fontSize = 13.sp)
                }
                Text(shortFilm(stock.name), Modifier.padding(vertical = 4.dp),
                    color = if (chosen) VioletLight else Pearl, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    Text("Segure um filme para favoritar. Os favoritos vêm primeiro.", color = Muted, fontSize = 11.sp)
}

@Composable private fun PurpleSlider(
    value: Float, range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier, changed: (Float) -> Unit
) {
    Slider(
        value = value.coerceIn(range.start, range.endInclusive),
        onValueChange = changed,
        valueRange = range, modifier = modifier.height(35.dp),
        colors = SliderDefaults.colors(
            thumbColor = VioletLight, activeTrackColor = Violet,
            inactiveTrackColor = Color(0xFF42354C)
        )
    )
}
