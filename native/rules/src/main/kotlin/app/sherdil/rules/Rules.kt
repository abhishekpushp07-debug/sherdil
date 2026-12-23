package app.sherdil.rules

/** The fixed order of one tick. docs/v2/ORDER.md says what each stage may change. */
enum class Stage { INPUT, STANCE, MOVE, STAMINA, NOISE, SENSES, AI, AIM, FIRE, DAMAGE, ITEMS, OBJECTIVES, END }

fun interface Rule {
    fun run(world: World)
}

/** The rules of a game, by stage. The host composes them, so other modules add theirs without changing this one. */
class Rules private constructor(private val byStage: Map<Stage, List<Rule>>) {
    fun with(stage: Stage, rule: Rule) = Rules(byStage + (stage to byStage[stage].orEmpty() + rule))

    fun step(world: World, input: Input) = step(world, input, Stage.entries)

    /** A finished run keeps its last tick and its last events. */
    internal fun step(world: World, input: Input, order: List<Stage>) {
        if (world.status != Status.PLAYING) return
        world.events.clear()
        world.controls = input
        for (stage in order) byStage[stage]?.forEach { it.run(world) }
        world.lastControls = world.controls
        world.tick++
    }

    companion object {
        val EMPTY = Rules(emptyMap())
        val BASE = EMPTY
            .with(Stage.INPUT, ::readControls)
            .with(Stage.STANCE, ::changeStance)
            .with(Stage.STANCE, ::rollWhenAsked)
            .with(Stage.STANCE, ::climbWhenAsked)
            .with(Stage.STANCE, ::stayLow)
            .with(Stage.STANCE, ::takeCover)
            .with(Stage.MOVE, ::walk)
            .with(Stage.MOVE, ::followCover)
            .with(Stage.MOVE, ::moveRoll)
            .with(Stage.MOVE, ::moveClimb)
            .with(Stage.STAMINA, ::spendStamina)
            .with(Stage.STAMINA, ::standOnTop)
            .with(Stage.SENSES, ::lookAround)
            .with(Stage.AIM, ::chooseTarget)
            .with(Stage.AIM, ::faceTarget)
            .with(Stage.FIRE, ::dropWhenAsked)
            .with(Stage.FIRE, ::takeWhenAsked)
            .with(Stage.FIRE, ::startSwap)
            .with(Stage.FIRE, ::startReload)
            // From this tick on he fires no more.
            .with(Stage.FIRE, ::stopForBlindFire)
            .with(Stage.FIRE, ::startHeal)
            .with(Stage.FIRE, ::fire)
            // These finish only after this tick's chance to fire has passed.
            .with(Stage.FIRE, ::advanceReload)
            .with(Stage.FIRE, ::advanceSwap)
            .with(Stage.FIRE, ::drawOnDry)
            .with(Stage.FIRE, ::advanceRoll)
            .with(Stage.FIRE, ::advanceClimb)
            // After every hit of this tick, so a deadly one always wins.
            .with(Stage.ITEMS, ::advanceHeal)
            .with(Stage.ITEMS, ::dropFromPack)
            .with(Stage.ITEMS, ::takeItem)
            .with(Stage.ITEMS, ::walkOver)
            // Only now is it certain what this tick left in his reserve.
            .with(Stage.ITEMS, ::endEmptyReload)
            .with(Stage.END, ::loseCover)
            .with(Stage.END, ::endRun)
    }
}

private fun endRun(world: World) {
    if (world.soldier.hp > 0.0) return
    world.status = Status.LOST
    world.events += Event.Lost(world.death)
}
