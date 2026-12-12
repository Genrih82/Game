package com.learnlock.app.ui.components

import androidx.compose.ui.geometry.Offset
import com.learnlock.app.data.PetTrick
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot

class PetWaveRigTest {
    @Test fun completeWaveKeepsShoulderConnectedAndEveryRuntimeMeshTrianglePositive() {
        val cols=36;val rows=44
        val uv=(0..rows).flatMap { y->(0..cols).map { x->Offset(x.toFloat()/cols,y.toFloat()/rows) } }
        for((pet,rig) in petSkeletons) {
            val d=PetDeformation(rig)
            val weights=uv.map { skinWeights(rig,it) }
            val pawWeight=skinWeights(rig,rig.arms.paws.right)
            val shoulderWeight=skinWeights(rig,rig.arms.rightShoulder)
            var last:List<Offset>?=null
            for(i in 0..160) {
                d.prepare(samplePetTrick(PetTrick.WAVE,i/160f))
                val points=weights.map { d.point(it) }
                fun area(a:Offset,b:Offset,c:Offset)=(b.x-a.x)*(c.y-a.y)-(b.y-a.y)*(c.x-a.x)
                for(y in 0 until rows)for(x in 0 until cols) {
                    val n=y*(cols+1)+x
                    assertTrue("$pet wave frame $i triangle $x/$y",area(points[n],points[n+1],points[n+cols+1])>0f &&
                        area(points[n+1],points[n+cols+2],points[n+cols+1])>0f)
                }
                last?.let { previous->points.forEachIndexed { n,p->
                    assertTrue("$pet sudden vertex jump",hypot(p.x-previous[n].x,p.y-previous[n].y)<.012f)
                } }
                last=points
                // Ось плеча сохраняется, меняется вся непрерывная цепочка до кончика лапы.
                val shoulder=d.point(shoulderWeight)
                assertTrue(hypot(shoulder.x-rig.arms.rightShoulder.x,shoulder.y-rig.arms.rightShoulder.y)<.002f)
                if(i==80)assertTrue("$pet whole paw must rise",d.point(pawWeight).y<rig.arms.paws.right.y-.015f)
                if(i==0||i==160)assertEquals(rig.arms.paws.right,d.point(pawWeight))
            }
        }
        export()
    }

    @Test fun wavingUsesThreeGreetingBeatsAndReturnsWithoutACutout() {
        assertEquals(0f,pawWaveAngle(0f),0f);assertEquals(0f,pawWaveAngle(1f),0f)
        for(i in 22..82) {
            val p=i/100f
            assertEquals(-32f+greetingWaveOscillation((p-.22f)/.6f)*.65f,pawWaveAngle(p),.001f)
            val frame=samplePetTrick(PetTrick.WAVE,p)
            assertEquals(pawWaveAngle(p),frame.waveArm,0f)
            assertTrue(abs(frame.rightElbow)<5f)
        }
    }

    private fun export() {
        fun point(p:Offset)="[${p.x},${p.y}]"
        fun points(p:List<Offset>)=p.joinToString(",","[","]",transform=::point)
        val uv=(0..44).flatMap { y->(0..36).map { x->Offset(x/36f,y/44f) } }
        val data=petSkeletons.entries.joinToString(",","{","}") { (pet,rig)->
            val d=PetDeformation(rig);val weights=uv.map { skinWeights(rig,it) }
            val frames=listOf(0f,.15f,.3f,.45f,.6f,.75f,.9f,1f).joinToString(",","[","]") { p->
                d.prepare(samplePetTrick(PetTrick.WAVE,p))
                "{\"progress\":$p,\"body\":${points(weights.map { d.point(it) })}}"
            }
            "\"$pet\":{\"frames\":$frames}"
        }
        File("build/reports/clothing-fit/waves.json").apply { parentFile?.mkdirs();writeText(data) }
    }
}
