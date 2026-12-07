package com.learnlock.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import java.io.File

/** Экспортируется геометрия Android, а не отдельная ручная копия формул на JavaScript. */
internal object ClothingReviewExport {
    private fun points(values: List<Offset>) = values.joinToString(",", "[", "]") { "[${it.x},${it.y}]" }
    private fun rect(r: Rect) = "[${r.left},${r.top},${r.right},${r.bottom}]"
    private fun point(p: Offset) = "[${p.x},${p.y}]"

    fun writeNeckAccessories() {
        val art = outfitArtSprites.getValue("medal")
        val frontSource = outfitFrontRect(art.source, outfitFrontFraction(art))
        val cases = petArtFits.entries.joinToString(",", "[", "]") { (petId, fit) ->
            val destination = outfitFrontRect(outfitDestination("medal", fit, art), outfitFrontFraction(art))
            "{\"pet\":\"$petId\",\"file\":\"pet_${petId}_art.png\",\"source\":${rect(frontSource)},\"destination\":${rect(destination)}}"
        }
        File("build/reports/clothing-fit/neck-accessories.json").apply {
            parentFile?.mkdirs()
            writeText("{\"item\":\"medal\",\"sheet\":\"outfits_neck.png\",\"cases\":$cases}")
        }
    }

    fun write() {
        val cols = 36
        val rows = 44
        val uv = (0..rows).flatMap { y -> (0..cols).map { x -> Offset(x.toFloat() / cols, y.toFloat() / rows) } }
        val triangles = (0 until rows).flatMap { y -> (0 until cols).flatMap { x ->
            val a = y * (cols + 1) + x
            listOf(a, a + 1, a + cols + 1, a + 1, a + cols + 2, a + cols + 1)
        } }
        val frames = linkedMapOf(
            "idle" to PetMotionFrame(),
            "walk" to samplePetMotion(1f / 24, 1f, 0f, 0f, 0f),
            "dance" to samplePetMotion(1f / 32, 0f, 1f, 0f, 0f),
            "jump" to samplePetMotion(1f / 8, 0f, 0f, 1f, 0f),
            "rest" to samplePetMotion(.25f, 0f, 0f, 0f, 1f)
        )
        val pets = petSkeletons.entries.joinToString(",", "{", "}") { (id, rig) ->
            val deformation = PetDeformation(rig)
            val weights = uv.map { skinWeights(rig, it) }
            val poses = frames.entries.joinToString(",", "{", "}") { (name, frame) ->
                deformation.prepare(frame)
                "\"$name\":" + points(weights.map { deformation.point(it) })
            }
            "\"$id\":{\"file\":\"pet_${id}_art.png\",\"body\":${rect(rig.fit.body)}," +
                "\"neck\":${rect(rig.fit.neck)},\"torsoWidth\":${rig.fit.torsoWidth}," +
                "\"shoulders\":[${point(rig.arms.leftShoulder)},${point(rig.arms.rightShoulder)}]," +
                "\"paws\":[${point(rig.arms.paws.left)},${point(rig.arms.paws.right)}]," +
                "\"pawRadius\":${point(rig.arms.paws.radius)},\"poses\":$poses}"
        }
        val cases = mutableListOf<String>()
        for ((id, art) in outfitArtSprites.filterValues { it.sheet == "body" }) for ((petId, fit) in petArtFits) {
            val mesh = buildClothingMesh(id, fit, art, petId)
            val fraction = sleeveFit(id)?.armFraction ?: 0f
            cases += "{\"pet\":\"$petId\",\"item\":\"$id\",\"source\":${rect(art.source)}," +
                "\"positions\":${points(mesh.positions)},\"uv\":${points(mesh.texture)},\"hiddenRear\":${points(mesh.hiddenRear)}," +
                "\"indices\":${mesh.indices.joinToString(",", "[", "]")},\"armFraction\":$fraction}"
        }
        check(cases.size == petArtFits.size * garmentArtFits.size)
        val report = "{\"version\":1,\"bodyUv\":${points(uv)},\"bodyIndices\":${triangles.joinToString(",", "[", "]")}," +
            "\"pets\":$pets,\"cases\":${cases.joinToString(",", "[", "]")}}"
        File("build/reports/clothing-fit/meshes.json").apply { parentFile?.mkdirs(); writeText(report) }
    }
}
