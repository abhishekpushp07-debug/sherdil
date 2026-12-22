import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Vector3 } from 'three';
import { MISSIONS } from '../../src/core/data/missions.ts';
import { METRE } from '../../src/render/valley/camera.ts';
import { approachCamera, approachSeconds } from '../../src/render/valley/survey.ts';

test('brief camera: each entry sweep clears cover, the helmet and the view controls', () => {
  for (const m of MISSIONS) {
    const lens = approachCamera(m);
    const { camera } = lens;
    for (let i=0;i<=84;i++) {
      lens.at(i/20);
      const x = camera.position.x*METRE, y = camera.position.z*METRE;
      assert.ok(x>0 && x<m.size.w && y>0 && y<m.size.h);
      for (const o of m.obstacles) assert.ok(Math.hypot(x-o.pos.x,y-o.pos.y)>o.r+4);
      const crown = new Vector3(m.start.x/METRE,1.88,m.start.y/METRE).project(camera);
      const foot = new Vector3(m.start.x/METRE,0,m.start.y/METRE).project(camera);
      assert.ok(crown.y<.82 && crown.y>.2 && foot.y>-.97, m.id+' '+i+' '+foot.y);
      assert.ok(Math.abs(crown.x)<.6 && foot.x<.1);
    }
    const end = camera.matrixWorld.clone();
    lens.at(0);
    assert.notDeepEqual(camera.matrixWorld,end);
    lens.at(approachSeconds+50);
    assert.deepEqual(camera.matrixWorld,end);
  }
});
