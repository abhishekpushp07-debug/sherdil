import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import assert from 'node:assert/strict';
import test from 'node:test';
import { checkSource } from '../../tools/constitution-check.ts';

const app = 'src/app/sample.ts';

test('constitution: flags any type', () => {
  const text = [
    'const target: any = data;',
    'const result = target as any;',
    'type Pairs = Map<string, Array<any>>;',
    'const any = choices.some(valid);',
  ].join('\n');
  assert.deepEqual(checkSource(app, text), [1, 2, 3].map(line => ({ path: app, line, rule: 'any' })));
});

test('constitution: ignores comments and strings', () => {
  const text = [
    '// const skipped: any = 3;',
    '/* two lines',
    '   of text as any */',
    'const url = "https://host/a: any";',
    "const quote = 'don\\'t flag: any';",
    'const sample = `as any and \\${outside as any}',
    '  ${format({ label: "as any", text: `${value as any}` })} raw: any`;',
    'const next = "https://host" as /* allowed comment */ any;',
  ].join('\r\n');
  assert.deepEqual(checkSource(app, text), [7, 8].map(line => ({ path: app, line, rule: 'any' })));
});

test('constitution: flags class and enum', () => {
  const text = [
    'export class Pilot {}',
    'export default abstract class Field {}',
    'declare class Vehicle {}',
    'enum Kind { One }',
    'export const enum Heading { North }',
    'declare enum Level { Low }',
    'const labels = { className: 1, enumValue: 2, class: "name", enum: "type" };',
    'const item = sample.className + sample.enumValue;',
    'class A {} export enum B {}',
  ].join('\n');
  assert.deepEqual(checkSource(app, text), [
    ...[1, 2, 3].map(line => ({ path: app, line, rule: 'class' })),
    ...[4, 5, 6].map(line => ({ path: app, line, rule: 'enum' })),
    { path: app, line: 9, rule: 'class' },
    { path: app, line: 9, rule: 'enum' },
  ]);
});

const core = 'src/core/rng.ts';

test('constitution: core has no random or Date', () => {
  const text = [
    '// Seeded random numbers (mulberry32). The core never calls Math.random or Date.',
    'const update = validate(lastDate); const value = Math.randomize();',
    'const roll = Math /* seeded? */ .random();',
    'const now = new Date(Date.now());',
    'const label = `Date ${Math.random()}`;',
    'const clock = Date.now(); const choose = Math.random;',
  ].join('\n');
  assert.deepEqual(checkSource(core, text), [
    { path: core, line: 3, rule: 'Math.random' },
    { path: core, line: 4, rule: 'Date' },
    { path: core, line: 5, rule: 'Math.random' },
    { path: core, line: 6, rule: 'Date' },
    { path: core, line: 6, rule: 'Math.random' },
  ]);
  const web = 'src/web/main.ts';
  assert.deepEqual(checkSource(web, text), [4, 6].map(line => ({ path: web, line, rule: 'Date.now' })));
  assert.deepEqual(checkSource('src/core-extra/main.ts', text), []);
});

test('constitution: core imports stay inside core', () => {
  const path = 'src/core/data/sample.ts';
  const text = [
    'import type { Vec } from "../types.ts";',
    'export { ammo } from "./arsenal.ts";',
    'import "../combat.ts";',
    'import type { Item } from "package-name";',
    'export type { Web } from "../../web/main.ts";',
  ].join('\n');
  const bad = (line: number) => ({ path, line, rule: 'core-import' });
  assert.deepEqual(checkSource(path, text), [bad(4), bad(5)]);
  assert.deepEqual(checkSource(app, text), []);
  const edges = [
    '// import "not-code";',
    'const note = "export * from \'outside\'";',
    'export * as kit from /* local */ ".././data/arsenal.ts";',
    'import {',
    '  type Label as Name,',
    '} from "../../core-extra/label.ts";',
    'const data = import("../types.ts");',
    'const other = import("node:fs");',
    'import "../../web/settings.ts";',
  ].join('\n');
  assert.deepEqual(checkSource(path, edges), [bad(4), bad(8), bad(9)]);
});

test('constitution: scan fails on a planted fault', t => {
  const folder = mkdtempSync(join(tmpdir(), 'sherdil-constitution-'));
  t.after(() => rmSync(folder, { recursive: true, force: true }));
  mkdirSync(join(folder, 'nested'));
  writeFileSync(join(folder, 'nested', 'bad.ts'), '// ignored\nclass Problem {}');
  writeFileSync(join(folder, 'second.ts'), 'let value: any;');
  writeFileSync(join(folder, 'other.md'), 'enum Ignore {}');
  const run = (...paths: string[]) => spawnSync(process.execPath, ['tools/constitution-check.ts', ...paths], { encoding: 'utf8' });
  const bad = run(folder);
  assert.equal(bad.status, 1);
  const output = bad.stdout + bad.stderr;
  assert.match(output, /nested\/bad\.ts:2: class/);
  assert.match(output, /second\.ts:1: any/);
  assert.doesNotMatch(output, /other\.md/);
  const good = run();
  assert.equal(good.status, 0, good.stdout + good.stderr);
  assert.equal(good.stdout.trim(), 'constitution OK');
});

test('constitution: core has no hypot', () => {
  const text = [
    '// Math.sqrt only (exact on every engine), never Math.hypot.',
    'const length = Math.hypot(dx, dy);',
    'const distance = Math /* comment */ .hypot;',
    'const helper = Math["hypot"];',
    'const hint = "Math.hypot"; const key = Math.hypothetical;',
  ].join('\n');
  assert.deepEqual(checkSource(core, text), [2, 3, 4].map(line => ({ path: core, line, rule: 'Math.hypot' })));
  assert.deepEqual(checkSource('test/core.test.ts', text), []);
});

test('constitution: core has no Date.now', () => {
  const text = [
    'const candidate = updateAt + lastDate;',
    'const stamp = new Date();',
    'const clock = Date.now;',
    'const milliseconds = Date.now();',
  ].join('\n');
  assert.deepEqual(checkSource(core, text), [2, 3, 4].map(line => ({ path: core, line, rule: 'Date' })));
  const web = 'src/web/main.ts';
  assert.deepEqual(checkSource(web, text), [3, 4].map(line => ({ path: web, line, rule: 'Date.now' })));
});

test('constitution: core has no performance', () => {
  const text = [
    'const start = performance.now();',
    'const clock = performance;',
    'const end = globalThis.performance.now();',
    'const performanceNote = "performance.now"; // performance',
  ].join('\n');
  assert.deepEqual(checkSource(core, text), [1, 2, 3].map(line => ({ path: core, line, rule: 'performance' })));
  assert.deepEqual(checkSource('src/web/main.ts', text), []);
});

test('constitution: one entropy source', () => {
  const text = [
    'const note = "crypto.getRandomValues"; // Date.now()',
    'globalThis.crypto.getRandomValues(words);',
    'crypto?.["getRandomValues"](words);',
    'Date /* clock */ .now();',
    'const clock = Date["now"];',
    'performance.now(); Math.random();',
  ].join('\n');
  const random = (path: string) => [2, 3].map(line => ({ path, line, rule: 'crypto.getRandomValues' }));
  for (const path of [app, 'src/web/main.ts']) {
    assert.deepEqual(checkSource(path, text), [
      ...random(path),
      ...[4, 5].map(line => ({ path, line, rule: 'Date.now' })),
    ]);
  }
  for (const path of ['src/platform/other.ts', 'src/render/scene.ts']) {
    assert.deepEqual(checkSource(path, text), random(path));
  }
  assert.deepEqual(checkSource('src/platform/entropy.ts', text), []);
  assert.deepEqual(checkSource('test/app/entropy.test.ts', text), []);
  assert.deepEqual(checkSource(core, 'crypto.getRandomValues(words);'), [
    { path: core, line: 1, rule: 'crypto.getRandomValues' },
  ]);
});

test('constitution: phone access is fenced', () => {
  const text = [
    'window.addEventListener("focus", resume);',
    'const root = document.body;',
    'const storage = localStorage;',
    'const online = globalThis.navigator.onLine;',
  ].join('\n');
  const rules = ['window', 'document', 'localStorage', 'navigator'];
  for (const path of [app, core, 'src/web/menu.ts', 'src/rendering/view.ts', 'src/platform/../menu.ts']) {
    assert.deepEqual(checkSource(path, text), rules.map((rule, i) => ({ path, line: i + 1, rule })));
  }
  for (const path of ['src/platform/store.ts', 'src/render/valley/view.ts', 'src/web/main.ts', 'test/helper.ts']) {
    assert.deepEqual(checkSource(path, text), []);
  }
});

test('constitution: comments are ignored', () => {
  const text = [
    '// window.innerWidth and document.body',
    '/* localStorage',
    '   navigator */',
    'const label = "window document localStorage navigator";',
    "const caption = 'document and window';",
    'const settings = { windowSize: 128 }; settings.windowSize;',
    'const example = `window and \\${document.title}`;',
    'const size = window.innerWidth;',
    'const status = `literal navigator ${format({',
    '  label: "document",',
    '  text: `${navigator.onLine}`',
    '})} localStorage`;',
    'const title = `literal window ${document.title}`;',
  ].join('\r\n');
  assert.deepEqual(checkSource(app, text), [
    { path: app, line: 8, rule: 'window' },
    { path: app, line: 11, rule: 'navigator' },
    { path: app, line: 13, rule: 'document' },
  ]);
});

test('constitution: flags words in app code', () => {
  const text = [
    'text(c, "Dukaan");',
    'text(c, "fps"); const status = { kind: "locked" };',
    'ctx.fillText( /* label */ \'Open now\', x, y);',
    'const heading = "दुकान";',
    'text(c, `Score: ${score}`);',
    'ctx.fillText(`${n} lives`, x, y);',
    'const hint = `${n} अंक`;',
    'text(canvasFor(id, 1),',
    '  "Play!", x, y, "white", "center");',
    'text(c, translate("shop.locked"), x, y, "black");',
    'text(c, state.kind === "locked" ? title : name);',
    'import { labels } from "./भाषा.ts";',
    'const data = import("./खेल.ts");',
    '// text(c, "Hello"); /* अंक */',
    '/* ctx.fillText("दुकान", x, y) */',
    'const label = `text(c, "Hello")`;',
    'ctx.fillText?.((`',
    '  Victory`), x, y);',
    'text(c, `${translate("shop.title")}`);',
    'const view = import(`./भाषा/${id}.ts`);',
  ].join('\r\n');
  const lines = [1, 3, 4, 5, 6, 7, 9, 18];
  assert.deepEqual(checkSource(app, text), lines.map(line => ({ path: app, line, rule: 'app-words' })));
  assert.deepEqual(checkSource('src/app-extra/help.ts', text), []);
});

test('constitution: allow-list permits technical words', () => {
  const text = [
    'text(c, "menu.play");',
    'ctx.fillText("value:clock", x, y);',
    'text(c, `value:mission.time`);',
    'text(c, "WebGL"); ctx.fillText("WebAudio", x, y);',
    'text(c, "Khelo");',
    'ctx.fillText("Khelo.", x, y);',
    'text(c, "shopkeeper");',
    'text(c, "value:open now");',
    'text(c, "WebGL mode");',
    'text(c, `Khelo ${name}`);',
    'text(c, "menu.खेल");',
  ].join('\n');
  assert.deepEqual(checkSource(app, text), [5, 6, 7, 8, 9, 10, 11].map(line => ({ path: app, line, rule: 'app-words' })));
});

test('constitution: core cannot use effects', () => {
  const path = 'src/core/rules.ts';
  const text = [
    'import type { Fx } from "../render/fx.ts";',
    'fxStep(fx, events);',
    'const state = fxNew();',
    'fxWatch?.(fx, w);',
    'export { drawWorld } from "../render/draw.ts";',
  ].join('\n');
  assert.deepEqual(checkSource(path, text), [
    { path, line: 1, rule: 'core-render' },
    { path, line: 2, rule: 'core-effects' },
    { path, line: 3, rule: 'core-effects' },
    { path, line: 4, rule: 'core-effects' },
    { path, line: 5, rule: 'core-render' },
  ]);
  assert.deepEqual(checkSource(path, '// fxStep()\nimport "./sim.ts";\nconst note = "fxNew()";'), []);
  assert.deepEqual(checkSource('src/web/main.ts', text), []);
});

test('constitution: payment words are flagged', t => {
  const path = 'src/shop.ts';
  const words = ['billing', 'PAYMENT', 'purchase', 'Upi', 'paywall', 'Rupee', '₹50'];
  const source = ['// occupied, purchaser, postpaidBilling, upiCode, rupees, pre_payment',
    ...words.map(word => '// "' + word + '"')].join('\r\n');
  assert.deepEqual(checkSource(path, source), words.map((_, i) => ({
    path, line: i + 2, rule: 'payment-words',
  })));

  const folder = mkdtempSync(join(tmpdir(), 'sherdil-words-'));
  t.after(() => rmSync(folder, { recursive: true, force: true }));
  mkdirSync(join(folder, 'src'));
  mkdirSync(join(folder, 'design', 'nested'), { recursive: true });
  writeFileSync(join(folder, 'src', 'prompt.html'), '<p>\nPaywall</p>');
  writeFileSync(join(folder, 'design', 'nested', 'offer.json'), '[\n  "ok",\n  "₹10"\n]');
  const tool = join(process.cwd(), 'tools/constitution-check.ts');
  const run = (cwd: string) => spawnSync(process.execPath, [tool], { cwd, encoding: 'utf8' });
  const bad = run(folder);
  assert.equal(bad.status, 1);
  assert.match(bad.stderr, /src\/prompt\.html:2: payment-words/);
  assert.match(bad.stderr, /design\/nested\/offer\.json:3: payment-words/);
  const clean = run(process.cwd());
  assert.equal(clean.status, 0, clean.stdout + clean.stderr);
});
