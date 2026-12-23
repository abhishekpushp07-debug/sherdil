package app.sherdil.firstnight.replay

import app.sherdil.firstnight.FirstNight
import java.io.File

/**
 * Writes the won night and what it comes to on this computer, for a phone to compare with. The files belong to the commit
 * they were made at and are not kept in the repository. With a second file it only plays that tape and prints the report.
 */
fun main(args: Array<String>) {
    val folder = File(args[0])
    if (args.size > 1) return print(FirstNight.mission.report(logs, File(args[1]).readBytes()))
    folder.mkdirs()
    val bytes = logs.write(won.log)
    File(folder, "night.tape").writeBytes(bytes)
    File(folder, "expected.txt").writeText(FirstNight.mission.report(logs, bytes))
    println("$folder: ${bytes.size} bytes\n${File(folder, "expected.txt").readText()}")
}
