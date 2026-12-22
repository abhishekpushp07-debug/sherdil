import type { Scenario2 } from '../scenario.ts';

export function sight(): Scenario2 {
  return {
    id: 'sight',
    size: { w: 52, h: 44 },
    soldier: { x: 26, y: 22 },
    cover: [
      { id: 1, kind: 'boulder', shape: { kind: 'circle', x: 19, y: 15.5, r: 2.2 } },
      { id: 2, kind: 'brick_wall', shape: { kind: 'box', x: 31, y: 14, w: 6, h: 1.5 } },
      { id: 3, kind: 'rock', shape: { kind: 'circle', x: 26, y: 31, r: 1.5 } },
    ],
    foes: [
      { id: 4, kind: 'bandookchi', pos: { x: 12, y: 9 }, routine: { k: 'stand' } },
      { id: 5, kind: 'bandookchi', pos: { x: 40, y: 9 }, routine: { k: 'stand' } },
      { id: 6, kind: 'bandookchi', pos: { x: 12, y: 35 }, routine: { k: 'stand' } },
      { id: 7, kind: 'bandookchi', pos: { x: 40, y: 35 }, routine: { k: 'stand' } },
    ],
    items: [],
    objectives: [],
  };
}
