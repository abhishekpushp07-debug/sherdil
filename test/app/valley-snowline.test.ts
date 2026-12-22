import assert from 'node:assert/strict';
import test from 'node:test';
import { ridges } from '../../src/render/valley/land-relief.ts';

test('snowline: snow rests on shelves and exposes steep cliffs in the opening valley', () => {
  const { geometry } = ridges(70, 90);
  const p = geometry.getAttribute('position');
  const n = geometry.getAttribute('normal');
  const c = geometry.getAttribute('color');
  let cliffs = 0, bare = 0, shelves = 0, covered = 0;
  for (let i = 0; i < p.count; i++) {
    const distance = 57 - p.getZ(i);
    const y = p.getY(i);
    if (distance < 4 || distance > 130 || Math.abs(p.getX(i) - 35) > .33 * distance ||
        y < 2 || y - 3 > .35 * distance) continue;
    if (n.getY(i) < .58) {
      cliffs++;
      if (c.getZ(i) < .3) bare++;
    } else if (n.getY(i) > .93) {
      shelves++;
      if (c.getZ(i) > .6) covered++;
    }
  }
  assert.ok(cliffs > 100 && bare > .8 * cliffs, `${bare} of ${cliffs} cliff samples exposed`);
  assert.ok(shelves > 100 && covered > .75 * shelves, `${covered} of ${shelves} shelf samples snow-covered`);
});
