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
    data class CouldNotRead(val reason: String, val silent: Set<String> = emptySet()) : Found {
        val notice get() = Notice.COULD_NOT_READ
    }
}

/** PREVIOUS stands in for a latest save that is damaged or missing. ANOTHER_RUN comes from an earlier attempt or another map, so ask the player. */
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
    COULD_NOT_READ(
        "Phone abhi yeh save padh nahi pa raha. Kisi file ko chheda nahi gaya. Dobara koshish karein.",
        "फ़ोन अभी यह सेव पढ़ नहीं पा रहा। किसी फ़ाइल को छेड़ा नहीं गया। दोबारा कोशिश करें।",
        "The phone cannot read this save just now. No file has been touched. Please try again.",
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
    PROFILE_TOO_NEW(
        "Naye version ke inaam aur settings rakhe hain, unhe chheda nahi gaya. Yeh game nayi shuruaat karta hai.",
        "नए वर्ज़न के इनाम और सेटिंग रखे हैं, उन्हें छेड़ा नहीं गया। यह गेम नई शुरुआत करता है।",
        "The rewards and settings of the newer version are kept and untouched. This game starts fresh.",
    ),
    NIGHT_NOT_SAVED(
        "Yeh raat save nahi ho payegi. Aap phir bhi khel sakte hain.",
        "यह रात सेव नहीं हो पाएगी। आप फिर भी खेल सकते हैं।",
        "This night cannot be saved. You can still play it.",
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

/** The disk did not give this file of the profile when it was asked, before anything was written. */
private class NoAnswer(name: String, cause: IOException) : IOException("$name does not answer", cause)

/**
 * What to tell the player when a call of this module threw. Java has no type of its own for a full disk, so only the system's
 * words tell.
 */
fun noticeOf(problem: Throwable): Notice {
    if (problem is NoAnswer) return Notice.COULD_NOT_READ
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
 *
 * Give it the open() of the profile. The saves of a run that he has won are not offered, and the next save may be written over
 * them, so such a run never hides or pushes out one that he has not finished. A run is his latest only when it is the one that
 * began last. When nobody can tell, because the profile is gone or does not answer, he is asked.
 */
class CheckpointStore(private val files: Files, private val records: Records, private val profile: (() -> Profile)? = null) {
    /** What a player who starts on this level can go on with. Sherdil has no checkpoints, so it is not offered one of another level. */
    fun offer(difficulty: Difficulty): Found = if (difficulty == Difficulty.SHERDIL) Found.Nothing else open()

    /** The newest save that is whole. */
    @Synchronized
    fun open(): Found {
        val silent = LinkedHashMap<String, IOException>()
        val now = profileNow()
        val over = now?.counted.orEmpty()
        var first: Reading? = null
        for ((name, generation) in GENERATIONS) {
            val reading = try {
                look(name)?.takeUnless { it.attempt in over }
            } catch (problem: IOException) {
                silent[name] = problem
                continue
            }
            when {
                // The silent one may be newer, so nothing older is offered in its place.
                silent.isNotEmpty() -> {}
                reading is Reading.Opened -> {
                    val from = when {
                        now == null -> generation
                        now.attempts.lastOrNull() != reading.header.attempt -> Generation.ANOTHER_RUN
                        // He went on with it since, and has not reached its next step.
                        else -> if (generation == Generation.ANOTHER_RUN) Generation.LATEST else generation
                    }
                    return Found.Game(reading.header, reading.world, from, reading.sitting, (first as? Reading.MapChanged)?.header)
                }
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
            val over = profileNow()?.counted.orEmpty()
            makeRoom(there.filterValues { it.attempt !in over }.toMutableMap(), written.header)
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

    /** What the profile says now. Without an answer it is an empty one, so no run is over and none is known to have begun last. */
    private fun profileNow(): Profile? = profile?.let {
        try {
            it()
        } catch (problem: Exception) {
            Profile()
        }
    }

    /** Whose save it is. Null when nobody can tell. */
    private val Reading.attempt get() = (this as? Reading.Opened)?.header?.attempt ?: (this as? Reading.MapChanged)?.header?.attempt

    /** Null when there is no such file. */
    private fun look(name: String): Reading? {
        val size = files.size(name) ?: return null
        return if (size > Records.MAX_BYTES) Reading.Damaged("$name is too large to be ours") else records.read(files.read(name))
    }

    private fun unanswered(silent: Map<String, IOException>) = Saved.Failed(Notice.COULD_NOT_READ, silent.values.first().toString(), silent.keys)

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

/**
 * His izzat now, whether this night is the one that counted for it, whether another night of this mission was that one, and the
 * results to pay now. When neither night counted, this profile does not know the attempt.
 */
data class Won(val izzat: Int, val counted: Boolean, val later: Boolean, val pay: Set<Claim>)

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

    /**
     * What to tell the player when the game starts, before anything is written: only a newer game's profile is here, so this game
     * begins with a new one. Null when there is nothing to tell. The first write keeps the newer one aside.
     */
    fun notice(): Notice? {
        if (NAMES.any { read(it) != null }) return null
        return if (NAMES.any(::isNewer)) Notice.PROFILE_TOO_NEW else null
    }

    private fun isNewer(name: String): Boolean = try {
        files.size(name).let { it != null && it <= Records.MAX_BYTES } && Profile.isNewer(files.read(name))
    } catch (problem: IOException) {
        throw NoAnswer(name, problem)
    }

    /**
     * The player has chosen to go on without a file that does not answer in two looks. It is kept aside, and the other one is
     * enough. When neither answers, he begins with a new profile. Files that answer stay, also damaged ones.
     */
    @Synchronized
    fun clearTheWay() {
        for (name in NAMES) if (isSilent(name) && isSilent(name)) files.setAside(name)
    }

    private fun isSilent(name: String) = try {
        read(name)
        false
    } catch (problem: IOException) {
        true
    }

    /** The player has chosen a language. Answers with the results to pay now, as every function below does. */
    @Synchronized
    fun chooseLanguage(language: Language): Set<Claim> = update { it.copy(language = language) }

    @Synchronized
    fun chooseLevel(level: Difficulty): Set<Claim> = update { it.copy(levels = it.levels.copy(chosen = level)) }

    /** Call it once, before the first tick of a new attempt, and never on a resume. Answers with the results to pay now. */
    @Synchronized
    fun begin(attempt: Long): Set<Claim> = update { it.copy(attempts = it.attempts - attempt + attempt) }

    /**
     * Call it when he goes on with a save, before the first tick. From then on that run is the one that began last. An attempt that
     * this profile does not know stays unknown.
     */
    @Synchronized
    fun resume(attempt: Long): Set<Claim> = update { if (attempt in it.attempts) it.copy(attempts = it.attempts - attempt + attempt) else it }

    /**
     * Records a result and answers with the results to pay now. An attempt that this profile does not know gets nothing,
     * because nobody can tell what it was paid. When this throws, keep the result and claim it again until it answers, because it
     * may have reached no file. The README names the two rare cases in which a result is never paid.
     */
    @Synchronized
    fun claim(claim: Claim): Set<Claim> {
        completeBothFiles()
        return update { if (claim.attempt in it.attempts) it.copy(claimed = it.claimed + claim) else it }
    }

    /**
     * He has won a night of this scenario. One write keeps the reward for completing the mission, its izzat, the better win, and that
     * this attempt is over, so a night is never over and unpaid. Only the first won night of a mission is paid and changes the izzat,
     * and that is decided here, by what the disk has now. izzat turns the value from before into the new one. Asking twice changes
     * nothing and gets the same answer. An attempt that this profile does not know is over too, but
     * it is not paid. When this throws, ask again until it answers, as with claim.
     */
    @Synchronized
    fun win(attempt: Long, scenario: String, best: Best, izzat: (Int) -> Int): Won {
        completeBothFiles()
        // The name that N044 gave this result.
        val completion = "${scenario}_won"
        // Reading it from the disk after the write could fail, and then the results to pay would be lost.
        var after = Profile()
        val pay = update { old ->
            val first = attempt in old.attempts && old.claimed.none { it.result == completion }
            after = old.copy(
                claimed = if (first) old.claimed + Claim(attempt, completion) else old.claimed,
                izzat = if (first) izzat(old.izzat).coerceIn(0, MOST_IZZAT) else old.izzat,
                // Also when it is not known here, because then it can never be paid. On offer it would only be in the way of others.
                counted = old.counted + attempt,
                levels = old.levels.record(scenario, best),
            )
            after
        }
        val paid = after.claimed.filter { it.result == completion }.map { it.attempt }
        return Won(after.izzat, counted = attempt in paid, later = paid.any { it != attempt }, pay)
    }

    /** With two sound files, a failure between them shows later that a result was not paid. */
    private fun completeBothFiles() {
        if (NAMES.any { read(it) == null }) update { it }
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
        if (readNow(name) != profile) throw IOException("$name did not keep what was written")
    }

    private fun read(name: String): Profile? = try {
        readNow(name)
    } catch (problem: IOException) {
        throw NoAnswer(name, problem)
    }

    private fun readNow(name: String): Profile? {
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
