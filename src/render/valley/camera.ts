import { PerspectiveCamera, Vector3 } from 'three';
import { VIEW } from '../../core/data/arsenal.ts';
import type { Vec } from '../../core/types.ts';

export const METRE = 20;
export const yaw = (face: number): number => -face - Math.PI / 2;

export function valleyCamera(): PerspectiveCamera {
  return new PerspectiveCamera(58, VIEW.w / VIEW.h, 0.12, 420);
}

export function follow(camera: PerspectiveCamera, pos: Vec): void {
  camera.position.set(pos.x / METRE, 7.25, pos.y / METRE + 12.3);
  camera.rotation.set(-Math.PI / 12, 0, 0);
  camera.updateMatrixWorld();
}

// The homogeneous divide reverses left and right for points behind the eye.
// Use an unprojected ground bearing there so a retreat always points south.
export function screenPoint(camera: PerspectiveCamera, point: Vec, height = 0): Vec | null {
  const local = new Vector3(point.x / METRE, height, point.y / METRE).applyMatrix4(camera.matrixWorldInverse);
  if (local.z >= -camera.near || local.z < -camera.far) return null;
  local.applyMatrix4(camera.projectionMatrix);
  return { x: (1 + local.x) * VIEW.w / 2, y: (1 - local.y) * VIEW.h / 2 };
}

// Give goals behind opaque HUD bands the same treatment as offscreen goals.
export function projectGoal(camera: PerspectiveCamera, player: Vec, goal: Vec, footer: number, sight = 2200): Vec {
  const p = screenPoint(camera, player)!;
  const g = screenPoint(camera, goal);
  if (g && g.y >= 164 && g.y <= footer && Math.hypot(goal.x - player.x, goal.y - player.y) <= Math.min(sight, 2200)) return g;
  const dx = g ? g.x - p.x : goal.x - player.x;
  const dy = g ? g.y - p.y : goal.y - player.y;
  const factor = 2 * VIEW.h / (Math.hypot(dx, dy) || 1);
  return { x: p.x + dx * factor, y: p.y + dy * factor };
}
