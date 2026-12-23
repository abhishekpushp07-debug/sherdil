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
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.thread
import kotlin.concurrent.withLock

/** What a fresh start finds on the disk. Finding never changes a file. */
sealed interface Found {
    data object Nothing : Found

    /** The world still has the fingers that were on the screen. The README of this module says what to do before the first tick. */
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
        when (val latest = look(LATEST)) {
            is Reading.Opened -> Found.Game(latest.header, latest.world, Generation.LATEST)
            is Reading.TooNew -> Found.TooNew
            else -> when (val previous = look(PREVIOUS)) {
                is Reading.Opened -> Found.Game(previous.header, previous.world, Generation.PREVIOUS)
                is Reading.TooNew -> Found.TooNew
                else -> if (latest == null && previous == null) Found.Nothing else Found.Unusable
            }
        }
    } catch (problem: IOException) {
        Found.CouldNotRead(problem.toString())
    }

    /** At every moment the old save or the new one is whole on the disk, under a name that open() looks at. */
    fun save(capture: Capture): Saved = try {
        val latest = look(LATEST)
        val previous = look(PREVIOUS)
        if (latest is Reading.TooNew || previous is Reading.TooNew) Saved.BlockedByNewer
        else {
            files.writeWaiting(LATEST, records.write(capture))
            val written = look(waiting(LATEST))
            if (written !is Reading.Opened) throw IOException("The new save cannot be read again: $written")
            if (latest != null) makeRoom(latest, previous)
            files.rename(waiting(LATEST), LATEST)
            Saved.Done
        }
    } catch (problem: Throwable) {
        // Also what a codec throws. A save that fails must not end the game.
        Saved.Failed(Notice.SAVE_FAILED, problem.toString())
    }

    /** Moves the latest save out of the way. A file that cannot be opened is never written over, and a whole one is never lost to it. */
    private fun makeRoom(latest: Reading, previous: Reading?) {
        if (latest !is Reading.Opened && previous != null) return files.setAside(LATEST)
        if (previous != null && previous !is Reading.Opened) files.setAside(PREVIOUS)
        files.rename(LATEST, PREVIOUS)
    }

    /** Null when there is no such file. It throws when the disk or the host does not answer, because that says nothing about the save. */
    private fun look(name: String): Reading? {
        val size = files.size(name) ?: return null
        if (size > Records.MAX_BYTES) return Reading.Damaged("$name is too large to be ours")
        return records.read(files.read(name)).also { if (it is Reading.CouldNotLook) throw IOException(it.reason) }
    }

    /** The player chose to begin again. The saves that were in the way are moved aside and kept. */
    fun startFresh(): Unit = TODO("N034.25")

    private companion object {
        const val LATEST = "checkpoint.save"
        const val PREVIOUS = "checkpoint.previous"
    }
}

/**
 * The player's profile, in two files with the same content. One sound file is enough to go on.
 * Every function throws IOException when the disk does not answer or did not keep what was written.
 * Use one store for a folder. The README of this module says what the host must do, above all to pay whatever a call returns.
 */
class ProfileStore(private val files: Files) {
    /** A new profile when there is none that this game can read. */
    fun open(): Profile {
        var problem: IOException? = null
        val found = NAMES.map { name ->
            try {
                read(name)
            } catch (broken: IOException) {
                problem = broken
                null
            }
        }
        // Without a sound file, a file that does not answer may still hold everything.
        return if (found.all { it == null }) problem?.let { throw it } ?: Profile() else together(found)
    }

    /** Saves the player's preferences. Attempts and results are counted only by the two functions below. Answers with the results to pay now. */
    @Synchronized
    fun save(profile: Profile): Set<Claim> = update { it.copy(language = profile.language) }

    /** Call it once, before the first tick of a new attempt, and never on a resume. Answers with the results to pay now. */
    @Synchronized
    fun begin(attempt: Long): Set<Claim> = update { it.copy(attempts = it.attempts + attempt) }

    /**
     * Records a result and answers with the results to pay now. An attempt that this profile does not know gets nothing,
     * because nobody can tell what it was paid. The README names the two rare cases in which a result is never paid.
     */
    @Synchronized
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

/**
 * Writes on one thread of its own, in the order of the offers. A newer capture replaces one that still waits, and an older
 * one never lands after it. While it runs, nobody else may use the store, so close it before a save is opened.
 */
class SaveWorker(private val store: CheckpointStore, private val onSaved: (Capture, Saved) -> Unit) {
    private val lock = ReentrantLock()
    private val changed = lock.newCondition()
    private var waiting: Capture? = null
    private var closed = false

    private val writer = thread(name = "checkpoint writer", isDaemon = true) {
        while (true) {
            val capture = next() ?: break
            onSaved(capture, store.save(capture))
        }
    }

    /** Returns at once. The answer comes to onSaved on the worker's thread, and not at all for a capture that was replaced. */
    fun offer(capture: Capture) = lock.withLock {
        check(!closed) { "The worker is closed" }
        waiting = capture
        changed.signal()
    }

    /** Finishes the capture that waits, then stops. This may take as long as a slow disk does. Do not call it from onSaved. */
    fun close() {
        lock.withLock {
            closed = true
            changed.signal()
        }
        writer.join()
    }

    /** The next capture to write, or null once it is closed and nothing waits. */
    private fun next(): Capture? = lock.withLock {
        while (waiting == null && !closed) changed.await()
        waiting.also { waiting = null }
    }
}
