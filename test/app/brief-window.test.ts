import assert from 'node:assert/strict';
import { test } from 'node:test';
import { renderInset } from '../../src/render/valley/window.ts';

test('brief window: the surface covers every edge and restores a full view even on failure', () => {
  for (let unit=50;unit<=80;unit++) {
    const width = 9*unit, height = 16*unit;
    const calls: unknown[][] = [];
    const mock = {
      setScissor(...args: unknown[]) { calls.push(args); },
      setViewport(...args: unknown[]) { calls.push(args); },
      setScissorTest(v: boolean) { calls.push([v]); },
    };
    const clip = { x:40, y:130, w:640, h:560 };
    const draw = () => renderInset(mock,width,height,clip,() => {
      assert.equal(calls.length,3);
      assert.deepEqual(calls[0],calls[1]);
      const [x,y,w,h] = calls[0] as [number,number,number,number];
      assert.equal(x,Math.floor(unit/2));
      assert.equal(y,Math.floor(590*unit/80));
      assert.ok(x+w>=680*unit/80 && height-y-h<=130*unit/80);
      assert.ok(Math.abs(w/h-8/7)<.009);
      if (unit%2) throw new Error('context');
    });
    if (unit%2) assert.throws(draw,/context/);
    else draw();
    assert.deepEqual(calls.slice(2),[[true],[false],[0,0,width,height]]);
  }
});
