import { DT, PLAYER } from '../../core/data/arsenal.ts';
import { METRE } from './camera.ts';

const sprintStride = PLAYER.speed * DT / METRE;

// Travel is measured in rendered metres. A stale or discontinuous pose cannot
// establish a recent landing, even if its displacement resembles a sprint.
export function powderTrail(dx: number, dz: number, ticks: number) {
  if (ticks < 1 || ticks > 3 || !Number.isInteger(ticks)) return null;
  const distance = Math.hypot(dx, dz);
  const pace = distance / (ticks * sprintStride);
  if (!Number.isFinite(pace) || pace < 0.58 || pace > 1.35) return null;
  return {
    x: -dx / distance, z: -dz / distance,
    strength: Math.min(1, 0.3 + (pace - 0.58) * (0.7 / 0.42)),
  };
}
