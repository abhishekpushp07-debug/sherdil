import assert from 'node:assert/strict';
import { test } from 'node:test';
import type { Ctx } from '../../src/render/primitives.ts';
import { drawUnlock } from '../../src/render/unlock.ts';

const boxes = {
  panel: { x: 90, y: 330, w: 540, h: 620 }, title: { x: 140, y: 360, w: 440, h: 60 },
  icon: { x: 260, y: 460, w: 200, h: 200 }, copy: { x: 120, y: 700, w: 480, h: 120 },
};

test('unlock draw: writes title and text', () => {
  const written: { value: string; x: number; y: number; size: number }[] = [];
  const fontSize = () => Number(String(c.font).match(/([\d.]+)px/)?.[1] ?? 0);
  const c = new Proxy({} as Ctx, {
    get(target, key, receiver) {
      if (key === 'fillText') {
        return (value: string, x: number, y: number) => written.push({ value, x, y, size: fontSize() });
      }
      if (key === 'measureText') return (value: string) => ({ width: [...value].length * fontSize() * .55 });
      if (key === 'createLinearGradient' || key === 'createRadialGradient') return () => ({ addColorStop() {} });
      return Reflect.get(target, key, receiver) ?? (() => {});
    },
  });

  const samples = [
    [{ kind: 'weapon', id: 'sniper' }, 'Sniper unlocked', 'A single piercing shot at the toughest enemy.'],
    [{ kind: 'passive', id: 'helmet' }, 'नया सुरक्षा कवच उपलब्ध', 'सिर की सुरक्षा के लिए हेलमेट पहनें। इससे मिशन के दौरान आपकी सेहत और मज़बूत रहेगी।'],
    [{ kind: 'saathi', id: 'medic' }, 'Naya saathi', 'Medic tumhari toli ke saath chalega.'],
    [{ kind: 'mode', id: 'endless' }, 'Endless Mode', 'Survive as long as possible.'],
  ] as const;
  for (const [picture, title, copy] of samples) {
    written.length = 0;
    drawUnlock(c, boxes, title, copy, picture);
    for (const [area, value] of [[boxes.title, title], [boxes.copy, copy]] as const) {
      const lines = written.filter(({ y }) => y >= area.y && y <= area.y + area.h);
      assert.equal(lines.map(({ value }) => value).join(' '), value);
      for (const { value, size, x, y } of lines) {
        assert.equal(x, area.x + area.w / 2);
        assert.ok([...value].length * size * .55 < area.w);
        assert.ok(y - size / 2 >= area.y && y + size / 2 <= area.y + area.h);
      }
    }
  }
});
