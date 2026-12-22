import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import type { MissionDef } from '../../src/core/types.ts';

const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
  missions: MissionDef[];
};

export function assertMissionRecord(mission: MissionDef): void {
  const published = design.missions.find(({ id }) => id === mission.id);
  assert.ok(published, `missing mission ${mission.id} in design/data.json`);
  assert.deepEqual(mission, published);
}
