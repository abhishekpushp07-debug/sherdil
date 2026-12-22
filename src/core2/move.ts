import {
  CROUCH_TICKS2, DT2, MAX_MOVE_STEP2, NOISE2, PLAYER2, PRONE_TICKS2, SOLDIER_RADIUS,
  STANCE2, STICK2, STILL_DISTANCE2, STRIDE2, SURFACE_NOISE,
} from './data/index.ts';
import { shapeContains } from './scenario.ts';
import type { Input2, Shape, Soldier, Vec2, World2 } from './types.ts';

function clampSoldierAxis(position: number, size: number): number {
  if (size < 2 * SOLDIER_RADIUS) return size / 2;
  return Math.max(SOLDIER_RADIUS, Math.min(position, size - SOLDIER_RADIUS));
}

function pushOutOfBox(pos: Vec2, { x, y, w, h }: Extract<Shape, { kind: 'box' }>): void {
  const right = x + w;
  const bottom = y + h;
  const closestX = Math.max(x, Math.min(pos.x, right));
  const closestY = Math.max(y, Math.min(pos.y, bottom));
  const dx = pos.x - closestX;
  const dy = pos.y - closestY;
  const distance2 = dx * dx + dy * dy;
  if (distance2 >= SOLDIER_RADIUS * SOLDIER_RADIUS) return;
  if (distance2 > 0) {
    const scale = SOLDIER_RADIUS / Math.sqrt(distance2);
    pos.x = closestX + dx * scale;
    pos.y = closestY + dy * scale;
    return;
  }

  // The centre is inside or on an edge, so the closest point gives no direction.
  const nearest = Math.min(pos.x - x, right - pos.x, pos.y - y, bottom - pos.y);
  if (nearest === pos.x - x) pos.x = x - SOLDIER_RADIUS;
  else if (nearest === right - pos.x) pos.x = right + SOLDIER_RADIUS;
  else if (nearest === pos.y - y) pos.y = y - SOLDIER_RADIUS;
  else pos.y = bottom + SOLDIER_RADIUS;
}

// The phase 5 fire system must check this before firing.
export function handsBusy(soldier: Soldier): boolean {
  return soldier.change != null || soldier.gait === 'sprint';
}

export function changeStance({ soldier, events }: World2, { stance }: Input2): void {
  if (stance === soldier.stance) {
    if (soldier.change) soldier.change = null;
    return;
  }
  if (stance !== null && stance !== soldier.change?.to) {
    const ticksLeft = stance === 'prone' || soldier.stance === 'prone' ? PRONE_TICKS2 : CROUCH_TICKS2;
    soldier.change = { to: stance, ticksLeft };
  }
  const change = soldier.change;
  if (!change) return;
  change.ticksLeft -= 1;
  if (change.ticksLeft === 0) {
    events.push({ type: 'stance', from: soldier.stance, to: change.to });
    soldier.stance = change.to;
    soldier.change = null;
  }
}

export function move(
  { soldier, size, tick, cover, zones, events }: World2, { mx, my, sprint, stance: requestedStance }: Input2,
): void {
  const push = Math.sqrt(mx * mx + my * my);
  const { stance, change } = soldier;
  const standing = stance === 'stand' && !change;
  const canSprint = standing && (requestedStance === null || requestedStance === stance)
    && (soldier.lockTicks ?? 0) <= 0 && (soldier.stamina ?? PLAYER2.stamina) > 0;
  const full = canSprint && push >= STICK2.full;
  // Count centered ticks only. The second full push keeps the gesture armed while held.
  if (full) {
    soldier.lastFullTick = tick;
  } else {
    soldier.tapArmed = canSprint && push < STICK2.walk && soldier.lastFullTick != null
      && tick - soldier.lastFullTick <= STICK2.doublePushTicks;
    if (!soldier.tapArmed) soldier.lastFullTick = null;
  }
  const runOrSprint = (canSprint && sprint) || (full && soldier.tapArmed) ? 'sprint' : 'run';
  soldier.gait = push < STICK2.walk ? 'still' : standing && push >= STICK2.run ? runOrSprint : 'walk';
  let distance = 0;
  if (soldier.gait !== 'still') {
    const speed = change
      ? Math.min(STANCE2[stance].speed, STANCE2[change.to].speed)
      : stance === 'stand' ? PLAYER2[soldier.gait] : STANCE2[stance].speed;
    distance = speed * DT2;
    soldier.facing = Math.atan2(my, mx);
  }
  const steps = Math.max(1, Math.ceil(distance / MAX_MOVE_STEP2));
  const scale = distance === 0 ? 0 : distance / (push * steps);
  const { pos } = soldier;
  const tickStartX = pos.x;
  const tickStartY = pos.y;
  let travelled = 0;
  soldier.coverBumped = false;
  for (let step = 0; step < steps; step++) {
    const startX = pos.x;
    const startY = pos.y;
    const targetX = clampSoldierAxis(startX + mx * scale, size.w);
    const targetY = clampSoldierAxis(startY + my * scale, size.h);
    pos.x = targetX;
    pos.y = targetY;
    for (let pass = 0; pass < 2; pass++) {
      for (const { shape } of cover) {
        if (shape.kind === 'box') pushOutOfBox(pos, shape);
        else pushOutOfCircle(pos, startX, startY, shape);
      }
    }
    if (pos.x !== clampSoldierAxis(pos.x, size.w) || pos.y !== clampSoldierAxis(pos.y, size.h)) {
      pos.x = startX;
      pos.y = startY;
      break;
    }
    if (pos.x !== targetX || pos.y !== targetY) soldier.coverBumped = true;
    const stepX = pos.x - startX;
    const stepY = pos.y - startY;
    travelled += Math.sqrt(stepX * stepX + stepY * stepY);
  }
  const dx = pos.x - tickStartX;
  const dy = pos.y - tickStartY;
  const vel = soldier.vel ??= { x: 0, y: 0 };
  vel.x = dx / DT2;
  vel.y = dy / DT2;
  if (dx * dx + dy * dy < STILL_DISTANCE2 * STILL_DISTANCE2) soldier.gait = 'still';
  if (soldier.gait === 'still') return;

  const pace = stance === 'stand' ? soldier.gait : stance;
  const stride = STRIDE2[pace];
  soldier.stepDistance = (soldier.stepDistance ?? 0) + travelled;
  if (soldier.stepDistance < stride) return;

  const surface = zones.find(({ shape }) => shapeContains(shape, pos))?.surface ?? 'ground';
  const radius = NOISE2[pace] * SURFACE_NOISE[surface];
  while (soldier.stepDistance >= stride) {
    soldier.stepDistance -= stride;
    events.push({ type: 'step', pos: { ...pos }, surface, radius });
  }
}

function pushOutOfCircle(pos: Vec2, startX: number, startY: number, shape: Extract<Shape, { kind: 'circle' }>): void {
  if (pos.x === startX && pos.y === startY) return;
  const radius = shape.r + SOLDIER_RADIUS;
  const dx = pos.x - shape.x;
  const dy = pos.y - shape.y;
  if (dx * dx + dy * dy >= radius * radius) return;

  // Keep the tangential step and stop the inward component at the near arc.
  const sx = startX - shape.x;
  const sy = startY - shape.y;
  const distance = Math.sqrt(sx * sx + sy * sy);
  if (distance === 0) return;
  const nx = sx / distance;
  const ny = sy / distance;
  const slide = nx * dy - ny * dx;
  const normal = Math.sqrt(Math.max(0, radius * radius - slide * slide));
  pos.x = shape.x + nx * normal - ny * slide;
  pos.y = shape.y + ny * normal + nx * slide;
}
