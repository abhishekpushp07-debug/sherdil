import { DT } from '../../core/data/arsenal.ts';
import { flareLight, nightRadius } from '../weather.ts';
import { vision } from '../../core/combat.ts';
import type { World } from '../../core/types.ts';
import type { Fx, SoldierLook } from '../draw.ts';
import { atmosphere } from './atmosphere.ts';
import { fieldBreath } from './breath.ts';
import { missionBridge } from './bridge.ts';
import { METRE } from './camera.ts';
import { cast, inSight } from './cast.ts';
import { makeEffects } from './effects.ts';
import { enemyHealth } from './enemy-health.ts';
import { makeLandscape } from './landscape.ts';
import { playerView } from './movement.ts';
import { missionCover } from './cover.ts';
import { rescueBrace, rescueView } from './rescue.ts';
import { rescueStation } from './rescue-station.ts';
import { spentCases } from './spent-cases.ts';
import { supplyView } from './supply.ts';
import { footTracks, type FootSurface } from './tracks.ts';

export function missionScene(
  image: HTMLImageElement, world: World, onPlant?: (surface: FootSurface) => void, reducedMotion = false,
  look?: SoldierLook,
) {
  const player = playerView(reducedMotion, look);
  const arrival = world.m.id === 1 && !reducedMotion ? player.camera : undefined;
  const sky = atmosphere(image, false, player.camera.aspect, arrival);
  const { scene } = sky;
  const { size, objective } = world.m;
  const actors = cast(look, reducedMotion);
  const effects = makeEffects(player.flash, reducedMotion);
  const brass = player.flash && spentCases(player.root, player.flash);
  if (brass) scene.add(brass.mesh);
  const health = enemyHealth(world.m.maxAlive);
  const cover = missionCover(world.m);
  const landscape = makeLandscape(size.w / METRE, size.h / METRE, world.m.obstacles, world.m.modifiers, { reducedMotion });
  const bridge = missionBridge(world.m, landscape);
  const tracks = footTracks(player.root, landscape, world.m, bridge, onPlant, reducedMotion);
  scene.add(landscape, player.root, actors.root, effects.root, cover.root, tracks.mesh, health.mesh);
  if (bridge) scene.add(bridge);
  const coldAir = !reducedMotion && !world.m.modifiers.blizzard;
  let breath: ReturnType<typeof fieldBreath> | undefined;

  const rescue = objective.kind === 'rescue' ? rescueView(player.root, reducedMotion) : null;
  if (rescue) scene.add(rescue.root);
  if (objective.kind === 'rescue') scene.add(rescueStation(objective.base));
  const supply = objective.kind === 'deliver' ? supplyView(objective) : null;
  if (supply) scene.add(supply.root);
  function update(fx: Fx, closeView = false): void {
    const { p, goal, m } = world;
    const sight = vision(world);
    const person = objective.kind === 'rescue' ? objective.casualties[Math.floor(goal.step / 2)] : undefined;
    const carrying = p.carrying > 0;
    const lift = objective.kind === 'rescue' ? goal.hold / objective.liftSeconds : 0;
    const brace = objective.kind === 'rescue' ? rescueBrace(p.pos, person, objective.base, lift, carrying) : 0;
    const illumination = Math.max(flareLight(world), Math.min(1, p.reveal * 2));
    player.update(world, closeView, brace);
    sky.light(p.pos, sight, !!m.modifiers.night, illumination, !!m.modifiers.blizzard, nightRadius(world));
    const seconds = world.tick * DT;
    landscape.breeze(seconds, !!m.modifiers.blizzard);
    landscape.updateMist?.(seconds);
    bridge?.updateWater(world.tick);
    brass?.update(world.tick);
    // Only Mission 1 opens near the player. Other wide views need no breath resources.
    if (coldAir && !breath && (closeView || (m.id === 1 && seconds < 1.1))) {
      breath = fieldBreath(player.root.getObjectByName('head')!, player.camera.position, m.id === 1);
      scene.add(breath.mesh);
    }
    // Transparent vapor receives no scene lighting. Match the existing flare fade.
    breath?.update(world.tick, closeView && player.atRest(), m.modifiers.night ? .27 + .57 * illumination : 1);
    tracks.update(world.tick);
    cover.update(p.pos, player.camera.position);
    actors.update(world);
    health.update(world, player.camera, sight, !!fx.radio);
    effects.update(world, fx);
    supply?.update(world, sight, player.camera.position);
    if (rescue) {
      const visible = person && (carrying || inSight(world, person, sight));
      rescue.update(visible ? person : undefined, carrying, seconds, lift);
    }
  }
  return { world, scene, camera: player.camera, update, dispose: sky.dispose };
}
