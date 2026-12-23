package app.sherdil.firstnight

/** Where a run keeps its saves. Practice has a folder of its own, so it can never replace the campaign's progress. */
enum class SaveSlot(val folder: String) { CAMPAIGN("campaign"), PRACTICE("practice") }
