package com.vortex.retrocamera.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vortex.retrocamera.film.FilmCounter
import kotlin.math.*
import kotlin.random.Random

private val ink = Color(0xff080706)
private val glint = Color(0xffa69e93)
private val leather by lazy {
    val cells = 32
    val side = cells * 8
    val random = Random(3517)
    val seeds = Array(cells * cells) {
        Offset(random.nextFloat() * .88f + .06f, random.nextFloat() * .88f + .06f)
    }
    val relief = FloatArray(side * side)
    fun index(x: Int, y: Int) = (y + side) % side * side + (x + side) % side
    for (y in 0 until side) for (x in 0 until side) {
        val u = x / 8f
        val v = y / 8f
        var first = 9f
        var second = 9f
        for (j in v.toInt()-1..v.toInt()+1) for (i in u.toInt()-1..u.toInt()+1) {
            val p = seeds[(j+cells)%cells*cells+(i+cells)%cells]
            val dx = u - i - p.x
            val dy = v - j - p.y
            val d = dx*dx + dy*dy
            if (d < first) {
                second = first
                first = d
            } else if (d < second) second = d
        }
        relief[index(x,y)] = min(1f, (sqrt(second) - sqrt(first)) * 3.25f) - first * .52f
    }
    val pixels = IntArray(side * side) { n ->
        val x = n % side
        val y = n / side
        val light = relief[index(x,y+1)] - relief[index(x,y-1)] +
            .43f * (relief[index(x+1,y)] - relief[index(x-1,y)])
        val value = (13 + relief[n]*10 + light*10 + max(light,0f).pow(3)*9 +
            random.nextInt(-4,5)).toInt().coerceIn(6,72)
        android.graphics.Color.rgb(value + 1, value, value - 1)
    }
    Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable internal fun CameraShell(header: Dp, bottom: Dp, wide: Boolean) {
    val grain = remember { ShaderBrush(ImageShader(leather, TileMode.Repeated, TileMode.Repeated)) }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(grain)
        drawRect(Brush.horizontalGradient(
            0f to Color(0xf9000000), .018f to Color(0x55000000), .038f to Color(0x13fff5db),
            .074f to Color.Transparent, .72f to Color(0x11000000), .945f to Color(0x24000000),
            .97f to Color(0x10ffefdc), 1f to Color(0xfa000000)))
        drawRect(Brush.verticalGradient(
            0f to Color(0xdd000000), .009f to Color(0x20ffffff), .025f to Color.Transparent,
            .88f to Color.Transparent, .98f to Color(0x33000000), 1f to Color.Black))
        val seams = if (wide) listOf(header.toPx()) else listOf(header.toPx(),h-bottom.toPx())
        seams.forEach { y ->
            drawLine(Color(0x99000000),Offset(0f,y-1),Offset(w,y-1),2.dp.toPx())
            drawLine(Color(0x44fff2dd),Offset(0f,y+2),Offset(w,y+2),.48.dp.toPx())
        }
        drawLine(Color(0x79eee6d4),Offset(w*.06f,3f),Offset(w*.94f,3f),1.4f)
    }
}

@Composable internal fun CameraCrown(
    count: Int, mode: String, enabled: Boolean, open: () -> Unit, modifier: Modifier
) {
    val counter = FilmCounter(count)
    val arm = remember { Animatable(0f) }
    var previous by remember { mutableIntStateOf(count) }
    LaunchedEffect(count) {
        if (count > previous) {
            arm.animateTo(38f, tween(165))
            arm.animateTo(0f, tween(250))
        }
        previous = count
    }
    Row(modifier, horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).fillMaxHeight().testTag("roll_meter")
            .semantics { contentDescription = "Rolo ${counter.roll}, ${counter.remaining} poses restantes de 36, total de fotos salvas $count" }
            .clickable(enabled = enabled, onClickLabel = "Abrir controles", onClick = open),
            contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxHeight(.35f).aspectRatio(2.36f, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(5.dp)).background(Brush.verticalGradient(listOf(
                    Color(0xff514f49),Color.Black,Color(0xff655f56))))
                .padding(2.dp).clip(RoundedCornerShape(4.dp)).background(ink).padding(2.dp)
                .clip(RoundedCornerShape(2.dp)).background(Brush.verticalGradient(listOf(
                    Color(0xff5d5444),Color(0xffbdaf92),Color(0xffd7c9ae),Color(0xffaa9d85)))),
                contentAlignment = Alignment.Center) {
                Text("%02d".format(counter.remaining), color = Color(0xff282119),
                    fontSize = 17.sp, lineHeight = 18.sp, maxLines = 1,
                    fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight().testTag("mode_menu")
            .semantics { contentDescription = "Modos e ajustes, $mode" }
            .clickable(enabled = enabled, role = Role.Button, onClick = open),
            contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxHeight(.99f).aspectRatio(1.2f, true)) {
                val w = size.width
                val h = size.height
                fun bevel(f: Float, a: Color, b: Color, r: Float) {
                    val v = f*h
                    drawRoundRect(Brush.verticalGradient(listOf(a,b),v,h-v),
                        Offset(v,v),Size(w-2*v,h-2*v),CornerRadius(h*r))
                }
                bevel(.012f, Color.Black, Color.Black, .15f)
                bevel(.046f, glint, ink, .13f)
                bevel(.058f, Color(0xff242321), ink, .125f)
                bevel(.114f, Color.Black, Color(0xff514d48), .09f)
                bevel(.14f, ink, Color(0xff191817), .08f)
                bevel(.185f, Color.Black, Color(0xff44413e), .072f)
                bevel(.201f, Color(0xff0f0d0c), Color.Black, .058f)
                val glass = Offset(w*.5f,h*.457f)
                drawCircle(Brush.radialGradient(listOf(Color(0xff06070a),Color(0xff101017),
                    Color(0xff25232a),Color(0xff080908)),glass,h*.219f),h*.219f,glass)
                drawCircle(Brush.radialGradient(listOf(Color(0xff101014),Color(0xff0e0e14),
                    Color(0xff06070a)),glass,h*.154f),h*.154f,glass)
                rotate(-18f,glass) {
                    drawRoundRect(Brush.verticalGradient(listOf(Color(0x9dc9d5d8),
                        Color(0x027898ae)),.27f*h,.45f*h),
                        Offset(.426f*w,.26f*h), Size(.213f*w,.202f*h), CornerRadius(.06f*h))
                    drawCircle(Color(0x6fd6d8ef),h*.017f,Offset(w*.382f,h*.454f))
                }
                drawArc(Color(0x49575f7d),24f,69f,false,
                    glass-Offset(h*.178f,h*.178f),Size(h*.356f,h*.356f),style=Stroke(h*.012f))
            }
            Text(if (mode=="Foto") "VORTEX" else mode.uppercase(),
                Modifier.align(Alignment.BottomCenter).padding(bottom=3.dp),
                color = if (mode=="Foto") Color(0xffada79f) else Ember,
                fontSize=7.sp,lineHeight=8.sp,letterSpacing=1.5.sp, fontWeight=FontWeight.Bold)
        }
        Box(Modifier.weight(1f).fillMaxHeight().testTag("wind_lever")
            .semantics { contentDescription = "Alavanca de modos e ajustes" }
            .clickable(enabled = enabled, role = Role.Button,onClick=open),
            contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxWidth(.83f).aspectRatio(1.68f)) {
                val w = size.width
                val h = size.height
                val pivot = Offset(w*.164f,h*.49f)
                rotate(10f-arm.value,pivot) {
                    drawRoundRect(Color(0xd8000000),Offset(pivot.x,h*.395f),
                        Size(w*.746f,h*.33f),CornerRadius(w*.05f))
                    drawRoundRect(Brush.verticalGradient(listOf(glint,Color(0xff4d4a46),
                        Color(0xff302e2d),Color(0xff1d1b19),Color(0xff454340)),h*.345f,h*.64f),
                        Offset(pivot.x,h*.345f),Size(w*.719f,h*.295f),CornerRadius(w*.055f))
                    drawRoundRect(Brush.horizontalGradient(listOf(Color.Black,Color(0xff4b4742),
                        Color(0xff131311),Color(0xff585552),Color.Black), w*.724f,w*.982f),
                        Offset(w*.724f,h*.32f),Size(w*.258f,h*.36f),CornerRadius(w*.045f))
                    repeat(3) {
                        val y=h*(.39f+it*.1f)
                        drawLine(Color.Black,Offset(w*.76f,y+.021f*h),Offset(w*.95f,y+.021f*h),
                            w*.032f,StrokeCap.Round)
                        drawLine(glint,Offset(w*.76f,y),Offset(w*.95f,y),w*.013f,StrokeCap.Round)
                    }
                }
                val metal=Brush.sweepGradient(listOf(glint,Pearl,Color(0xff635e5a),Pearl,
                    glint,Color(0xff6d6a66),Pearl,Color(0xff74706b),glint),pivot)
                drawCircle(Color(0xbb000000),w*.194f,pivot+Offset(0f,h*.05f))
                drawCircle(metal,w*.163f,pivot)
                drawCircle(Color(0xff625d56),w*.115f,pivot)
                rotate(47f,pivot) { drawCircle(metal,w*.104f,pivot) }
                drawCircle(Color(0x85fff6ed),w*.163f,pivot,style=Stroke(.6.dp.toPx()))
            }
        }
    }
}

private fun DrawScope.mount() {
    val r = size.minDimension * .49f
    drawCircle(Color(0xd0000000),r,center+Offset(0f,r*.05f))
    drawCircle(Brush.verticalGradient(listOf(Color(0xff6d655b),ink,Color(0xff35312e))),r)
    drawCircle(Color(0xff080706),r*.966f)
    drawCircle(Brush.verticalGradient(listOf(Color(0xff79746c),ink,ink,Color(0xff504d48))),r*.887f)
    drawCircle(Brush.radialGradient(listOf(Color(0xff201e1c),Color(0xff131211))),r*.842f)
}

@Composable internal fun RoundKey(icon:String,label:String,tag:String,enabled:Boolean,
    modifier:Modifier, action:()->Unit) {
    Box(modifier.clip(CircleShape).clickable(enabled=enabled,role=Role.Button,onClick=action)
        .semantics { contentDescription=label }.testTag(tag),contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { mount() }
        VortexGlyph(icon,24.dp,color=if(enabled) Pearl else Muted)
    }
}

@Composable internal fun Shutter(video:Boolean,active:Boolean,enabled:Boolean,modifier:Modifier,shoot:()->Unit) {
    val interaction=remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .9f else 1f, tween(90), label="shutter")
    Box(modifier.clip(CircleShape).clickable(interactionSource=interaction,indication=null,
        role=Role.Button,enabled=enabled,onClick=shoot)
        .semantics { contentDescription = if (!video) "Fotografar" else if (active) "Finalizar vídeo" else "Gravar vídeo" }
        .testTag(if (video) "video_record_button" else "shutter_button"),contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            mount()
            val r=size.minDimension*.452f
            drawCircle(Brush.sweepGradient(listOf(glint,Pearl,Color(0xff9e988d),Pearl,glint)),r)
            drawCircle(Color(0xff0d0c0b),r*.893f)
            drawCircle(Color.Black,r*.822f)
        }
        Box(Modifier.fillMaxSize(if(active) .35f else .715f).scale(scale)
            .clip(if(active) RoundedCornerShape(8.dp) else CircleShape)
            .background(Brush.linearGradient(when {
                video -> listOf(Color(0xffff7058),Color(0xffbd2418))
                !enabled -> listOf(glint,Muted)
                else -> listOf(Color(0xfff5efe5),Color(0xffe2d9d1),Color(0xfff0eae1))
            })))
    }
}
