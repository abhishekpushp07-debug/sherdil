import { DT, PLAYER, SAATHI_SPEED, WEAPON_IDS, WEAPONS } from '../../core/data/arsenal.ts';
import { clamp } from '../../core/geom.ts';
import type { GameEvent, Vec, World } from '../../core/types.ts';
import type { SoldierLook } from '../draw.ts';
import { follow, METRE, valleyCamera, yaw } from './camera.ts';
import type { TravelPose } from './soldier-motion.ts';
import { playerHeading } from './player-turn.ts';
import { muzzleFlash } from './soldier-rifle.ts';
import { soldierArmour } from './soldier-armour.ts';
import { makePlayerSoldier } from './soldier.ts';

type Figure = Pick<ReturnType<typeof makePlayerSoldier>, 'root' | 'pose' | 'dispose'>;
const fired = (event: GameEvent) => event.type === 'fire';

// Only the simulation clock moves the skeleton. Redrawing a pause frame is idempotent.
export function performer(figure: Figure, offset = 0, reducedMotion = false) {
  let last = -1, lastFire = -100, lastAlert = -100, run = 0, cooldown = 0;
  let gait: TravelPose | undefined;
  let travelX = 0, travelZ = -1, travelSpeed = 0;
  const root = figure.root;
  function reset(): void {
    last = -1;
    lastFire = lastAlert = -100;
    cooldown = run = 0;
    gait = undefined;
    travelX = travelSpeed = 0;
    travelZ = -1;
  }
  // Return true on the first recoil tick, including repeat draws of that tick.
  function place(
    tick: number, pos: Vec, face: number, cd: number, carrying = false,
    travelGait = false, turnMode: 'travel' | 'aim' | 'ally' = 'travel', lookout?: 'quiet' | 'fire', brace = 0,
    player?: World, assistance = 0,
  ): boolean {
    // A loss or revival can change the stance without advancing simulation time.
    const poseBrace = Math.max(brace, assistance);
    if (tick === last && (gait?.brace ?? 0) === poseBrace) return last === lastFire;
    if (tick < last) reset();
    const braced = brace === 1;
    if (braced) {
      run = travelSpeed = 0;
      lastFire = -100;
      lastAlert = tick;
    }
    const x = pos.x / METRE, z = pos.y / METRE;
    const dx = x - root.position.x, dz = z - root.position.z;
    const elapsed = last < 0 ? 0 : (tick - last) * DT;
    const distance = Math.hypot(dx, dz);
    const moving = !braced && elapsed > 0 && distance > 0.001;
    const pace = turnMode === 'ally' ? SAATHI_SPEED : PLAYER.speed;
    const speed = moving ? Math.min(1, distance * METRE / (elapsed * pace)) : 0;
    // A 100 ms retry polls for targets. Only a real shot starts recoil.
    if (!braced && cd > 0.1 && cd > cooldown) lastFire = tick;
    const since = (tick - lastFire) * DT;
    const recoil = Math.max(0, 1 - since / 0.16);
    const heading = root.rotation.y;
    let lead = 0;
    if (!player || braced) {
      const direction = travelGait && turnMode === 'travel' && moving && since > .35 ? Math.atan2(dz, dx) : face;
      const turn = yaw(direction) - root.rotation.y;
      const blend = elapsed && !braced ? Math.min(1, 20 * elapsed) : 1;
      let step = Math.atan2(Math.sin(turn), Math.cos(turn)) * blend;
      if (turnMode === 'ally' && elapsed) {
        // A new shared bearing can be behind the formation. Let shoulders
        // lead a bounded pivot, leaving the stride on its distance clock.
        step = clamp(step, -9*elapsed, 9*elapsed);
        if (!reducedMotion) {
          const prior = gait?.lead ?? 0;
          const gap = turn - prior;
          const upper = Math.atan2(Math.sin(gap),Math.cos(gap)) * blend;
          lead = clamp(prior + clamp(upper,-22*elapsed,22*elapsed) - step, -.78, .78);
        }
      }
      root.rotation.y += step;
    }
    root.position.set(x, 0, z);
    const response = Math.min(1, elapsed * 14);
    run += (speed - run) * response;
    if (run < 0.01) run = 0;
    if (travelGait) {
      gait ??= { phase: 0, cycleLength: 0, stance: 0.53, x: 0, z: -1, blend: 0, reducedMotion };
      if (moving) {
        const redirect = travelSpeed > 0 ? response : 1;
        travelX += (dx / distance - travelX) * redirect;
        travelZ += (dz / distance - travelZ) * redirect;
        travelSpeed = speed;
        gait.cycleLength = 0.48 + 2.55 * run;
        gait.phase = (gait.phase + distance / gait.cycleLength) % 1;
      }
      if (player && !braced) {
        root.rotation.y = playerHeading(player, gait, root.rotation.y, elapsed, since, moving, travelX, travelZ);
      } else if (player) gait.twist = 0;
      if (turnMode === 'ally') {
        gait.lead = lead;
        const want = since > .42 ? 1 : 0;
        const ease = gait.atEase ?? want;
        gait.atEase = ease + clamp(want - ease, -8 * elapsed, 3 * elapsed);
      }
      const cos = Math.cos(root.rotation.y), sin = Math.sin(root.rotation.y);
      if ((player || turnMode === 'ally') && !reducedMotion) {
        // Express a single normal stride increment in the new local frame.
        // A stop, seek or large displacement releases both contact points.
        const frame = gait.support ??= { x: 0, z: 0, turn: 0, active: false, toe: turnMode === 'ally' };
        const stride = player ? PLAYER.speed * DT * 1.25 / METRE : SAATHI_SPEED * DT / METRE + 1e-6;
        frame.active = moving && !brace && elapsed === DT && distance <= stride;
        frame.x = cos*dx - sin*dz;
        frame.z = sin*dx + cos*dz;
        frame.turn = root.rotation.y - heading;
      }
      gait.x = cos * travelX - sin * travelZ;
      gait.z = sin * travelX + cos * travelZ;
      // Cross-steps have less reach than a forward stride with a rolling toe.
      if (moving) gait.stance = 0.53 - (0.275 - 0.045 * Math.max(0, -gait.z)) * run;
      gait.blend = travelSpeed > 0 ? Math.min(1, run / travelSpeed) : 0;
      gait.brace = poseBrace;
      if (lookout && !reducedMotion && !brace) {
        // A retry at 0.1 is quiet. Any weapon firing, even without INSAS recoil,
        // draws the gaze straight back and delays the next glance.
        if (moving || carrying || assistance > 0 || cd > .1 || lookout === 'fire') lastAlert = tick;
        const clear = !run && (tick - lastAlert) * DT > .85;
        gait.watch = Math.min(1, Math.max(0, (gait.watch ?? 0) + elapsed * (clear ? 3 : -5)));
      } else gait.watch = 0;
      const time = lookout && reducedMotion ? 0 : tick * DT + offset;
      figure.pose(time, run, recoil, carrying, gait);
    } else {
      figure.pose(tick * DT + offset, run, recoil, carrying);
    }
    last = tick;
    cooldown = cd;
    return last === lastFire;
  }
  const atRest = () => gait?.watch === 1 && !gait.brace;
  return { root, place, reset, atRest };
}

export function playerView(reducedMotion = false, look?: SoldierLook) {
  const camera = valleyCamera();
  const player = performer(makePlayerSoldier(look), 0, reducedMotion);
  player.root.name = 'player';
  const equip = soldierArmour(player.root);
  const flash = reducedMotion ? undefined : muzzleFlash();
  if (flash) player.root.getObjectByName('rifle')!.add(flash);
  const prior = new Float64Array(WEAPON_IDS.length);
  let assistance = 0, assistanceTick = -1;
  function shot(p: World['p'], events: GameEvent[]): boolean {
    // Effects and audio can drain the events before this frame. Only a rise
    // above the retry timer signals a new shot. Orbit also resets on misses.
    let active = events.some(fired);
    for (let i = 0; i < WEAPON_IDS.length; i++) {
      const id = WEAPON_IDS[i]!;
      if (id === 'insas' || WEAPONS[id].pattern === 'orbit') continue;
      const cd = p.cd[id];
      if (p.weapons[id] && cd > .1 && cd > prior[i]!) active = true;
      prior[i] = cd;
    }
    return active;
  }
  function update(world: World, closeView = false, rescueSupport = 0): void {
    const { m, p, tick, events, status, revived, safe } = world;
    equip(p.passives);
    follow(camera, p.pos, m.id === 1 && !reducedMotion ? tick : undefined, closeView);
    const lookout = !reducedMotion && shot(p, events) ? 'fire' : 'quiet';
    // Rise during the first half-second of the three-second protection window.
    const brace = status === 'lost' && p.hp <= 0 ? 1
      : revived && !reducedMotion && safe > 2.5 ? (safe - 2.5) * 2 : 0;
    if (assistanceTick < 0 || tick < assistanceTick) assistance = rescueSupport;
    else {
      const step = (tick - assistanceTick) * DT;
      assistance += clamp(rescueSupport - assistance, -2.8 * step, 3.6 * step);
    }
    assistanceTick = tick;
    const recoilStart = player.place(tick, p.pos, p.face, p.cd.insas, p.carrying > 0, true, 'travel', lookout, brace, world, assistance);
    // Use the first recoil tick even when the shell has already consumed the fire event.
    if (flash) flash.visible = recoilStart && status === 'playing';
  }
  return { root: player.root, camera, update, flash, atRest: player.atRest };
}
