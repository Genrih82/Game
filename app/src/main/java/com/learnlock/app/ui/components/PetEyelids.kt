package com.learnlock.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath

/** Верхнее и нижнее веки закрываются под очками; глаза не закрашиваются размытым пятном. */
internal class PetEyelids(rig: PetSkeleton) {
    private val radius=rig.eyeRadius*1250f
    private val left=(rig.fit.leftEye+Offset(0f,.006f))*1000f
    private val right=(rig.fit.rightEye+Offset(0f,.006f))*1000f
    private val leftClip=eyeClip(left)
    private val rightClip=eyeClip(right)

    private fun eyeClip(center: Offset)=Path().apply {
        addOval(Rect(center-radius,center+radius))
    }

    fun draw(scope: DrawScope, frame: PetMotionFrame, fur: Color) = with(scope) {
        fun lid(center: Offset, path: Path, amount: Float) {
            if (amount<=.001f) return
            val top=center-radius
            val height=radius.y*amount
            clipPath(path) {
                drawRect(fur,top,Size(radius.x*2,height))
                drawRect(fur,Offset(top.x,center.y+radius.y-height),Size(radius.x*2,height))
            }
            if (amount>.75f) {
                drawArc(Color(0xFF433237).copy(alpha=((amount-.75f)/.25f).coerceIn(0f,1f)),
                    5f,170f,false,Offset(center.x-radius.x*.7f,center.y-radius.y*.20f),
                    Size(radius.x*1.4f,radius.y*.45f),style=Stroke(3.5f,cap=StrokeCap.Round))
            }
        }
        lid(left,leftClip,maxOf(frame.blink,frame.wink))
        lid(right,rightClip,frame.blink)
    }
}
