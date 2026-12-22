import assert from 'node:assert/strict';
import { test } from 'node:test';
import { drawTurnCard } from '../../src/app/turnCard.ts';
import { VIEW } from '../../src/core/data/arsenal.ts';
import { PAL, type Ctx } from '../../src/render/primitives.ts';

test('turnCard: paints the label', () => {
  const label = 'Turn your phone upright';
  const boxes: [number, number, number, number][] = [];
  const fills: Ctx['fillStyle'][] = [];
  const labels: { value: string; x: number; y: number }[] = [];
  let paint: Ctx['fillStyle'] = '';
  const context = {
    get fillStyle() { return paint; },
    set fillStyle(value: Ctx['fillStyle']) { paint = value; },
    save() {},
    restore() {},
    beginPath() {},
    rect(x, y, w, h) { boxes.push([x, y, w, h]); },
    roundRect(x, y, w, h) { boxes.push([x, y, w, h]); },
    fill() { fills.push(paint); },
    fillText(value, x, y) { labels.push({ value, x, y }); },
  } satisfies Partial<Ctx>;

  drawTurnCard(context as unknown as Ctx, label);

  assert.deepEqual(boxes[0], [0, 0, VIEW.w, VIEW.h]);
  assert.equal(fills[0], PAL.voidBlue);
  const phone = boxes[1]!;
  const message = labels[0]!;
  assert.ok(phone[2] < phone[3]);
  assert.equal(phone[0] + phone[2] / 2, VIEW.w / 2);
  assert.equal(message.value, label);
  assert.equal(message.x, VIEW.w / 2);
  assert.ok(message.y > phone[1] + phone[3]);
});
