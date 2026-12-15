package com.example.engine

import com.example.model.ActivePowerUpsHud
import com.example.model.ExplorerCharacter
import com.example.model.HudSnapshot
import com.example.model.JungleBiome
import com.example.model.PowerUpType
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class ObstacleKind {
    LOW_BARRIER,
    HIGH_ARCH,
    FIRE_PILLAR,
    TALL_IDOL,
    BRIDGE_GAP
}

enum class ChunkStyle {
    TEMPLE_STONE,
    BRIDGE_WOOD,
    WATERFALL_AQUEDUCT
}

class TrackChunk {
    var startDist: Float = 0f
    var style: ChunkStyle = ChunkStyle.TEMPLE_STONE
    var biome: JungleBiome = JungleBiome.EMERALD_RUINS
    var hasTempleArch: Boolean = false
    var hasTorches: Boolean = true
    var treeSeed: Float = 0f
    var hasGap: Boolean = false
    var gapStartOffset: Float = 4.2f
}

class ObstacleInstance {
    var lane: Int = 0
    var dist: Float = 0f
    var kind: ObstacleKind = ObstacleKind.LOW_BARRIER
    var cleared: Boolean = false
}

class CoinInstance {
    var lane: Int = 0
    var worldX: Float = 0f
    var worldY: Float = 0.8f
    var dist: Float = 0f
    var spinOffset: Float = 0f
    var magnetized: Boolean = false
}

class PowerUpInstance {
    var lane: Int = 0
    var dist: Float = 0f
    var type: PowerUpType = PowerUpType.MAGNET
}

class ParticleInstance {
    var x: Float = 0f
    var y: Float = 0f
    var z: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var vz: Float = 0f
    var life: Float = 0f
    var maxLife: Float = 0.5f
    var r: Float = 1f
    var g: Float = 0.85f
    var b: Float = 0.2f
    var size: Float = 0.14f
}

interface GameEventListener {
    fun onFootstep()
    fun onJump()
    fun onSlide()
    fun onCoinCollected(isMultiplierActive: Boolean)
    fun onPowerUpCollected(type: PowerUpType)
    fun onShieldAbsorbed()
    fun onCollisionGameOver()
}

class GameWorldState(
    var eventListener: GameEventListener? = null
) {
    companion object {
        const val LANE_WIDTH = 2.15f
        const val CHUNK_LENGTH = 12f
        const val VISIBLE_CHUNKS = 15
        const val BASE_SPEED = 14.5f
        const val MAX_SPEED = 36f
        const val BOOST_EXTRA_SPEED = 12f
        const val GRAVITY = -35f
        const val JUMP_VELOCITY = 13.6f
        const val SLIDE_DURATION = 0.72f
    }

    var selectedCharacter: ExplorerCharacter = ExplorerCharacter.KAELEN
    var baseBiome: JungleBiome = JungleBiome.EMERALD_RUINS
    var activeBiome: JungleBiome = JungleBiome.EMERALD_RUINS

    // Upgrade levels (1..5)
    var magnetLevel: Int = 1
    var shieldLevel: Int = 1
    var boostLevel: Int = 1
    var multiplierLevel: Int = 1
    var particleScale: Float = 1f

    // Player state
    var isRunning: Boolean = false
    var isPaused: Boolean = false
    var isGameOver: Boolean = false

    var playerDistance: Float = 0f
    var currentSpeed: Float = BASE_SPEED
    var runTime: Float = 0f

    var targetLane: Int = 0
    var playerX: Float = 0f
    var playerY: Float = 0f
    var playerVy: Float = 0f
    var isGrounded: Boolean = true
    var slideTimer: Float = 0f
    var turnLean: Float = 0f
    var collisionAnimTimer: Float = 0f
    var cameraShake: Float = 0f
    var beastLag: Float = 5.4f
    var invulnTimer: Float = 0f
    var footstepAccum: Float = 0f

    // Run stats
    var score: Float = 0f
    var runCoins: Int = 0
    var obstacleDodgedCount: Int = 0
    var speedBoostsUsed: Int = 0
    var shieldSaves: Int = 0

    // Power-up timers
    var magnetTimer: Float = 0f
    var magnetTotal: Float = 8f
    var shieldTimer: Float = 0f
    var shieldTotal: Float = 12f
    var boostTimer: Float = 0f
    var boostTotal: Float = 5.5f
    var multiplierTimer: Float = 0f
    var multiplierTotal: Float = 10f

    // Pooled entities
    private val chunkPool = ObjectPool(20) { TrackChunk() }
    private val obstaclePool = ObjectPool(48) { ObstacleInstance() }
    private val coinPool = ObjectPool(140) { CoinInstance() }
    private val powerUpPool = ObjectPool(12) { PowerUpInstance() }
    private val particlePool = ObjectPool(160) { ParticleInstance() }

    val activeChunks = ArrayList<TrackChunk>(20)
    val activeObstacles = ArrayList<ObstacleInstance>(48)
    val activeCoins = ArrayList<CoinInstance>(140)
    val activePowerUps = ArrayList<PowerUpInstance>(12)
    val activeParticles = ArrayList<ParticleInstance>(160)

    private var nextChunkDist = -CHUNK_LENGTH
    private var nextSpawnDist = 28f
    private val rng = Random(System.currentTimeMillis())

    init {
        resetForPreview()
    }

    fun resetForPreview() {
        clearPools()
        playerDistance = 0f
        currentSpeed = BASE_SPEED
        runTime = 0f
        targetLane = 0
        playerX = 0f
        playerY = 0f
        playerVy = 0f
        isGrounded = true
        slideTimer = 0f
        turnLean = 0f
        collisionAnimTimer = 0f
        cameraShake = 0f
        beastLag = 6.0f
        invulnTimer = 0f
        score = 0f
        runCoins = 0
        obstacleDodgedCount = 0
        speedBoostsUsed = 0
        shieldSaves = 0
        magnetTimer = 0f
        shieldTimer = 0f
        boostTimer = 0f
        multiplierTimer = 0f
        isRunning = false
        isPaused = false
        isGameOver = false
        activeBiome = baseBiome
        nextChunkDist = -CHUNK_LENGTH
        nextSpawnDist = 28f

        repeat(VISIBLE_CHUNKS) {
            spawnNextChunk(allowHazards = false)
        }
    }

    fun startNewRun(
        character: ExplorerCharacter,
        biome: JungleBiome,
        magnetLv: Int,
        shieldLv: Int,
        boostLv: Int,
        multiplierLv: Int
    ) {
        selectedCharacter = character
        baseBiome = biome
        magnetLevel = magnetLv
        shieldLevel = shieldLv
        boostLevel = boostLv
        multiplierLevel = multiplierLv

        resetForPreview()
        isRunning = true
        beastLag = 4.4f

        if (character.startingShield) {
            shieldTotal = PowerUpType.SHIELD.baseDurationSec + (shieldLevel - 1) * 2f
            shieldTimer = shieldTotal
        }
    }

    private fun clearPools() {
        for (i in activeChunks.indices) chunkPool.release(activeChunks[i])
        activeChunks.clear()
        for (i in activeObstacles.indices) obstaclePool.release(activeObstacles[i])
        activeObstacles.clear()
        for (i in activeCoins.indices) coinPool.release(activeCoins[i])
        activeCoins.clear()
        for (i in activePowerUps.indices) powerUpPool.release(activePowerUps[i])
        activePowerUps.clear()
        for (i in activeParticles.indices) particlePool.release(activeParticles[i])
        activeParticles.clear()
    }

    fun swipeLeft() {
        if (!isRunning || isPaused || isGameOver) return
        if (targetLane > -1) {
            targetLane--
            turnLean = -1f
        }
    }

    fun swipeRight() {
        if (!isRunning || isPaused || isGameOver) return
        if (targetLane < 1) {
            targetLane++
            turnLean = 1f
        }
    }

    fun swipeUp() {
        if (!isRunning || isPaused || isGameOver) return
        if (isGrounded) {
            playerVy = JUMP_VELOCITY
            isGrounded = false
            slideTimer = 0f
            emitBurst(playerX, 0.2f, 0f, 8, 0.72f, 0.64f, 0.45f)
            eventListener?.onJump()
        }
    }

    fun swipeDown() {
        if (!isRunning || isPaused || isGameOver) return
        if (!isGrounded) {
            // Fast-fall slam into slide!
            playerVy = min(playerVy, -24f)
        }
        if (slideTimer <= 0.1f) {
            slideTimer = SLIDE_DURATION
            emitBurst(playerX, 0.15f, 0f, 6, 0.76f, 0.68f, 0.50f)
            eventListener?.onSlide()
        }
    }

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        runTime += dt

        if (isPaused) return

        // Idle menu preview gentle run
        if (!isRunning && !isGameOver) {
            val previewSpeed = 8.5f
            playerDistance += previewSpeed * dt
            recycleWorld(allowHazards = false)
            updateParticles(dt)
            return
        }

        if (isGameOver) {
            collisionAnimTimer += dt
            cameraShake = max(0f, cameraShake - dt * 2.5f)
            beastLag = max(1.3f, beastLag - dt * 3.5f)
            updateParticles(dt)
            return
        }

        // Progressive difficulty & speed ramp
        val progressionSpeed = (BASE_SPEED + (playerDistance / 55f)).coerceAtMost(MAX_SPEED)
        val targetSpeed = if (boostTimer > 0f) progressionSpeed + BOOST_EXTRA_SPEED else progressionSpeed
        currentSpeed += (targetSpeed - currentSpeed) * min(1f, dt * 5.5f)

        // Advance forward
        val step = currentSpeed * dt
        playerDistance += step
        score += step * (if (multiplierTimer > 0f) 2.5f else 1.5f)

        // Dynamic biome rotation every 450m after initial biome
        val biomeCycle = (playerDistance / 450f).toInt()
        activeBiome = if (biomeCycle == 0) {
            baseBiome
        } else {
            val entries = JungleBiome.entries
            entries[(baseBiome.ordinal + biomeCycle) % entries.size]
        }

        // Horizontal lane spring interpolation + turn lean decay
        val desiredX = targetLane * LANE_WIDTH
        val dx = desiredX - playerX
        playerX += dx * min(1f, dt * 16f)
        turnLean += ((dx * 0.65f).coerceIn(-1f, 1f) - turnLean) * min(1f, dt * 12f)

        // Vertical jump physics
        if (!isGrounded) {
            playerVy += GRAVITY * dt
            playerY += playerVy * dt
            if (playerY <= 0f) {
                playerY = 0f
                playerVy = 0f
                isGrounded = true
                emitBurst(playerX, 0.1f, 0f, 6, 0.72f, 0.64f, 0.45f)
            }
        }

        // Slide timer
        if (slideTimer > 0f) {
            slideTimer = max(0f, slideTimer - dt)
        }

        // Footsteps synced to stride when grounded and not sliding
        if (isGrounded && slideTimer <= 0f) {
            footstepAccum += currentSpeed * dt
            if (footstepAccum >= 3.4f) {
                footstepAccum = 0f
                eventListener?.onFootstep()
            }
        }

        // Power-up timers
        if (magnetTimer > 0f) magnetTimer = max(0f, magnetTimer - dt)
        if (shieldTimer > 0f) shieldTimer = max(0f, shieldTimer - dt)
        if (boostTimer > 0f) {
            boostTimer = max(0f, boostTimer - dt)
            if (rng.nextFloat() < 0.5f) {
                emitBurst(playerX, 0.9f, 0.4f, 1, 1f, 0.65f, 0.15f)
            }
        }
        if (multiplierTimer > 0f) multiplierTimer = max(0f, multiplierTimer - dt)
        if (invulnTimer > 0f) invulnTimer = max(0f, invulnTimer - dt)

        // Beast slowly falls back unless player stumbled recently
        val desiredBeastLag = if (invulnTimer > 0f) 2.2f else 5.0f
        beastLag += (desiredBeastLag - beastLag) * min(1f, dt * 1.4f)
        cameraShake = max(0f, cameraShake - dt * 2.8f)

        recycleWorld(allowHazards = true)
        checkCollisions(dt)
        updateParticles(dt)
    }

    private fun recycleWorld(allowHazards: Boolean) {
        // Remove passed chunks
        val minKeepDist = playerDistance - CHUNK_LENGTH * 2f
        while (activeChunks.isNotEmpty() && activeChunks[0].startDist < minKeepDist) {
            chunkPool.release(activeChunks.removeAt(0))
        }
        while (activeChunks.size < VISIBLE_CHUNKS) {
            spawnNextChunk(allowHazards)
        }

        // Remove passed obstacles & count dodges
        var idx = activeObstacles.size - 1
        while (idx >= 0) {
            val obs = activeObstacles[idx]
            if (!obs.cleared && obs.dist < playerDistance - 1.2f) {
                obs.cleared = true
                obstacleDodgedCount++
            }
            if (obs.dist < playerDistance - 10f) {
                obstaclePool.release(activeObstacles.removeAt(idx))
            }
            idx--
        }

        // Remove passed coins
        idx = activeCoins.size - 1
        while (idx >= 0) {
            if (activeCoins[idx].dist < playerDistance - 6f) {
                coinPool.release(activeCoins.removeAt(idx))
            }
            idx--
        }

        // Remove passed power-ups
        idx = activePowerUps.size - 1
        while (idx >= 0) {
            if (activePowerUps[idx].dist < playerDistance - 6f) {
                powerUpPool.release(activePowerUps.removeAt(idx))
            }
            idx--
        }
    }

    private fun spawnNextChunk(allowHazards: Boolean) {
        val chunk = chunkPool.acquire() ?: return
        chunk.startDist = nextChunkDist
        chunk.biome = activeBiome
        chunk.treeSeed = rng.nextFloat() * 100f

        val chunkIndex = (nextChunkDist / CHUNK_LENGTH).toInt()
        chunk.style = when {
            activeBiome == JungleBiome.CANOPY_BRIDGES -> ChunkStyle.BRIDGE_WOOD
            activeBiome == JungleBiome.WATERFALL_GORGE -> {
                if (chunkIndex % 4 == 2) ChunkStyle.BRIDGE_WOOD else ChunkStyle.WATERFALL_AQUEDUCT
            }
            chunkIndex > 2 && chunkIndex % 6 in 3..4 -> ChunkStyle.BRIDGE_WOOD
            chunkIndex > 3 && chunkIndex % 8 == 6 -> ChunkStyle.WATERFALL_AQUEDUCT
            else -> ChunkStyle.TEMPLE_STONE
        }
        chunk.hasTempleArch = chunk.style == ChunkStyle.TEMPLE_STONE && chunkIndex % 3 == 0
        chunk.hasTorches = chunk.style != ChunkStyle.BRIDGE_WOOD || chunkIndex % 2 == 0
        chunk.hasGap = false

        activeChunks.add(chunk)

        if (allowHazards && nextChunkDist >= nextSpawnDist) {
            spawnWaveOnChunk(chunk)
            val gapBetweenWaves = (18f - (currentSpeed - BASE_SPEED) * 0.14f).coerceIn(12.5f, 18.5f)
            nextSpawnDist = nextChunkDist + gapBetweenWaves
        } else if (nextChunkDist > 8f && nextChunkDist < nextSpawnDist - 4f) {
            // Friendly coin trail between waves
            val lane = rng.nextInt(-1, 2)
            spawnCoinLine(lane, nextChunkDist + 2f, 4, 1.8f)
        }

        nextChunkDist += CHUNK_LENGTH
    }

    private fun spawnWaveOnChunk(chunk: TrackChunk) {
        val baseDist = chunk.startDist + 4.2f
        if (chunk.style == ChunkStyle.BRIDGE_WOOD && rng.nextFloat() < 0.34f) {
            // Bridge gap spanning full width — must jump!
            chunk.hasGap = true
            chunk.gapStartOffset = 4.2f
            val obs = obstaclePool.acquire()
            if (obs != null) {
                obs.lane = 0
                obs.dist = chunk.startDist + chunk.gapStartOffset + 1.5f
                obs.kind = ObstacleKind.BRIDGE_GAP
                obs.cleared = false
                activeObstacles.add(obs)
            }
            val coinLane = rng.nextInt(-1, 2)
            spawnCoinArc(coinLane, chunk.startDist + chunk.gapStartOffset - 0.5f, 5)
            return
        }

        val pattern = rng.nextInt(5)
        when (pattern) {
            0 -> {
                // Single low barrier or fire pillar with jump coin arc
                val lane = rng.nextInt(-1, 2)
                val kind = if (rng.nextBoolean()) ObstacleKind.LOW_BARRIER else ObstacleKind.FIRE_PILLAR
                addObstacle(lane, baseDist, kind)
                spawnCoinArc(lane, baseDist - 2.0f, 5)
                val altLane = if (lane == 0) 1 else 0
                if (rng.nextFloat() < 0.35f) spawnMaybePowerUp(altLane, baseDist + 1.5f)
            }
            1 -> {
                // Two tall/fire obstacles leaving one guaranteed open lane
                val openLane = rng.nextInt(-1, 2)
                for (l in -1..1) {
                    if (l != openLane) {
                        val kind = if (rng.nextFloat() < 0.4f) ObstacleKind.FIRE_PILLAR else ObstacleKind.TALL_IDOL
                        addObstacle(l, baseDist, kind)
                    }
                }
                spawnCoinLine(openLane, baseDist - 2.5f, 5, 1.6f)
            }
            2 -> {
                // High arch across 2 lanes (slide under) + tall idol on 3rd
                val blockedLane = rng.nextInt(-1, 2)
                for (l in -1..1) {
                    if (l == blockedLane) {
                        addObstacle(l, baseDist, ObstacleKind.TALL_IDOL)
                    } else {
                        addObstacle(l, baseDist, ObstacleKind.HIGH_ARCH)
                    }
                }
                val slideCoinLane = if (blockedLane == 0) -1 else 0
                spawnCoinLine(slideCoinLane, baseDist - 2.0f, 4, 1.5f, yHeight = 0.45f)
                if (rng.nextFloat() < 0.3f) spawnMaybePowerUp(slideCoinLane, baseDist + 5.5f)
            }
            3 -> {
                // Slalom staggered obstacles
                val lane1 = rng.nextInt(-1, 2)
                val lane2 = ((lane1 + 2) % 3) - 1
                addObstacle(lane1, baseDist, ObstacleKind.FIRE_PILLAR)
                addObstacle(lane2, baseDist + 6.0f, ObstacleKind.LOW_BARRIER)
                spawnCoinLine(lane2, baseDist - 1.0f, 3, 1.5f)
                spawnCoinArc(lane2, baseDist + 4.2f, 4)
            }
            else -> {
                // Full-width low barrier or high arch!
                val kind = if (rng.nextBoolean()) ObstacleKind.LOW_BARRIER else ObstacleKind.HIGH_ARCH
                for (l in -1..1) {
                    addObstacle(l, baseDist, kind)
                }
                val rewardLane = rng.nextInt(-1, 2)
                if (kind == ObstacleKind.LOW_BARRIER) {
                    spawnCoinArc(rewardLane, baseDist - 2.0f, 5)
                } else {
                    spawnCoinLine(rewardLane, baseDist - 1.5f, 4, 1.5f, yHeight = 0.45f)
                }
                spawnMaybePowerUp(rewardLane, baseDist + 6.5f)
            }
        }
    }

    private fun addObstacle(lane: Int, dist: Float, kind: ObstacleKind) {
        val obs = obstaclePool.acquire() ?: return
        obs.lane = lane
        obs.dist = dist
        obs.kind = kind
        obs.cleared = false
        activeObstacles.add(obs)
    }

    private fun spawnCoinLine(
        lane: Int,
        startDist: Float,
        count: Int,
        spacing: Float,
        yHeight: Float = 0.9f
    ) {
        for (i in 0 until count) {
            val c = coinPool.acquire() ?: return
            c.lane = lane
            c.worldX = lane * LANE_WIDTH
            c.worldY = yHeight
            c.dist = startDist + i * spacing
            c.spinOffset = i * 0.45f
            c.magnetized = false
            activeCoins.add(c)
        }
    }

    private fun spawnCoinArc(lane: Int, startDist: Float, count: Int) {
        for (i in 0 until count) {
            val c = coinPool.acquire() ?: return
            val t = i.toFloat() / max(1, count - 1)
            val arcY = 0.9f + sin(t * Math.PI).toFloat() * 2.1f
            c.lane = lane
            c.worldX = lane * LANE_WIDTH
            c.worldY = arcY
            c.dist = startDist + i * 1.15f
            c.spinOffset = i * 0.4f
            c.magnetized = false
            activeCoins.add(c)
        }
    }

    private fun spawnMaybePowerUp(lane: Int, dist: Float) {
        if (rng.nextFloat() > 0.38f) return
        val p = powerUpPool.acquire() ?: return
        p.lane = lane
        p.dist = dist
        val types = PowerUpType.entries
        p.type = types[rng.nextInt(types.size)]
        activePowerUps.add(p)
    }

    private fun checkCollisions(dt: Float) {
        // 1. Coin pickup & Magnet attraction
        val magnetActive = magnetTimer > 0f
        var i = activeCoins.size - 1
        while (i >= 0) {
            val coin = activeCoins[i]
            val dz = coin.dist - playerDistance
            if (magnetActive && abs(dz) < 12f && abs(coin.worldX - playerX) < 6.5f) {
                coin.magnetized = true
            }
            if (coin.magnetized) {
                coin.worldX += (playerX - coin.worldX) * min(1f, dt * 16f)
                coin.worldY += ((playerY + 1.0f) - coin.worldY) * min(1f, dt * 16f)
                coin.dist += (playerDistance - coin.dist) * min(1f, dt * 18f)
            }

            val hitZ = abs(coin.dist - playerDistance) < 1.15f
            val hitX = abs(coin.worldX - playerX) < 1.05f
            val hitY = abs(coin.worldY - (playerY + 0.9f)) < 1.35f
            if (hitZ && hitX && hitY) {
                val baseGain = if (multiplierTimer > 0f) 2 else 1
                runCoins += baseGain
                score += 25f * baseGain
                emitBurst(coin.worldX, coin.worldY, -(coin.dist - playerDistance), 5, 1f, 0.85f, 0.2f)
                eventListener?.onCoinCollected(multiplierTimer > 0f)
                coinPool.release(activeCoins.removeAt(i))
            }
            i--
        }

        // 2. Power-up pickup
        i = activePowerUps.size - 1
        while (i >= 0) {
            val pu = activePowerUps[i]
            val puX = pu.lane * LANE_WIDTH
            if (abs(pu.dist - playerDistance) < 1.35f && abs(puX - playerX) < 1.2f && playerY < 2.2f) {
                activatePowerUp(pu.type)
                emitBurst(puX, 1.1f, 0f, 12, 0.3f, 0.95f, 0.7f)
                eventListener?.onPowerUpCollected(pu.type)
                powerUpPool.release(activePowerUps.removeAt(i))
            }
            i--
        }

        // 3. Obstacle collision (skipped during Speed Boost or brief post-shield invuln!)
        if (boostTimer > 0f || invulnTimer > 0f) return

        val isSliding = slideTimer > 0f
        for (obs in activeObstacles) {
            val dz = obs.dist - playerDistance
            if (obs.kind == ObstacleKind.BRIDGE_GAP) {
                if (abs(dz) < 1.25f && playerY < 0.20f) {
                    handleHit(obs)
                    return
                }
                continue
            }

            val obsX = obs.lane * LANE_WIDTH
            if (abs(dz) < 0.85f && abs(obsX - playerX) < 0.92f) {
                val hit = when (obs.kind) {
                    ObstacleKind.LOW_BARRIER -> playerY < 0.72f
                    ObstacleKind.FIRE_PILLAR -> playerY < 1.02f
                    ObstacleKind.HIGH_ARCH -> !isSliding && playerY < 2.4f
                    ObstacleKind.TALL_IDOL -> playerY < 2.6f
                    ObstacleKind.BRIDGE_GAP -> false
                }
                if (hit) {
                    handleHit(obs)
                    return
                }
            }
        }
    }

    private fun activatePowerUp(type: PowerUpType) {
        when (type) {
            PowerUpType.MAGNET -> {
                magnetTotal = type.baseDurationSec + (magnetLevel - 1) * 1.8f
                magnetTimer = magnetTotal
            }
            PowerUpType.SHIELD -> {
                shieldTotal = type.baseDurationSec + (shieldLevel - 1) * 2.0f
                shieldTimer = shieldTotal
            }
            PowerUpType.SPEED_BOOST -> {
                boostTotal = type.baseDurationSec + (boostLevel - 1) * 1.0f
                boostTimer = boostTotal
                speedBoostsUsed++
            }
            PowerUpType.COIN_MULTIPLIER -> {
                multiplierTotal = type.baseDurationSec + (multiplierLevel - 1) * 2.0f
                multiplierTimer = multiplierTotal
            }
        }
    }

    private fun handleHit(obs: ObstacleInstance) {
        if (shieldTimer > 0f) {
            shieldTimer = 0f
            invulnTimer = 1.1f
            cameraShake = 0.6f
            shieldSaves++
            obs.dist = playerDistance - 5f // shatter obstacle out of path
            emitBurst(playerX, playerY + 1.0f, 0f, 18, 0.25f, 0.9f, 0.95f)
            eventListener?.onShieldAbsorbed()
        } else {
            isRunning = false
            isGameOver = true
            collisionAnimTimer = 0f
            cameraShake = 1.0f
            emitBurst(playerX, playerY + 0.9f, 0f, 22, 1f, 0.45f, 0.15f)
            eventListener?.onCollisionGameOver()
        }
    }

    private fun emitBurst(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        val scaled = (count * particleScale).toInt().coerceAtLeast(1)
        repeat(scaled) {
            val p = particlePool.acquire() ?: return
            p.x = x
            p.y = y
            p.z = z
            p.vx = (rng.nextFloat() - 0.5f) * 6.5f
            p.vy = rng.nextFloat() * 5.2f + 1.2f
            p.vz = (rng.nextFloat() - 0.5f) * 5.5f
            p.maxLife = 0.35f + rng.nextFloat() * 0.35f
            p.life = p.maxLife
            p.r = r
            p.g = g
            p.b = b
            p.size = 0.10f + rng.nextFloat() * 0.10f
            activeParticles.add(p)
        }
    }

    private fun updateParticles(dt: Float) {
        var i = activeParticles.size - 1
        while (i >= 0) {
            val p = activeParticles[i]
            p.life -= dt
            if (p.life <= 0f) {
                particlePool.release(activeParticles.removeAt(i))
            } else {
                p.vy -= 14f * dt
                p.x += p.vx * dt
                p.y = max(0.05f, p.y + p.vy * dt)
                p.z += p.vz * dt
            }
            i--
        }
    }

    fun snapshotHud(): HudSnapshot {
        return HudSnapshot(
            score = score.toInt(),
            distanceMeters = playerDistance.toInt(),
            runCoins = (runCoins * selectedCharacter.coinBonusMultiplier).toInt(),
            speedKmh = (currentSpeed * 3.2f).toInt(),
            activeBiome = activeBiome,
            powerUps = ActivePowerUpsHud(
                magnetRemaining = magnetTimer,
                magnetTotal = magnetTotal,
                shieldRemaining = shieldTimer,
                shieldTotal = shieldTotal,
                boostRemaining = boostTimer,
                boostTotal = boostTotal,
                multiplierRemaining = multiplierTimer,
                multiplierTotal = multiplierTotal
            ),
            showSwipeHint = playerDistance < 65f,
            stumbledWarning = invulnTimer > 0f
        )
    }

    fun computeFinalCoinsEarned(): Int {
        return (runCoins * selectedCharacter.coinBonusMultiplier).toInt()
    }
}
