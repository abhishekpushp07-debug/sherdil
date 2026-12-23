package app.sherdil.checkpoint

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Part
import app.sherdil.rules.World
import app.sherdil.save.Best
import app.sherdil.save.Capture
import app.sherdil.save.Claim
import app.sherdil.save.Header
import app.sherdil.save.Language
import app.sherdil.save.MOST_IZZAT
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
    data class Game(
        val header: Header, val world: World, val from: Generation, val sitting: Part? = null,
        /** The run of a newer save whose mission has been changed since. Show Notice.MISSION_CHANGED before you offer this one. */
        val changed: Header? = null,
    ) : Found

    /** A save belongs to a newer game. */
    data object TooNew : Found

    /**
     * There are saves and none can be played. The player chooses what to do. When the newest one is whole and only its mission
     * has been changed since, changed says which run it was, so the host can offer to begin that mission again.
     */
    data class Unusable(val changed: Header? = null) : Found {
        val notice get() = if (changed == null) Notice.SAVES_UNUSABLE else Notice.MISSION_CHANGED
    }

    /** The disk or the host did not answer, which says nothing about the save. Trying again may help. silent names the files that the disk did not give. */
    data class CouldNotRead(val reason: String, val silent: Set<String> = emptySet()) : Found
}

/** PREVIOUS stands in for a latest save that is damaged or missing. ANOTHER_RUN does too, but it comes from an earlier attempt or another map, so ask the player. */
enum class Generation { LATEST, PREVIOUS, ANOTHER_RUN }

/** After anything but Done, the newest save from before is still whole. */
sealed interface Saved {
    data object Done : Saved

    /** A save from a newer game is in the way, and only the player may move it aside. */
    data object BlockedByNewer : Saved {
        val notice get() = Notice.BLOCKED_BY_NEWER
    }

    /** While the files in silent do not answer, no save succeeds. When that lasts, the player may choose to have them moved aside. */
    data class Failed(val notice: Notice, val reason: String, val silent: Set<String> = emptySet()) : Saved
}

/** Short messages for the player. */
enum class Notice(private val hinglish: String, private val hindi: String, private val english: String) {
    STORAGE_FULL(
        "Phone ki storage bhar gayi hai. Abhi save nahi hua. Thodi jagah khaali karein.",
        "फ़ोन की स्टोरेज भर गई है। अभी सेव नहीं हुआ। थोड़ी जगह खाली करें।",
        "Your phone's storage is full. Nothing was saved just now. Please free some space.",
    ),
    SAVE_FAILED(
        "Abhi save nahi ho paya. Jo pehle save hua tha, woh surakshit hai.",
        "अभी सेव नहीं हो पाया। जो पहले सेव हुआ था, वह सुरक्षित है।",
        "This could not be saved just now. What was saved before is safe.",
    ),
    BLOCKED_BY_NEWER(
        "Phone par naye version ka save hai, isliye save nahi hua. Game update karein ya woh save alag rakhwayein.",
        "फ़ोन पर नए वर्ज़न का सेव है, इसलिए सेव नहीं हुआ। गेम अपडेट करें या वह सेव अलग रखवाएँ।",
        "A save from a newer version is on this phone, so nothing is saved. Update, or have that save put aside.",
    ),
    SAVE_TOO_NEW(
        "Yeh save game ke naye version ka hai. Game update karein, ya ise alag rakhkar aage badhein.",
        "यह सेव गेम के नए वर्ज़न का है। गेम अपडेट करें, या इसे अलग रखकर आगे बढ़ें।",
        "This save is from a newer version. Update the game, or put this save aside and go on.",
    ),
    SAVES_UNUSABLE(
        "Purana save khul nahi paya. Aap nayi shuruaat kar sakte hain. Purani files rakhi rahengi.",
        "पुराना सेव खुल नहीं पाया। आप नई शुरुआत कर सकते हैं। पुरानी फ़ाइलें रखी रहेंगी।",
        "Your save could not be opened. You can begin again. The old files will be kept.",
    ),
    MISSION_CHANGED(
        "Game update mein yeh mission badal gaya hai. Ise shuru se khelein. Purana save rakha rahega.",
        "गेम अपडेट में यह मिशन बदल गया है। इसे शुरू से खेलें। पुराना सेव रखा रहेगा।",
        "An update has changed this mission. Please play it from the start. The old save will be kept.",
    );

    fun text(language: Language): String = when (language) {
        Language.HINGLISH -> hinglish
        Language.HINDI -> hindi
        Language.ENGLISH -> english
    }
}

/** What to tell the player when saving failed. Java has no type of its own for a full disk, so only the system's words tell. */
fun noticeOf(problem: Throwable): Notice {
    val full = generateSequence(problem) { it.cause }.take(DEEPEST_CAUSE).any { cause -> FULL.any { it in cause.message.orEmpty() } }
    return if (full) Notice.STORAGE_FULL else Notice.SAVE_FAILED
}

/** Exceptions may name each other as their causes for ever. */
private const val DEEPEST_CAUSE = 10
private val FULL = listOf("ENOSPC", "No space left on device", "EDQUOT", "Disk quota exceeded")

/**
 * The latest checkpoint, the one before it in the same run, and the last one of an earlier run, in one folder.
 * A run is one attempt on one map. Use one store for a folder. A call waits until the one before it is done, because in the
 * middle of a save the newest one has no place.
 */
class CheckpointStore(private val files: Files, private val records: Records) {
    /** What a player who starts on this level can go on with. Sherdil has no checkpoints, so it is not offered one of another level. */
    fun offer(difficulty: Difficulty): Found = if (difficulty == Difficulty.SHERDIL) Found.Nothing else open()

    /** The newest save that is whole. */
    @Synchronized
    fun open(): Found {
        val silent = LinkedHashMap<String, IOException>()
        var first: Reading? = null
        for ((name, generation) in GENERATIONS) {
            val reading = try {
                look(name)
            } catch (problem: IOException) {
                silent[name] = problem
                continue
            }
            when {
                // The silent one may be newer, so nothing older is offered in its place.
                silent.isNotEmpty() -> {}
                reading is Reading.Opened -> return Found.Game(reading.header, reading.world, generation, reading.sitting, (first as? Reading.MapChanged)?.header)
                reading is Reading.TooNew -> return Found.TooNew
                reading is Reading.CouldNotLook -> return Found.CouldNotRead(reading.reason)
                first == null -> first = reading
            }
        }
        silent.values.firstOrNull()?.let { return Found.CouldNotRead(it.toString(), silent.keys) }
        return if (first == null) Found.Nothing else Found.Unusable((first as? Reading.MapChanged)?.header)
    }

    /** At every moment the old save or the new one is whole on the disk, under a name that open() looks at. */
    @Synchronized
    fun save(capture: Capture): Saved = try {
        val (there, silent) = lookAtAll()
        if (there.values.any { it is Reading.TooNew }) Saved.BlockedByNewer
        else if (silent.isNotEmpty()) unanswered(silent)
        else {
            files.writeWaiting(LATEST, records.write(capture))
            val written = look(waiting(LATEST))
            if (written !is Reading.Opened) throw IOException("The new save cannot be read again: $written")
            makeRoom(there, written.header)
            files.move(waiting(LATEST), LATEST)
            Saved.Done
        }
    } catch (problem: Throwable) {
        // Also what a codec throws. A save that fails must not end the game.
        Saved.Failed(noticeOf(problem), problem.toString())
    }

    /** Moves the older saves one place back. After each move a whole save, or a file that says one was there, is still in some place. */
    private fun makeRoom(there: MutableMap<String, Reading>, new: Header) {
        fun Reading.isOther() = this is Reading.Opened && (header.attempt != new.attempt || header.scenario != new.scenario)
        fun move(from: String, to: String) {
            // Only a whole save may be written over. A newer game or the player may still want the others.
            if (there[to].let { it != null && it !is Reading.Opened }) files.setAside(to)
            files.move(from, to)
            there[to] = there.remove(from)!!
        }
        if (there[PREVIOUS]?.isOther() == true) move(PREVIOUS, EARLIER)
        val latest = there[LATEST] ?: return
        when {
            latest.isOther() -> move(LATEST, EARLIER)
            latest !is Reading.Opened && PREVIOUS in there -> files.setAside(LATEST)
            else -> move(LATEST, PREVIOUS)
        }
    }

    /** What is there, and what the disk said about the files that it did not give. It throws when the host does not answer. */
    private fun lookAtAll(): Pair<MutableMap<String, Reading>, Map<String, IOException>> {
        val there = LinkedHashMap<String, Reading>()
        val silent = LinkedHashMap<String, IOException>()
        for (name in GENERATIONS.keys) {
            val reading = try {
                look(name)
            } catch (problem: IOException) {
                silent[name] = problem
                continue
            }
            if (reading is Reading.CouldNotLook) throw IOException(reading.reason)
            if (reading != null) there[name] = reading
        }
        return there to silent
    }

    /** Null when there is no such file. */
    private fun look(name: String): Reading? {
        val size = files.size(name) ?: return null
        return if (size > Records.MAX_BYTES) Reading.Damaged("$name is too large to be ours") else records.read(files.read(name))
    }

    private fun unanswered(silent: Map<String, IOException>) = Saved.Failed(Notice.SAVE_FAILED, silent.values.first().toString(), silent.keys)

    /**
     * The player has chosen what to do about saves that are in the way: go on from an older one, or begin again. Every save that
     * this game cannot open is kept under another name. Whole saves stay where they are, so open() finds the older one, and the
     * game can save again.
     *
     * Give it the silent files that the player was asked about, from CouldNotRead or Failed. They are kept aside too when they
     * do not answer in two looks. When any other file does not answer, it may be the good one, so nothing at all is moved.
     */
    @Synchronized
    fun clearTheWay(silent: Set<String> = emptySet()): Saved = try {
        val once = lookAtAll()
        val (there, still) = if (once.second.isEmpty()) once else lookAtAll()
        if (still.keys.any { it !in silent || it !in once.second }) unanswered(still)
        else {
            for (name in GENERATIONS.keys) if (name in still || there[name].let { it != null && it !is Reading.Opened }) files.setAside(name)
            Saved.Done
        }
    } catch (problem: IOException) {
        Saved.Failed(noticeOf(problem), problem.toString())
    }

    private companion object {
        const val LATEST = "checkpoint.save"
        const val PREVIOUS = "checkpoint.previous"
        const val EARLIER = "checkpoint.earlier"

        /** The newest first. */
        val GENERATIONS = mapOf(LATEST to Generation.LATEST, PREVIOUS to Generation.PREVIOUS, EARLIER to Generation.ANOTHER_RUN)
    }
}

/** His izzat now, and the results to pay now. */
data class Counted(val izzat: Int, val pay: Set<Claim>)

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

    /** The player has chosen a language. Answers with the results to pay now, as every function below does. */
    @Synchronized
    fun chooseLanguage(language: Language): Set<Claim> = update { it.copy(language = language) }

    @Synchronized
    fun chooseLevel(level: Difficulty): Set<Claim> = update { it.copy(levels = it.levels.copy(chosen = level)) }

    /** Call it once, before the first tick of a new attempt, and never on a resume. Answers with the results to pay now. */
    @Synchronized
    fun begin(attempt: Long): Set<Claim> = update { it.copy(attempts = it.attempts + attempt) }

    /**
     * Records a result and answers with the results to pay now. An attempt that this profile does not know gets nothing,
     * because nobody can tell what it was paid. When this throws, keep the result and claim it again until it answers, because it
     * may have reached no file. The README names the two rare cases in which a result is never paid.
     */
    @Synchronized
    fun claim(claim: Claim): Set<Claim> {
        // With two sound files, a failure between them shows later that the result was not paid.
        if (NAMES.any { read(it) == null }) update { it }
        return update { if (claim.attempt in it.attempts) it.copy(claimed = it.claimed + claim) else it }
    }

    /** Keeps this win if it is better than the best one so far. The same win twice changes nothing. Answers with the results to pay now. */
    @Synchronized
    fun recordWin(scenario: String, win: Best): Set<Claim> = update { it.copy(levels = it.levels.record(scenario, win)) }

    /**
     * Counts a completed mission once for each attempt. change turns the izzat from before into the new one and is not called
     * for an attempt that was counted. When this throws, call it again until it answers, as with claim.
     */
    @Synchronized
    fun countIzzat(attempt: Long, change: (Int) -> Int): Counted {
        var izzat = 0
        val pay = update { old ->
            val new = if (attempt in old.counted) old else old.copy(izzat = change(old.izzat).coerceIn(0, MOST_IZZAT), counted = old.counted + attempt)
            // Reading it from the disk afterwards could fail, and then the results to pay would be lost.
            new.also { izzat = it.izzat }
        }
        return Counted(izzat, pay)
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
        val newest = sound.firstOrNull() ?: Profile()
        newest.copy(
            claimed = sound.flatMapTo(LinkedHashSet()) { it.claimed }, attempts = sound.flatMapTo(LinkedHashSet()) { it.attempts },
            levels = sound.flatMap { it.levels.best.entries }.fold(newest.levels) { levels, (scenario, win) -> levels.record(scenario, win) },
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
 * Writes on one thread of its own. A newer capture replaces one that still waits, and an older one never lands after it.
 * Close it before a save is opened, because one that still waits would land afterwards.
 */
class SaveWorker(private val store: CheckpointStore, private val onSaved: (Capture, Saved) -> Unit) {
    private val lock = ReentrantLock()
    private val changed = lock.newCondition()
    private var waiting: Capture? = null
    private var newest = 0L
    private var closed = false

    /** What onSaved threw, the first with the others inside it. */
    private var problem: Throwable? = null

    private val writer = thread(name = "checkpoint writer", isDaemon = true) {
        while (true) {
            val capture = next() ?: break
            val saved = store.save(capture)
            try {
                onSaved(capture, saved)
            } catch (thrown: Throwable) {
                // The host's fault must not cost the player his later saves.
                problem?.addSuppressed(thrown) ?: run { problem = thrown }
            }
        }
    }

    /**
     * Returns at once. The answer comes to onSaved on the worker's thread, and not at all for a capture that was replaced.
     * One that is older than the newest offer is ignored, so a failed one may always be offered again, also from onSaved.
     * From there it is ignored once the worker is closing.
     */
    fun offer(capture: Capture) = lock.withLock {
        // A step that is offered again from onSaved while the game closes was already reported as failed.
        if (closed && Thread.currentThread() === writer) return@withLock
        check(!closed) { "The worker is closed" }
        if (capture.order < newest) return@withLock
        newest = capture.order
        waiting = capture
        changed.signal()
    }

    /** Finishes the capture that waits, then stops. This may take as long as a slow disk does. Then it throws what onSaved threw. */
    fun close() {
        check(Thread.currentThread() !== writer) { "onSaved cannot close the worker, because the worker waits for onSaved" }
        lock.withLock {
            closed = true
            changed.signal()
        }
        writer.join()
        problem?.let { throw it }
    }

    /** The next capture to write, or null once it is closed and nothing waits. */
    private fun next(): Capture? = lock.withLock {
        while (waiting == null && !closed) changed.await()
        waiting.also { waiting = null }
    }
}
