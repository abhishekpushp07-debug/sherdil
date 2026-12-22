import { PerspectiveCamera, Vector3 } from 'three';
import { DT, VIEW } from '../../core/data/arsenal.ts';
import type { Vec } from '../../core/types.ts';

export const METRE = 20;
export const ARRIVAL_YAW = .21;
export const yaw = (face: number): number => -face - Math.PI / 2;

export function valleyCamera(): PerspectiveCamera {
  return new PerspectiveCamera(58, VIEW.w / VIEW.h, 0.12, 420);
}

const chaseHeight = 4.65, chaseDistance = 10.1, chasePitch = -Math.PI / 19;
const footAngle = Math.atan2(chaseHeight, chaseDistance) + chasePitch;

export function follow(camera: PerspectiveCamera, pos: Vec, arrivalTick = Infinity, closeView = false): void {
  const t = arrivalTick * DT / 1.5;
  if (closeView) {
    // Keep a broadside muzzle flash in frame and the nearest boot above the radio.
    camera.position.set(pos.x / METRE, 1.2, pos.y / METRE + 4.25);
    camera.rotation.set(-.04, 0, 0, 'XYZ');
  } else if (t < 1) {
    // Dolly up and back, holding the boots at the same screen height as the chase view.
    const close = 1 - t * t * (3 - 2 * t);
    const height = chaseHeight - (chaseHeight - 0.9) * close;
    const distance = chaseDistance - (chaseDistance - 3.8) * close;
    const angle = ARRIVAL_YAW * close;
    camera.position.set(pos.x / METRE + distance * Math.sin(angle), height, pos.y / METRE + distance * Math.cos(angle));
    camera.rotation.set(footAngle - Math.atan2(height, distance), angle, 0, 'YXZ');
  } else {
    camera.position.set(pos.x / METRE, chaseHeight, pos.y / METRE + chaseDistance);
    camera.rotation.set(chasePitch, 0, 0, 'XYZ');
  }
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
