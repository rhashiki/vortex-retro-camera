package com.vortex.retrocamera.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import com.vortex.retrocamera.film.CameraBody

private val papers = listOf(
    0xFF168495, 0xFFE2542E, 0xFF318378, 0xFFDD8E27,
    0xFFC75452, 0xFF5875A0, 0xFF9D9997, 0xFFFDC047,
    0xFF3F68A8, 0xFF64BC82, 0xFF8BAC4A, 0xFFFF734B,
    0xFF6097B7, 0xFFC56A22, 0xFFDB9CB7, 0xFFEFA32B, 0xFF429B82
).map { Color(it) }
private val steel = listOf(0xFF69645E,0xFFC3BCB3,0xFFF2ECD9,0xFFB9B2AB,0xFF77716A,0xFFE7DFD1).map { Color(it) }
private val barrel = listOf(0xFF49433E,0xFF61605F,0xFF262626,0xFF131313,0xFF080808,0xFF34312E).map { Color(it) }
private val glass = listOf(Color(0xff6e8b8a),Color(0xff735281),Color(0xff986336),Color(0xff254d69))
private val jet = Color(0xff0d0e0e)

@Composable internal fun Hardware(kind: CameraPanel, variant: Int, dimension: Dp) {
    Canvas(Modifier.size(dimension)) {
        val k=size.minDimension/100f
        fun point(x:Int,y:Int)=Offset(x*k,y*k)
        fun rect(x:Int,y:Int,w:Int,h:Int,r:Int,c:Color)=
            drawRoundRect(c,point(x,y),Size(w*k,h*k),CornerRadius(r*k))
        fun metal(x:Int,y:Int,w:Int,h:Int,r:Int,palette:List<Color>,vertical:Boolean=false)=
            drawRoundRect(if(vertical) Brush.verticalGradient(palette,y*k,(y+h)*k)
                else Brush.horizontalGradient(palette,x*k,(x+w)*k),point(x,y),
                Size(w*k,h*k),CornerRadius(r*k))
        fun optic(x:Int,y:Int,r:Int,tint:Color) {
            val p=point(x,y)
            val rim=Brush.sweepGradient(steel+steel.first(),p)
            drawCircle(rim,r*k,p)
            drawCircle(jet,r*k*.95f,p)
            for(i in 0..4) {
                drawCircle(if (i==1) rim else Brush.linearGradient(barrel),
                    r*k*(.91f-i*.068f),p,style=Stroke(k*(if(i==1) 1.6f else .9f)))
            }
            drawCircle(Brush.radialGradient(listOf(jet,tint,jet),p,r*k*.59f),r*k*.58f,p)
            drawCircle(Color(0xff060606),r*k*.274f,p)
            drawCircle(Color(0x90f9f1dd),r*k*.114f,p-Offset(.29f*r*k,.28f*r*k))
            drawCircle(Color(0x95c8dfdf),r*k*.055f,p+Offset(.29f*r*k,.28f*r*k))
        }
        when(kind) {
            CameraPanel.BODY -> {
                val model=CameraBody.entries[variant]
                val top=listOf(21,20,9,29)[variant]
                val left=listOf(2,4,17,1)[variant]
                val w=100-2*left
                val h=100-2*top
                val finish=if(model==CameraBody.STREET)
                    listOf(Color(0xff8f6f4e),Color(0xffdfc199),Color(0xffa68e68)) else steel
                metal(left+5,top-5,14,8,2,finish)
                metal(left+w-26,top-4,18,6,1,barrel)
                metal(left,top,w,h,4,finish)
                rect(left+1,top+2,w-2,1,0,Color(0xaaffffff))
                metal(left,top+14,w,h-20,2,barrel)
                rect(left,top+14,w,1,0,jet)
                rect(left+4,top+4,14,7,1,jet)
                rect(left+5,top+5,8,3,1,Color(0xff647171))
                rect(left+w-23,top+4,13,7,1,jet)
                rect(left+w-22,top+5,4,3,1,glintColor)
                rect(left+w-8,top+5,4,6,1,Color(0xff888781))
                repeat(8) { i ->
                    drawLine(Color(0x353b3836),point(left+3+i*2,top+17),point(left+3+i*2,top+h-8),.9f*k)
                }
                drawCircle(Color(0xffb83514),2.5f*k,point(left+9,top+21))
                rect(left+23,top+6,12,2,1,Color(0xff504a46))
                optic(if(model==CameraBody.SQUARE) 50 else 59,54,
                    if(model==CameraBody.WIDE) 18 else 23,glass[variant])
            }
            CameraPanel.LENS -> {
                val r=listOf(37,40,37,36)[variant]
                val start=listOf(34,38,30,26)[variant]
                val end=listOf(79,73,83,86)[variant]
                val finish=if(variant==1) steel else barrel
                metal(start,50-r,end-start,2*r,6,finish,true)
                for(x in start+3 until end-2 step 3) {
                    drawOval(Color(0xae11100f),point(x-16,50-r),Size(34*k,2*r*k),style=Stroke(1.2f*k))
                }
                metal(end-8,51-r,7,2*r-2,3,steel,true)
                metal(end-14,50-r,5,2*r,1,barrel,true)
                repeat(8) { i -> rect(end-14,28+i*6,if(i%3==0) 4 else 2,1,0,glintColor) }
                drawCircle(Ember,1.8f*k,point(end-11,45))
                scale(.59f,1f,point(start,50)) { optic(start,50,r,glass[variant]) }
            }
            else -> {
                val paper=papers[variant]
                val band=listOf(Color(0xff10100f),Color(0xff4d4b45),Color(0xff171614),Color.Black)
                metal(64,20,15,65,2,band)
                metal(38,2,23,12,2,barrel)
                metal(22,10,53,83,5,barrel)
                metal(23,19,51,65,0,listOf(paper.copy(alpha=.52f),paper,
                    paper,paper,paper.copy(alpha=.52f)))
                metal(23,24,51,6,0,steel)
                rect(23,40,51,13,0,jet)
                rect(31,44,17,2,0,Gold)
                rect(31,48,26,1,0,Pearl)
                rect(59,44,7,5,1,Color.White)
                repeat(8) { i -> rect(27+i*2,64,1,9-i%2,0,jet) }
                rect(49,67,19,2,0,jet)
                rect(49,71,12,1,0,jet)
                metal(23,77,51,3,0,steel)
                metal(21,11,55,6,2,barrel)
                metal(21,85,55,7,2,barrel)
                rect(27,11,40,1,0,glintColor)
                rect(25,85,46,1,0,glintColor)
                metal(22,13,52,77,4,listOf(Color(0x88000000),Color.Transparent,Color(0x38ffffff),
                    Color.Transparent,Color(0x42000000),Color(0x96000000)))
            }
        }
    }
}

private val glintColor=Color(0xffcdc2ad)
