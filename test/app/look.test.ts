import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import shop from '../../design/shop.json' with { type: 'json' };
import { PLAYER } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { BAND, drawEnemy, drawPreview, drawSoldier, drawWorld, fxNew } from '../../src/render/draw.ts';
import { DEFAULT_LOOK, gunColour, lookFor, patchRect, uniformColours } from '../../src/render/look.ts';
import { PAL } from '../../src/render/paint.ts';
import { drawStill, STILL_KEYS } from '../../src/render/stills.ts';
import { fakeCanvas } from './fake-canvas.ts';

test('look: the game passes the saved look to both field cameras once per mission', () => {
  const game = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  const start = game.slice(game.indexOf('function start(id:'), game.indexOf('world = endless ?'));
  assert.match(start, /missionLook = lookFor\(save\.wearing\)/);
  assert.equal(game.match(/lookFor\(save\.wearing\)/g)?.length, 1);
  assert.match(game, /prepareValley\(canvas, invalidate, \(\) => missionLook\)/);
  assert.match(game, /drawWorld\(c, world, fx, L, null, true, missionLook\b/);
  assert.doesNotMatch(game, /uniformColors\(/);
});

test('look: default is jungle, steel and standard', () => {
  assert.deepEqual(DEFAULT_LOOK, {
    body: '#4F6B3A', dark: '#34482A', gun: '#22262B', helmet: 'standard', patch: false,
  });
  assert.equal(DEFAULT_LOOK.body.toLowerCase(), PAL.olive);
  assert.equal(DEFAULT_LOOK.dark.toLowerCase(), PAL.oliveDark);
  assert.equal(DEFAULT_LOOK.gun.toLowerCase(), PAL.gun);
});

test('look: twelve uniforms with valid colours', () => {
  assert.equal(shop.uniforms.length, 12);
  for (const row of shop.uniforms) {
    const actual = uniformColours(row.id);
    assert.match(actual.body, /^#[0-9a-f]{6}$/i);
    assert.match(actual.dark, /^#[0-9a-f]{6}$/i);
    assert.deepEqual(actual, { body: `#${row.body}`, dark: `#${row.dark}`, patch: row.id === 'patch' });
  }
});

test('look: eight gun colours', () => {
  assert.equal(shop.guns.length, 8);
  for (const row of shop.guns) {
    assert.match(gunColour(row.id), /^#[0-9a-f]{6}$/i);
    assert.equal(gunColour(row.id), `#${row.colour}`);
  }
  assert.equal(gunColour('missing'), DEFAULT_LOOK.gun);
});

test('look: unknown ids fall back to default', () => {
  const wearing = { uniform: 'patch', gun: 'snow', helmet: 'net' };
  assert.deepEqual(lookFor(wearing), { ...DEFAULT_LOOK, gun: '#CCD4DB', helmet: 'net', patch: true });
  assert.deepEqual(lookFor({ uniform: 'snow', gun: 'unknown', helmet: 'gold' }), {
    body: '#DDE3E8', dark: '#9AA6B2', gun: DEFAULT_LOOK.gun, helmet: 'gold', patch: false,
  });
  assert.deepEqual(lookFor({ uniform: 'bad', gun: 'bad', helmet: 'bad' }), DEFAULT_LOOK);
});

test('look: drawSoldier fills with look colours', () => {
  const { c, marks } = fakeCanvas();
  const look = { body: '#B59A6A', dark: '#7D6A45' };
  drawSoldier(c, 40, 50, 0, null, true, look);
  const fills = marks.filter(mark => mark.mode === 'fill');
  assert.ok(fills.some(({ colour, path }) => colour === look.body.toLowerCase()
    && path.some(shape => shape.kind === 'arc' && shape.r === PLAYER.r)));
  assert.ok(fills.some(({ colour, path }) => colour === look.dark.toLowerCase()
    && path.some(shape => shape.kind === 'box' && shape.w === 8 && shape.h === 14)));
  assert.ok(fills.some(({ colour, path }) => colour === look.dark.toLowerCase()
    && path.some(shape => shape.kind === 'arc' && shape.r === 8.5)));
  assert.ok(fills.some(({ colour, path }) => colour === PAL.red
    && path.some(shape => shape.kind === 'box' && shape.w === 3 && shape.h === 8)));
});

test('look: the rifle uses the gun colour', () => {
  const { c, marks } = fakeCanvas();
  const gun = gunColour('snow');
  drawSoldier(c, 40, 50, 0, null, false, { gun });
  const rifle = marks.filter(mark => mark.mode === 'stroke' && mark.path.some(shape =>
    shape.kind === 'line' && shape.from[0] === 4 && shape.to[0] === 24));
  assert.deepEqual(rifle.map(mark => mark.colour), [PAL.ink, gun.toLowerCase()]);

  marks.length = 0;
  drawEnemy(c, 'sipahi', 40, 50, 0, 1, false, false);
  assert.ok(marks.some(mark => mark.mode === 'stroke' && mark.colour === PAL.gun));
  assert.ok(!marks.some(mark => mark.colour === gun.toLowerCase()));
});

test('look: net helmet draws crossed lines', () => {
  const { c, marks } = fakeCanvas();
  drawSoldier(c, 40, 50, 0, null, false, { helmet: 'net' });
  const lines = marks.filter(mark => mark.mode === 'stroke' && mark.colour === PAL.bagDark)
    .flatMap(mark => mark.path.filter(shape => shape.kind === 'line'));
  assert.equal(lines.length, 4);
  assert.equal(lines.filter(({ from, to }) => to[1] > from[1]).length, 2);
  assert.equal(lines.filter(({ from, to }) => to[1] < from[1]).length, 2);
  for (const { from, to } of lines) {
    for (const [x, y] of [from, to]) assert.ok(Math.hypot(x - 3, y) < 8.5);
  }
  marks.length = 0;
  drawSoldier(c, 40, 50, 0, null, false, { helmet: 'standard' });
  assert.ok(!marks.some(mark => mark.mode === 'stroke' && mark.colour === PAL.bagDark));
});

test('look: snow cover and goggles differ', () => {
  const { c, marks } = fakeCanvas();
  drawSoldier(c, 40, 50, 0, null, false, { helmet: 'snowcover' });
  assert.ok(marks.some(mark => mark.mode === 'fill' && mark.colour === PAL.white
    && mark.path.some(shape => shape.kind === 'arc' && shape.r >= 7)));
  assert.ok(marks.some(mark => mark.mode === 'stroke' && mark.colour === PAL.ink
    && mark.path.some(shape => shape.kind === 'arc' && shape.r >= 7 && shape.r < PLAYER.r)));

  marks.length = 0;
  drawSoldier(c, 40, 50, 0, null, false, { helmet: 'goggles' });
  const lenses = marks.filter(mark => mark.mode === 'fill' && mark.colour === '#b4d7e4')
    .flatMap(mark => mark.path.filter(shape => shape.kind === 'arc'));
  assert.equal(lenses.length, 2);
  assert.ok(lenses.every(lens => lens.x > 6 && lens.r >= 2));
  assert.ok(lenses[0]!.y * lenses[1]!.y < 0);
  assert.ok(!marks.some(mark => mark.mode === 'fill' && mark.colour === PAL.white));
});

test('look: stripe and gold use their colours', () => {
  const { c, marks } = fakeCanvas();
  const looks = new Set<string>();
  for (const row of shop.helmets) {
    marks.length = 0;
    const look = lookFor({ uniform: 'black', gun: 'steel', helmet: row.id });
    drawSoldier(c, 40, 50, 0, null, false, look);
    looks.add(JSON.stringify(marks));
    if (row.id === 'stripe') {
      const stripe = marks.find(mark => mark.mode === 'stroke' && mark.colour === '#f0cf57')?.path[0];
      assert.ok(stripe?.kind === 'line' && stripe.to[0] - stripe.from[0] >= 10 && stripe.from[1] === stripe.to[1]);
    }
    if (row.id === 'gold') {
      assert.ok(marks.some(mark => mark.mode === 'fill' && mark.colour === '#c9a227'
        && mark.path.some(shape => shape.kind === 'arc' && shape.r >= 7)));
      assert.ok(marks.some(mark => mark.mode === 'fill' && mark.colour === PAL.white
        && mark.path.some(shape => shape.kind === 'arc' && shape.r < 2)));
    }
  }
  assert.equal(looks.size, 6);
});

test('look: patch sits on the left shoulder', () => {
  const locations = [
    [0, 43, 41],
    [-Math.PI / 2, 31, 47],
    [Math.PI, 37, 59],
    [Math.PI / 2, 49, 53],
  ] as const;
  for (const [face, cx, cy] of locations) {
    const patch = patchRect(40, 50, face);
    assert.equal(patch.w, 7);
    assert.equal(patch.h, 5);
    assert.ok(Math.abs(patch.x + patch.w / 2 - cx) < 1e-10);
    assert.ok(Math.abs(patch.y + patch.h / 2 - cy) < 1e-10);
  }
});

test('look: patch bands are saffron, white, green from top', () => {
  const { c, marks } = fakeCanvas();
  for (const face of [0, Math.PI / 2, Math.PI, Math.PI * 1.5, 0.71]) {
    marks.length = 0;
    drawSoldier(c, 60, 60, face, null, false, { patch: true });
    const top = patchRect(60, 60, face);
    const x = Math.round(top.x), y = Math.round(top.y);
    const bands = marks.filter(mark => mark.mode === 'fill'
      && mark.path.some(shape => shape.kind === 'box' && shape.w === 7));
    assert.deepEqual(bands.map(({ colour, path }) => ({ colour, box: path[0] })), [
      { colour: PAL.saffron, box: { kind: 'box', x, y, w: 7, h: 2 } },
      { colour: PAL.white, box: { kind: 'box', x, y: y + 2, w: 7, h: 1 } },
      { colour: PAL.flagGreen, box: { kind: 'box', x, y: y + 3, w: 7, h: 2 } },
    ]);
    assert.ok(bands.every(({ transform }) => transform.isIdentity));
  }
});

test('look: saathi keep the band on any uniform', () => {
  const { c, marks } = fakeCanvas();
  for (const uniform of ['patch', 'whitecamo']) {
    const look = lookFor({ uniform, gun: 'steel', helmet: 'snowcover' });
    for (const band of Object.values(BAND)) {
      marks.length = 0;
      drawSoldier(c, 50, 50, 0.7, band, false, look);
      const isBand = ({ path }: typeof marks[number]) =>
        path.some(shape => shape.kind === 'arc' && shape.x === -5 && shape.y === -9 && shape.r === 4.5);
      const fill = marks.findIndex(mark => isBand(mark) && mark.mode === 'fill' && mark.colour === band);
      assert.ok(fill > 0);
      assert.ok(isBand(marks[fill + 1]!) && marks[fill + 1]?.colour === PAL.ink);
      if (look.patch) {
        const green = marks.findIndex(mark => mark.mode === 'fill' && mark.colour === PAL.flagGreen);
        assert.ok(green > 0 && green < fill);
      }
    }
  }
});

test('look: drawWorld dresses soldier and saathi', () => {
  const world = createWorld(missionById(4), 71, expectedLoadout(4));
  const { c, marks } = fakeCanvas();
  world.saathi.push(
    { kind: 'medic', pos: { x: world.p.pos.x - 40, y: world.p.pos.y + 50 }, cd: 0 },
    { kind: 'gunner', pos: { x: world.p.pos.x + 40, y: world.p.pos.y + 50 }, cd: 0 },
  );
  drawWorld(c, world, fxNew(false), key => key, null, false, { body: '#5B306A' });
  const bodies = marks.filter(mark => mark.mode === 'fill'
    && mark.path.some(shape => shape.kind === 'arc' && shape.x === 0 && shape.y === 0 && shape.r === PLAYER.r));
  assert.equal(bodies.filter(mark => mark.colour === '#5b306a').length, world.saathi.length + 1);
  assert.equal(world.m.objective.kind, 'rescue');
  assert.equal(bodies.filter(mark => mark.colour === PAL.olive).length, world.m.objective.casualties.length);
});

test('look: preview scales by six', () => {
  const { c, marks } = fakeCanvas();
  c.translate(3, 7);
  drawPreview(c, 80, 150, { body: '#982345' });
  const body = marks.find(mark => mark.mode === 'fill' && mark.colour === '#982345'
    && mark.path.some(shape => shape.kind === 'arc' && shape.x === 0 && shape.y === 0 && shape.r === PLAYER.r));
  assert.ok(body);
  const { a, b, c: cross, d, e, f } = body.transform;
  assert.ok(Math.abs(a) < 1e-8 && Math.abs(d) < 1e-8);
  assert.deepEqual([b, cross, e, f], [-6, 6, 83, 157]);
  const after = c.getTransform();
  assert.deepEqual([after.a, after.b, after.c, after.d, after.e, after.f], [1, 0, 0, 1, 3, 7]);
});

test('look: every shop id resolves', () => {
  const base = { uniform: 'jungle', gun: 'steel', helmet: 'standard' };
  assert.deepEqual(lookFor(base), DEFAULT_LOOK);
  for (const [group, count] of [['uniforms', 12], ['guns', 8], ['helmets', 6]] as const) {
    const ids = shop[group].map(item => item.id);
    assert.equal(ids.length, count);
    assert.equal(new Set(ids).size, count);
  }
  for (const item of shop.uniforms) {
    assert.deepEqual(lookFor({ ...base, uniform: item.id }),
      { ...DEFAULT_LOOK, body: `#${item.body}`, dark: `#${item.dark}`, patch: item.id === 'patch' });
  }
  for (const item of shop.guns) {
    assert.deepEqual(lookFor({ ...base, gun: item.id }), { ...DEFAULT_LOOK, gun: `#${item.colour}` });
  }
  for (const item of shop.helmets) {
    assert.deepEqual(lookFor({ ...base, helmet: item.id }), { ...DEFAULT_LOOK, helmet: item.id });
  }
});

test('look: stills use the default look', () => {
  const { c, marks } = fakeCanvas();
  const alternate = lookFor({ uniform: 'whitecamo', gun: 'gold', helmet: 'gold' });
  for (const key of STILL_KEYS) {
    marks.length = 0;
    drawStill(c, key);
    const original = marks.slice();
    drawSoldier(c, 650, 650, 0, null, false, alternate);
    marks.length = 0;
    drawStill(c, key);
    assert.deepEqual(marks, original, key);
    const bodies = marks.filter(mark => mark.mode === 'fill'
      && mark.path.some(shape => shape.kind === 'arc' && shape.x === 0 && shape.y === 0 && shape.r === PLAYER.r));
    const expected = key === 'story.6' ? 1 : key === 'story.end1' ? 4 : 0;
    assert.equal(bodies.length, expected, key);
    assert.ok(bodies.every(body => body.colour === PAL.olive), key);
  }
});

test('look: the world is unchanged by drawing a look', () => {
  const world = createWorld(missionById(1), 71, expectedLoadout(1));
  const before = JSON.stringify(world);
  const { c } = fakeCanvas();
  drawWorld(c, world, fxNew(false), key => key, null, true, lookFor({ uniform: 'veer', gun: 'gold', helmet: 'gold' }));
  assert.equal(JSON.stringify(world), before);

  const source = readFileSync(new URL('../../src/render/look.ts', import.meta.url), 'utf8');
  const imports = [...source.matchAll(/\b(?:from\s+|import\s*(?:\(\s*)?)['"]([^'"]+)['"]/g)].map(match => match[1]);
  assert.deepEqual(imports, ['../../design/shop.json']);
});
