package com.example.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Procedural 3D geometry library generating VBO-ready meshes (position + normal).
 */
class MeshLibrary {
    val cube: Mesh = Mesh(buildCube())
    val cylinder: Mesh = Mesh(buildCylinder(segments = 14))
    val coinDisc: Mesh = Mesh(buildCoinDisc(segments = 16))
    val cone: Mesh = Mesh(buildCone(segments = 12))
    val sphere: Mesh = Mesh(buildSphere(stacks = 10, slices = 14))
    val diamond: Mesh = Mesh(buildDiamond())
    val shadowQuad: Mesh = Mesh(buildFlatQuad())

    fun uploadAll() {
        cube.uploadToGpu()
        cylinder.uploadToGpu()
        coinDisc.uploadToGpu()
        cone.uploadToGpu()
        sphere.uploadToGpu()
        diamond.uploadToGpu()
        shadowQuad.uploadToGpu()
    }

    private fun pushTri(
        out: MutableList<Float>,
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float
    ) {
        val ux = bx - ax
        val uy = by - ay
        val uz = bz - az
        val vx = cx - ax
        val vy = cy - ay
        val vz = cz - az
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len
        ny /= len
        nz /= len

        out.add(ax); out.add(ay); out.add(az); out.add(nx); out.add(ny); out.add(nz)
        out.add(bx); out.add(by); out.add(bz); out.add(nx); out.add(ny); out.add(nz)
        out.add(cx); out.add(cy); out.add(cz); out.add(nx); out.add(ny); out.add(nz)
    }

    private fun pushSmoothTri(
        out: MutableList<Float>,
        ax: Float, ay: Float, az: Float, anx: Float, any: Float, anz: Float,
        bx: Float, by: Float, bz: Float, bnx: Float, bny: Float, bnz: Float,
        cx: Float, cy: Float, cz: Float, cnx: Float, cny: Float, cnz: Float
    ) {
        out.add(ax); out.add(ay); out.add(az); out.add(anx); out.add(any); out.add(anz)
        out.add(bx); out.add(by); out.add(bz); out.add(bnx); out.add(bny); out.add(bnz)
        out.add(cx); out.add(cy); out.add(cz); out.add(cnx); out.add(cny); out.add(cnz)
    }

    private fun buildCube(): FloatArray {
        val out = ArrayList<Float>(36 * 6)
        val p = 0.5f
        val n = -0.5f
        // Front (+Z)
        pushTri(out, n, n, p, p, n, p, p, p, p)
        pushTri(out, n, n, p, p, p, p, n, p, p)
        // Back (-Z)
        pushTri(out, p, n, n, n, n, n, n, p, n)
        pushTri(out, p, n, n, n, p, n, p, p, n)
        // Top (+Y)
        pushTri(out, n, p, p, p, p, p, p, p, n)
        pushTri(out, n, p, p, p, p, n, n, p, n)
        // Bottom (-Y)
        pushTri(out, n, n, n, p, n, n, p, n, p)
        pushTri(out, n, n, n, p, n, p, n, n, p)
        // Right (+X)
        pushTri(out, p, n, p, p, n, n, p, p, n)
        pushTri(out, p, n, p, p, p, n, p, p, p)
        // Left (-X)
        pushTri(out, n, n, n, n, n, p, n, p, p)
        pushTri(out, n, n, n, n, p, p, n, p, n)
        return out.toFloatArray()
    }

    private fun buildFlatQuad(): FloatArray {
        val out = ArrayList<Float>(6 * 6)
        pushSmoothTri(
            out,
            -0.5f, 0f, 0.5f, 0f, 1f, 0f,
            0.5f, 0f, 0.5f, 0f, 1f, 0f,
            0.5f, 0f, -0.5f, 0f, 1f, 0f
        )
        pushSmoothTri(
            out,
            -0.5f, 0f, 0.5f, 0f, 1f, 0f,
            0.5f, 0f, -0.5f, 0f, 1f, 0f,
            -0.5f, 0f, -0.5f, 0f, 1f, 0f
        )
        return out.toFloatArray()
    }

    private fun buildCylinder(segments: Int): FloatArray {
        val out = ArrayList<Float>(segments * 12 * 6)
        val r = 0.5f
        val halfH = 0.5f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val x0 = cos(a0) * r
            val z0 = sin(a0) * r
            val x1 = cos(a1) * r
            val z1 = sin(a1) * r
            val nx0 = cos(a0); val nz0 = sin(a0)
            val nx1 = cos(a1); val nz1 = sin(a1)

            // Side quad
            pushSmoothTri(out, x0, -halfH, z0, nx0, 0f, nz0, x1, -halfH, z1, nx1, 0f, nz1, x1, halfH, z1, nx1, 0f, nz1)
            pushSmoothTri(out, x0, -halfH, z0, nx0, 0f, nz0, x1, halfH, z1, nx1, 0f, nz1, x0, halfH, z0, nx0, 0f, nz0)
            // Top cap
            pushSmoothTri(out, 0f, halfH, 0f, 0f, 1f, 0f, x1, halfH, z1, 0f, 1f, 0f, x0, halfH, z0, 0f, 1f, 0f)
            // Bottom cap
            pushSmoothTri(out, 0f, -halfH, 0f, 0f, -1f, 0f, x0, -halfH, z0, 0f, -1f, 0f, x1, -halfH, z1, 0f, -1f, 0f)
        }
        return out.toFloatArray()
    }

    // Coin oriented vertically facing player (+Z/-Z axis)
    private fun buildCoinDisc(segments: Int): FloatArray {
        val out = ArrayList<Float>(segments * 12 * 6)
        val r = 0.5f
        val halfT = 0.12f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val x0 = cos(a0) * r
            val y0 = sin(a0) * r
            val x1 = cos(a1) * r
            val y1 = sin(a1) * r
            val nx0 = cos(a0); val ny0 = sin(a0)
            val nx1 = cos(a1); val ny1 = sin(a1)

            // Rim
            pushSmoothTri(out, x0, y0, halfT, nx0, ny0, 0f, x1, y1, halfT, nx1, ny1, 0f, x1, y1, -halfT, nx1, ny1, 0f)
            pushSmoothTri(out, x0, y0, halfT, nx0, ny0, 0f, x1, y1, -halfT, nx1, ny1, 0f, x0, y0, -halfT, nx0, ny0, 0f)
            // Front face
            pushSmoothTri(out, 0f, 0f, halfT, 0f, 0f, 1f, x0, y0, halfT, 0f, 0f, 1f, x1, y1, halfT, 0f, 0f, 1f)
            // Back face
            pushSmoothTri(out, 0f, 0f, -halfT, 0f, 0f, -1f, x1, y1, -halfT, 0f, 0f, -1f, x0, y0, -halfT, 0f, 0f, -1f)
        }
        return out.toFloatArray()
    }

    private fun buildCone(segments: Int): FloatArray {
        val out = ArrayList<Float>(segments * 6 * 6)
        val r = 0.5f
        val halfH = 0.5f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val x0 = cos(a0) * r
            val z0 = sin(a0) * r
            val x1 = cos(a1) * r
            val z1 = sin(a1) * r
            pushTri(out, 0f, halfH, 0f, x1, -halfH, z1, x0, -halfH, z0)
            pushSmoothTri(out, 0f, -halfH, 0f, 0f, -1f, 0f, x0, -halfH, z0, 0f, -1f, 0f, x1, -halfH, z1, 0f, -1f, 0f)
        }
        return out.toFloatArray()
    }

    private fun buildSphere(stacks: Int, slices: Int): FloatArray {
        val out = ArrayList<Float>(stacks * slices * 6 * 6)
        val r = 0.5f
        for (i in 0 until stacks) {
            val phi0 = (PI * i / stacks).toFloat()
            val phi1 = (PI * (i + 1) / stacks).toFloat()
            for (j in 0 until slices) {
                val th0 = (2.0 * PI * j / slices).toFloat()
                val th1 = (2.0 * PI * (j + 1) / slices).toFloat()

                val nx00 = sin(phi0) * cos(th0); val ny00 = cos(phi0); val nz00 = sin(phi0) * sin(th0)
                val nx10 = sin(phi1) * cos(th0); val ny10 = cos(phi1); val nz10 = sin(phi1) * sin(th0)
                val nx11 = sin(phi1) * cos(th1); val ny11 = cos(phi1); val nz11 = sin(phi1) * sin(th1)
                val nx01 = sin(phi0) * cos(th1); val ny01 = cos(phi0); val nz01 = sin(phi0) * sin(th1)

                pushSmoothTri(
                    out,
                    nx00 * r, ny00 * r, nz00 * r, nx00, ny00, nz00,
                    nx10 * r, ny10 * r, nz10 * r, nx10, ny10, nz10,
                    nx11 * r, ny11 * r, nz11 * r, nx11, ny11, nz11
                )
                pushSmoothTri(
                    out,
                    nx00 * r, ny00 * r, nz00 * r, nx00, ny00, nz00,
                    nx11 * r, ny11 * r, nz11 * r, nx11, ny11, nz11,
                    nx01 * r, ny01 * r, nz01 * r, nx01, ny01, nz01
                )
            }
        }
        return out.toFloatArray()
    }

    private fun buildDiamond(): FloatArray {
        val out = ArrayList<Float>(8 * 3 * 6)
        val r = 0.5f
        val h = 0.65f
        val pts = arrayOf(
            floatArrayOf(r, 0f, 0f),
            floatArrayOf(0f, 0f, r),
            floatArrayOf(-r, 0f, 0f),
            floatArrayOf(0f, 0f, -r)
        )
        for (i in 0 until 4) {
            val a = pts[i]
            val b = pts[(i + 1) % 4]
            pushTri(out, 0f, h, 0f, a[0], a[1], a[2], b[0], b[1], b[2])
            pushTri(out, 0f, -h, 0f, b[0], b[1], b[2], a[0], a[1], a[2])
        }
        return out.toFloatArray()
    }
}
