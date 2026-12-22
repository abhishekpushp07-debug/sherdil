import type { World } from '../src/core/types.ts';

type Frame = Pick<World, 'enemies' | 'shots' | 'blasts' | 'pickups' | 'events'>;

/** Prime once before stepping, then sample after each step. Only identities visible at sampling time count. */
export function countNew(): (frame: Frame) => number {
  const seen = new WeakSet<object>();
  function visit(item: object): number {
    if (seen.has(item)) return 0;
    seen.add(item);
    return 1;
  }

  return ({ enemies, shots, blasts, pickups, events }) => {
    let total = visit(enemies) + visit(shots) + visit(blasts) + visit(pickups) + visit(events);
    for (const e of enemies) total += visit(e) + visit(e.pos) + (e.aimAt ? visit(e.aimAt) : 0);
    for (const s of shots) total += visit(s) + visit(s.pos) + visit(s.vel) + visit(s.hit);
    for (const b of blasts) total += visit(b) + visit(b.pos);
    for (const p of pickups) total += visit(p) + visit(p.pos);
    for (const event of events) {
      total += visit(event);
      if ('pos' in event) total += visit(event.pos);
      if (event.type === 'rail') total += visit(event.a) + visit(event.b);
    }
    return total;
  };
}
