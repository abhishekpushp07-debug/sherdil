import assert from 'node:assert/strict';
import test from 'node:test';
import { tr } from '../../src/core/data/strings.ts';
import { goalLabel } from '../../src/web/report.ts';

test('goals: the minimum and two limits read in words in every language', () => {
  const labels = ([0, 1, 2] as const).map(lang => [
    goalLabel({ kind: 'kills', kills: 280 }, tr(lang)),
    goalLabel({ kind: 'time', seconds: 183 }, tr(lang)),
    goalLabel({ kind: 'damage', maxDamage: 0 }, tr(lang)),
  ]);
  assert.deepEqual(labels, [
    ['Kam se kam 280 dushman', 'Samay seema 3:03', 'Zyada se zyada chot 0'],
    ['कम से कम 280 दुश्मन', 'समय सीमा 3:03', 'अधिकतम चोट 0'],
    ['At least 280 kills', 'Time limit 3:03', 'Damage limit 0'],
  ]);
});
