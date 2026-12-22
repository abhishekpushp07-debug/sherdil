// Render a repeatable, HUD-free patrol with the same simulation and close camera as play.
// Bundle using esbuild --bundle --global-name=Patrol --loader:.webp=dataurl.
// In Chromium, await Patrol.start(), then take each next() PNG at 30 fps.
import { PCFShadowMap, WebGLRenderer } from 'three';
import dawn from '../../art/valley/dawn.webp';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { fxNew, fxStep } from '../../src/render/draw.ts';
import { missionScene } from '../../src/render/valley/mission.ts';
import { release } from '../../src/render/valley/release.ts';

export async function start() {
  const sky = new Image();
  sky.src = dawn;
  await sky.decode();
  const renderer = new WebGLRenderer({ antialias: true });
  renderer.setSize(450, 800, false);
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = PCFShadowMap;
  const world = createWorld(missionById(3), 1999, expectedLoadout(3));
  const field = missionScene(sky, world);
  const fx = fxNew(false);
  field.update(fx, true);
  function next() {
    const { tick } = world;
    const x = tick < 27 ? 1 : tick > 106 ? -1 : 0;
    step(world, { mx: x, my: x * .32, pick: -1 });
    if (world.tick !== tick + 1) throw new Error('Patrol stopped at tick ' + tick);
    fxStep(fx, world.events, world.p.pos, world.blasts);
    world.events.length = 0;
    field.update(fx, true);
    renderer.render(field.scene, field.camera);
    return {
      image: renderer.domElement.toDataURL('image/png'), tick: world.tick,
      breath: !!field.scene.getObjectByName('Cold breath')?.visible,
      calls: renderer.info.render.calls, triangles: renderer.info.render.triangles,
    };
  }
  function dispose() {
    field.dispose();
    release(field.scene);
    renderer.dispose();
  }
  return { next, dispose };
}
