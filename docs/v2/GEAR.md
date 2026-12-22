# Ammunition, attachments, throwables, gear, medicine

## Calibres
| Calibre | Weight a round | Most carried |
|---|---|---|
| 9mm | 0.3 | 120 |
| 5.56 | 0.5 | 150 |
| 7.62 | 0.6 | 150 |
| 12b | 1.2 | 30 |
| .338 | 1.5 | 20 |
| 40mm | 8 | 4 |
| 84mm | 20 | 2 |

## Ammunition types
| id | Name | Calibres | Tier | Effect |
|---|---|---|---|---|
| ball | Saadi goli | 9mm, 5.56, 7.62, 12b, .338 | aam | The plain round. Every number in the weapon table is for this. |
| ap | Kavach-bhedi (AP) | 5.56, 7.62, .338 | durlabh | Armour absorbs half as much; penetration +1; damage -5%. Goes through a raised shield at 40% damage. |
| subsonic | Dheemi goli (subsonic) | 9mm, 7.62 | achha | Noise x0.5, and with a suppressor unheard beyond 8 m; range -15%; damage -10%. |
| tracer | Roshni goli (tracer) | 5.56, 7.62 | aam | After the first shot at a target, settle time -30% and suppression +50%; every enemy who sees the streak learns where you are. |
| incendiary | Aag ka kartoos | 12b | durlabh | Burns for 8 a second for 4 s; sets wood, tents and grass alight; light gives you away at night. |
| slug | Slug | 12b | achha | One 95-damage ball instead of pellets; r_opt 25 m, r_max 50 m; penetration 1. |

## Attachments
| id | Slot | Fits | Effect |
|---|---|---|---|
| reddot | sight | smg, insas, ak, carbine, lmg | settle -25% |
| scope2 | sight | smg, insas, ak, carbine, lmg, dmr | r_opt +25%, r_max +15% |
| scope4 | sight | insas, ak, carbine, lmg, dmr, sniper | r_opt +50%, r_max +30%, settle +10%, head chance x1.5 when still |
| scope8 | sight | dmr, sniper | r_opt +80%, r_max +40%, settle +20%, head chance x2 when still; a glint enemies can see |
| suppressor | muzzle | pistol, smg, dmr, sniper | noise x0.25, no muzzle flash, range -10% |
| compensator | muzzle | smg, insas, ak, carbine | bloom per shot -25% |
| choke | muzzle | shotgun | r_opt +3 m, r_max +4 m |
| extmag | mag | pistol, smg, insas, ak, carbine, dmr, shotgun | magazine +50% (rounded up), weight +2 |
| quickmag | mag | pistol, smg, insas, ak, carbine, dmr | reload -30% |
| foregrip | grip | insas, carbine | bloom recover +30% |
| bipod | bipod | lmg, sniper | prone: stance bonus 1.5 instead of 1.3 and bloom -40% |
| bayonet | under | insas, ak | rifle melee does 75 |
| ubgl | under | insas, ak | adds the 40 mm launcher as a hand-fired second trigger |

## Throwables
| id | Name | Carry | Effect |
|---|---|---|---|
| frag | Hath-gola | 4 | 150 damage at the centre falling to 0 at 6 m. Fuse 3.5 s; can be cooked up to 3 s. Noise 150 m. |
| smoke | Dhuaan | 3 | A 6 m cloud for 15 s that blocks sight both ways. Enemies fire blind at 15% accuracy. |
| stun | Chakachaundh | 3 | Blinds and deafens everyone within 7 m who faces it for 4 s, the soldier included. |
| firebottle | Aag ki botal | 2 | A 4 m fire for 8 s doing 15 a second; flushes cover; spreads to wood and dry grass. |
| c4 | C4 | 3 | Placed by hand in 2 s, set off by remote. 300 damage, 7 m. Needed for marked targets. |
| claymore | Claymore | 2 | Faces one way. A 60 degree, 12 m cone, 200 damage, triggered by enemies only. |
| decoy | Patakha | 3 | Crackles like rifle fire for 6 s; enemies within 40 m investigate it. |
| flare | Mashaal | 2 | Lights 30 m for 20 s for both sides; warms like a fire for cold; white-outs night vision. |
| stone | Patthar | 99 | Always available. A 12 m noise where it lands. |

## Gear
| id | Name | Tier | Weight | Effect |
|---|---|---|---|---|
| vest1 | Jacket 1 | aam | 12 | absorbs 30% of body damage; durability 120 |
| vest2 | Jacket 2 | achha | 16 | absorbs 40%; durability 170 |
| vest3 | Jacket 3 | durlabh | 22 | absorbs 55%; durability 240 |
| helmet1 | Helmet 1 | aam | 6 | absorbs 30% of head damage; durability 80 |
| helmet2 | Helmet 2 | achha | 8 | absorbs 40%; durability 150 |
| helmet3 | Helmet 3 | durlabh | 10 | absorbs 55%; durability 230; survives one .338 head hit |
| pack1 | Jhola 1 | aam | 0 | capacity 150 (75 without a pack) |
| pack2 | Jhola 2 | achha | 0 | capacity 200 |
| pack3 | Jhola 3 | durlabh | 0 | capacity 270 |
| dhaal | Dhaal | durlabh | 30 | raised: blocks bullets in a 120 degree front arc, durability 400, speed x0.6, pistol or SMG only |
| cloak | Barf ka kapda | achha | 4 | on snow, detection range x0.6 |
| nvg | Raat ka chashma | durlabh | 5 | sees in the dark to 60 m; whites out for 2 s near fire, flares and blasts |
| binoculars | Doorbeen | achha | 4 | a 10 times view out to 300 m; tags up to 5 enemies in it for 30 s; cannot fire while they are up; tagged enemies show through fog and on the map |
| rope | Rassi | achha | 8 | climbs marked cliffs and bridge trusses; 6 stamina a second while climbing |
| jammer | Jammer | durlabh | 6 | for 60 s no enemy radio call gets through; one use |
| cutter | Taar-kaat | aam | 3 | cuts fences in 2 s without noise; disarms tripwires in 0.5 s |
| designator | Nishan-batti | khaas | 7 | marks a target for our guns: a 12 m barrage lands after 8 s; danger-close hurts you too |
| flaregun | Flare gun | khaas | 6 | one shot calls a supply drop to where it lands in 25 s; everyone sees it |

## Medicine
| id | Name | Tier | Effect |
|---|---|---|---|
| bandage | Patti | aam | +15 over 4 s, never above 75; carry 5 |
| firstaid | First-aid | achha | to 75 in 6 s |
| medkit | Medkit | durlabh | to 100 in 8 s |
| chai | Chai ka thermos | aam | for 60 s: +1 health a second, +6% speed, cold damage paused |
| painkiller | Dard ki goli | achha | for 90 s: +0.7 health a second, bloom -15% |
| adrenaline | Adrenaline | durlabh | at 0 health you are downed, not dead; self-revive in 6 s to 30 health; one per mission |
| heatpack | Garmi ka packet | aam | pauses cold damage for 90 s |

## The soldier
| Number | Value |
|---|---|
| hp | 100 |
| walk | 2.2 |
| run | 4.2 |
| sprint | 6.0 |
| crouch | 1.3 |
| prone | 0.6 |
| stamina | 100 |
| sprint_cost | 12 |
| roll_cost | 35 |
| refill | 14 |
| roll | (3.5, 0.5, 0.7) |
| swap | (0.4, 0.9) |
| slots | 2 long, 1 sidearm, khukri, 4 throwable kinds, 1 gadget in hand |

## Rarity tiers
| Tier | Colour | Shape |
|---|---|---|
| aam | grey | round |
| achha | green | square |
| durlabh | blue | diamond |
| khaas | gold | star |

## Cover
| id | Height | Material | Health (0 = never breaks) |
|---|---|---|---|
| sandbag_wall | low | sandbag | 0 |
| stone_wall_low | low | stone | 0 |
| stone_wall_high | high | stone | 0 |
| boulder | high | stone | 0 |
| rock | low | stone | 0 |
| log_pile | low | wood | 200 |
| crate | low | wood | 120 |
| fence | low | wood | 80 |
| tin_sheet | high | tin | 100 |
| hut_wall | wall | thinwall | 250 |
| brick_wall | wall | stone | 0 |
| tree | high | wood | 0 |
| wreck | high | steel | 0 |
| ice_block | low | ice | 150 |
| berm | low | earth | 0 |

Lowest penetration class that passes a material at 50% damage: wood 1, tin 1, ice 1, thinwall 2, steel 3, sandbag never, stone never, earth never.

## Weather
| id | Vision | Sound | Stamina refill | Cold a second |
|---|---|---|---|---|
| clear | 1.0 | 1.0 | 1.0 | 0 |
| dusk | 0.8 | 1.0 | 1.0 | 0 |
| night | 0.5 | 1.0 | 1.0 | 0 |
| fog | 0.6 | 0.9 | 1.0 | 0 |
| blizzard | 0.4 | 0.6 | 0.8 | 1.0 |
| storm | 0.4 | 0.5 | 0.8 | 1.0 |
