import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fakeCanvas } from './fake-canvas.ts';
import { inspectionMark } from '../../src/render/inspect.ts';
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

test('sentry inspection: vertical swipes, competing fingers and interruption cannot open the lens', () => {
  const s = sentryControl();
  const down = {kind:'down',x:250,y:200,id:3} as const;
  s.pointer(down,0,0,false);
  assert.equal(s.pointer({...down,id:6,y:660},0,0,false),true);
  s.pointer({...down,id:6,kind:'up'},0,0,false);
  assert.equal(s.close,false);
  s.pointer({...down,kind:'move',y:340},0,0,false);
  s.pointer({...down,kind:'up'},0,0,false);
  assert.equal(s.close,false);
  s.pointer(down,0,0,false);
  s.cancel();
  assert.equal(s.pointer({...down,kind:'up'},0,0,false),false);
  assert.equal(s.close,false);
});

test('sentry inspection: idle keyboard steps and back restore the same bearing', () => {
  const s = sentryControl();
  assert.equal(s.key('a',0,0,true),false);
  assert.equal(s.key('i',0,0,true),true);
  assert.equal(s.key('A',0,0,true),true);
  assert.ok(s.read(0,0,true).angle<0);
  assert.equal(s.key('d',0,0,true),true);
  assert.ok(Math.abs(s.read(0,0,true).angle)<1e-6);
  assert.equal(s.back(0,0,true),true);
  assert.equal(s.back(0,0,true),false);
  assert.equal(s.key('ArrowLeft',0,0,true),false);
});

test('sentry inspection: side arrows step in opposite directions without closing', () => {
  const s = sentryControl();
  s.toggle(0,0,false);
  for (const x of [666,54]) {
    for (const kind of ['down','up'] as const) {
      assert.ok(s.pointer({id:1,kind,x,y:328},500,1,false));
    }
    assert.ok(s.close);
    assert.ok(Math.abs(s.read(550,1,false).angle-(x===666 ? Math.PI/12 : 0))<1e-6);
  }
});

test('sentry inspection: blend the cropped shoulders and keep the menu buttons untouched', () => {
  const {c} = fakeCanvas();
  c.fillStyle = '#fff';
  c.fillRect(0,0,720,1280);
  const red = (row: number) => c.getImageData(360,row,1,1).data[0]!;
  inspectionMark(c,false,0);
  assert.equal(red(599),255);
  inspectionMark(c,true,1);
  assert.equal(red(493),255);
  assert.ok(red(543)<250 && red(543)>80);
  assert.ok(red(599)<16);
  assert.equal(red(600),255);
  assert.equal(c.globalAlpha,1);
});
