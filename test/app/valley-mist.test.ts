import assert from 'node:assert/strict';
import test from 'node:test';
import { relief } from '../../src/render/valley/land-relief.ts';
import { saddleBanks } from '../../src/render/valley/mist.ts';

test('valley mist: three low banks follow the saddle outside the field', () => {
  for (const [width, depth] of [[70, 90], [75, 115], [23, 85], [45, 700]] as const) {
    const banks = saddleBanks(width, depth);
    assert.equal(banks.length, 3);
    for (const [i, bank] of banks.entries()) {
      assert.ok(Math.abs(bank.x - width / 2) <= 6);
      assert.ok(bank.z + bank.halfDepth < -24);
      const ground = relief(bank.x, bank.z, width, depth);
      assert.ok(bank.y - bank.halfHeight <= ground);
      assert.ok(bank.y + bank.halfHeight < ground + 8);
      assert.ok(bank.halfWidth > 6 * bank.halfHeight);
      assert.ok(bank.halfDepth > 6 * bank.halfHeight);
      if (i > 0) assert.ok(bank.z > banks[i - 1]!.z);
    }
  }
});
