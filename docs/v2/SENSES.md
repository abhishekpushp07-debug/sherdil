# How enemies see and hear

- **detect_seconds:** time for one enemy to fully notice a standing, still soldier in daylight inside his cone: 0.4 s at 10 m, 1.2 s at 30 m, 3.0 s at 45 m (his range); beyond range never
- **stance:** crouched x2 time and range x0.75; prone x4 time and range x0.5; prone and still in grass, bush or snow with cloak: unseen beyond 8 m
- **movement:** walking x0.8 time, running x0.5, sprinting x0.3
- **light:** dusk range x0.8; night x0.5; within 10 m of a lamp or fire: full; storm or blizzard x0.4; fog x0.6; smoke blocks
- **noise:** crouch-walk 2.5 m, walk 6, run 14, sprint 20, prone 1; snow x1.2, wood floor x1.5, grass x0.8; door opened quietly 4, kicked 25; container 8 to 15; glass 20; blast 150; gunshot: the weapon's noise number
- **states:** routine -> suspicious (goes to look, 8 to 12 s) -> alert (weapon up, searches in pairs, 30 to 45 s) -> combat -> lost (search) -> routine at a higher base
- **share:** a shout alerts squadmates within 25 m; a radio man after 8 s of combat calls one squad that arrives in 40 to 60 s from a map edge
