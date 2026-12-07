package com.learnlock.app.ui.components

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas

/** Буфер координат и веса постоянны: покадрового декодирования/создания bitmap нет. */
internal class SkinnedPetMesh(rig: PetSkeleton, val columns: Int = 36, val rows: Int = 44) {
    val weights = Array((columns+1)*(rows+1)) { index ->
        skinWeights(rig,Offset((index%(columns+1)).toFloat()/columns,(index/(columns+1)).toFloat()/rows))
    }
    val positions = FloatArray(weights.size*2)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)

    fun update(deformation: PetDeformation) {
        for (index in weights.indices) {
            val point=deformation.point(weights[index])
            positions[index*2]=point.x*1000f
            positions[index*2+1]=point.y*1000f
        }
    }

    fun draw(scope: DrawScope, image: ImageBitmap) = with(scope) {
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawBitmapMesh(image.asAndroidBitmap(),columns,rows,positions,0,null,0,paint)
        }
    }
}
