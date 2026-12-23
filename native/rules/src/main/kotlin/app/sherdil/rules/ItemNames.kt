package app.sherdil.rules

/** One text of the game in the three languages the player can choose. */
data class Words(val hinglish: String, val hindi: String, val english: String)

private val NAMES = mapOf(
    "khukri" to Words("Khukri", "खुखरी", "Khukri"),
    "pistol" to Words("9 mm pistol", "9 मिमी पिस्तौल", "9 mm pistol"),
    "smg" to Words("9 mm carbine", "9 मिमी कार्बाइन", "9 mm carbine"),
    "shotgun" to Words("12-bore pump", "12 बोर पंप", "12-bore pump"),
    "insas" to Words("INSAS 5.56", "इंसास 5.56", "INSAS 5.56"),
    "ak" to Words("AK 7.62", "एके 7.62", "AK 7.62"),
    "carbine" to Words("Commando carbine 5.56", "कमांडो कार्बाइन 5.56", "Commando carbine 5.56"),
    "lmg" to Words("MMG 7.62 (belt)", "एमएमजी 7.62 (बेल्ट)", "MMG 7.62 (belt)"),
    "dmr" to Words("Nishanchi rifle 7.62", "निशानची राइफल 7.62", "Marksman rifle 7.62"),
    "sniper" to Words("Sher Nazar .338", "शेर नज़र .338", "Sher Nazar .338"),
    "ubgl" to Words("40 mm launcher", "40 मिमी लॉन्चर", "40 mm launcher"),
    "rocket" to Words("84 mm launcher", "84 मिमी लॉन्चर", "84 mm launcher"),

    "ammo_9mm_ball" to Words("9mm saadi goli", "9 मिमी सादी गोली", "9mm plain rounds"),
    "ammo_9mm_subsonic" to Words("9mm dheemi goli", "9 मिमी धीमी गोली", "9mm subsonic rounds"),
    "ammo_5.56_ball" to Words("5.56 saadi goli", "5.56 सादी गोली", "5.56 plain rounds"),
    "ammo_5.56_ap" to Words("5.56 kavach-bhedi goli", "5.56 कवच-भेदी गोली", "5.56 armour-piercing rounds"),
    "ammo_5.56_tracer" to Words("5.56 roshni goli", "5.56 रोशनी गोली", "5.56 tracer rounds"),
    "ammo_7.62_ball" to Words("7.62 saadi goli", "7.62 सादी गोली", "7.62 plain rounds"),
    "ammo_7.62_ap" to Words("7.62 kavach-bhedi goli", "7.62 कवच-भेदी गोली", "7.62 armour-piercing rounds"),
    "ammo_7.62_subsonic" to Words("7.62 dheemi goli", "7.62 धीमी गोली", "7.62 subsonic rounds"),
    "ammo_7.62_tracer" to Words("7.62 roshni goli", "7.62 रोशनी गोली", "7.62 tracer rounds"),
    "ammo_12b_ball" to Words("12-bore saada kartoos", "12 बोर सादा कारतूस", "12-bore plain shells"),
    "ammo_12b_incendiary" to Words("12-bore aag ka kartoos", "12 बोर आग का कारतूस", "12-bore fire shells"),
    "ammo_12b_slug" to Words("12-bore slug", "12 बोर स्लग", "12-bore slugs"),
    "ammo_.338_ball" to Words(".338 saadi goli", ".338 सादी गोली", ".338 plain rounds"),
    "ammo_.338_ap" to Words(".338 kavach-bhedi goli", ".338 कवच-भेदी गोली", ".338 armour-piercing rounds"),
    "ammo_40mm_ball" to Words("40mm gola", "40 मिमी गोला", "40mm shells"),
    "ammo_84mm_ball" to Words("84mm gola", "84 मिमी गोला", "84mm shells"),

    "att_reddot" to Words("Laal bindu sight", "लाल बिंदु साइट", "Red dot sight"),
    "att_scope2" to Words("2x scope", "2 गुना स्कोप", "2x scope"),
    "att_scope4" to Words("4x scope", "4 गुना स्कोप", "4x scope"),
    "att_scope8" to Words("8x scope", "8 गुना स्कोप", "8x scope"),
    "att_suppressor" to Words("Suppressor", "सप्रेसर", "Suppressor"),
    "att_compensator" to Words("Compensator", "कंपेंसेटर", "Compensator"),
    "att_choke" to Words("Choke", "चोक", "Choke"),
    "att_extmag" to Words("Badi magazine", "बड़ी मैगज़ीन", "Extended magazine"),
    "att_quickmag" to Words("Tez magazine", "तेज़ मैगज़ीन", "Quick magazine"),
    "att_foregrip" to Words("Aage ki pakad", "आगे की पकड़", "Foregrip"),
    "att_bipod" to Words("Do-paaya", "दोपाया", "Bipod"),
    "att_bayonet" to Words("Sangeen", "संगीन", "Bayonet"),
    "att_ubgl" to Words("Rifle ke neeche ka launcher", "राइफल के नीचे का लॉन्चर", "Under-barrel launcher"),

    "frag" to Words("Hath-gola", "हथगोला", "Hand grenade"),
    "smoke" to Words("Dhuaan", "धुआँ", "Smoke grenade"),
    "stun" to Words("Chakachaundh", "चकाचौंध", "Stun grenade"),
    "firebottle" to Words("Aag ki botal", "आग की बोतल", "Fire bottle"),
    "c4" to Words("C4", "सी4", "C4"),
    "claymore" to Words("Claymore", "क्लेमोर", "Claymore"),
    "decoy" to Words("Patakha", "पटाखा", "Decoy cracker"),
    "flare" to Words("Mashaal", "मशाल", "Flare"),
    "stone" to Words("Patthar", "पत्थर", "Stone"),

    "vest1" to Words("Jacket 1", "जैकेट 1", "Vest 1"),
    "vest2" to Words("Jacket 2", "जैकेट 2", "Vest 2"),
    "vest3" to Words("Jacket 3", "जैकेट 3", "Vest 3"),
    "helmet1" to Words("Helmet 1", "हेलमेट 1", "Helmet 1"),
    "helmet2" to Words("Helmet 2", "हेलमेट 2", "Helmet 2"),
    "helmet3" to Words("Helmet 3", "हेलमेट 3", "Helmet 3"),
    "pack1" to Words("Jhola 1", "झोला 1", "Pack 1"),
    "pack2" to Words("Jhola 2", "झोला 2", "Pack 2"),
    "pack3" to Words("Jhola 3", "झोला 3", "Pack 3"),
    "dhaal" to Words("Dhaal", "ढाल", "Shield"),
    "cloak" to Words("Barf ka kapda", "बर्फ़ का कपड़ा", "Snow cloak"),
    "nvg" to Words("Raat ka chashma", "रात का चश्मा", "Night goggles"),
    "binoculars" to Words("Doorbeen", "दूरबीन", "Binoculars"),
    "rope" to Words("Rassi", "रस्सी", "Rope"),
    "jammer" to Words("Jammer", "जैमर", "Jammer"),
    "cutter" to Words("Taar-kaat", "तार-काट", "Wire cutter"),
    "designator" to Words("Nishan-batti", "निशान-बत्ती", "Target marker"),
    "flaregun" to Words("Flare gun", "फ्लेयर गन", "Flare gun"),
    "mine" to Words("Surang", "सुरंग", "Mine"),

    "radio" to Words("Radio", "रेडियो", "Radio"),
    "bandage" to Words("Patti", "पट्टी", "Bandage"),
    "firstaid" to Words("First-aid", "फ़र्स्ट-एड", "First aid"),
    "medkit" to Words("Medkit", "मेडकिट", "Medkit"),
    "chai" to Words("Chai ka thermos", "चाय का थर्मस", "Flask of tea"),
    "painkiller" to Words("Dard ki goli", "दर्द की गोली", "Painkiller"),
    "adrenaline" to Words("Adrenaline", "एड्रेनालिन", "Adrenaline"),
    "heatpack" to Words("Garmi ka packet", "गर्मी का पैकेट", "Heat pack"),
    "intel" to Words("Khufia kaagaz", "ख़ुफ़िया काग़ज़", "Secret papers"),
    "key" to Words("Chaabi", "चाबी", "Key"),
)

/** The name to show for an item id, or null when nothing has that id. Names are for the screen only and never change a run. */
fun itemName(id: String): Words? = NAMES[id]

/** Why the pack took nothing. */
fun refusalText(reason: Refusal): Words = when (reason) {
    Refusal.HEAVY -> Words("Jhole mein jagah nahi", "झोले में जगह नहीं", "No room in the pack")
    Refusal.LIMIT -> Words("Aisi goliyan poori hain", "ऐसी गोलियाँ पूरी हैं", "You carry all the rounds of this kind you can")
}
