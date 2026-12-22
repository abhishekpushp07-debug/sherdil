import { LatheGeometry, MeshStandardMaterial, type Object3D, Quaternion, Vector2, Vector3 } from 'three';
import { DT, PLAYER } from '../../core/data/arsenal.ts';
import { METRE } from './camera.ts';
import { instances } from './effect-pool.ts';

// The flash is attached to the rifle bone. Take one snapshot of its parent
// on the shot tick, so a later change of aim cannot steer departing brass.
export function spentCases(actor: Object3D, flash: Object3D) {
  const shape = new LatheGeometry([
    new Vector2(0, -.022), new Vector2(.005, -.022), new Vector2(.005, .011),
    new Vector2(.0032, .015), new Vector2(.0032, .022),
  ], 8);
  const surface = new MeshStandardMaterial({ roughness: .34, metalness: .48 });
  const cases = Array.from({ length: 8 }, () => ({
    start: -Infinity, origin: new Vector3(), speed: new Vector3(), twist: 0,
  }));
  const batch = instances('Spent brass', shape, surface, cases.length);
  const { mesh } = batch;
  mesh.visible = false;
  const rotation = new Quaternion(), prior = new Vector3(), drift = new Vector3();
  let last = -1, cursor = 0;
  function update(tick: number) {
    if (tick === last) return;
    if (tick < last) {
      for (const item of cases) item.start = -Infinity;
      cursor = 0;
      last = -1;
    }
    if (flash.visible && flash.parent) {
      const rifle = flash.parent;
      const item = cases[cursor]!;
      cursor = (cursor + 1) % cases.length;
      item.start = tick;
      const variation = Math.sin(tick * 3.71);
      rifle.localToWorld(item.origin.set(.04, .014, -.29));
      rifle.getWorldQuaternion(rotation);
      item.speed.set(2.45 + variation * .25, 1.36 + variation * .29, .48).applyQuaternion(rotation);
      if (last >= 0) {
        drift.subVectors(actor.position, prior).multiplyScalar(1 / ((tick - last) * DT));
        item.speed.add(drift.clampLength(0, PLAYER.speed / METRE));
      }
      item.twist = 30 + variation * 8;
    }
    prior.copy(actor.position);
    last = tick;
    batch.reset();
    for (const item of cases) {
      const time = (tick - item.start) * DT;
      if (time > 1.2) continue;
      const { origin, speed, twist } = item;
      const height = origin.y + time * (speed.y - 4.905 * time);
      if (height < .03) continue;
      batch.put(origin.x + time * speed.x, height, origin.z + time * speed.z,
        1, 1, 1, 0xf0c16b, time * 10, 1.57 + time * twist);
    }
    mesh.visible = mesh.count > 0;
    batch.commit();
  }
  return { mesh, update };
}
