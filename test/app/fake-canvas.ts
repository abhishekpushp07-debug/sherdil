import { createCanvas } from '@napi-rs/canvas';
import type { Ctx } from '../../src/render/paint.ts';

type Shape =
  | { kind: 'arc'; x: number; y: number; r: number }
  | { kind: 'box'; x: number; y: number; w: number; h: number }
  | { kind: 'line'; from: readonly [number, number]; to: readonly [number, number] };

type Mark = {
  mode: 'fill' | 'stroke';
  colour: string | null;
  dash: readonly number[];
  width: number;
  transform: DOMMatrix;
  path: readonly Shape[];
};

export function fakeCanvas() {
  const c = createCanvas(720, 1280).getContext('2d') as unknown as Ctx;
  const marks: Mark[] = [];
  let path: Shape[] = [];
  let from: readonly [number, number] = [0, 0];
  const { beginPath, arc, rect, roundRect, moveTo, lineTo, fill, stroke } = c;
  c.beginPath = () => { path = []; beginPath.call(c); };
  c.arc = (x, y, r, start, end, ccw) => { path.push({ kind: 'arc', x, y, r }); arc.call(c, x, y, r, start, end, ccw); };
  c.rect = (x, y, w, h) => { path.push({ kind: 'box', x, y, w, h }); rect.call(c, x, y, w, h); };
  c.roundRect = (x, y, w, h, radii) => {
    path.push({ kind: 'box', x, y, w, h });
    roundRect.call(c, x, y, w, h, radii);
  };
  c.moveTo = (x, y) => { from = [x, y]; moveTo.call(c, x, y); };
  c.lineTo = (x, y) => { path.push({ kind: 'line', from, to: [x, y] }); from = [x, y]; lineTo.call(c, x, y); };
  const paint = (mode: Mark['mode'], style: Ctx['fillStyle']) =>
    marks.push({ mode, colour: typeof style === 'string' ? style.replaceAll(' ', '').toLowerCase() : null,
      dash: c.getLineDash(), width: c.lineWidth, transform: c.getTransform(), path: path.slice() });
  c.fill = (...args: unknown[]) => { paint('fill', c.fillStyle); Reflect.apply(fill, c, args); };
  c.stroke = (...args: unknown[]) => { paint('stroke', c.strokeStyle); Reflect.apply(stroke, c, args); };
  return { c, marks };
}
