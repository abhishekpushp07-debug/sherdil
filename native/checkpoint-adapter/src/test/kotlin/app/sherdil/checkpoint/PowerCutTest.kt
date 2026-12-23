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
    fun `Power · whenever it fails during a save, the old save or the new one opens, and the profile too`() {
        val saves = ForgetfulFiles().also { for (rounds in listOf(10, 11)) CheckpointStore(it, RECORDS).save(capture(rounds)) }.leftovers().single().content
        val profile = ForgetfulFiles().also { ProfileStore(it).save(Profile(Language.HINDI)) }.leftovers().single().content
        val next = capture(rounds = 12)
        val steps = FaultyFiles(MemoryFiles(saves.toSortedMap()), at = Int.MAX_VALUE, Fault.DIES).also { CheckpointStore(it, RECORDS).save(next) }.steps
        for (at in 0..steps) {
            val disk = ForgetfulFiles(saves)
            CheckpointStore(FaultyFiles(disk, at, Fault.DIES), RECORDS).save(next)
            for (left in disk.leftovers()) assertContains(listOf(11, 12), CheckpointStore(left, RECORDS).open().rounds, "The power failed at step $at of $steps")
        }
        for (at in 0..300) {
            val disk = ForgetfulFiles(profile)
            runCatching { ProfileStore(FaultyFiles(disk, at, Fault.DIES)).save(Profile(Language.ENGLISH)) }
            for (left in disk.leftovers()) assertContains(listOf(Language.HINDI, Language.ENGLISH), ProfileStore(left).open().language)
        }
    }
}
