package app.sherdil.actors.rig

/** The attitude the body is sculpted in: limbs apart, so no sleeve touches a flank and no finger its neighbour. */
val BIND: Pose = Pose().apply {
    both(Bone.UPPER_ARM_R, turnZ(45.0))
    both(Bone.THIGH_R, turnZ(7.0))
    both(Bone.FOOT_R, turnZ(-7.0))
    both(Bone.INDEX_1_R, turnX(9.0))
    both(Bone.MIDDLE_1_R, turnX(1.0))
    both(Bone.RING_1_R, turnX(-8.0))
    both(Bone.LITTLE_1_R, turnX(-18.0))
    both(Bone.THUMB_1_R, turnX(14.0))
}

/** A man at ease. Something to look at, and a start for other poses. */
val AT_EASE: Pose = Pose().apply {
    for (side in Side.entries) {
        bend(upperArm(side), flex = -3.0, aside = 9.0)
        bend(forearm(side), flex = 14.0, twist = 12.0)
        bend(thigh(side), aside = 3.0, twist = -7.0)
        bend(foot(side), aside = -3.0)
        curl(side, Digit.THUMB, 8.0)
        for (digit in Digit.entries.drop(1)) curl(side, digit, 14.0 + 3 * digit.ordinal, 24.0, 14.0)
    }
}
