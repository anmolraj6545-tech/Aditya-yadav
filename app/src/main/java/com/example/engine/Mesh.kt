package com.example.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Interleaved static 3D mesh (pos x,y,z + normal x,y,z = 6 floats per vertex).
 * Uploads to an OpenGL VBO once for 60 FPS zero-allocation rendering.
 */
class Mesh(verticesWithNormals: FloatArray) {
    private val vertexCount: Int = verticesWithNormals.size / FLOATS_PER_VERTEX
    private var vboId: Int = 0
    private val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(verticesWithNormals.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(verticesWithNormals)
            position(0)
        }

    fun uploadToGpu() {
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        vboId = ids[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            buffer.capacity() * 4,
            buffer,
            GLES20.GL_STATIC_DRAW
        )
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun draw(shader: ShaderProgram) {
        if (vboId == 0) return
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glEnableVertexAttribArray(shader.aPositionLoc)
        GLES20.glVertexAttribPointer(
            shader.aPositionLoc,
            3,
            GLES20.GL_FLOAT,
            false,
            STRIDE_BYTES,
            0
        )
        GLES20.glEnableVertexAttribArray(shader.aNormalLoc)
        GLES20.glVertexAttribPointer(
            shader.aNormalLoc,
            3,
            GLES20.GL_FLOAT,
            false,
            STRIDE_BYTES,
            3 * 4
        )
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
        GLES20.glDisableVertexAttribArray(shader.aPositionLoc)
        GLES20.glDisableVertexAttribArray(shader.aNormalLoc)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    companion object {
        private const val FLOATS_PER_VERTEX = 6
        private const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}
