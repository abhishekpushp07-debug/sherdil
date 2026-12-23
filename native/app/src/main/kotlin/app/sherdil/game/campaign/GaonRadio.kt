package app.sherdil.game.campaign

import app.sherdil.game.words.Words

/** The radio reports what has happened. The chapter keeps urgent cues separate. */
internal object GaonRadio {
    const val TICKS = 108

    val FAIR = Words(
        "gaon.radio.fair",
        "Guru: Mele se dabkar niklo. Pehla ghar saamne hai.",
        "गुरु: मेले से दबकर निकलो। पहला घर सामने है।",
        "Guru: Stay low through the fair. First house ahead.",
    )
    val RESCUE = Words(
        "gaon.radio.rescue",
        "Meera: Woh andar intezaar kar rahe hain. Darwaze tak jao.",
        "मीरा: वे अंदर इंतज़ार कर रहे हैं। दरवाज़े तक जाओ।",
        "Meera: They're waiting inside. Get to the door.",
    )
    val ESCORT = Words(
        "gaon.radio.escort",
        "Meera: Sab gharon se nikal aaye. Pichhli gali se chalo.",
        "मीरा: सब घरों से निकल आए हैं। पिछली गली से चलो।",
        "Meera: They're all out of the houses. Take the back lane.",
    )
    val SCHOOL = Words(
        "gaon.radio.school",
        "Guru: Chhahon school pahunch gaye. Ab phatak sambhalo.",
        "गुरु: छहों स्कूल पहुँच गए। अब फाटक संभालो।",
        "Guru: All six have reached the school. Hold the gate.",
    )
    val TRUCK = Words(
        "gaon.radio.truck",
        "Meera: Truck aa gaya. Chadhte waqt sabko gin lena.",
        "मीरा: ट्रक आ गया। चढ़ते वक़्त सबको गिन लेना।",
        "Meera: The truck's here. Count them as they board.",
    )
    val STEPS = listOf(FAIR, RESCUE, ESCORT, SCHOOL, TRUCK)

    val SPOOL = Words(
        "gaon.radio.spool",
        "Meera: Chhotu ki reel hai. Use apne paas rakh lo.",
        "मीरा: छोटू की रील है। उसे अपने पास रख लो।",
        "Meera: That's Chhotu's spool. Keep it with you.",
    )
    val DOOR = Words(
        "gaon.radio.door",
        "Guru: Darwaza saaf hai. Unke nikalne tak wahin ruko.",
        "गुरु: दरवाज़ा साफ़ है। उनके निकलने तक वहीं रुको।",
        "Guru: The door is clear. Stay until they come out.",
    )
    val PAIR = Words(
        "gaon.radio.pair",
        "Meera: Donon bahar aa gaye. Unhein paas aane do.",
        "मीरा: दोनों बाहर आ गए। उन्हें पास आने दो।",
        "Meera: Those two are outside. Give them time to catch up.",
    )
    val ALARM = Words(
        "gaon.radio.alarm",
        "Guru: Unhein pata chal gaya. Baahari gali pakdo.",
        "गुरु: उन्हें पता चल गया। बाहरी गली पकड़ो।",
        "Guru: They know you're there. Take the outer lane.",
    )
    val POST = Words(
        "gaon.radio.post",
        "Guru: Nishaan wale morche par ho. Wahin tike raho.",
        "गुरु: निशान वाले मोर्चे पर हो। वहीं टिके रहो।",
        "Guru: You're at the marked post. Hold your ground.",
    )
    val REPELLED = Words(
        "gaon.radio.repelled",
        "Meera: Woh pichhe hat rahe hain. Agli gali par nazar rakho.",
        "मीरा: वे पीछे हट रहे हैं। अगली गली पर नज़र रखो।",
        "Meera: They're pulling back. Watch the next approach.",
    )
    val BOARDING = Words(
        "gaon.radio.boarding",
        "Meera: Kuchh truck par hain. Baakiyon ka intezaar karo.",
        "मीरा: कुछ ट्रक पर हैं। बाक़ियों का इंतज़ार करो।",
        "Meera: Some are aboard. Wait for the others.",
    )
}
