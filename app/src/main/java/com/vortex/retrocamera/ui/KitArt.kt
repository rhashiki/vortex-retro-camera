package com.vortex.retrocamera.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import com.vortex.retrocamera.film.CameraBody
import com.vortex.retrocamera.film.LensProfile

private val stocks = listOf(
    Color(0xFFECE3CE), Color(0xFFFC6758), Color(0xFF7ACDC5), Color(0xFFFFAD58),
    Color(0xFFE8A8CE), Color(0xFF8DB7FE), Color(0xFFC3BCD0), Color(0xFFFDC047),
    Color(0xFF6F96FF), Color(0xFF5EDCA3), Color(0xFF9FD672), Color(0xFFFF734B),
    Color(0xFF7EC1FF), Color(0xFFFFB567), Color(0xFFF6D3DF), Color(0xFFF0C662), Color(0xFF69D2B9)
)

/** Original vector miniatures, rendered directly in dp, without any image downloads. */
@Composable internal fun Hardware(kind: CameraPanel, variant: Int, dimension: Dp) {
    Canvas(Modifier.size(dimension)) {
        val k = size.minDimension / 100f
        fun at(x: Int, y: Int) = Offset(x * k, y * k)
        fun rect(x: Int, y: Int, w: Int, h: Int, r: Int, c: Color) =
            drawRoundRect(c, at(x,y), Size(w*k,h*k), CornerRadius(r*k))
        fun cylinder(x: Int, y: Int, w: Int, h: Int, r: Int, colors: List<Color>) =
            drawRoundRect(Brush.horizontalGradient(colors, x*k, (x+w)*k),
                at(x,y), Size(w*k,h*k), CornerRadius(r*k))
        val steel = listOf(Color(0xFF8D8E99), Color(0xFFEBEAF1), Color(0xFFC4C1C9), Color(0xFF817F88))
        val dark = listOf(Color(0xFF212027), Color(0xFF55535D), Color(0xFF28272D), Color(0xFF111116))
        fun glass(x: Int, y: Int, r: Int, tint: Color) {
            val p = at(x,y)
            drawCircle(Brush.linearGradient(steel), r*k, p)
            drawCircle(Graphite, r*.90f*k, p)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF070814), tint.copy(alpha=.78f),
                Color(0xFF111322)), p, r*.65f*k), r*.68f*k, p)
            drawCircle(Color(0xFF06060A), r*.3f*k, p)
            drawCircle(Color.White.copy(alpha = .8f), r*.11f*k, p - Offset(.32f*r*k,.34f*r*k))
        }
        when (kind) {
            CameraPanel.BODY -> {
                val model = CameraBody.entries[variant]
                val accent = listOf(Violet, Ember, Color(0xFF85E0CE), Color(0xFF88AAFF))[variant]
                val left = when (model) {
                    CameraBody.SQUARE -> 17
                    CameraBody.WIDE -> 1
                    else -> 5
                }
                val w = 100 - left*2
                val top = when (model) { CameraBody.SQUARE -> 12; CameraBody.WIDE -> 28; else -> 21 }
                val h = 100 - top*2
                cylinder(left+7,top-5,14,7,2,steel)
                cylinder(60,top-4,14,7,2,dark)
                cylinder(left,top,w,h,7, if (model == CameraBody.STREET) listOf(Ember,Muted) else steel)
                cylinder(left,top+14,w,h-20,3,dark)
                rect(left+5,top+20,6,h-33,2,Graphite)
                rect(left+w-21,top+3,15,8,2,Graphite)
                rect(left+w-19,top+4,7,3,2,Muted)
                rect(left+8,top+5,11,4,1,Color(0xFF45414B))
                drawCircle(accent,4*k,at(left+19,top+22))
                glass(54,54,if (model == CameraBody.WIDE) 20 else 25,accent)
            }
            CameraPanel.LENS -> {
                val tint = when (LensProfile.entries[variant]) {
                    LensProfile.CLEAR -> Color(0xFF6EA4F6)
                    LensProfile.HALO -> Color(0xFFD890F6)
                    LensProfile.SOLAR -> Color(0xFFFD9E52)
                    LensProfile.POLAR -> Color(0xFF42CBCD)
                }
                drawCircle(Brush.linearGradient(steel),45*k)
                drawCircle(Brush.linearGradient(dark),42*k)
                repeat(38) { i ->
                    rotate(i*360f/38) {
                        drawLine(if(i%4==0) Pearl else Muted.copy(alpha=.55f),at(50,10),at(50,15),1.7f*k)
                    }
                }
                glass(50,50,31,tint)
                drawCircle(tint,26*k,style=Stroke(2*k))
                rect(47,3,6,8,1,tint)
            }
            else -> {
                val paper = stocks.getOrElse(variant) { VioletLight }
                rect(52,24,37,54,3,Color(0xFF8F6952))
                repeat(3) { i ->
                    rect(67+8*i,27,5,5,1,Graphite)
                    rect(67+8*i,69,5,5,1,Graphite)
                }
                cylinder(32,5,24,14,2,dark)
                cylinder(13,13,60,75,8,dark)
                cylinder(16,21,54,58,3,listOf(paper.copy(alpha=.55f),paper,
                    Color.White.copy(alpha=.86f),paper, paper.copy(alpha=.7f)))
                rect(16,48,54,17,0,Graphite)
                rect(19,51,21,4,0,paper)
                rect(19,58,35,3,0,Muted)
                rect(20,29,12,12,1,Graphite)
                rect(36,29,21,4,0,Graphite)
                rect(36,37,15,3,0,Graphite)
                rect(15,16,52,2,1,Muted)
                rect(16,84,52,2,1,Muted)
            }
        }
    }
}
