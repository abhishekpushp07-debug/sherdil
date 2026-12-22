import assert from 'node:assert/strict';
import test from 'node:test';
import { readFileSync } from 'node:fs';
import { offerOutcome, offerStart, offerTap, offerTick, recordNow, runRevive, shouldOffer, type Offer } from '../../src/app/revive.ts';
import { SCREENS } from '../../src/app/screens.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { createWorld, revive } from '../../src/core/sim.ts';
import type { Ads } from '../../src/platform/ads.ts';

function fallen() {
  const world = createWorld(missionById(1), 42, expectedLoadout(1));
  world.status = 'lost';
  world.p.hp = 0;
  return world;
}

test('revive offer: only on first death with an ad ready', () => {
  const world = fallen();
  assert.equal(shouldOffer(world, true), true);
  assert.equal(shouldOffer(world, false), false);
  assert.equal(shouldOffer({ ...world, status: 'playing' }, true), false);
  assert.equal(shouldOffer({ ...world, p: { ...world.p, hp: 1 } }, true), false);
  assert.equal(shouldOffer({ ...world, revived: true }, true), false);
});

test('revive offer: times out after five seconds', () => {
  const offer = offerStart();
  assert.deepEqual(offer, { kind: 'waiting', left: 5 });
  assert.deepEqual(offerTick(offer, 1.5), { kind: 'waiting', left: 3.5 });
  assert.deepEqual(offerTick(offer, 5), { kind: 'refused' });
  assert.equal(offerTick(offer, -1), offer);
  assert.equal(offerTick(offer, NaN), offer);

  let frames: Offer = offer;
  for (let frame = 0; frame < 299; frame++) frames = offerTick(frames, 1 / 60);
  assert.equal(frames.kind, 'waiting');
  assert.deepEqual(offerTick(frames, 1 / 60), { kind: 'refused' });

  for (const state of [{ kind: 'accepted' }, { kind: 'refused' }] as const) {
    assert.equal(offerTick(state, 10), state);
  }
});

test('revive offer: every button has three languages', () => {
  const screen = SCREENS.find(({ id }) => id === 'revive');
  const buttons = screen?.elements.filter(({ kind }) => kind === 'button');
  assert.deepEqual(buttons?.map(({ content }) => content), ['revive.accept', 'revive.no']);
  assert.deepEqual(STRINGS['revive.accept'], ['Ad dekho, 60% health', 'ऐड देखो, 60% हेल्थ', 'Watch ad, 60% health']);
  assert.deepEqual(STRINGS['revive.no'], ['Nahi', 'नहीं', 'No thanks']);
});

const accept = { x: 360, y: 485 };
const decline = { x: 360, y: 615 };

test('revive offer: a tap returns accept or refuse', () => {
  const waiting = offerStart();
  assert.deepEqual(offerTap(waiting, accept), { kind: 'playing' });
  assert.deepEqual(offerTap(waiting, decline), { kind: 'refused' });
  assert.equal(offerTap(waiting, { x: 360, y: 330 }), waiting, 'title is inert');
  assert.equal(offerTap(waiting, { x: 0, y: 0 }), waiting, 'outside is inert');
});

test('revive offer: a watched ad revives the soldier', async () => {
  const asks: string[] = [];
  const ads: Ads = {
    isReady: () => true,
    showInterstitial: async () => ({ kind: 'unavailable' }),
    showRewarded: async (screenId) => { asks.push(screenId); return { kind: 'earned' }; },
  };
  const world = fallen();
  const pending = runRevive(ads, world);
  assert.equal(world.revived, false);
  assert.deepEqual(await pending, { kind: 'accepted' });
  assert.equal(world.status, 'playing');
  assert.equal(world.revived, true);
  assert.equal(world.p.hp, world.p.maxHp * 0.6);
  assert.deepEqual(await runRevive(ads, world), { kind: 'refused' });
  assert.deepEqual(asks, ['revive']);
});

test('revive offer: a failed ad goes to lose', async () => {
  const failures: Ads['showRewarded'][] = [
    async () => ({ kind: 'closed' }),
    async () => ({ kind: 'unavailable' }),
    async () => ({ kind: 'refused' }),
    async () => { throw new Error('reward display failed'); },
    () => { throw new Error('reward interface failed'); },
  ];
  for (const showRewarded of failures) {
    const ads: Ads = { isReady: () => true, showInterstitial: async () => ({ kind: 'unavailable' }), showRewarded };
    const world = fallen();
    const before = structuredClone(world);
    assert.deepEqual(await runRevive(ads, world), { kind: 'refused' });
    assert.deepEqual(world, before);
  }
});

test('revive offer: the ring stops while the ad plays', () => {
  const playing = offerTap(offerTick(offerStart(), 4.9), accept);
  assert.equal(playing.kind, 'playing');
  assert.equal(offerTick(playing, 10), playing);
});

test('revive offer: no thanks goes to lose', () => {
  const waiting = offerStart();
  assert.equal(offerOutcome(waiting), 'wait');
  assert.equal(offerOutcome(offerTap(waiting, accept)), 'wait');
  assert.equal(offerOutcome(offerTap(waiting, decline)), 'lose');
  assert.equal(offerOutcome(offerTick(offerStart(), 5)), 'lose');
  assert.equal(offerOutcome({ kind: 'accepted' }), 'resume');
});

test('revive offer: a second tap is ignored', () => {
  const playing = offerTap(offerStart(), accept);
  assert.equal(playing.kind, 'playing');
  const again = offerTap(playing, accept);
  assert.equal(again.kind, 'playing');
  assert.equal(again, playing);
  assert.equal(offerTap(again, decline), playing);
  for (const terminal of [{ kind: 'accepted' }, { kind: 'refused' }] as const) {
    assert.equal(offerTap(terminal, accept), terminal);
  }
});

test('revive offer: the run is recorded once', () => {
  const world = fallen();
  assert.equal(recordNow(world, 'wait', false), false);
  assert.equal(recordNow(world, 'resume', false), false);
  assert.equal(recordNow(world, 'lose', false), true);
  assert.equal(recordNow(world, 'lose', true), false);
  assert.equal(recordNow({ ...world, status: 'playing' }, 'lose', false), false);
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /!recordNow\(world, decision, runRecorded\)\) return;\s+runRecorded = true;/);
});

test('revive offer: the second death offers nothing', () => {
  const world = fallen();
  assert.equal(revive(world), true);
  world.p.hp = 0;
  world.status = 'lost';
  assert.equal(shouldOffer(world, true), false);
  assert.equal(revive(world), false);
  assert.equal(shouldOffer(fallen(), true), true);
});

test('revive offer: simultaneous bridge and health losses are final', () => {
  const world = createWorld(missionById(6), 42, expectedLoadout(6));
  const hold = world.m.objective;
  assert.equal(hold.kind, 'hold');
  world.status = 'lost';
  world.p.hp = 0;
  world.goal.leaks = hold.maxLeaks - 1;
  world.goal.outside = hold.graceSeconds;
  assert.equal(shouldOffer(world, true), true);
  for (const reason of [{ leaks: hold.maxLeaks }, { outside: hold.graceSeconds + 1 / 30, leaks: 0 }]) {
    Object.assign(world.goal, reason);
    assert.equal(shouldOffer(world, true), false);
    assert.equal(revive(world), false);
    assert.equal(world.p.hp, 0);
  }
});
