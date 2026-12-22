import { bossShielded } from '../core/foes.ts';
import { vision } from '../core/combat.ts';
import { VIEW } from '../core/data/arsenal.ts';
import { dist2 } from '../core/geom.ts';
import type { Pickup, Vec, World } from '../core/types.ts';
import type { Supply } from './pickup-icon.ts';
import { destination, type Destination } from './destination.ts';
import { camera, edgeCue, screenCue, type Cue } from './navigation.ts';

type ArrowProjection = { player: Vec; point(pos: Vec): Vec };
type FieldPlacement = { world: World; player: Vec; radioTop: number | null };
type GoalSymbol = Destination['kind'] | 'target';
type ArrowKind = { kind: 'goal'; symbol: GoalSymbol } | { kind: 'crate' | 'medical'; pickup: Supply };
export type HudArrow = Cue & ArrowKind;

const origin = { x: 0, y: 0 };
const centre = { x: VIEW.w / 2, y: VIEW.h / 2 };
const edgeBounds = { x: 30, y: 180, w: 660, h: 890 };
export const summitClearance = 202;

export function edgeArrow(screenPoint: Vec, field?: FieldPlacement): Cue | null {
  return field ? screenCue(field.world, origin, field.player, screenPoint, field.radioTop, edgeBounds.y + edgeBounds.h)
    : edgeCue(centre, screenPoint, origin, edgeBounds, 0);
}

export function crateTargets(pickups: readonly Pickup[], soldier: Vec): Pickup[] {
  return pickups.filter(({ kind, value }) => kind !== 'josh' && value >= 0)
    .sort((a, b) => dist2(a.pos, soldier) - dist2(b.pos, soldier)).slice(0, 4);
}

export function arrowList(w: World, radioTop: number | null = null, projection?: ArrowProjection): HudArrow[] {
  if (w.status !== 'playing') return [];
  const { pos: player } = w.p;
  const cam = projection ? origin : camera(w);
  const toScreen = projection?.point ?? (({ x, y }: Vec) => ({ x: x - cam.x, y: y - cam.y }));
  const field = { world: w, player: projection?.player ?? toScreen(player), radioTop };
  const sightSq = vision(w) ** 2;
  const arrows: HudArrow[] = [];
  const add = (pos: Vec, kind: ArrowKind) => {
    const point = toScreen(pos);
    // In the overhead climb, keep pointing north until the ridge emerges
    // from the status panel. The projected 3D line has its own perspective.
    const hidden = !projection && kind.kind === 'goal' && kind.symbol === 'summit' && point.y < summitClearance;
    const cue = edgeArrow(hidden ? { x: point.x, y: -1 } : point, field);
    // Keep complete badges apart so items in the same direction share one marker.
    if (cue && arrows.every(arrow => dist2(arrow, cue) >= 78 ** 2)) arrows.push({ ...cue, ...kind });
  };

  const next = destination(w);
  const objective = w.m.objective.kind;
  if (next || objective === 'destroy' || objective === 'boss') {
    const symbol = objective === 'rescue' ? (w.goal.step % 2 ? 'return' : 'rescue') : next?.kind ?? 'target';
    for (const pos of goalTargets(w)) {
      if (symbol !== 'target' || dist2(pos, player) <= sightSq) add(pos, { kind: 'goal', symbol });
    }
  }

  const items = crateTargets(w.pickups.filter(({ pos }) => dist2(pos, player) <= sightSq), player)
    .sort((a, b) => Number(b.kind === 'dawai') - Number(a.kind === 'dawai'));
  for (const { kind, pos } of items) {
    if (arrows.length >= 4) break;
    if (kind !== 'josh') add(pos, { kind: kind === 'dawai' ? 'medical' : 'crate', pickup: kind });
  }
  return arrows;
}

export function goalTargets(w: World): Vec[] {
  if (w.status !== 'playing') return [];
  const objective = w.m.objective;
  switch (objective.kind) {
    case 'rescue': {
      const casualty = objective.casualties[Math.floor(w.goal.step / 2)];
      return casualty ? [{ ...(w.goal.step % 2 ? objective.base : casualty) }] : [];
    }
    case 'hold': {
      const { x, y, w: width, h } = objective.zone;
      return [{ x: x + width / 2, y: y + h / 2 }];
    }
    case 'destroy':
    case 'boss': {
      const shielded = objective.kind === 'boss' && bossShielded(w);
      return w.enemies.filter(({ target, hp, kind }) => hp > 0 && (shielded ? kind === 'bunker' : target))
        .sort((a, b) => dist2(a.pos, w.p.pos) - dist2(b.pos, w.p.pos) || a.id - b.id)
        .slice(0, 3).map(({ pos }) => ({ ...pos }));
    }
    default: {
      const next = destination(w);
      return next ? [next.pos] : [];
    }
  }
}
