import { createCanvas } from '@napi-rs/canvas';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SkinnedMesh, Vector3 } from 'three';
import { DEFAULT_LOOK } from '../../src/render/look.ts';
import { fitting } from '../../src/render/valley/fitting.ts';
import { release } from '../../src/render/valley/release.ts';

test('fitting: the selected part stays inside the square while the soldier breathes', () => {
  const atlas = Object.assign(createCanvas(48,32), { naturalWidth: 48, naturalHeight: 32 });
  Object.defineProperty(globalThis,'document',{ configurable:true, value:{ createElement: () => createCanvas(16,16) } });
  try {
    for (const focus of ['uniforms','guns','helmets'] as const) {
      const look = { ...DEFAULT_LOOK, helmet: 'net' as const, patch: true };
      const view = fitting(atlas as unknown as HTMLImageElement,look,focus);
      assert.equal(view.matches({ ...look },focus),true);
      assert.equal(view.matches({ ...look, gun: '#aebcca' },focus),false);
      assert.equal(view.matches(look,focus === 'guns' ? 'helmets' : 'guns'),false);
      const mesh = view.scene.getObjectByName('uniform');
      assert.ok(mesh instanceof SkinnedMesh);
      const part = focus === 'guns' ? 'rifle' : focus === 'helmets' ? 'head' : 'left.upperArm';
      const joint = mesh.skeleton.bones.findIndex(b => b.name === part);
      const ids = mesh.geometry.getAttribute('skinIndex');
      const pos = new Vector3();
      view.camera.updateMatrixWorld();
      const poses = [];
      for (const t of [0,1.8,3.1,5.6,7.25,0]) {
        view.inspect(t);
        view.scene.updateMatrixWorld(true);
        poses.push(mesh.skeleton.bones[joint]!.matrixWorld.toArray());
        let n = 0, outside = 0;
        for (let i = 0; i < ids.count; i++) {
          if (ids.getX(i) !== joint) continue;
          mesh.getVertexPosition(i,pos).applyMatrix4(mesh.matrixWorld).project(view.camera);
          n++;
          if (Math.max(Math.abs(pos.x),Math.abs(pos.y)) > .99) outside++;
        }
        assert.ok(n > 0);
        assert.equal(outside,0,focus + ' at ' + t + 's clips ' + outside + '/' + n);
      }
      assert.deepEqual(poses[0],poses.at(-1));
      assert.notDeepEqual(poses[0],poses[1]);
      view.dispose();
      release(view.scene);
    }
  } finally {
    Reflect.deleteProperty(globalThis,'document');
  }
});
