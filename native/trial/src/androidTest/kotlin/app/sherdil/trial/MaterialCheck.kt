package app.sherdil.trial

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import com.google.android.filament.Engine
import com.google.android.filament.Filament
import com.google.android.filament.Material
import com.google.android.filament.VertexBuffer
import java.nio.ByteBuffer

class MaterialCheck : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val result = runCatching { verifyMaterial() }
        val message = result.exceptionOrNull()?.stackTraceToString()
            ?: "PASS TriangleColor UNLIT COLOR on OPENGL"
        finish(
            if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED,
            Bundle().apply { putString(REPORT_KEY_STREAMRESULT, message) },
        )
    }

    private fun verifyMaterial() {
        val bytes = targetContext.assets.open("materials/triangle.filamat").use { it.readBytes() }
        val payload = ByteBuffer.allocateDirect(bytes.size).apply {
            put(bytes)
            flip()
        }
        Filament.init()
        val engine = Engine.create(Engine.Backend.OPENGL)
        try {
            check(engine.isValid && engine.backend == Engine.Backend.OPENGL)
            val material = Material.Builder().payload(payload, payload.remaining()).build(engine)
            try {
                check(engine.isValidMaterial(material))
                check(material.name == "TriangleColor")
                check(material.shading == Material.Shading.UNLIT)
                check(VertexBuffer.VertexAttribute.COLOR in material.requiredAttributes)
                engine.flushAndWait()
            } finally {
                engine.destroyMaterial(material)
            }
        } finally {
            engine.destroy()
        }
    }
}
