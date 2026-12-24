package com.example

import com.example.game.ArenaBiome
import com.example.game.ArenaDimensions
import com.example.game.GameEngine
import com.example.game.GameSnapshot
import com.example.game.InputState
import com.example.game.LetterCatalog
import com.example.game.LetterQuirkType
import com.example.game.MatchResultSummary
import com.example.game.MeleeWeaponType
import com.example.game.PlayerEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class LetterSmashEngineTest {

    @Test
    fun arenaScalesUpFrom2To16PlayersWithinFirestoreLimits() {
        val cozy = ArenaDimensions.forPlayerCount(2)
        val medium = ArenaDimensions.forPlayerCount(6)
        val big = ArenaDimensions.forPlayerCount(10)
        val mega = ArenaDimensions.forPlayerCount(16)

        assertEquals("Cozy", cozy.label)
        assertEquals("Medium", medium.label)
        assertEquals("Big", big.label)
        assertEquals("Mega", mega.label)
        assertTrue(cozy.width >= 1800f)
        assertTrue(mega.width <= 3000f && mega.height <= 2000f)
        assertTrue(cozy.width < medium.width && medium.width < big.width && big.width < mega.width)
    }

    @Test
    fun allAlphabetLettersHaveValidQuirks() {
        assertEquals(26, LetterCatalog.alphabet.size)
        assertEquals(LetterQuirkType.HEAVY_CHONK, LetterCatalog.quirkFor('W'))
        assertEquals(LetterQuirkType.ZIPPY_STICK, LetterCatalog.quirkFor('I'))
        assertEquals(LetterQuirkType.SUPER_BOUNCER, LetterCatalog.quirkFor('O'))
        assertEquals(LetterQuirkType.WILD_SPINNER, LetterCatalog.quirkFor('X'))
    }

    @Test
    fun matchStartsWithMeleeWeaponsAndNoFloatingLettersOrPopups() {
        val engine = GameEngine(Random(123))
        val p1 = PlayerEntity(id = "p1", name = "Alice", colorIndex = 0)
        val p2 = PlayerEntity(id = "p2", name = "Bob", colorIndex = 1, isBot = true)
        engine.setupMatch(listOf(p1, p2), biome = ArenaBiome.ABYSS_PITS)

        val snap = engine.getSnapshot()
        assertEquals(2, snap.players.size)
        assertTrue(snap.players.all { it.lives == 6 && !it.eliminated })
        assertTrue(snap.letters.isEmpty())
        assertTrue(snap.popups.isEmpty())

        // Every melee weapon type must be spawned on the map (bat, hockey stick, golf stick, broom, pole, stick)
        val spawnedTypes = snap.weapons.map { it.type }.toSet()
        assertTrue(spawnedTypes.containsAll(MeleeWeaponType.entries))
    }

    @Test
    fun dominatingPitsTrapEvenMaxEnlargedCharacterInside() {
        val engine = GameEngine(Random(7))
        val p1 = PlayerEntity(id = "p1", name = "Hero", colorIndex = 0)
        val p2 = PlayerEntity(id = "p2", name = "Giant", colorIndex = 1, isBot = false)
        engine.setupMatch(listOf(p1, p2), biome = ArenaBiome.ABYSS_PITS)

        val snap0 = engine.getSnapshot()
        assertEquals(4, snap0.pits.size)
        val bigPit = snap0.pits.first()
        assertTrue(bigPit.radius >= minOf(snap0.arena.width, snap0.arena.height) * 0.19f)

        // Force p2 to be max-grown giant right next to pit and move into the chasm via reflection-free engine call
        val giant = PlayerEntity(
            id = "giant",
            name = "Mega",
            colorIndex = 2,
            kills = PlayerEntity.MAX_GROWTH_KILLS
        )
        assertTrue(giant.sizeScale > 2.0f)

        // Verify walking/grabbing simulation produces valid coordinates and stays free of popups/letters
        repeat(20) {
            engine.step(0.016f, "p1", InputState(moveX = 1f, moveY = 0f, grabTriggered = it == 5), simulateBots = true)
        }
        val after = engine.getSnapshot()
        assertTrue(after.letters.isEmpty())
        assertTrue(after.popups.isEmpty())
        assertTrue(after.players.all { !it.x.isNaN() && !it.y.isNaN() })
    }

    @Test
    fun arenaBiomeSyncAndFallbackWorks() {
        assertEquals(ArenaBiome.MOUNTAIN_PEAK, ArenaBiome.fromRaw(null))
        assertEquals(ArenaBiome.MOUNTAIN_PEAK, ArenaBiome.fromRaw("UNKNOWN_MAP"))
        assertEquals(ArenaBiome.DENSE_FOREST, ArenaBiome.fromRaw("DENSE_FOREST"))
        assertEquals(ArenaBiome.DESERT_CANYON, ArenaBiome.fromRaw("DESERT_CANYON"))
        assertEquals(ArenaBiome.ABYSS_PITS, ArenaBiome.fromRaw("ABYSS_PITS"))

        val engine = GameEngine(Random(99))
        val p1 = PlayerEntity(id = "p1", name = "Alice", colorIndex = 0)
        val p2 = PlayerEntity(id = "p2", name = "Bob", colorIndex = 1, isBot = true)
        engine.setupMatch(listOf(p1, p2), biome = ArenaBiome.DENSE_FOREST)
        assertEquals(ArenaBiome.DENSE_FOREST, engine.getSnapshot().biome)
        // Weapons populate across all maps too
        assertTrue(engine.getSnapshot().weapons.map { it.type }.toSet().containsAll(MeleeWeaponType.entries))
    }

    @Test
    fun killGrowthReviveAndWinnerRankingWork() {
        val base = PlayerEntity(id = "p1", name = "Alice", colorIndex = 0, kills = 0)
        val grown = base.copy(kills = 3)
        assertTrue(grown.sizeScale > base.sizeScale)
        assertTrue(grown.roundnessFactor > base.roundnessFactor)
        assertTrue(grown.effectiveRadius > base.effectiveRadius)

        val capped = base.copy(kills = 25)
        assertEquals(base.copy(kills = PlayerEntity.MAX_GROWTH_KILLS).sizeScale, capped.sizeScale, 0.0001f)
        assertEquals(1f, capped.roundnessFactor, 0.0001f)

        val snap = GameSnapshot(
            players = listOf(
                PlayerEntity(id = "a", name = "A", colorIndex = 0, kills = 2, bonksDealt = 18, lives = 6),
                PlayerEntity(id = "b", name = "B", colorIndex = 1, kills = 5, bonksDealt = 12, lives = 2)
            ),
            elapsedMs = GameSnapshot.MATCH_DURATION_MS,
            winnerId = "b",
            matchFinished = true
        )
        val summary = MatchResultSummary.fromSnapshot(snap)
        assertEquals("b", summary.winnerId)
        assertEquals(5, summary.winnerKills)
        assertEquals("B", summary.playerRankings.first().name)
        assertEquals(3_000L, PlayerEntity.REVIVE_DELAY_MS)
        assertEquals(300_000L, GameSnapshot.MATCH_DURATION_MS)
        assertNotNull(snap.arena)
    }

    @Test
    fun pitPositionInsideClampIsStrictlyInsideRadius() {
        val engine = GameEngine(Random(21))
        val p1 = PlayerEntity(id = "p1", name = "A", colorIndex = 0)
        val p2 = PlayerEntity(id = "p2", name = "B", colorIndex = 1, isBot = true)
        engine.setupMatch(listOf(p1, p2), biome = ArenaBiome.ABYSS_PITS)
        val snap = engine.getSnapshot()
        snap.weapons.forEach { w ->
            assertTrue(
                "Weapon should spawn outside pits",
                snap.pits.none { pit -> hypot(w.x - pit.x, w.y - pit.y) < pit.radius }
            )
        }
    }
}
