package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ItemNamesTest {
    private fun Char.isDevanagari() = this in '\u0900'..'\u097F'

    @Test
    fun `Loot · every item has a name in three languages`() {
        val ids = ITEM_ROWS.map { it.id } + "intel" + "key"
        val names = ids.map { assertNotNull(itemName(it), it) }
        val reasons = Refusal.entries.map { assertNotNull(refusalText(it), it.name) }
        assertEquals(79 to 2, names.size to reasons.size)
        for (words in names + reasons) {
            for (text in listOf(words.hinglish, words.hindi, words.english)) assertTrue(text.isNotBlank() && text == text.trim(), "$words")
            assertTrue(words.hindi.any { it.isDevanagari() } && words.hindi.none { it in 'a'..'z' || it in 'A'..'Z' }, "$words")
            assertTrue((words.hinglish + words.english).none { it.isDevanagari() }, "$words")
        }
        for (language in listOf(Words::hinglish, Words::hindi, Words::english)) {
            val same = names.groupBy { language.get(it).lowercase() }.filterValues { it.size > 1 }
            assertEquals(emptySet(), same.keys, "Two things with one name in ${language.name}")
        }
    }

    @Test
    fun `Loot · names say what the thing is and a wrong id has none`() {
        for ((id, name) in mapOf(
            "intel" to "Khufia kaagaz", "key" to "Chaabi", "ammo_40mm_ball" to "40 mm gola", "ammo_84mm_ball" to "84 mm gola",
            "bandage" to "Patti", "pack3" to "Jhola 3", "ammo_5.56_ap" to "5.56 kavach-bhedi goli",
        )) assertEquals(name, itemName(id)?.hinglish)
        for (id in listOf("", "banana", "Bandage", "ammo_9mm_ap")) assertNull(itemName(id), id)
    }

    @Test
    fun `Loot · Hinglish names are the names of the design tables`() {
        val gear = Design.table("gear").asJsonObject
        val rows = Design.table("weapons").asJsonArray + Design.table("throwables").asJsonArray + gear.need("gear").asJsonArray + gear.need("health").asJsonArray
        val names = rows.map { it.asJsonObject }.filter { itemRow(it.need("id").asString) != null }
        assertEquals(12 + 9 + 18 + 7, names.size)
        for (row in names) assertEquals(row.need("name").asString.lowercase(), itemName(row.need("id").asString)?.hinglish?.lowercase())
    }

    @Test
    fun `Loot · a calibre is written with a space`() {
        for (row in ITEM_ROWS) assertTrue(!Regex("[0-9]mm").containsMatchIn(checkNotNull(itemName(row.id)).toString()), row.id)
    }

    @Test
    fun `Loot · names carry the right number and calibre in every language`() {
        val sizes = mapOf("12b" to "12", "40mm" to "40", "84mm" to "84", "9mm" to "9")
        for (row in ITEM_ROWS) {
            val words = checkNotNull(itemName(row.id))
            val calibre = row.calibre ?: continue
            for (text in listOf(words.hinglish, words.hindi, words.english)) assertEquals(sizes[calibre.id] ?: calibre.id, text.substringBefore(' ').trimEnd('m').substringBefore('-'), "${row.id}: $text")
        }
    }

    /** Read once by a person, line by line. Whoever changes a name changes it here too, so two names can never trade places unnoticed. */
    private val read = """
        khukri | Khukri | खुखरी | Khukri
        pistol | 9 mm pistol | 9 मिमी पिस्तौल | 9 mm pistol
        smg | Carbine 9 mm | कार्बाइन 9 मिमी | 9 mm carbine
        shotgun | 12-bore pump | 12 बोर पंप | 12-bore pump
        insas | INSAS 5.56 | इंसास 5.56 | INSAS 5.56
        ak | AK 7.62 | एके 7.62 | AK 7.62
        carbine | Commando carbine 5.56 | कमांडो कार्बाइन 5.56 | Commando carbine 5.56
        lmg | MMG 7.62 (belt) | एमएमजी 7.62 (बेल्ट) | MMG 7.62 (belt)
        dmr | Nishanchi rifle 7.62 | निशानची राइफल 7.62 | Marksman rifle 7.62
        sniper | Sher Nazar .338 | शेर नज़र .338 | Sher Nazar .338
        ubgl | UBGL 40 mm | यूबीजीएल 40 मिमी | 40 mm grenade launcher
        rocket | 84 mm launcher | 84 मिमी लॉन्चर | 84 mm launcher
        ammo_9mm_ball | 9 mm saadi goli | 9 मिमी सादी गोली | 9 mm plain rounds
        ammo_9mm_subsonic | 9 mm dheemi goli | 9 मिमी धीमी गोली | 9 mm subsonic rounds
        ammo_5.56_ball | 5.56 saadi goli | 5.56 सादी गोली | 5.56 plain rounds
        ammo_5.56_ap | 5.56 kavach-bhedi goli | 5.56 कवच-भेदी गोली | 5.56 armour-piercing rounds
        ammo_5.56_tracer | 5.56 roshni goli | 5.56 रोशनी वाली गोली | 5.56 tracer rounds
        ammo_7.62_ball | 7.62 saadi goli | 7.62 सादी गोली | 7.62 plain rounds
        ammo_7.62_ap | 7.62 kavach-bhedi goli | 7.62 कवच-भेदी गोली | 7.62 armour-piercing rounds
        ammo_7.62_subsonic | 7.62 dheemi goli | 7.62 धीमी गोली | 7.62 subsonic rounds
        ammo_7.62_tracer | 7.62 roshni goli | 7.62 रोशनी वाली गोली | 7.62 tracer rounds
        ammo_12b_ball | 12-bore saada kartoos | 12 बोर सादा कारतूस | 12-bore plain shells
        ammo_12b_incendiary | 12-bore aag ka kartoos | 12 बोर आग का कारतूस | 12-bore fire shells
        ammo_12b_slug | 12-bore slug | 12 बोर स्लग | 12-bore slugs
        ammo_.338_ball | .338 saadi goli | .338 सादी गोली | .338 plain rounds
        ammo_.338_ap | .338 kavach-bhedi goli | .338 कवच-भेदी गोली | .338 armour-piercing rounds
        ammo_40mm_ball | 40 mm gola | 40 मिमी गोला | 40 mm shells
        ammo_84mm_ball | 84 mm gola | 84 मिमी गोला | 84 mm shells
        att_reddot | Red dot | रेड डॉट | Red dot sight
        att_scope2 | 2x scope | 2 गुना स्कोप | 2x scope
        att_scope4 | 4x scope | 4 गुना स्कोप | 4x scope
        att_scope8 | 8x scope | 8 गुना स्कोप | 8x scope
        att_suppressor | Silencer | साइलेंसर | Suppressor
        att_compensator | Compensator | कंपेंसेटर | Compensator
        att_choke | Choke | चोक | Choke
        att_extmag | Badi magazine | बड़ी मैगज़ीन | Extended magazine
        att_quickmag | Tez magazine | तेज़ मैगज़ीन | Quick magazine
        att_foregrip | Aage ki grip | आगे की ग्रिप | Foregrip
        att_bipod | Bipod | बाइपॉड | Bipod
        att_bayonet | Sangeen | संगीन | Bayonet
        att_ubgl | UBGL launcher | यूबीजीएल लॉन्चर | Under-barrel launcher
        frag | Hath-gola | हथगोला | Hand grenade
        smoke | Dhuaan | धुआँ | Smoke grenade
        stun | Chakachaundh | चकाचौंध | Stun grenade
        firebottle | Aag ki botal | आग की बोतल | Fire bottle
        c4 | C4 | सी4 | C4
        claymore | Claymore | क्लेमोर | Claymore
        decoy | Patakha | पटाखा | Decoy cracker
        flare | Mashaal | मशाल | Flare
        stone | Patthar | पत्थर | Stone
        vest1 | Jacket 1 | जैकेट 1 | Vest 1
        vest2 | Jacket 2 | जैकेट 2 | Vest 2
        vest3 | Jacket 3 | जैकेट 3 | Vest 3
        helmet1 | Helmet 1 | हेलमेट 1 | Helmet 1
        helmet2 | Helmet 2 | हेलमेट 2 | Helmet 2
        helmet3 | Helmet 3 | हेलमेट 3 | Helmet 3
        pack1 | Jhola 1 | झोला 1 | Pack 1
        pack2 | Jhola 2 | झोला 2 | Pack 2
        pack3 | Jhola 3 | झोला 3 | Pack 3
        dhaal | Dhaal | ढाल | Shield
        cloak | Barf ka kapda | बर्फ़ का कपड़ा | Snow cloak
        nvg | Raat ka chashma | रात का चश्मा | Night goggles
        binoculars | Doorbeen | दूरबीन | Binoculars
        rope | Rassi | रस्सी | Rope
        jammer | Jammer | जैमर | Jammer
        cutter | Taar-kaat | तार-काट | Wire cutter
        designator | Nishan-batti | निशान-बत्ती | Target marker
        flaregun | Flare gun | फ्लेयर गन | Flare gun
        mine | Zameeni bomb | बारूदी सुरंग | Mine
        radio | Radio | रेडियो | Radio
        bandage | Patti | पट्टी | Bandage
        firstaid | First-aid | फ़र्स्ट-एड | First aid
        medkit | Medkit | मेडकिट | Medkit
        chai | Chai ka thermos | चाय का थर्मस | Flask of tea
        painkiller | Dard ki goli | दर्द की गोली | Painkiller
        adrenaline | Adrenaline | एड्रेनालिन | Adrenaline
        heatpack | Garmi ka packet | गर्मी का पैकेट | Heat pack
        intel | Khufia kaagaz | ख़ुफ़िया काग़ज़ | Secret papers
        key | Chaabi | चाबी | Key
    """.trimIndent()

    @Test
    fun `Loot · every name stands with its own thing in all three languages`() {
        val now = (ITEM_ROWS.map { it.id } + "intel" + "key").associateWith { id -> checkNotNull(itemName(id)).run { listOf(hinglish, hindi, english) } }
        assertEquals(read.lines().map { it.split(" | ") }.associate { it.first() to it.drop(1) }, now)
    }

    @Test
    fun `Loot · a refusal says what stopped him in all three languages`() {
        assertEquals(Words("Jhole mein jagah nahi", "झोले में जगह नहीं", "No room in the pack"), refusalText(Refusal.HEAVY))
        assertEquals(Words("Isse zyada nahi utha sakte", "इससे ज़्यादा नहीं उठा सकते", "You can't carry any more of these"), refusalText(Refusal.LIMIT))
    }
}
