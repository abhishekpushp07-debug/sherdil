import { vision } from '../../core/combat.ts';
import { DT, WEAPONS } from '../../core/data/arsenal.ts';
import type { World } from '../../core/types.ts';
import { yaw } from './camera.ts';
import type { TravelPose } from './soldier-motion.ts';

const shortest = (angle: number) => Math.atan2(Math.sin(angle), Math.cos(angle));
const limit = (v: number, max: number) => Math.min(max, Math.max(-max, v));

// Anticipate a switch only within the current INSAS range and visibility.
// The actual shot always takes precedence, including a target killed this tick.
function readyBearing(w: World): number | undefined {
  if (!w.p.weapons.insas || w.status !== 'playing') return;
  let best = Math.min(WEAPONS.insas.range, vision(w)) ** 2;
  let x = 0, z = 0;
  for (const e of w.enemies) {
    if (e.hp <= 0) continue;
    const dx = e.pos.x - w.p.pos.x, dz = e.pos.y - w.p.pos.y;
    const d = dx*dx + dz*dz;
    if (d < best && d > 0) { best = d; x = dx; z = dz; }
  }
  return x || z ? Math.atan2(-x,-z) : undefined;
}

export function playerHeading(w: World, gait: TravelPose, heading: number, elapsed: number,
  since: number, moving: boolean, travelX: number, travelZ: number): number {
  const firing = since === 0;
  const aim = since < .10 ? yaw(w.p.face) : readyBearing(w);
  // Opposing steps cancel in the filtered travel vector. Keep the last heading
  // until the player commits to a direction, including between short retries.
  const travel = moving && since > .35 && travelX*travelX + travelZ*travelZ > .30;
  const target = aim ?? (travel ? Math.atan2(-travelX,-travelZ) : elapsed ? heading : yaw(w.p.face));
  let shoulders = heading + (gait.twist ?? 0);
  if (!elapsed) heading = shoulders = target;

  // Shoulders lead the hips. Turn faster only in the last few ticks of a
  // handover, and bring the feet around if a real shot exceeds the twist limit.
  const ticks = elapsed / DT;
  const urgent = firing || w.p.cd.insas <= 2*DT;
  const rate = aim === undefined ? .26 : urgent ? .66 : .35;
  heading += limit(shortest(target-heading) * Math.min(1,ticks*.42), ticks*rate);
  const lead = shortest(target-shoulders);
  shoulders += firing ? lead : limit(lead * Math.min(1,ticks*.66), ticks*rate*1.5);
  const twist = shortest(shoulders-heading);
  gait.twist = limit(twist,1.04);
  if (firing) heading += twist - gait.twist;
  return heading;
}
