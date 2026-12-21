import { DT, PLAYER } from '../../core/data/arsenal.ts';
import type { Vec, World } from '../../core/types.ts';
import { follow, METRE, valleyCamera, yaw } from './camera.ts';
import { makeSoldier } from './soldier.ts';

type Figure = ReturnType<typeof makeSoldier>;

// Only the simulation clock moves the skeleton. Redrawing a pause frame is idempotent.
export function performer(figure: Figure, offset = 0) {
  let last = -1, lastFire = -100, run = 0, cooldown = 0;
  const root = figure.root;
  function reset(): void {
    last = -1;
    lastFire = -100;
    cooldown = run = 0;
  }
  function place(tick: number, pos: Vec, face: number, cd: number, carrying = false, travelHeading = false): void {
    if (tick === last) return;
    const x = pos.x / METRE, z = pos.y / METRE;
    const dx = x - root.position.x, dz = z - root.position.z;
    const elapsed = last < 0 ? 0 : (tick - last) * DT;
    const distance = Math.hypot(dx, dz);
    const moving = elapsed > 0 && distance > 0.001;
    const speed = moving ? Math.min(1, distance * METRE / (elapsed * PLAYER.speed)) : 0;
    // A 100 ms retry polls for targets. Only a real shot starts recoil.
    if (cd > 0.1 && cd > cooldown) lastFire = tick;
    const since = (tick - lastFire) * DT;
    const recoil = Math.max(0, 1 - since / 0.16);
    const direction = travelHeading && moving && since > 0.35 ? Math.atan2(dz, dx) : face;
    const turn = yaw(direction) - root.rotation.y;
    root.rotation.y += Math.atan2(Math.sin(turn), Math.cos(turn)) * (elapsed ? Math.min(1, 20 * elapsed) : 1);
    root.position.set(x, 0, z);
    run += (speed - run) * Math.min(1, elapsed * 14);
    if (run < 0.01) run = 0;
    figure.pose(tick * DT + offset, run, recoil, carrying);
    last = tick;
    cooldown = cd;
  }
  return { root, place, reset };
}

export function playerView() {
  const camera = valleyCamera();
  const player = performer(makeSoldier('hero'));
  player.root.name = 'player';
  function update({ p, tick }: World): void {
    follow(camera, p.pos);
    player.place(tick, p.pos, p.face, p.cd.insas, p.carrying > 0, true);
  }
  return { root: player.root, camera, update };
}
