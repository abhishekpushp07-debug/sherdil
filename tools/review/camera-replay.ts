// Q71/Q72. Exercise the actual simulation, tactical draw, both 3D scene
// updates and HUD projection. No GPU is required. Check graphics in Chromium
// separately. Run with node tools/review/camera-replay.ts.
import { strict as assert } from 'node:assert';
import { readFileSync } from 'node:fs';
import { createCanvas } from '@napi-rs/canvas';
import { botInput } from '../../src/core/bot.ts';
import { MISSIONS } from '../../src/core/data/missions.ts';
import { tr } from '../../src/core/data/strings.ts';
import { fingerprint, runMission } from '../../src/core/run.ts';
import type { World } from '../../src/core/types.ts';
import { drawWorld, fxNew, type Ctx } from '../../src/render/draw.ts';
import { missionScene } from '../../src/render/valley/mission.ts';
import { overlay } from '../../src/render/valley/overlay.ts';
import { release } from '../../src/render/valley/release.ts';

const golden = JSON.parse(readFileSync(new URL('../../test/golden.json', import.meta.url),'utf8'));
const c = createCanvas(720,1280).getContext('2d') as unknown as Ctx;
const plate = { width:1536, height:1024 } as HTMLImageElement;
const stick = { origin:{x:110,y:1090}, handle:{x:135,y:1073} };
const t = tr(2);
let samples = 0, choices = 0;

for (const { id } of MISSIONS) {
  let view: ReturnType<typeof missionScene> | undefined;
  let choice = false;
  const fx = fxNew(false);

  function check(w: World) {
    const snapshot = structuredClone({ w, fx, stick });
    view ??= missionScene(plate,w);
    for (const close of [false,true,false]) {
      drawWorld(c,w,fx,t,stick);
      assert.deepEqual({ w, fx, stick },snapshot,'Overhead ' + id + ' at ' + w.tick);
      view.update(fx,close);
      overlay(c,view.camera,w,fx,t,stick);
      assert.deepEqual({ w, fx, stick },snapshot,'3D ' + id + ' at ' + w.tick);
    }
    samples++;
  }

  try {
    const { world } = runMission(id,1999,0,w => {
      if (!choice && w.status==='choosing') {
        choice = true;
        choices++;
        check(w);
      } else if (w.status==='playing' && (w.tick===0 || w.tick===60 || w.tick===900)) {
        check(w);
      }
      return botInput(w);
    });
    check(world);
    assert.equal(fingerprint(world),golden[id],'Final replay ' + id);
    console.log('Mission',id,world.status,'at tick',world.tick,'matched');
  } finally {
    if (view) {
      view.dispose();
      release(view.scene);
    }
  }
}
assert.equal(MISSIONS.length,20);
assert.ok(choices>0);
console.log(JSON.stringify({ missions:MISSIONS.length, samples, choices, drawsPerView:samples*3 }));
