package app.sherdil.firstnight.replay

import app.sherdil.firstnight.FirstNight
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What can be proved on a computer about playing the same night on a phone. The phone itself comes later. */
class MachineTest {
    private val native = File(System.getProperty("repo"), "native")

    /** Everything that decides how a night goes. */
    private val sources = listOf("rules", "ai", "firstnight").flatMap { build ->
        File(native, build).walk().onEnter { it.name != "build" }.filter { it.extension == "kt" && "/src/main/" in it.invariantSeparatorsPath }.toList()
    }

    /** These may round differently on each machine. The square root and rounding to whole numbers are exact everywhere. */
    private val inexact = "sin|cos|tan|asin|acos|atan|atan2|sinh|cosh|tanh|exp|expm1|pow|ln|ln1p|log|log2|log10|hypot|cbrt|asinh|acosh|atanh|IEEErem|fma|toRadians|toDegrees"
    private val wrong = Regex("""import kotlin\.math\.($inexact|\*)\s|kotlin\.math\.($inexact)\(|(?<!Strict)\bMath(\.|::)($inexact)\b|import java\.lang\.Math\b""")

    /** These give another answer on each machine or in each run. */
    private val chance = Regex("""kotlin\.random|java\.util\.\*|java\.util\.Random|ThreadLocalRandom|Math\.random|nanoTime|currentTimeMillis|identityHashCode|\bhashCode\(\)""")

    @Test
    fun `Machine · the rules use only functions that give the same bits everywhere`() {
        assertTrue(sources.size > 100, "Only ${sources.size} files were found")
        val found = sources.flatMap { file -> wrong.findAll(file.readText() + "\n").map { "${file.toRelativeString(native)}: ${it.value.trim()}" } }
        assertEquals(emptyList(), found)
        assertEquals(emptyList(), sources.filter { chance.containsMatchIn(it.readText()) }.map { it.toRelativeString(native) })
        for (bad in listOf("import kotlin.math.sin\n", "import kotlin.math.*\n", "Math.pow(", "kotlin.math.atan2(", "import java.lang.Math.sin\n", "import java.lang.Math.*\n", "map(Math::sin)", "import kotlin.math.asinh\n")) assertTrue(wrong.containsMatchIn(bad), bad)
        for (good in listOf("import kotlin.math.sqrt\n", "import kotlin.math.min\n", "StrictMath.sin(")) assertTrue(!wrong.containsMatchIn(good), good)
    }

    @Test
    fun `Machine · without a compiler and without fast mathematics Java plays the same night`() {
        val bytes = logs.write(won.log)
        val here = FirstNight.mission.report(logs, bytes)
        for (step in won.ends) assertContains(here, "${step.step} ends at tick ${step.tick}: ${step.fingerprint}")
        assertContains(here, "WON at tick ${won.world.tick}, wrong mark null")

        val tape = File.createTempFile("night", ".tape").apply { deleteOnExit() }
        val answer = File.createTempFile("answer", ".txt").apply { deleteOnExit() }
        val trouble = File.createTempFile("trouble", ".txt").apply { deleteOnExit() }
        tape.writeBytes(bytes)
        val java = ProcessBuilder(
            File(System.getProperty("java.home"), "bin/java").path, "-Xint", "-XX:+UnlockDiagnosticVMOptions", "-XX:-UseLibmIntrinsic", "-cp", System.getProperty("java.class.path"),
            "app.sherdil.firstnight.replay.PhoneTapeKt", tape.parent, tape.path,
        ).redirectOutput(answer).redirectError(trouble).start()
        val ended = java.waitFor(5, TimeUnit.MINUTES)
        java.destroyForcibly()
        assertTrue(ended, "It took too long")
        assertEquals(here, answer.readText(), trouble.readText().takeLast(2000))
    }

    @Test
    fun `Machine · a spoilt tape is reported and not played`() {
        val bytes = logs.write(won.log)
        bytes[bytes.size / 2]++
        assertContains(FirstNight.mission.report(logs, bytes), "does not open")
    }
}
