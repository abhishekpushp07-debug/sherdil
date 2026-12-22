import { lookFor } from '../../src/render/look.ts';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Color, FogExp2, Mesh, Texture, Vector3 } from 'three';
import { MISSIONS } from '../../src/core/data/missions.ts';
import { METRE } from '../../src/render/valley/camera.ts';
import { release } from '../../src/render/valley/release.ts';
import { approachCamera, approachSeconds, surveyLocation, surveyShot } from '../../src/render/valley/survey.ts';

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

test('brief terrain: landmarks occupy their actual map positions and the crossing has a deck', () => {
  for (const m of [MISSIONS[0]!,MISSIONS[5]!]) {
    const original = JSON.stringify(m);
    const view = surveyLocation({} as HTMLImageElement,m,false);
    assert.ok(view.scene.getObjectByName('Valley'));
    assert.equal(!!view.bridge,m.id===6);
    if (m.id===6) assert.ok(view.scene.getObjectByName('Steel trusses and cable rails'));
    for (const [i,o] of m.obstacles.entries()) {
      const point = view.cover.root.children[i+1]!.position;
      assert.equal(point.x,o.pos.x/METRE);
      assert.equal(point.z,o.pos.y/METRE);
    }
    view.at(1.2);
    view.at(10);
    assert.equal(JSON.stringify(m),original);
    view.dispose();
    release(view.scene);
  }
});

test('brief sky: day, moonlight and both whiteouts follow the selected mission', () => {
  for (const id of [1,5,8,18]) {
    const m = MISSIONS[id-1]!;
    const v = surveyLocation({} as HTMLImageElement,m,true);
    const bg = v.scene.background;
    assert.ok(v.scene.fog instanceof FogExp2);
    assert.equal(!!v.scene.getObjectByName('Moonlit pass'),id===5);
    if (id===1) {
      assert.ok(bg instanceof Texture);
      assert.ok(Math.abs(bg.repeat.x*1.5/bg.repeat.y-v.camera.aspect)<1e-6);
      assert.ok(bg.offset.x+bg.repeat.x<=1 && bg.offset.y>=0);
    } else {
      assert.ok(bg instanceof Color);
      assert.ok(v.scene.fog.density>.02);
      assert.ok(v.scene.fog.color.equals(bg));
    }
    v.dispose();
    release(v.scene);
  }
});

test('brief kit: the fitted hero retains one skin at the actual start throughout the shot', () => {
  const m = MISSIONS[5]!;
  const look = lookFor({ uniform:'snow', gun:'gold', helmet:'goggles' });
  const shot = surveyShot({} as HTMLImageElement,m,false,look);
  const start = new Vector3(m.start.x/METRE,shot.figure.root.position.y,m.start.y/METRE);
  const {root} = shot.figure;
  assert.equal(root.parent,shot.scene);
  assert.equal(shot.scene.getObjectsByProperty('name','uniform').length,1);
  const skin = root.getObjectByName('uniform');
  assert.ok(skin);
  for (const seconds of [0,1.8,3.5,4.2,20]) {
    assert.equal(shot.advance(seconds),seconds<4.2);
    assert.deepEqual(root.position,start);
    assert.equal(root.getObjectByName('uniform'),skin);
  }
  shot.dispose();
  release(shot.scene);
});

test('brief gaze: the head checks the ridge once and settles without accumulating rotation', () => {
  const shot = surveyShot({} as HTMLImageElement,MISSIONS[0]!,false);
  const head = shot.figure.root.getObjectByName('head')!;
  function face(t: number) {
    shot.advance(t);
    return head.quaternion.clone();
  }
  const first = face(0), ridge = face(1.3), trail = face(4.2);
  assert.ok(first.angleTo(ridge)>.5 && ridge.angleTo(trail)>.6);
  assert.deepEqual(ridge,face(1.3));
  assert.deepEqual(trail,face(7));
  shot.dispose();
  release(shot.scene);
});

test('brief breath: one exhale follows the scarf and leaves the resting frame clear', () => {
  for (const reduced of [false,true]) {
    const shot = surveyShot({} as HTMLImageElement,MISSIONS[0]!,reduced);
    const head = shot.figure.root.getObjectByName('head')!;
    const vapor = shot.scene.getObjectByName('Cold breath');
    assert.equal(!!vapor,!reduced);
    assert.equal(shot.advance(0),!reduced);
    const pose = head.quaternion.clone(), view = shot.camera.matrixWorld.clone();
    assert.ok(!vapor?.visible);
    shot.advance(1.2);
    if (vapor) {
      assert.equal(vapor.visible,true);
      assert.deepEqual(vapor.position,head.localToWorld(new Vector3(0,.066,-.135)));
    }
    shot.advance(4.2);
    assert.ok(!vapor?.visible);
    if (reduced) {
      assert.ok(pose.equals(head.quaternion));
      assert.deepEqual(view,shot.camera.matrixWorld);
    }
    shot.dispose();
    release(shot.scene);
  }
});

test('brief pass: the far peaks follow the pan without exposing a repeated edge', () => {
  const shot = surveyLocation({} as HTMLImageElement,MISSIONS[0]!,false);
  const sky = shot.scene.background;
  assert.ok(sky instanceof Texture);
  let left: number = 0, top: number = 0;
  for (let i=0;i<=84;i++) {
    shot.at(i/20);
    const x: number = sky.offset.x;
    const y: number = sky.offset.y;
    assert.ok(x>=left && x+sky.repeat.x<=1);
    assert.ok(y>=top && y+sky.repeat.y<=1);
    left = x;
    top = y;
  }
  assert.ok(left>.34 && top>.16);
  shot.dispose();
  release(shot.scene);
});

test('brief footing: the boots meet the local face and keep their contact as the chest turns', () => {
  for (const id of [1,6,16]) {
    const shot = surveyShot({} as HTMLImageElement,MISSIONS[id-1]!,false);
    const contact = shot.scene.getObjectByName('Boot contact');
    assert.ok(contact instanceof Mesh && contact.visible);
    const pos = contact.geometry.getAttribute('position');
    const color = contact.geometry.getAttribute('color');
    const center = shot.figure.root.position;
    assert.ok(center.y>-.03 && center.y<.05);
    for (let slot=0;slot<2;slot++) {
      let dense = 0;
      for (let i=pos.count*slot/2;i<pos.count*(slot+1)/2;i++) {
        assert.ok(Math.abs(pos.getY(i)-center.y)<.05);
        if (color.getW(i)>.3) dense++;
      }
      assert.ok(dense>=2);
    }
    const revision = pos.version;
    shot.advance(1.8);
    shot.advance(4.2);
    assert.equal(pos.version,revision);
    shot.dispose();
    release(shot.scene);
  }
});

test('brief moon: stars and moon remain circular in a landscape inset during the turn', () => {
  const shot = surveyLocation({} as HTMLImageElement,MISSIONS[4]!,false);
  const moon = shot.scene.getObjectByName('Moonlit pass');
  assert.ok(moon instanceof Mesh);
  const uniforms = moon.material.uniforms;
  assert.equal(uniforms.skyWidth.value/1280,shot.camera.aspect);
  const ridge = uniforms.ridge.value;
  assert.equal(ridge.offset,uniforms.offset.value);
  shot.at(0);
  const left = ridge.offset.x;
  shot.at(4.2);
  assert.ok(ridge.offset.x-left>.3);
  shot.dispose();
  release(shot.scene);
});

test('brief flakes: only storms get a snow field and the card clock cannot outlive the pan', () => {
  for (const id of [1,8,18]) {
    const m = MISSIONS[id-1]!;
    const reduced = id===18;
    const v = surveyLocation({} as HTMLImageElement,m,reduced);
    const snow = v.scene.getObjectByName('spindrift');
    if (id===1) assert.equal(snow,undefined);
    else {
      assert.ok(snow instanceof Mesh);
      const u = snow.material.uniforms;
      assert.equal(u.glow.value,id===18 ? .5 : 1);
      assert.equal(snow.geometry.instanceCount,reduced ? 768 : 2304);
      assert.equal(u.center.value.x,m.start.x/METRE);
      assert.equal(u.center.value.y,m.start.y/METRE);
      for (const sec of [0,1.61,8.5]) {
        v.at(sec);
        assert.equal(u.elapsed.value,reduced ? 0 : Math.min(sec,4.2));
      }
    }
    v.dispose();
    release(v.scene);
  }
});

test('brief grove: distant needle tips keep a cutout without sample holes in the small frame', () => {
  const shot = surveyLocation({} as HTMLImageElement,MISSIONS[0]!,false);
  const grove = shot.scene.getObjectByName('Valley pines');
  assert.ok(grove instanceof Mesh && grove.material.alphaTest>0);
  assert.equal(grove.material.alphaToCoverage,false);
  shot.dispose();
  release(shot.scene);
});

test('brief stance: the profile separates hands and prop from the pack through the whole arc', () => {
  const shot = surveyShot({} as HTMLImageElement,MISSIONS[0]!,false);
  const {root} = shot.figure;
  const prop = root.getObjectByName('rifle')!;
  const head = root.getObjectByName('head')!;
  const tip = new Vector3(), brow = new Vector3();
  for (let i=0;i<=126;i++) {
    shot.advance(i/30);
    tip.set(0,0,-.862);
    prop.localToWorld(tip).project(shot.camera);
    head.getWorldPosition(brow).project(shot.camera);
    assert.ok(tip.x-brow.x>.27 && tip.x<.75 && tip.y>-.53 && tip.y<.4,
      JSON.stringify({i,tip,brow}));
  }
  shot.dispose();
  release(shot.scene);
});

test('brief sky life: the bird glides only on clear days and stays fixed in reduced motion', () => {
  for (const [id,reduced] of [[1,false],[6,true],[5,false],[8,true]] as const) {
    const shot = surveyLocation({} as HTMLImageElement,MISSIONS[id-1]!,reduced);
    const bird = shot.scene.getObjectByName('Bearded vulture');
    assert.equal(!!bird,id===1 || id===6);
    if (bird) {
      shot.at(0);
      const start = bird.position.clone();
      shot.at(3.2);
      assert.equal(start.equals(bird.position),reduced);
      shot.at(4.2);
      const end = bird.position.clone();
      shot.at(42);
      assert.ok(end.equals(bird.position));
    }
    shot.dispose();
    release(shot.scene);
  }
});
