package app.sherdil.save

import java.io.File

/**
 * Writes the frozen records of FrozenTest again. This is allowed only while no player has a save, so N034.30 removes it.
 * From then on a new layout needs a step in MIGRATIONS and one more record beside the old ones.
 */
fun main(folder: Array<String>) {
    val today = records().saveFull(fullWorld(SAMPLE_OPTIONS.copy(autoSidearm = false)))
    // Format 1 had no byte for the sidearm, which is the second of the payload.
    val at = HEADER_AT + today.intAt(HEADER_SIZE_AT) + 1
    val first = (today.copyOfRange(0, at) + today.copyOfRange(at + 1, today.size))
        .withInt(FORMAT_AT, 1).withInt(PAYLOAD_SIZE_AT, today.intAt(PAYLOAD_SIZE_AT) - 1).resealed()
    File(folder.single(), "format1.save").writeBytes(first)
    File(folder.single(), "format2.save").writeBytes(records().saveFull(fullWorld()))
}
