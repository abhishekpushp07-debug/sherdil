package app.sherdil.checkpoint

import app.sherdil.rules.World
import app.sherdil.save.Capture
import app.sherdil.save.Claim
import app.sherdil.save.Header
import app.sherdil.save.Language
import app.sherdil.save.Profile
import app.sherdil.save.Reading
import app.sherdil.save.Records
import java.io.IOException

/** What a fresh start finds on the disk. Finding never changes a file. */
sealed interface Found {
    data object Nothing : Found
    data class Game(val header: Header, val world: World, val from: Generation) : Found

    /** A save belongs to a newer game. */
    data object TooNew : Found

    /** There are saves and none can be played. The player chooses what to do. */
    data object Unusable : Found

    /** The disk did not answer, which says nothing about the save. Trying again may help. */
    data class CouldNotRead(val reason: String) : Found
}

/** PREVIOUS stands in for a latest save that is damaged or missing. ANOTHER_RUN does too, but from an earlier attempt or scenario. */
enum class Generation { LATEST, PREVIOUS, ANOTHER_RUN }

/** After anything but Done, the saves that were there before are still whole. */
sealed interface Saved {
    data object Done : Saved

    /** A save from a newer game is in the way, and only the player may move it aside. */
    data object BlockedByNewer : Saved
    data class Failed(val notice: Notice, val reason: String) : Saved
}

/** Short messages for the player. */
enum class Notice {
    STORAGE_FULL, SAVE_FAILED, SAVE_TOO_NEW, SAVES_UNUSABLE;

    fun text(language: Language): String = TODO("N034.26")
}

/** The latest and the previous checkpoint in one folder. Only one thread may use it at a time. */
class CheckpointStore(private val files: Files, private val records: Records) {
    fun open(): Found = try {
        if (files.size(LATEST) == null) Found.Nothing
        else when (val reading = records.read(files.read(LATEST))) {
            is Reading.Opened -> Found.Game(reading.header, reading.world, Generation.LATEST)
            is Reading.TooNew -> Found.TooNew
            else -> Found.Unusable
        }
    } catch (problem: IOException) {
        Found.CouldNotRead(problem.toString())
    }

    fun save(capture: Capture): Saved {
        // The previous generation, the read-back and every failure come with N034.22 to N034.26.
        files.replace(LATEST, records.write(capture))
        return Saved.Done
    }

    /** The player chose to begin again. The saves that were in the way are moved aside and kept. */
    fun startFresh(): Unit = TODO("N034.25")

    private companion object {
        const val LATEST = "checkpoint.save"
    }
}

/**
 * The player's profile, in two files with the same content, so that losing one loses nothing.
 * Every function throws IOException when the disk does not answer or did not keep what was written.
 */
class ProfileStore(private val files: Files) {
    /** A new profile when there is none that this game can read. */
    fun open(): Profile = together(NAMES.map(::read))

    /** Saves the player's preferences. Attempts and results are counted only by the two functions below. */
    fun save(profile: Profile): Set<Claim> = update { it.copy(language = profile.language) }

    /** The host calls this before the first tick of a new attempt. Without it the attempt is never paid. */
    fun begin(attempt: Long): Set<Claim> = update { it.copy(attempts = it.attempts + attempt) }

    /** Records a result. Nobody can tell what an attempt that this profile does not know was paid, so it gets nothing. */
    fun claim(claim: Claim): Set<Claim> {
        // With two sound files, a failure between them shows later that the result was not paid.
        if (NAMES.any { read(it) == null }) update { it }
        return update { if (claim.attempt in it.attempts) it.copy(claimed = it.claimed + claim) else it }
    }

    /**
     * Answers with the results to pay now, because only now both files have them.
     * One that a broken save left in a single file is among them, whichever function completes it.
     */
    private fun update(change: (Profile) -> Profile): Set<Claim> {
        val found = NAMES.map(::read)
        val before = together(found)
        val after = change(before)
        for (name in NAMES) write(name, after)
        // If a file was lost, it may have held a result that was paid. Not paying is safer than paying twice.
        val waiting = if (null in found) emptySet() else before.claimed.filterTo(HashSet()) { claim -> found.any { claim !in it!!.claimed } }
        return waiting + (after.claimed - before.claimed)
    }

    /** The first file is written first, so it is the newer one whenever they differ. */
    private fun together(found: List<Profile?>): Profile = found.filterNotNull().let { sound ->
        Profile(
            sound.firstOrNull()?.language ?: Profile().language,
            sound.flatMapTo(LinkedHashSet()) { it.claimed }, sound.flatMapTo(LinkedHashSet()) { it.attempts },
        )
    }

    /** A profile that this game cannot read is kept aside, because a newer game may still want it. */
    private fun write(name: String, profile: Profile) {
        if (files.size(name) != null && read(name) == null) files.setAside(name)
        files.replace(name, profile.write())
        if (read(name) != profile) throw IOException("$name did not keep what was written")
    }

    private fun read(name: String): Profile? {
        val size = files.size(name)
        return if (size == null || size > Records.MAX_BYTES) null else Profile.read(files.read(name))
    }

    private companion object {
        val NAMES = listOf("profile.save", "profile.copy")
    }
}

/** Writes on one thread of its own. A newer capture replaces one that still waits, and an older one never lands after it. */
class SaveWorker(private val store: CheckpointStore, private val onSaved: (Capture, Saved) -> Unit) {
    /** Returns at once. */
    fun offer(capture: Capture): Unit = TODO("N034.23")

    /** Finishes the capture that waits, then stops. */
    fun close(): Unit = TODO("N034.23")
}
