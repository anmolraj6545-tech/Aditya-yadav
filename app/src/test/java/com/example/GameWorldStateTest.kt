package com.example

import com.example.engine.GameWorldState
import com.example.engine.ObstacleInstance
import com.example.engine.ObstacleKind
import com.example.model.ExplorerCharacter
import com.example.model.JungleBiome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameWorldStateTest {

    @Test
    fun swipeLaneChangesAndClampsWithinThreeLanes() {
        val world = GameWorldState()
        world.startNewRun(ExplorerCharacter.KAELEN, JungleBiome.EMERALD_RUINS, 1, 1, 1, 1)

        assertEquals(0, world.targetLane)
        world.swipeLeft()
        assertEquals(-1, world.targetLane)
        world.swipeLeft()
        assertEquals(-1, world.targetLane)

        world.swipeRight()
        assertEquals(0, world.targetLane)
        world.swipeRight()
        assertEquals(1, world.targetLane)
        world.swipeRight()
        assertEquals(1, world.targetLane)
    }

    @Test
    fun jumpAndSlidePhysicsWorkAndFastFallTriggers() {
        val world = GameWorldState()
        world.startNewRun(ExplorerCharacter.KAELEN, JungleBiome.EMERALD_RUINS, 1, 1, 1, 1)

        world.swipeUp()
        assertFalse(world.isGrounded)
        world.update(0.1f)
        assertTrue(world.playerY > 0.5f)

        // Fast-fall cancel into slide
        world.swipeDown()
        assertTrue(world.slideTimer > 0f)
        repeat(20) { world.update(0.03f) }
        assertTrue(world.isGrounded)
        assertEquals(0f, world.playerY, 0.001f)
    }

    @Test
    fun speedIncreasesOverDistanceAndThorneStartsWithShield() {
        val world = GameWorldState()
        world.startNewRun(ExplorerCharacter.THORNE, JungleBiome.CANOPY_BRIDGES, 1, 1, 1, 1)

        assertTrue(world.shieldTimer > 0f)
        val initialSpeed = world.currentSpeed

        // Clear obstacles while simulating forward distance
        repeat(80) {
            world.activeObstacles.clear()
            world.update(0.05f)
        }
        assertTrue(world.currentSpeed > initialSpeed)
        assertTrue(world.playerDistance > 50f)
    }

    @Test
    fun shieldAbsorbsObstacleCollisionSafely() {
        val world = GameWorldState()
        world.startNewRun(ExplorerCharacter.THORNE, JungleBiome.EMERALD_RUINS, 1, 1, 1, 1)
        world.activeObstacles.clear()
        val obs = ObstacleInstance().apply {
            lane = 0
            dist = world.playerDistance + 0.2f
            kind = ObstacleKind.TALL_IDOL
        }
        world.activeObstacles.add(obs)

        world.update(0.02f)

        assertFalse(world.isGameOver)
        assertTrue(world.isRunning)
        assertEquals(0f, world.shieldTimer, 0.001f)
        assertEquals(1, world.shieldSaves)
    }
}
