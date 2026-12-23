package app.sherdil.game.campaign

import app.sherdil.game.words.Words

/** The first two bridge calls are only on screen between the structural shots. */
internal object BaazRadio {
    val RIDGE = Words("baaz.ridge",
        "Tashi: Chamak dikhe toh ot lo. Goli ke baad badhna.",
        "ताशी: चमक दिखे तो ओट लो। गोली के बाद बढ़ना।",
        "Tashi: Glint means cover. Move after the shot.")
    val HIDE = Words("baaz.hide",
        "Guru: Baayi taraf dekho. Wahin doorbeen thi.",
        "गुरु: बाईं तरफ़ देखो। वहीं दूरबीन थी।",
        "Guru: Look left. That's where we saw the binoculars.")
    val POSTS = Words("baaz.posts",
        "Tashi: Teen thikaane hain. Har chauki se ek dekho.",
        "ताशी: तीन ठिकाने हैं। हर चौकी से एक देखो।",
        "Tashi: Three nests. Scan one from each post.")
    val LAMP = Words("baaz.lamp", "Tashi: Batti!", "ताशी: बत्ती!", "Tashi: The lamp!")
    val DARK = Words("baaz.dark", "Tashi: Bujh gayi!", "ताशी: बुझ गई!", "Tashi: It's dark!")
    val BANKS = Words("baaz.banks",
        "Guru: Rassi tooti. Kinaare se niklo.",
        "गुरु: रस्सी टूटी। किनारे से निकलो।",
        "Guru: The rope snapped. Use the banks.")
    val LOG = Words("baaz.log",
        "Guru: Baaz gir gaya. Uski diary dhoondho.",
        "गुरु: बाज़ गिर गया। उसकी डायरी ढूँढो।",
        "Guru: Baaz is down. Find his logbook.")
    val STEPS = listOf(RIDGE, HIDE, POSTS, LAMP, LOG)
    val SMOKE = Words("baaz.smoke",
        "Tashi: Dhuaan hai. Ab nikal sakte ho.",
        "ताशी: धुआँ है। अब निकल सकते हो।",
        "Tashi: He's lost you in the smoke. Move.")
    val SECOND = Words("baaz.second",
        "Guru: Ek aur ot. Yahan se daahina mod dikhta hai.",
        "गुरु: एक और ओट। यहाँ से दाहिना मोड़ दिखता है।",
        "Guru: Another hide. You can see the east bend from here.")
    val DECOY = Words("baaz.decoy",
        "Tashi: Woh hat gaya. Puraani chamak dhokha hai.",
        "ताशी: वो हट गया। पुरानी चमक धोखा है।",
        "Tashi: He moved. Ignore the old glint.")
    val EXIT = Words("baaz.exit",
        "Guru: Ye hamari gasht ke waqt hain. Diary lekar niklo.",
        "गुरु: ये हमारी गश्त के वक़्त हैं। डायरी लेकर निकलो।",
        "Guru: Those are our patrol times. Get that book out.")
}
