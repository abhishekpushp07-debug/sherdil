# Drone wala (`dronewala`)

Health 80, vest level 0, weapon `pistol`, skill 0.4, reaction 1.2 s, vision 45 m in a 110 degree cone, speed 3.6 m/s, squad role `crew`.

- **Does:** Flies a scout drone that marks you for everyone, and a diving drone that explodes (2 s buzz, 4 m).
- **Tell:** A rising whine overhead; a red blink on the diver.
- **Weakness:** Drones have 30 health; kill the operator and they drop; trees and roofs hide you.
- **Drops:** pistol, drone battery (sells), tablet (intel)
- **Look:** tablet in hand, case on the ground, drones overhead
- **When unaware:** routine `work`: watches the tablet while the scout flies its loop. Looks around every 20 to 40 s for 2 s, with a warning 1 s before.
- **His act (the event his tell announces):** `dive`
- **In operations:** 10, 13, 19
