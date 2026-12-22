import type { Scenario2 } from '../scenario.ts';

export function range(): Scenario2 {
  return {
    id: 'range',
    size: { w: 60, h: 120 },
    soldier: { x: 30, y: 110 },
    // Placed entities start at ID 1, leaving ID 0 for the soldier.
    cover: [
      {
        id: 1, kind: 'sandbag_wall', height: 'low', material: 'sandbag', hp: 0,
        shape: { kind: 'box', x: 27, y: 107, w: 2, h: 0.6 },
      },
      {
        id: 2, kind: 'hut_wall', height: 'wall', material: 'thinwall', hp: 250,
        shape: { kind: 'box', x: 40, y: 60, w: 4, h: 0.3 },
      },
    ],
    items: [
      { id: 3, itemId: 'bandage', pos: { x: 31, y: 110 }, count: 1 },
      { id: 4, itemId: 'bandage', pos: { x: 29, y: 111 }, count: 1 },
    ],
    foes: [
      { id: 5, kind: 'bandookchi', pos: { x: 30, y: 95 }, routine: { k: 'stand' } },
      { id: 6, kind: 'bandookchi', pos: { x: 30, y: 65 }, routine: { k: 'stand' } },
      { id: 7, kind: 'bandookchi', pos: { x: 30, y: 20 }, routine: { k: 'stand' } },
    ],
    objectives: [],
  };
}
