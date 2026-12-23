package app.sherdil.checkpoint

import app.sherdil.save.Claim
import app.sherdil.save.Language
import app.sherdil.save.Profile
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

/** Proved only on a disk made for the test, which forgets as much as a real one may. No phone has shown it yet. */
class PowerCutTest {
    private val claim = Claim(attempt = 5, "plant")

    @Test
    fun `Power · a result that was paid just before the power failed is not paid again`() {
        val disk = ForgetfulFiles()
        ProfileStore(disk).begin(attempt = 5)
        assertEquals(setOf(claim), ProfileStore(disk).claim(claim))
        for (left in disk.leftovers()) assertEquals(emptySet(), ProfileStore(left).claim(claim))
    }

    @Test
    fun `Power · a save that was reported as done is still the newest after the power failed`() {
        val disk = ForgetfulFiles()
        for (rounds in listOf(11, 12)) {
            assertEquals(Saved.Done, CheckpointStore(disk, RECORDS).save(capture(rounds)))
            for (left in disk.leftovers()) assertEquals(rounds, CheckpointStore(left, RECORDS).open().rounds)
        }
    }

    @Test
    fun `Power · whenever it fails, in one run and in the next, the last finished save opens or the one after it`() {
        val captures = listOf(1L to 1, 1L to 2, 1L to 3, 2L to 1, 2L to 2).map { (attempt, step) -> capture(rounds = (attempt * 10 + step).toInt(), attempt, step) }
        var before = emptyMap<String, ByteArray>()
        for ((index, capture) in captures.withIndex()) {
            val good = captures.subList(maxOf(index - 1, 0), index + 1).map { (it.attempt * 10 + it.step).toInt() }
            val steps = FaultyFiles(MemoryFiles(before.toSortedMap()), at = Int.MAX_VALUE, Fault.DIES).also { CheckpointStore(it, RECORDS).save(capture) }.steps
            for (at in (0 until steps).filter { it < 20 || it > steps - 20 || it % 97 == 0 }) {
                val disk = ForgetfulFiles(before)
                CheckpointStore(FaultyFiles(disk, at, Fault.DIES), RECORDS).save(capture)
                for (left in disk.leftovers()) {
                    val found = CheckpointStore(left, RECORDS).open()
                    // Before the first save there is nothing to lose.
                    if (index > 0) assertContains(good, found.rounds, "The power failed at step $at of $steps of save $index")
                }
            }
            before = ForgetfulFiles(before).also { CheckpointStore(it, RECORDS).save(capture) }.leftovers().single().content
        }
    }

    @Test
    fun `Power · whenever it fails while the profile is saved, the old one or the new one opens`() {
        val profile = ForgetfulFiles().also { ProfileStore(it).chooseLanguage(Language.HINDI) }.leftovers().single().content
        for (at in 0..300) {
            val disk = ForgetfulFiles(profile)
            runCatching { ProfileStore(FaultyFiles(disk, at, Fault.DIES)).chooseLanguage(Language.ENGLISH) }
            for (left in disk.leftovers()) assertContains(listOf(Language.HINDI, Language.ENGLISH), ProfileStore(left).open().language)
        }
    }
}
