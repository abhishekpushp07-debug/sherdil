import { MeshBasicMaterial, PlaneGeometry, Vector3, type PerspectiveCamera } from 'three';
import { VIEW } from '../../core/data/arsenal.ts';
import type { EnemyKind, World } from '../../core/types.ts';
import { powerRows } from '../field-panels.ts';
import { radioTopFor } from '../navigation.ts';
import { METRE, screenPoint } from './camera.ts';
import { instances } from './effect-pool.ts';
import { inSight } from './cast.ts';

const ANCHOR_HEIGHT: Readonly<Partial<Record<EnemyKind, number>>> = { bhaari: 1.96, bunker: 1.28, top: 1.23, boss: 2.20 };

export function enemyHealth(capacity: number) {
  const bars = instances('Enemy health bars', new PlaneGeometry(), new MeshBasicMaterial(), capacity * 2);
  const eye = new Vector3(), right = new Vector3(), back = new Vector3(), fill = new Vector3();

  function update(w: World, camera: PerspectiveCamera, sight: number, hasRadio: boolean): void {
    bars.reset();
    const player = screenPoint(camera, w.p.pos);
    if (!player) return;
    const bottom = radioTopFor(player.y, hasRadio) ?? 1172;
    const hasBossHud = w.m.objective.kind === 'boss';
    const powerCount = powerRows(w.p).length;
    const metresPerPixelAtOne = 2 / (camera.projectionMatrix.elements[5]! * VIEW.h);
    right.setFromMatrixColumn(camera.matrixWorld, 0);
    back.setFromMatrixColumn(camera.matrixWorld, 2);
    eye.setFromMatrixPosition(camera.matrixWorld);
    const { y: yaw, x: pitch } = camera.rotation;

    for (const { kind, hp, maxHp, pos } of w.enemies) {
      const height = ANCHOR_HEIGHT[kind];
      if (height === undefined || hp <= 0 || hp >= maxHp || (kind === 'boss' && hasBossHud) || !inSight(w, pos, sight)) continue;
      const point = screenPoint(camera, pos, height);
      if (!point || point.y < (hasBossHud ? 220 : 168) || point.y + 4 > bottom) continue;
      if (Math.hypot(point.x - 77, point.y - 242) < 86) continue;
      const x = pos.x / METRE, z = pos.y / METRE;
      const depth = back.x * (eye.x - x) + back.y * (eye.y - height) + back.z * (eye.z - z);
      const unit = depth * metresPerPixelAtOne;
      const targetWidth = kind === 'bunker' || kind === 'top' ? 0.95 : 0.68;
      const width = Math.max(22, Math.min(56, targetWidth / unit));
      const left = point.x - width / 2, rightEdge = point.x + width / 2;
      if (left < 8 || rightEdge > VIEW.w - 8) continue;
      if (powerCount && rightEdge > 487 && point.y < 177 + powerCount * 56) continue;

      // Two planes share a draw call. The fill sits just forward of its track.
      const tintWidth = (width - 4) * hp / maxHp;
      bars.put(x, height, z, width * unit, 7 * unit, 1, '#241a1b', yaw, pitch);
      fill.set(x, height, z).addScaledVector(right, (tintWidth - width + 4) * unit / 2).addScaledVector(back, 0.002);
      bars.put(fill.x, fill.y, fill.z, tintWidth * unit, 3 * unit, 1, '#ff9d82', yaw, pitch);
    }
    bars.commit();
  }
  return { mesh: bars.mesh, update };
}
