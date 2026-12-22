# Claude assignments

75 complete phases · 2,250 implementation pockets. Open the earliest eligible Claude phase from the [read-only queue](QUEUE.md).

| Phase | Assignment | Prerequisite phases | Primary area |
|---|---|---|---|
| [N002](phases/N002.md) | Kotlin world and deterministic clock | Open | `native/rules/` |
| [N006](phases/N006.md) | Movement posture and stamina | N002 N003 | `native/rules/` |
| [N007](phases/N007.md) | Sight lines and cover | N006 | `native/rules/` |
| [N008](phases/N008.md) | Aim and permission to fire | N007 | `native/rules/` |
| [N009](phases/N009.md) | Ammunition and reloads | N008 | `native/rules/` |
| [N010](phases/N010.md) | Damage and survival | N009 | `native/rules/` |
| [N011](phases/N011.md) | Loot and equipment | N010 | `native/rules/` |
| [N012](phases/N012.md) | Peeking rolling and climbing | N011 | `native/rules/` |
| [N018](phases/N018.md) | Human proportions and the soldier rig | N004 N006 | `native/actors/` |
| [N019](phases/N019.md) | Weight contact and locomotion | N018 N012 N014 | `native/actors/` |
| [N020](phases/N020.md) | Weapon handling and hit reactions | N019 N009 | `native/actors/` |
| [N021](phases/N021.md) | Perception and sound | N007 N012 N014 | `native/ai/n021/` |
| [N022](phases/N022.md) | Routines and alert states | N021 | `native/ai/n022/` |
| [N023](phases/N023.md) | Cover and counterfire | N022 N020 | `native/ai/n023/` |
| [N024](phases/N024.md) | Pressure and flanking | N023 | `native/ai/n024/` |
| [N025](phases/N025.md) | Squad communication | N024 | `native/ai/n025/` |
| [N026](phases/N026.md) | Morale surrender and dignity | N025 | `native/ai/n026/` |
| [N027](phases/N027.md) | The encounter director | N026 | `native/ai/n027/` |
| [N034](phases/N034.md) | Checkpoint persistence | N012 N027 | `native/rules/save/ and native/checkpoint-adapter/` |
| [N039](phases/N039.md) | Pehli Raat at Chowki 7 | N030 N036 N037 N038 | `native/firstnight/n039/` |
| [N041](phases/N041.md) | First contact and preparation | N040 | `native/firstnight/n041/` |
| [N043](phases/N043.md) | The radio and the rooftop | N042 | `native/firstnight/n043/` |
| [N044](phases/N044.md) | Loss explanations and fair retries | N043 | `native/firstnight/n044/` |
| [N045](phases/N045.md) | Pacing and scarcity | N043 N044 | `native/firstnight/n045/` |
| [N046](phases/N046.md) | Combat replay integrity | N045 | `native/firstnight/n046/` |
| [N053](phases/N053.md) | Khukri and melee | N050 | `native/gear/n053/` |
| [N054](phases/N054.md) | 9 mm pistol | N053 | `native/gear/n054/` |
| [N056](phases/N056.md) | 12 bore pump | N053 | `native/gear/n056/` |
| [N058](phases/N058.md) | AK 7.62 | N053 | `native/gear/n058/` |
| [N060](phases/N060.md) | Belt fed MMG | N053 | `native/gear/n060/` |
| [N062](phases/N062.md) | Sher Nazar | N053 | `native/gear/n062/` |
| [N064](phases/N064.md) | Weapon attachments | N054 N055 N056 N057 N058 N059 N060 N061 N062 N063 | `native/gear/n064/` |
| [N065](phases/N065.md) | Special ammunition | N064 | `native/gear/n065/` |
| [N067](phases/N067.md) | Area effects and tools | N066 | `native/gear/n067/` |
| [N069](phases/N069.md) | Portable shield | N068 | `native/gear/n069/` |
| [N070](phases/N070.md) | Healing and recovery | N068 | `native/gear/n070/` |
| [N073](phases/N073.md) | Containers and loot tables | N065 N067 N069 N070 N071 N072 | `native/gear/n073/` |
| [N074](phases/N074.md) | Pehredar | N073 | `native/ai/n074/` |
| [N075](phases/N075.md) | Bandookchi | N074 | `native/ai/n075/` |
| [N076](phases/N076.md) | Dhaava | N074 | `native/ai/n076/` |
| [N079](phases/N079.md) | Nishanchi | N074 | `native/ai/n079/` |
| [N081](phases/N081.md) | Radio operator | N074 | `native/ai/n081/` |
| [N083](phases/N083.md) | Drone operator | N074 | `native/ai/n083/` |
| [N085](phases/N085.md) | Bhaari | N074 | `native/ai/n085/` |
| [N086](phases/N086.md) | Villagers hostages and companions | N075 N076 N077 N078 N079 N080 N081 N082 N083 N084 N085 | `native/features/n086/` |
| [N089](phases/N089.md) | Environmental hazards | N088 N067 | `native/features/n089/` |
| [N091](phases/N091.md) | Mission objectives | N086 N087 | `native/features/n091/` |
| [N092](phases/N092.md) | Bosses and vehicles | N091 N089 N090 | `native/features/n092/` |
| [N094](phases/N094.md) | Rescue navigation | N093 | `native/features/n094/` |
| [N095](phases/N095.md) | Objective recovery paths | N094 | `native/features/n095/` |
| [N096](phases/N096.md) | Squads under load | N093 | `native/ai/n096/` |
| [N098](phases/N098.md) | Cliffs bridges and traversal | N097 | `native/features/n098/` |
| [N100](phases/N100.md) | Snow tracks and disturbed ground | N098 | `native/features/n100/` |
| [N104](phases/N104.md) | Companion and civilian dignity | N094 | `native/features/n104/` |
| [N105](phases/N105.md) | Foot placement on broken ground | N098 | `native/actors/` |
| [N106](phases/N106.md) | Recovery and equipment motion | N105 | `native/actors/` |
| [N110](phases/N110.md) | Expedition continuity | N109 | `native/features/n110/` |
| [N111](phases/N111.md) | Inventory and checkpoint migration | N095 N110 | `native/features/n111/` |
| [N114](phases/N114.md) | Mission admission tools | N104 N108 N111 N112 N113 | `native/features/n114/` |
| [N116](phases/N116.md) | Gaon Ki Talaash | N115 | `native/operations/op02/` |
| [N118](phases/N118.md) | Baaz Ki Nazar | N117 | `native/operations/op04/` |
| [N120](phases/N120.md) | Pul Par Kabza | N119 | `native/operations/op06/` |
| [N122](phases/N122.md) | Lohaa | N121 | `native/operations/op08/` |
| [N124](phases/N124.md) | Top Wala Morcha | N123 | `native/operations/op10/` |
| [N126](phases/N126.md) | Saaya | N125 | `native/operations/op12/` |
| [N128](phases/N128.md) | Barood Ki Gufa | N127 | `native/operations/op14/` |
| [N130](phases/N130.md) | Aakhri Pul | N129 | `native/operations/op16/` |
| [N132](phases/N132.md) | Bunker Dar Bunker | N131 | `native/operations/op18/` |
| [N134](phases/N134.md) | Sargana | N133 | `native/operations/op20/` |
| [N136](phases/N136.md) | Landing loot and squads | N135 | `native/solo/n136/` |
| [N137](phases/N137.md) | Storm and supply drops | N136 | `native/solo/n137/` |
| [N140](phases/N140.md) | People radio and letters | N139 | `native/features/n140/` |
| [N141](phases/N141.md) | Rank and skills | N134 N138 | `native/features/n141/` |
| [N143](phases/N143.md) | Records medals and challenges | N141 | `native/features/n143/` |
| [N144](phases/N144.md) | Training and difficulty | N142 N143 | `native/features/n144/` |
