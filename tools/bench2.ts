import { rndRange, rngNew } from '../src/core/rng.ts';
import type { Scenario2 } from '../src/core2/scenario.ts';

export function crowdScenario(): Scenario2 {
  const size = { w: 400, h: 600 };
  const clearStrip = 20;
  const soldier = { x: size.w / 2, y: size.h - clearStrip };
  const sandbag = { w: 2, h: 0.6 };
  const rng = rngNew(7);
  const scatter = () => ({
    x: rndRange(rng, 0, size.w - sandbag.w),
    y: rndRange(rng, 0, soldier.y - clearStrip),
  });
  let nextId = 1;

  return {
    id: 'crowd',
    size,
    soldier,
    foes: Array.from({ length: 200 }, () => ({
      id: nextId++, kind: 'bandookchi', pos: scatter(), routine: { k: 'stand' },
    })),
    items: Array.from({ length: 400 }, () => ({
      id: nextId++, itemId: 'bandage', pos: scatter(), count: 1,
    })),
    cover: Array.from({ length: 150 }, () => ({
      id: nextId++, kind: 'sandbag_wall', height: 'low', material: 'sandbag', hp: 0,
      shape: { kind: 'box', ...scatter(), ...sandbag },
    })),
    objectives: [],
  };
}
