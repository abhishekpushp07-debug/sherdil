import assert from 'node:assert/strict';
import { test } from 'node:test';
import { sentryControl } from '../../src/app/sentry.ts';

test('sentry inspection: taps ease into a held pose and resume without jumping', () => {
  const s = sentryControl();
  assert.equal(s.pointer({kind:'down',x:350,y:612,id:1},0,1,false),false);
  const tap = {x:640,y:518,id:2};
  s.pointer({...tap,kind:'down'},0,1,false);
  s.pointer({...tap,kind:'up'},20,1,false);
  assert.deepEqual(s.read(20,1,false),{zoom:0,angle:1});
  assert.equal(s.read(260,2,false).zoom,.5);
  assert.deepEqual(s.read(509,4,false),{zoom:1,angle:1});
  s.toggle(520,4,false);
  assert.equal(s.read(520,4,false).angle,1);
  assert.deepEqual(s.read(1000,5,false),{zoom:0,angle:2});
});

test('sentry inspection: a swipe turns the figure and reduced motion skips the zoom', () => {
  const s = sentryControl();
  const down = {kind:'down',x:260,y:200,id:1} as const;
  s.pointer(down,0,0,true);
  s.pointer({...down,kind:'move',x:450},20,0,true);
  s.pointer({...down,kind:'up',x:450},40,0,true);
  assert.equal(s.close,true);
  assert.deepEqual(s.read(40,0,true),{angle:Math.PI/2,zoom:1});
  s.toggle(50,0,true);
  assert.equal(s.read(50,0,true).zoom,0);
});
