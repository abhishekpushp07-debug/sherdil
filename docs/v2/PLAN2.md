# Plan 2

Plan 1 (specs/P001 to P100) built a survivor-arena: 78 phases were finished. The owner played it and asked for a different game. **Plan 1 is closed.** Phases P052 to P100 are superseded and must not be continued.
Plan 2 is `specs/S001` to `specs/S100`: 100 phases of 25 pockets. Work only there. Read `AGENTS.md` first.

## Takeover

`specs/S001` to `specs/S100` is the only active plan. Run `node tools/next-pocket.ts` to read the next task. The [five design phases](../expedition/README.md) give the intended player experience and future checks. The one-time integration below was completed in `9e3fbe70` with the last patrol build at `86367761`.

## Before the first pocket
This branch (`sherdil-2`) was cut from `codex/sherdil` at commit 6d7d0739 (22 December 2026). If `codex/sherdil` has newer commits, merge it into this branch once, before pocket S001.01; on a conflict in `AGENTS.md` or `.agents/skills/` keep this branch's version. After that, never merge Plan 1 work again.

## What stays
The 3D field, the soldier and enemy models, the title, home, shop, medals, records, save, sound engine, three languages, tools and tests. The old rules in `src/core` stay until phase 98 removes them.

## Tracks
| Phases | Track | What |
|---|---|---|
| S001 to S010 | Neenv | The new rules of the game, built beside the old ones. |
| S011 to S017 | Dushman ka dimaag | Enemies that see, hear, think and work together. |
| S018 to S022 | Pehla tukda | One whole mission you can play and judge. |
| S023 to S024 | Film | The 90-second opening. |
| S025 to S037 | Hathiyaar | Twelve weapons, attachments and special rounds. |
| S038 to S045 | Saamaan aur bachav | Grenades, armour, shield, medicine, stealth kit, tools, loot. |
| S046 to S058 | Dushman ki fauj | Twelve kinds of enemy, and the people you protect. |
| S059 to S064 | Duniya | Maps, weather, traps, a living world, objectives, bosses. |
| S065 to S084 | Kahani | The twenty operations. |
| S085 to S088 | Akela Sher | The single-player royale. |
| S089 to S094 | Kahani aur tarakki | Films, people, rank, skills, medals, modes. |
| S095 to S100 | Chamak aur release | Sound, motion, HUD, speed, the full test, the store. |

## The two gates the owner must pass
- **S022**: he plays Operation 1 in the new rules and says go or no-go.
- **S099**: he plays the campaign and Akela Sher; the scorecard is counted.

## Phases
| Phase | Title |
|---|---|
| S001 | Naya plan, naye auzaar |
| S002 | Naye niyam ka dhaancha |
| S003 | Chalna, jhukna, letna, thakaan |
| S004 | Nazar ki rekha aur aad |
| S005 | Nishana aur apne-aap goli |
| S006 | Goli aur reload |
| S007 | Chot ka hisaab |
| S008 | Loot aur jhola |
| S009 | Aad lena, jhaankna, lot lagana |
| S010 | Har screen: landscape aur khula Fold |
| S011 | Dushman ki aankh aur kaan |
| S012 | Dincharya aur haalat |
| S013 | Ladne ka dhang: aad aur vaar |
| S014 | Ladne ka dhang: gherna aur dabaav |
| S015 | Toli, shor aur radio |
| S016 | Hausla, haar aur izzat |
| S017 | Nirdeshak aur kathinai |
| S018 | Naya khel 3D me |
| S019 | HUD 2.0 |
| S020 | Control 2.0 |
| S021 | Tukda: Chowki 7 |
| S022 | Tukde ka darwaza |
| S023 | Film ka engine |
| S024 | Pehli film: 90 second |
| S025 | Khukri aur haath ki ladai |
| S026 | Hathiyaar: 9 mm Pistol |
| S027 | Hathiyaar: Carbine 9 mm |
| S028 | Hathiyaar: 12-bore Pump |
| S029 | Hathiyaar: INSAS 5.56 |
| S030 | Hathiyaar: AK 7.62 |
| S031 | Hathiyaar: Commando Carbine 5.56 |
| S032 | Hathiyaar: MMG 7.62 (belt) |
| S033 | Hathiyaar: Nishanchi Rifle 7.62 |
| S034 | Hathiyaar: Sher Nazar .338 |
| S035 | UBGL aur 84 mm |
| S036 | Attachment |
| S037 | Khaas goli |
| S038 | Hath-gola, dhuaan, chakachaundh |
| S039 | Aag, C4, claymore, patakha, mashaal |
| S040 | Jacket, helmet, jhola: level aur durlabhta |
| S041 | Dhaal |
| S042 | Dawai, taaqat, gir kar uthna |
| S043 | Chhupne ka saamaan |
| S044 | Auzaar |
| S045 | Peti, durlabhta aur loot ki taalika |
| S046 | Dushman: Pehredar |
| S047 | Dushman: Bandookchi |
| S048 | Dushman: Dhaava |
| S049 | Dushman: Gola-baaz |
| S050 | Dushman: Machine-gun wala |
| S051 | Dushman: Nishanchi |
| S052 | Dushman: Dhaal wala |
| S053 | Dushman: Radio wala |
| S054 | Dushman: Top wale |
| S055 | Dushman: Drone wala |
| S056 | Dushman: Sardar |
| S057 | Dushman: Bhaari |
| S058 | Gaonwale, bandhak aur saathi |
| S059 | Naksha banane ka saamaan |
| S060 | Din-raat aur mausam |
| S061 | Jaal aur khatre |
| S062 | Zinda duniya |
| S063 | Maqsad ka dhaancha |
| S064 | Sardar ka dhaancha aur gaadi |
| S065 | Operation 1: Pehli Raat |
| S066 | Operation 2: Gaon Ki Talaash |
| S067 | Operation 3: Rasad Ka Raasta |
| S068 | Operation 4: Baaz Ki Nazar |
| S069 | Operation 5: Raat Ka Shikar |
| S070 | Operation 6: Pul Par Kabza |
| S071 | Operation 7: Bandhak Bachao |
| S072 | Operation 8: Lohaa |
| S073 | Operation 9: Chadhai |
| S074 | Operation 10: Top Wala Morcha |
| S075 | Operation 11: Safed Andhera |
| S076 | Operation 12: Saaya |
| S077 | Operation 13: Us Paar |
| S078 | Operation 14: Barood Ki Gufa |
| S079 | Operation 15: Andheri Ghaati |
| S080 | Operation 16: Aakhri Pul |
| S081 | Operation 17: Top Ka Jawab |
| S082 | Operation 18: Bunker Dar Bunker |
| S083 | Operation 19: Aakhri Raat |
| S084 | Operation 20: Sargana |
| S085 | Bada naksha |
| S086 | Utarna, loot aur toliyan |
| S087 | Toofan, gola-baari, hawai rasad |
| S088 | Aakhri ghera, jeet aur roz ka naksha |
| S089 | Paanch hisson ki filmein aur do ant |
| S090 | Kirdaar, radio aur chitthiyan |
| S091 | Rank aur hunar |
| S092 | Maharat, dukaan aur roop |
| S093 | Medal, roz ke kaam aur record board |
| S094 | Mode: Morcha, Abhyas, kathinai, chunauti |
| S095 | Awaaz 2.0 |
| S096 | Harkat, asar aur jeet ka pal |
| S097 | Saaf HUD, bhasha aur sahuliyat |
| S098 | Raftaar aur purana khel hatana |
| S099 | Poora khel bot se, phir tumse |
| S100 | Android, Fold, store aur release |
