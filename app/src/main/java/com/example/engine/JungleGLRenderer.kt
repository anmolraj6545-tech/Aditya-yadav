package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.ExplorerCharacter
import com.example.model.PowerUpType
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class JungleGLRenderer(
    val world: GameWorldState
) : GLSurfaceView.Renderer {

    private val shader = ShaderProgram()
    private val meshes = MeshLibrary()

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNs: Long = 0L
    private var aspectRatio: Float = 9f / 16f
    var shadowsEnabled: Boolean = true

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        shader.compile()
        meshes.uploadAll()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspectRatio = width.toFloat() / height.coerceAtLeast(1).toFloat()
        updateProjection(fov = 60f)
    }

    private fun updateProjection(fov: Float) {
        Matrix.perspectiveM(projMatrix, 0, fov, aspectRatio, 0.3f, 165f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        synchronized(world) {
            world.update(dt)
            renderScene()
        }
    }

    private fun renderScene() {
        val biome = world.activeBiome
        GLES20.glClearColor(biome.skyR, biome.skyG, biome.skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        shader.use()

        // Dynamic FOV kick during Speed Boost
        val boostFov = if (world.boostTimer > 0f) 69f else 60f
        updateProjection(boostFov)

        // Chase camera with lane follow, subtle banking, and impact shake
        val shakeX = if (world.cameraShake > 0f) sin(world.runTime * 55f) * 0.25f * world.cameraShake else 0f
        val shakeY = if (world.cameraShake > 0f) cos(world.runTime * 48f) * 0.20f * world.cameraShake else 0f

        val camX = world.playerX * 0.55f + shakeX
        val camY = 3.95f + world.playerY * 0.42f + shakeY
        val camZ = 6.2f - (if (world.boostTimer > 0f) 0.6f else 0f)
        val lookX = world.playerX * 0.72f
        val lookY = 1.45f + world.playerY * 0.3f
        val lookZ = -10.5f

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, world.turnLean * 0.04f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Lighting & atmospheric fog uniforms
        GLES20.glUniform3f(shader.uSunDirLoc, 0.45f, 0.85f, 0.35f)
        GLES20.glUniform3f(shader.uFogColorLoc, biome.skyR, biome.skyG, biome.skyB)
        GLES20.glUniform1f(shader.uFogDensityLoc, 0.0115f)
        GLES20.glUniform3f(shader.uCameraPosLoc, camX, camY, camZ)

        // Dynamic torch / fire point light near nearest burning obstacle or runner torch
        val flicker = 0.85f + 0.25f * sin(world.runTime * 19f)
        var torchX = world.playerX
        var torchY = 2.4f
        var torchZ = -4.5f
        for (obs in world.activeObstacles) {
            if (obs.kind == ObstacleKind.FIRE_PILLAR && obs.dist > world.playerDistance - 2f) {
                val relZ = -(obs.dist - world.playerDistance)
                if (relZ > -22f) {
                    torchX = obs.lane * GameWorldState.LANE_WIDTH
                    torchY = 1.8f
                    torchZ = relZ
                    break
                }
            }
        }
        GLES20.glUniform3f(shader.uTorchPosLoc, torchX, torchY, torchZ)
        GLES20.glUniform1f(shader.uTorchStrengthLoc, 1.8f * flicker)

        // 1. Track chunks, bridges, temple arches, waterfalls, and trees
        for (chunk in world.activeChunks) {
            drawTrackChunk(chunk)
        }

        // 2. Obstacles
        for (obs in world.activeObstacles) {
            drawObstacle(obs)
        }

        // 3. Coins
        for (coin in world.activeCoins) {
            drawCoin(coin)
        }

        // 4. Power-ups
        for (pu in world.activePowerUps) {
            drawPowerUp(pu)
        }

        // 5. Chasing Temple Beast
        drawChasingBeast()

        // 6. Articulated Player Character (with translucent shield dome if active)
        drawExplorerCharacter()

        // 7. Particles (sparks, dust, embers)
        for (p in world.activeParticles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawMesh(
                mesh = meshes.cube,
                x = p.x, y = p.y, z = p.z,
                sx = p.size, sy = p.size, sz = p.size,
                rx = p.life * 260f, ry = p.life * 180f, rz = 0f,
                r = p.r, g = p.g, b = p.b,
                emissive = 0.55f,
                alpha = alpha
            )
        }
    }

    private fun drawTrackChunk(chunk: TrackChunk) {
        val centerZ = -(chunk.startDist + GameWorldState.CHUNK_LENGTH * 0.5f - world.playerDistance)
        val b = chunk.biome

        when (chunk.style) {
            ChunkStyle.BRIDGE_WOOD -> {
                // Deep ravine water far below
                drawMesh(
                    meshes.cube, 0f, -6.5f, centerZ, 28f, 0.4f, GameWorldState.CHUNK_LENGTH,
                    0f, 0f, 0f, 0.06f, 0.24f, 0.34f, emissive = 0.08f
                )
                // Wooden planks with optional gap
                for (p in 0 until 6) {
                    val offset = p * 2.0f + 1.0f
                    if (chunk.hasGap && offset in chunk.gapStartOffset..(chunk.gapStartOffset + 3.2f)) {
                        continue
                    }
                    val plankZ = -(chunk.startDist + offset - world.playerDistance)
                    val sway = sin(world.runTime * 2.5f + offset) * 0.02f
                    drawMesh(
                        meshes.cube, 0f, -0.20f + sway, plankZ, 7.2f, 0.36f, 1.75f,
                        0f, 0f, 0f, 0.48f, 0.30f, 0.14f
                    )
                }
                // Bridge side ropes & wooden posts
                for (side in listOf(-3.75f, 3.75f)) {
                    drawMesh(
                        meshes.cube, side, 1.0f, centerZ, 0.14f, 0.12f, GameWorldState.CHUNK_LENGTH,
                        0f, 0f, 0f, 0.62f, 0.45f, 0.22f
                    )
                    drawMesh(
                        meshes.cylinder, side, 0.55f, centerZ + 4f, 0.28f, 1.6f, 0.28f,
                        0f, 0f, 0f, 0.34f, 0.20f, 0.10f
                    )
                    drawMesh(
                        meshes.cylinder, side, 0.55f, centerZ - 4f, 0.28f, 1.6f, 0.28f,
                        0f, 0f, 0f, 0.34f, 0.20f, 0.10f
                    )
                }
            }
            ChunkStyle.WATERFALL_AQUEDUCT -> {
                // Stone aqueduct deck
                drawMesh(
                    meshes.cube, 0f, -0.25f, centerZ, 7.6f, 0.5f, GameWorldState.CHUNK_LENGTH,
                    0f, 0f, 0f, b.pathR, b.pathG, b.pathB
                )
                // Glowing lane trim strips
                for (laneX in listOf(-1.08f, 1.08f)) {
                    drawMesh(
                        meshes.cube, laneX, 0.01f, centerZ, 0.08f, 0.03f, GameWorldState.CHUNK_LENGTH,
                        0f, 0f, 0f, 0.20f, 0.72f, 0.85f, emissive = 0.25f
                    )
                }
                // Flowing river sides + animated cascading waterfalls!
                val flowOffset = (world.runTime * 4.5f) % 2f
                for (sideSign in listOf(-1f, 1f)) {
                    drawMesh(
                        meshes.cube, sideSign * 10.5f, -1.2f, centerZ, 12f, 0.3f, GameWorldState.CHUNK_LENGTH,
                        0f, 0f, 0f, 0.10f, 0.45f, 0.62f, emissive = 0.15f
                    )
                    // Cliff wall & animated waterfall ribbon
                    drawMesh(
                        meshes.cube, sideSign * 14f, 4.5f, centerZ, 4.5f, 12f, GameWorldState.CHUNK_LENGTH,
                        0f, 0f, 0f, 0.16f, 0.22f, 0.20f
                    )
                    drawMesh(
                        meshes.cube, sideSign * 11.4f, 4.2f - flowOffset * 0.5f, centerZ, 0.5f, 10.5f, 4.8f,
                        0f, 0f, 0f, 0.45f, 0.88f, 0.98f, emissive = 0.38f, alpha = 0.82f
                    )
                    // Waterfall mist foam at base
                    drawMesh(
                        meshes.sphere, sideSign * 10.6f, -0.4f, centerZ, 3.2f, 1.2f, 4.5f,
                        0f, 0f, 0f, 0.82f, 0.95f, 1.0f, emissive = 0.3f, alpha = 0.55f
                    )
                }
            }
            ChunkStyle.TEMPLE_STONE -> {
                // Forest ground plane flanking path
                drawMesh(
                    meshes.cube, -11.5f, -0.55f, centerZ, 15f, 0.6f, GameWorldState.CHUNK_LENGTH,
                    0f, 0f, 0f, 0.10f, 0.24f, 0.14f
                )
                drawMesh(
                    meshes.cube, 11.5f, -0.55f, centerZ, 15f, 0.6f, GameWorldState.CHUNK_LENGTH,
                    0f, 0f, 0f, 0.10f, 0.24f, 0.14f
                )
                // Main carved ancient stone pathway
                drawMesh(
                    meshes.cube, 0f, -0.25f, centerZ, 7.6f, 0.5f, GameWorldState.CHUNK_LENGTH,
                    0f, 0f, 0f, b.pathR, b.pathG, b.pathB
                )
                // Stone lane separator grooves
                for (laneX in listOf(-1.08f, 1.08f)) {
                    drawMesh(
                        meshes.cube, laneX, 0.01f, centerZ, 0.09f, 0.03f, GameWorldState.CHUNK_LENGTH,
                        0f, 0f, 0f, 0.22f, 0.28f, 0.21f
                    )
                }
                // Carved curbs
                for (sideSign in listOf(-1f, 1f)) {
                    drawMesh(
                        meshes.cube, sideSign * 4.0f, 0.22f, centerZ, 0.55f, 0.65f, GameWorldState.CHUNK_LENGTH,
                        0f, 0f, 0f, 0.28f, 0.34f, 0.26f
                    )
                }
            }
        }

        // Temple Archway + Torches + Jungle Trees
        if (chunk.hasTempleArch) {
            for (sideSign in listOf(-1f, 1f)) {
                drawMesh(
                    meshes.cylinder, sideSign * 4.1f, 2.7f, centerZ, 0.85f, 5.4f, 0.85f,
                    0f, 0f, 0f, 0.38f, 0.40f, 0.34f
                )
            }
            drawMesh(
                meshes.cube, 0f, 5.5f, centerZ, 9.4f, 1.0f, 1.15f,
                0f, 0f, 0f, 0.42f, 0.44f, 0.36f
            )
            // Golden temple keystone
            drawMesh(
                meshes.diamond, 0f, 5.5f, centerZ + 0.5f, 0.9f, 0.9f, 0.5f,
                0f, 0f, 0f, 1.0f, 0.78f, 0.20f, emissive = 0.28f
            )
        }

        if (chunk.hasTorches) {
            val flicker = 0.9f + 0.22f * sin(world.runTime * 22f + chunk.treeSeed)
            for (sideSign in listOf(-1f, 1f)) {
                val tx = sideSign * 3.95f
                drawMesh(
                    meshes.cylinder, tx, 1.0f, centerZ, 0.20f, 1.4f, 0.20f,
                    0f, 0f, 0f, 0.26f, 0.20f, 0.14f
                )
                drawMesh(
                    meshes.cone, tx, 1.9f, centerZ, 0.36f * flicker, 0.65f * flicker, 0.36f * flicker,
                    0f, world.runTime * 180f, 0f, 1.0f, 0.46f, 0.08f, emissive = 0.85f
                )
            }
        }

        // Lush jungle trees flanking the path
        if (chunk.style != ChunkStyle.WATERFALL_AQUEDUCT) {
            for (sideSign in listOf(-1f, 1f)) {
                val tx = sideSign * (6.8f + (chunk.treeSeed % 2.4f))
                val tz = centerZ + ((chunk.treeSeed % 5f) - 2.5f)
                val treeScale = if (chunk.style == ChunkStyle.BRIDGE_WOOD) 0.8f else 1.15f
                drawMesh(
                    meshes.cylinder, tx, 2.2f * treeScale, tz, 0.65f, 4.6f * treeScale, 0.65f,
                    0f, 0f, sideSign * 5f, 0.30f, 0.20f, 0.12f
                )
                drawMesh(
                    meshes.cone, tx, 4.8f * treeScale, tz, 3.3f * treeScale, 2.6f * treeScale, 3.3f * treeScale,
                    0f, chunk.treeSeed, 0f, b.accentR, b.accentG, b.accentB
                )
                drawMesh(
                    meshes.cone, tx, 6.2f * treeScale, tz, 2.4f * treeScale, 2.2f * treeScale, 2.4f * treeScale,
                    0f, chunk.treeSeed + 45f, 0f, b.accentR * 1.1f, (b.accentG * 1.15f).coerceAtMost(1f), b.accentB
                )
            }
        }
    }

    private fun drawObstacle(obs: ObstacleInstance) {
        if (obs.kind == ObstacleKind.BRIDGE_GAP) return
        val x = obs.lane * GameWorldState.LANE_WIDTH
        val z = -(obs.dist - world.playerDistance)
        if (z < -150f || z > 10f) return

        when (obs.kind) {
            ObstacleKind.LOW_BARRIER -> {
                if (shadowsEnabled) drawShadow(x, z, 1.8f, 0.8f)
                // Mossy fallen stone/log barrier
                drawMesh(
                    meshes.cylinder, x, 0.45f, z, 0.72f, 1.85f, 0.72f,
                    0f, 0f, 90f, 0.38f, 0.25f, 0.14f
                )
                drawMesh(
                    meshes.cube, x, 0.80f, z, 1.6f, 0.16f, 0.45f,
                    0f, 0f, 0f, 0.16f, 0.54f, 0.26f
                )
            }
            ObstacleKind.HIGH_ARCH -> {
                // Overhead carved beam with glowing warning runes — slide under!
                drawMesh(
                    meshes.cube, x - 0.88f, 1.35f, z, 0.28f, 2.7f, 0.36f,
                    0f, 0f, 0f, 0.35f, 0.37f, 0.32f
                )
                drawMesh(
                    meshes.cube, x + 0.88f, 1.35f, z, 0.28f, 2.7f, 0.36f,
                    0f, 0f, 0f, 0.35f, 0.37f, 0.32f
                )
                drawMesh(
                    meshes.cube, x, 2.05f, z, 2.05f, 1.3f, 0.55f,
                    0f, 0f, 0f, 0.42f, 0.44f, 0.38f
                )
                drawMesh(
                    meshes.cube, x, 1.48f, z + 0.29f, 1.65f, 0.14f, 0.06f,
                    0f, 0f, 0f, 1.0f, 0.48f, 0.12f, emissive = 0.75f
                )
            }
            ObstacleKind.FIRE_PILLAR -> {
                if (shadowsEnabled) drawShadow(x, z, 1.3f, 1.3f)
                // Burning temple brazier with dynamic animated 3D flames!
                drawMesh(
                    meshes.cylinder, x, 0.32f, z, 1.05f, 0.64f, 1.05f,
                    0f, 0f, 0f, 0.26f, 0.26f, 0.26f
                )
                val flicker = 0.88f + 0.26f * sin(world.runTime * 24f + obs.dist)
                drawMesh(
                    meshes.cone, x, 0.98f, z, 0.95f * flicker, 0.95f * flicker, 0.95f * flicker,
                    0f, world.runTime * 240f, 0f, 1.0f, 0.32f, 0.05f, emissive = 0.9f
                )
                drawMesh(
                    meshes.cone, x, 1.05f, z, 0.55f * flicker, 0.85f * flicker, 0.55f * flicker,
                    0f, -world.runTime * 300f, 0f, 1.0f, 0.82f, 0.18f, emissive = 1.0f
                )
            }
            ObstacleKind.TALL_IDOL -> {
                if (shadowsEnabled) drawShadow(x, z, 1.6f, 1.6f)
                // Solid carved stone temple idol
                drawMesh(
                    meshes.cube, x, 1.45f, z, 1.35f, 2.9f, 1.25f,
                    0f, 0f, 0f, 0.34f, 0.36f, 0.32f
                )
                // Glowing jade eyes on idol
                drawMesh(
                    meshes.sphere, x - 0.28f, 2.15f, z + 0.62f, 0.20f, 0.20f, 0.12f,
                    0f, 0f, 0f, 0.18f, 0.95f, 0.52f, emissive = 0.9f
                )
                drawMesh(
                    meshes.sphere, x + 0.28f, 2.15f, z + 0.62f, 0.20f, 0.20f, 0.12f,
                    0f, 0f, 0f, 0.18f, 0.95f, 0.52f, emissive = 0.9f
                )
            }
            ObstacleKind.BRIDGE_GAP -> Unit
        }
    }

    private fun drawCoin(coin: CoinInstance) {
        val z = -(coin.dist - world.playerDistance)
        if (z < -130f || z > 8f) return

        val spinDeg = (world.runTime * 210f + coin.spinOffset * 60f) % 360f
        val bob = sin(world.runTime * 4.5f + coin.spinOffset) * 0.10f
        if (shadowsEnabled) drawShadow(coin.worldX, z, 0.55f, 0.55f)

        drawMesh(
            meshes.coinDisc, coin.worldX, coin.worldY + bob, z, 0.72f, 0.72f, 0.72f,
            0f, spinDeg, 0f, 1.0f, 0.82f, 0.16f, emissive = 0.35f
        )
    }

    private fun drawPowerUp(pu: PowerUpInstance) {
        val x = pu.lane * GameWorldState.LANE_WIDTH
        val z = -(pu.dist - world.playerDistance)
        if (z < -130f || z > 8f) return

        val bob = sin(world.runTime * 4f + pu.dist) * 0.18f
        val spin = (world.runTime * 150f) % 360f
        if (shadowsEnabled) drawShadow(x, z, 0.9f, 0.9f)

        when (pu.type) {
            PowerUpType.MAGNET -> {
                // Cyan/Red U-shaped magnet
                drawMesh(meshes.cube, x - 0.24f, 1.15f + bob, z, 0.22f, 0.62f, 0.22f, 0f, spin, 0f, 0.20f, 0.85f, 1.0f, emissive = 0.6f)
                drawMesh(meshes.cube, x + 0.24f, 1.15f + bob, z, 0.22f, 0.62f, 0.22f, 0f, spin, 0f, 1.0f, 0.28f, 0.28f, emissive = 0.6f)
                drawMesh(meshes.cube, x, 0.85f + bob, z, 0.68f, 0.22f, 0.22f, 0f, spin, 0f, 0.88f, 0.92f, 0.96f, emissive = 0.4f)
            }
            PowerUpType.SHIELD -> {
                drawMesh(meshes.sphere, x, 1.15f + bob, z, 0.85f, 0.85f, 0.85f, 0f, spin, 0f, 0.18f, 0.94f, 0.72f, emissive = 0.65f, alpha = 0.85f)
            }
            PowerUpType.SPEED_BOOST -> {
                drawMesh(meshes.cone, x, 1.20f + bob, z, 0.65f, 1.05f, 0.65f, 18f, spin, 0f, 1.0f, 0.56f, 0.10f, emissive = 0.85f)
            }
            PowerUpType.COIN_MULTIPLIER -> {
                drawMesh(meshes.diamond, x, 1.18f + bob, z, 0.85f, 0.95f, 0.85f, 0f, spin, 0f, 0.92f, 0.34f, 0.96f, emissive = 0.75f)
            }
        }
    }

    private fun drawExplorerCharacter() {
        val c = world.selectedCharacter
        val x = world.playerX
        val y = world.playerY
        val isSliding = world.slideTimer > 0f
        val isStumbled = world.isGameOver

        if (shadowsEnabled) {
            val shadowScale = (1.1f - y * 0.15f).coerceIn(0.45f, 1.1f)
            drawShadow(x, 0f, shadowScale, shadowScale)
        }

        // Animation phase driven by run speed
        val strideFreq = if (world.isRunning) world.currentSpeed * 0.62f else 6.5f
        val phase = world.runTime * strideFreq
        val swing = if (world.isGrounded && !isSliding && !isStumbled) sin(phase) else 0f
        val bounce = if (world.isGrounded && !isSliding && !isStumbled) abs(cos(phase)) * 0.08f else 0f

        val bodyPitch = when {
            isStumbled -> -78f
            isSliding -> -68f
            !world.isGrounded -> 12f
            else -> 12f
        }
        val bodyRoll = -world.turnLean * 22f
        val bodyYaw = -world.turnLean * 18f
        val baseY = when {
            isStumbled -> 0.25f
            isSliding -> 0.34f
            else -> y + bounce
        }

        // Legs
        val leftLegAngle = when {
            isStumbled -> 25f
            isSliding -> 75f
            !world.isGrounded -> 34f
            else -> swing * 52f
        }
        val rightLegAngle = when {
            isStumbled -> -15f
            isSliding -> 62f
            !world.isGrounded -> -26f
            else -> -swing * 52f
        }

        // Left & Right Legs
        drawMesh(
            meshes.cube, x - 0.15f, baseY + 0.42f, 0f, 0.20f, 0.78f, 0.22f,
            leftLegAngle, bodyYaw, bodyRoll * 0.4f,
            c.primaryR * 0.75f, c.primaryG * 0.75f, c.primaryB * 0.75f
        )
        drawMesh(
            meshes.cube, x + 0.15f, baseY + 0.42f, 0f, 0.20f, 0.78f, 0.22f,
            rightLegAngle, bodyYaw, bodyRoll * 0.4f,
            c.primaryR * 0.75f, c.primaryG * 0.75f, c.primaryB * 0.75f
        )

        // Torso
        val torsoY = baseY + (if (isSliding) 0.40f else 1.06f)
        val torsoZ = if (isSliding) 0.20f else 0f
        drawMesh(
            meshes.cube, x, torsoY, torsoZ, 0.56f, 0.70f, 0.34f,
            bodyPitch, bodyYaw, bodyRoll,
            c.primaryR, c.primaryG, c.primaryB
        )
        // Explorer Backpack / Sash
        drawMesh(
            meshes.cube, x, torsoY + 0.05f, torsoZ + 0.24f, 0.40f, 0.46f, 0.20f,
            bodyPitch, bodyYaw, bodyRoll,
            c.secondaryR, c.secondaryG, c.secondaryB
        )

        // Arms
        val leftArmAngle = when {
            isSliding -> -40f
            !world.isGrounded -> -125f
            else -> -swing * 58f
        }
        val rightArmAngle = when {
            isSliding -> -30f
            !world.isGrounded -> -125f
            else -> swing * 58f
        }
        drawMesh(
            meshes.cube, x - 0.38f, torsoY + 0.04f, torsoZ, 0.16f, 0.66f, 0.18f,
            leftArmAngle, bodyYaw, bodyRoll,
            c.skinR, c.skinG, c.skinB
        )
        drawMesh(
            meshes.cube, x + 0.38f, torsoY + 0.04f, torsoZ, 0.16f, 0.66f, 0.18f,
            rightArmAngle, bodyYaw, bodyRoll,
            c.skinR, c.skinG, c.skinB
        )

        // Head
        val headY = if (isSliding) baseY + 0.65f else torsoY + 0.56f
        val headZ = if (isSliding) 0.48f else -0.04f
        drawMesh(
            meshes.sphere, x, headY, headZ, 0.42f, 0.44f, 0.42f,
            bodyPitch * 0.3f, bodyYaw, bodyRoll,
            c.skinR, c.skinG, c.skinB
        )

        // Character-unique headgear
        when (c) {
            ExplorerCharacter.KAELEN -> {
                // Explorer brimmed hat
                drawMesh(meshes.cylinder, x, headY + 0.18f, headZ, 0.68f, 0.08f, 0.68f, 0f, bodyYaw, bodyRoll, c.secondaryR, c.secondaryG, c.secondaryB)
                drawMesh(meshes.cylinder, x, headY + 0.28f, headZ, 0.38f, 0.22f, 0.38f, 0f, bodyYaw, bodyRoll, c.secondaryR * 0.9f, c.secondaryG * 0.9f, c.secondaryB * 0.9f)
            }
            ExplorerCharacter.ZARA -> {
                // Crimson & gold acrobat headband
                drawMesh(meshes.cylinder, x, headY + 0.08f, headZ, 0.45f, 0.12f, 0.45f, 0f, bodyYaw, bodyRoll, c.primaryR, c.primaryG, c.primaryB)
            }
            ExplorerCharacter.THORNE -> {
                // Shadow visor + hood crest
                drawMesh(meshes.cube, x, headY + 0.02f, headZ - 0.18f, 0.34f, 0.10f, 0.14f, 0f, bodyYaw, bodyRoll, 0.15f, 0.95f, 0.85f, emissive = 0.8f)
                drawMesh(meshes.cone, x, headY + 0.26f, headZ, 0.46f, 0.32f, 0.46f, 0f, bodyYaw, bodyRoll, c.primaryR, c.primaryG, c.primaryB)
            }
            ExplorerCharacter.AURELIA -> {
                // Sun Priestess golden crown
                drawMesh(meshes.diamond, x, headY + 0.32f, headZ, 0.32f, 0.38f, 0.32f, 0f, world.runTime * 90f, bodyRoll, 1f, 0.82f, 0.20f, emissive = 0.65f)
            }
        }

        // Active Spirit Shield energy bubble
        if (world.shieldTimer > 0f) {
            val pulse = 1.95f + sin(world.runTime * 7f) * 0.08f
            drawMesh(
                meshes.sphere, x, baseY + 0.95f, 0f, pulse, pulse, pulse,
                0f, world.runTime * 40f, 0f, 0.20f, 0.92f, 0.78f,
                emissive = 0.5f, alpha = 0.30f
            )
        }
    }

    private fun drawChasingBeast() {
        val bz = world.beastLag
        if (bz > 5.8f) return
        val bx = world.playerX * 0.68f
        val pounce = abs(sin(world.runTime * 11f)) * 0.35f

        if (shadowsEnabled) drawShadow(bx, bz, 1.5f, 1.8f)

        // Obsidian jungle guardian body
        drawMesh(
            meshes.cube, bx, 0.85f + pounce, bz, 1.05f, 0.85f, 1.45f,
            12f, 0f, 0f, 0.12f, 0.11f, 0.14f
        )
        // Beast head & glowing crimson eyes
        drawMesh(
            meshes.sphere, bx, 1.25f + pounce, bz - 0.72f, 0.78f, 0.72f, 0.78f,
            0f, 0f, 0f, 0.16f, 0.13f, 0.18f
        )
        drawMesh(
            meshes.sphere, bx - 0.18f, 1.32f + pounce, bz - 1.04f, 0.14f, 0.14f, 0.14f,
            0f, 0f, 0f, 1.0f, 0.20f, 0.12f, emissive = 1.0f
        )
        drawMesh(
            meshes.sphere, bx + 0.18f, 1.32f + pounce, bz - 1.04f, 0.14f, 0.14f, 0.14f,
            0f, 0f, 0f, 1.0f, 0.20f, 0.12f, emissive = 1.0f
        )
    }

    private fun drawShadow(x: Float, z: Float, sx: Float, sz: Float) {
        drawMesh(
            meshes.shadowQuad, x, 0.02f, z, sx, 1f, sz,
            0f, 0f, 0f, 0.02f, 0.04f, 0.03f, emissive = 0f, alpha = 0.42f
        )
    }

    private fun drawMesh(
        mesh: Mesh,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        rx: Float, ry: Float, rz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f,
        alpha: Float = 1f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (ry != 0f) Matrix.rotateM(modelMatrix, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(modelMatrix, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(modelMatrix, 0, rz, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)

        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(shader.uColorLoc, r, g, b)
        GLES20.glUniform1f(shader.uEmissiveLoc, emissive)
        GLES20.glUniform1f(shader.uAlphaLoc, alpha)

        mesh.draw(shader)
    }
}
