// Fast checks that the design tables and the code agree. Later phases add their own tests to this folder.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import effects from '../../design/effects.json' with { type: 'json' };
import haptics from '../../design/haptics.json' with { type: 'json' };
import medals from '../../design/medals.json' with { type: 'json' };
import musicMap from '../../design/music-map.json' with { type: 'json' };
import music from '../../design/music.json' with { type: 'json' };
import soundMap from '../../design/sound-map.json' with { type: 'json' };
import sounds from '../../design/sfx.json' with { type: 'json' };
import unlocks from '../../design/unlocks.json' with { type: 'json' };
import { BLADE_R, DT, WEAPONS, WEAPON_IDS } from '../../src/core/data/arsenal.ts';
import { ENEMIES, ENEMY_KINDS } from '../../src/core/data/enemies.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import type { EnemyKind, WeaponId } from '../../src/core/types.ts';
import { PAL } from '../../src/render/primitives.ts';
import { checkStrings, loadDenyWords } from '../../tools/validate-data.ts';

const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
  weapons: { id: string; levels: unknown[] }[];
  enemies: { kind: string; hp: number }[];
  strings: Record<string, string[]>;
};

test('design: every weapon in the code is in design/data.json with the same levels', () => {
  for (const id of WEAPON_IDS) assert.deepEqual(design.weapons.find((w) => w.id === id)?.levels, WEAPONS[id].levels, id);
});
test('design: every enemy in the code is in design/data.json with the same health', () => {
  for (const k of ENEMY_KINDS) assert.equal(design.enemies.find((e) => e.kind === k)?.hp, ENEMIES[k].hp, k);
});

function checkMissionMusic(mission: number, track: string): void {
  assert.deepEqual(musicMap.filter(row => row.mission === mission), [{ mission, track }]);
  assert.ok(music.some(song => song.name === track));
}

test('music map: m1', () => checkMissionMusic(1, 'ladai'));
test('music map: m2', () => checkMissionMusic(2, 'ladai'));
test('music map: m3', () => checkMissionMusic(3, 'ladai'));
test('music map: m4', () => checkMissionMusic(4, 'ladai'));
test('music map: m5', () => checkMissionMusic(5, 'raat'));
test('music map: m6', () => checkMissionMusic(6, 'ladai'));
test('music map: m7', () => checkMissionMusic(7, 'ladai'));
test('music map: m8', () => checkMissionMusic(8, 'raat'));
test('music map: m9', () => checkMissionMusic(9, 'ladai'));
test('music map: m10', () => checkMissionMusic(10, 'commander'));
test('music map: m11', () => checkMissionMusic(11, 'sarhad'));
test('music map: m12', () => checkMissionMusic(12, 'raat'));
test('music map: m13', () => checkMissionMusic(13, 'sarhad'));
test('music map: m14', () => checkMissionMusic(14, 'raat'));
test('music map: m15', () => checkMissionMusic(15, 'raat'));
test('music map: m16', () => checkMissionMusic(16, 'sarhad'));
test('music map: m17', () => checkMissionMusic(17, 'sarhad'));
test('music map: m18', () => checkMissionMusic(18, 'raat'));
test('music map: m19', () => checkMissionMusic(19, 'sarhad'));
test('music map: m20', () => checkMissionMusic(20, 'commander'));

function checkFire(id: string, kind: string) {
  const fire = effects.fire.find(row => row.id === id);
  assert.ok(fire);
  assert.equal(fire.kind, kind);
  assert.ok(Object.hasOwn(PAL, fire.colour));
  assert.ok(fire.size > 0 && fire.life > 0);
  return fire;
}

test('effects: insas has a fire row', () => { checkFire('insas', 'streak'); });

test('effects: lmg has a fire row', () => {
  const lmg = checkFire('lmg', 'streak');
  assert.deepEqual(lmg, { ...checkFire('insas', 'streak'), id: 'lmg' });
});

test('effects: sniper has a fire row', () => {
  const fire = checkFire('sniper', 'line');
  assert.equal(fire.size, 4);
  assert.equal(fire.life, 0.18);
});

function checkWarningDisc(id: WeaponId): void {
  const fire = checkFire(id, 'disc');
  assert.equal(fire.colour, 'josh');
  assert.equal(fire.size, WEAPONS[id].levels[0]?.area);
  assert.equal(fire.life, WEAPONS[id].fuse);
}

test('effects: grenade has a fire row', () => checkWarningDisc('grenade'));
test('effects: mortar has a fire row', () => checkWarningDisc('mortar'));
test('effects: bofors has a fire row', () => checkWarningDisc('bofors'));

test('effects: bayonet has a fire row', () => {
  const fire = checkFire('bayonet', 'blade');
  assert.equal(fire.size, BLADE_R * 2);
  assert.equal(fire.life, DT);
});

function checkHit(id: string, blast: boolean): void {
  const hit = effects.hit.find(row => row.id === id);
  assert.deepEqual(hit, { id, flash: 'white', flashFrames: 2, push: 2, blast });
}

test('effects: insas has a hit row', () => checkHit('insas', false));
test('effects: lmg has a hit row', () => checkHit('lmg', false));
test('effects: sniper has a hit row', () => checkHit('sniper', false));
test('effects: grenade has a hit row', () => checkHit('grenade', true));
test('effects: mortar has a hit row', () => checkHit('mortar', true));
test('effects: bofors has a hit row', () => checkHit('bofors', true));
test('effects: bayonet has a hit row', () => checkHit('bayonet', false));

function checkEnemyEffects(enemy: EnemyKind, blood = true): void {
  assert.deepEqual(effects.hit.find(row => 'enemy' in row && row.enemy === enemy), {
    enemy, flash: 'white', flashFrames: 2,
  });
  assert.deepEqual(effects.fall.find(row => row.enemy === enemy), {
    enemy, kind: 'shrink-fade', life: 0.25, blood,
  });
}

test('effects: sipahi rows', () => checkEnemyEffects('sipahi'));
test('effects: tez rows', () => checkEnemyEffects('tez'));
test('effects: bhaari rows', () => checkEnemyEffects('bhaari'));
test('effects: bunker rows', () => checkEnemyEffects('bunker', false));
test('effects: sniper rows', () => checkEnemyEffects('sniper'));
test('effects: top rows', () => checkEnemyEffects('top'));
test('effects: drone rows', () => checkEnemyEffects('drone', false));
test('effects: boss rows', () => checkEnemyEffects('boss'));

function checkSound(id: string, event: string, expected: string, source: 'weapon' | 'enemy' = 'weapon'): void {
  const row = soundMap.find(item => item[source] === id && item.event === event);
  assert.equal(row?.sound, expected);
  if (expected === 'none') return;
  const recipe = sounds.find(sound => sound.name === expected);
  assert.ok(recipe);
  if (event === 'impact') assert.ok((recipe.maxPerSecond ?? 0) > 0);
}

test('sound map: insas fire', () => checkSound('insas', 'fire', 'fire'));
test('sound map: lmg fire', () => checkSound('lmg', 'fire', 'fire_lmg'));
test('sound map: sniper fire', () => checkSound('sniper', 'fire', 'rail'));
test('sound map: grenade fire', () => checkSound('grenade', 'fire', 'lob'));
test('sound map: mortar fire', () => checkSound('mortar', 'fire', 'whistle'));
test('sound map: bofors fire', () => checkSound('bofors', 'fire', 'whistle'));
test('sound map: bayonet fire', () => checkSound('bayonet', 'fire', 'blade'));

test('sound map: insas impact', () => checkSound('insas', 'impact', 'none'));
test('sound map: lmg impact', () => checkSound('lmg', 'impact', 'none'));
test('sound map: sniper impact', () => checkSound('sniper', 'impact', 'none'));
test('sound map: grenade impact', () => checkSound('grenade', 'impact', 'boom'));
test('sound map: mortar impact', () => checkSound('mortar', 'impact', 'boom'));
test('sound map: bofors impact', () => checkSound('bofors', 'impact', 'boom_big'));
test('sound map: bayonet impact', () => checkSound('bayonet', 'impact', 'blade'));
test('sound map: sipahi', () => checkSound('sipahi', 'fall', 'kill', 'enemy'));
test('sound map: tez', () => checkSound('tez', 'fall', 'kill', 'enemy'));
test('sound map: bhaari', () => checkSound('bhaari', 'fall', 'kill_big', 'enemy'));
test('sound map: bunker', () => {
  checkSound('bunker', 'burst', 'mg', 'enemy');
  checkSound('bunker', 'fall', 'kill_big', 'enemy');
});
test('sound map: sniper', () => {
  checkSound('sniper', 'lock', 'aim', 'enemy');
  checkSound('sniper', 'shot', 'rail', 'enemy');
  checkSound('sniper', 'fall', 'kill', 'enemy');
});
test('sound map: top', () => {
  checkSound('top', 'fire', 'whistle', 'enemy');
  checkSound('top', 'land', 'boom', 'enemy');
  checkSound('top', 'fall', 'kill_big', 'enemy');
});
test('sound map: drone', () => {
  checkSound('drone', 'near', 'drone', 'enemy');
  assert.equal(soundMap.find(row => row.enemy === 'drone' && row.event === 'near')?.stop, 'no live drone within 300 px');
  checkSound('drone', 'arm', 'warn', 'enemy');
  checkSound('drone', 'burst', 'boom', 'enemy');
});
test('sound map: boss', () => {
  checkSound('boss', 'fan', 'mg', 'enemy');
  checkSound('boss', 'call', 'radio', 'enemy');
  checkSound('boss', 'shieldDrop', 'shield', 'enemy');
  checkSound('boss', 'fall', 'boom_big', 'enemy');
});

function checkVibration(weapon: string, expected: string): void {
  assert.equal(haptics.find(row => row.weapon === weapon)?.vibration, expected);
}

test('haptics: insas row', () => checkVibration('insas', 'none'));
test('haptics: lmg row', () => checkVibration('lmg', 'none'));
test('haptics: sniper row', () => checkVibration('sniper', 'none'));
test('haptics: grenade row', () => checkVibration('grenade', 'light'));
test('haptics: mortar row', () => checkVibration('mortar', 'light'));
test('haptics: bofors row', () => checkVibration('bofors', 'medium'));
test('haptics: bayonet row', () => checkVibration('bayonet', 'none'));

function checkUnlock(id: WeaponId): void {
  const unlock = unlocks.find(row => row.id === id);
  const textKey = `card.${id}`;
  assert.deepEqual(unlock, { id, icon: id, title: WEAPONS[id].name, textKey });
  const text = STRINGS[textKey];
  assert.equal(text?.length, 3);
  assert.ok(text?.every(line => line.trim().length > 0));
}

test('unlocks: insas row', () => checkUnlock('insas'));
test('unlocks: lmg row', () => checkUnlock('lmg'));
test('unlocks: sniper row', () => checkUnlock('sniper'));
test('unlocks: grenade row', () => checkUnlock('grenade'));
test('unlocks: mortar row', () => checkUnlock('mortar'));
test('unlocks: bofors row', () => checkUnlock('bofors'));
test('unlocks: bayonet row', () => checkUnlock('bayonet'));

function checkHint(key: string, maxLength = 60): void {
  const hint = STRINGS[key];
  assert.equal(hint?.length, 3);
  assert.ok(hint?.every(line => line.trim().length > 0 && line.length <= maxLength));
  assert.deepEqual(design.strings[key], hint);
}

test('strings: tut.weapon.insas has three languages', () => checkHint('tut.weapon.insas'));
test('strings: tut.weapon.lmg has three languages', () => checkHint('tut.weapon.lmg'));
test('strings: tut.weapon.sniper has three languages', () => checkHint('tut.weapon.sniper'));
test('strings: tut.weapon.grenade has three languages', () => checkHint('tut.weapon.grenade'));
test('strings: tut.weapon.mortar has three languages', () => checkHint('tut.weapon.mortar'));
test('strings: tut.weapon.bofors has three languages', () => checkHint('tut.weapon.bofors'));
test('strings: tut.weapon.bayonet has three languages', () => checkHint('tut.weapon.bayonet'));
test('strings: tut.enemy.sipahi has three languages', () => checkHint('foe.sipahi', 70));
test('strings: tut.enemy.tez has three languages', () => checkHint('foe.tez', 70));
test('strings: tut.enemy.bhaari has three languages', () => checkHint('foe.bhaari', 70));
test('strings: tut.enemy.bunker has three languages', () => checkHint('foe.bunker', 70));
test('strings: tut.enemy.sniper has three languages', () => checkHint('foe.sniper', 70));
test('strings: tut.enemy.top has three languages', () => checkHint('foe.top', 70));
test('strings: tut.enemy.drone has three languages', () => checkHint('foe.drone', 70));
test('strings: tut.enemy.boss has three languages', () => checkHint('foe.boss', 70));

function checkNamedStrings(id: string): void {
  const rows = Object.fromEntries(Object.entries(STRINGS).filter(([key]) => key.toLowerCase().includes(id)));
  assert.ok(Object.keys(rows).length > 0, `no strings found for ${id}`);
  assert.deepEqual(checkStrings(rows, loadDenyWords()), []);
}

function enemyPalette(id: string, allowed: readonly (keyof typeof PAL)[]) {
  checkNamedStrings(id);
  const source = readFileSync('src/render/draw.ts', 'utf8').split('export function drawEnemy(')[1]!;
  const body = source.split("case '" + id + "':")[1]!.split('break;')[0]!;
  const names = [...body.matchAll(/PAL\.(\w+)/g)].map(match => match[1]);
  assert.deepEqual(new Set(names), new Set(allowed));
  assert.doesNotMatch(body, /#(?:[a-f\d]{3}){1,2}\b|rgba?\(/i);
}

test('izzat: sipahi is clean', () => enemyPalette('sipahi', ['foe', 'foeDark', 'gun']));
test('izzat: tez is clean', () => enemyPalette('tez', ['gun', 'foeSteel', 'foeFast', 'foeDark', 'red']));
test('izzat: bhaari is clean', () => enemyPalette('bhaari', ['gun', 'foeHeavy', 'ink', 'foe']));
test('izzat: bunker is clean', () => enemyPalette('bunker', ['bag', 'bagDark', 'foeDark', 'ink', 'gun']));
test('izzat: sniper is clean', () => enemyPalette('sniper', ['gun', 'foeSniper', 'foeDark', 'foeCap']));
test('izzat: top is clean', () => enemyPalette('top', ['foeGun', 'ink', 'foe', 'foeDark']));
test('izzat: drone is clean', () => enemyPalette('drone', ['ink', 'foeRotor', 'foeLamp', 'foeHeavy']));
test('izzat: boss is clean', () => enemyPalette('boss', ['gun', 'foeBoss', 'ink', 'foe', 'foeBeret', 'josh']));

test('izzat: insas strings are clean', () => checkNamedStrings('insas'));
test('izzat: lmg strings are clean', () => checkNamedStrings('lmg'));
test('izzat: sniper strings are clean', () => checkNamedStrings('sniper'));
test('izzat: grenade strings are clean', () => checkNamedStrings('grenade'));
test('izzat: mortar strings are clean', () => checkNamedStrings('mortar'));
test('izzat: bofors strings are clean', () => checkNamedStrings('bofors'));
test('izzat: bayonet strings are clean', () => checkNamedStrings('bayonet'));

test('medals: sipahi medals', () => {
  const normalize = (text: string) => text.normalize('NFC').toLowerCase().replace(/[^\p{L}\p{M}]+/gu, ' ');
  const names = ['sipahi', 'सिपाही', ENEMIES.sipahi.name, ...(STRINGS['enemy.sipahi'] ?? [])].map(normalize);
  for (const medal of medals) {
    const condition = normalize(medal.how);
    assert.ok(names.every(name => !condition.includes(name)), medal.id);
  }
});

function checkKillMedal(id: string, how: RegExp, coins: number): void {
  const medal = medals.find(row => row.id === id);
  assert.ok(medal, id);
  assert.match(medal.how, how);
  assert.equal(medal.coins, coins, id);
}

test('medals: tez medals', () => checkKillMedal('tez_300', /\b300\s+runners?\b/i, 200));
test('medals: bhaari medals', () => checkKillMedal('bhaari_100', /\b100\s+heavies\b/i, 200));
test('medals: bunker medals', () => checkKillMedal('bunker_20', /\b20\s+bunkers?\b/i, 300));
test('medals: sniper medals', () => checkKillMedal('sniper_50', /\b50\s+snipers?\b/i, 200));
test('medals: top medals', () => checkKillMedal('top_30', /\b30\s+gun crews?\b/i, 200));
test('medals: drone medals', () => checkKillMedal('drone_100', /\b100\s+drones?\b/i, 300));
test('medals: boss medals', () => checkKillMedal('boss_5', /\bboss\s+5\s+times\b/i, 500));
