package app.sherdil.game.campaign

import app.sherdil.game.words.Words

/** Radio is supplemental. Urgent warnings keep their own HUD channel. */
internal object RasadRadio {
    const val TICKS = 108

    val ESCORT = Words(
        "rasad.radio.escort",
        "Guru: Mod par aahista. Baarah khacchar saath rahen.",
        "गुरु: मोड़ पर धीरे चलो। बारहों खच्चर साथ रहें।",
        "Guru: Ease up at the bend. Keep all twelve mules with you.",
    )
    val SLIDE = Words(
        "rasad.radio.slide",
        "Bhola: Raasta dab gaya. C4 pashchim ki ot mein hai.",
        "भोला: रास्ता दब गया। सी-4 पश्चिम की ओट में है।",
        "Bhola: The road is buried. C4 is in the west recess.",
    )
    val FORD = Words(
        "rasad.radio.ford",
        "Guru: Pashchimi kinare ki lagi bandook sambhalo.",
        "गुरु: पश्चिमी किनारे पर लगी बंदूक संभालो।",
        "Guru: Take the mounted gun on the west bank.",
    )
    val LEDGE = Words(
        "rasad.radio.ledge",
        "Bhola: Poorab se chadho. Jawaabi goli aaye toh jhukna.",
        "भोला: पूरब से चढ़ो। जवाबी गोली आए तो झुकना।",
        "Bhola: Climb from the east. Get low when he fires back.",
    )
    val DEPOT = Words(
        "rasad.radio.depot",
        "Guru: Route card mil gaya. Depot par khacchar gin lena.",
        "गुरु: रास्ते का पर्चा मिल गया। गोदाम पर खच्चर गिन लेना।",
        "Guru: Route card secured. Count the mules at the depot.",
    )
    val STEPS = listOf(ESCORT, SLIDE, FORD, LEDGE, DEPOT)

    val CACHE = Words(
        "rasad.radio.cache",
        "Bhola: Zakhira band. Ab khaccharon ke paas lauto.",
        "भोला: ज़खीरा बंद। अब खच्चरों के पास लौटो।",
        "Bhola: Cache disabled. Get back to the column.",
    )
    val CHARGE = Words(
        "rasad.radio.charge",
        "Bhola: C4 mil gaya. Ise malbe ke neeche lagao.",
        "भोला: सी-4 मिल गया। इसे मलबे के नीचे लगाओ।",
        "Bhola: You have the charge. Plant it at the foot of the slide.",
    )
    val FUSE = Words(
        "rasad.radio.fuse",
        "Guru: Batti jal gayi. Ghere se abhi niklo.",
        "गुरु: बत्ती जल गई। घेरे से अभी निकलो।",
        "Guru: Fuse lit. Clear the ring now.",
    )
    val REPELLED = Words(
        "rasad.radio.repelled",
        "Bhola: Woh kinare par laut gaye. Goliyan bachao.",
        "भोला: वे किनारे पर लौट गए। गोलियाँ बचाओ।",
        "Bhola: They pulled back to the banks. Save your belt.",
    )
    val MULE_LOSS = Words(
        "rasad.radio.mule-loss",
        "Guru: Do khacchar gir gaye. Agla dhava bandook se roko.",
        "गुरु: दो खच्चर गिर गए। अगला धावा बंदूक से रोको।",
        "Guru: Two mules fell. Stop the next rush at the gun.",
    )
}
