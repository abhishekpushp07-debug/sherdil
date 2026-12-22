import tracks from '../../design/music.json' with { type: 'json' };
import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { afterResult, cardText, cancel, fadeAlpha, STORY_FADE_MS, createStoryController, markStory, next, press, release, replayKeys, setFor, startStory, STORY_SETS, tick,
  type StoryCard, type StorySet, type StoryState } from '../../src/app/story.ts';
import { STILL_KEYS } from '../../src/render/stills.ts';

test('story sets: sizes', () => {
  const sets = Object.values(STORY_SETS);
  assert.deepEqual(sets.map(cards => cards.length), [6, 3, 1, 1]);
  assert.deepEqual(sets.flat(), [...STILL_KEYS]);
  assert.ok(Object.isFrozen(STORY_SETS));
  assert.ok(sets.every(cards => Object.isFrozen(cards)));
});

test('story when: first play', () => {
  const save = newSave();
  assert.equal(setFor({ kind: 'play', mission: 1 }, save), 'intro');
  assert.deepEqual(save.seen, []);
  assert.equal(setFor({ kind: 'play', mission: 12 }, { ...save, stars: { 11: 1 } }), 'intro');
});

test('story when: mission 11', () => {
  const play = { kind: 'play', mission: 11 } as const;
  assert.equal(setFor(play, newSave()), 'intro');
  const save = { ...newSave(), seen: ['story.intro'] };
  assert.equal(setFor(play, save), 'part2');
  assert.equal(setFor(play, { ...save, seen: [...save.seen, 'story.part2'] }), null);
  for (let mission = 12; mission <= 21; mission++) {
    assert.equal(setFor({ kind: 'play', mission }, save), null);
  }
});

test('story when: wins', () => {
  const save = newSave();
  const won10 = { kind: 'won', mission: 10 } as const;
  const won20 = { kind: 'won', mission: 20 } as const;
  assert.equal(setFor(won10, save), 'end10');
  assert.equal(setFor(won20, save), 'end20');
  assert.equal(setFor({ kind: 'won', mission: 9 }, save), null);
  assert.equal(setFor(won10, { ...save, seen: ['story.end10'] }), null);
  assert.equal(setFor(won20, { ...save, seen: ['story.end20'] }), null);
});

test('story seen: once', () => {
  const save = { ...newSave(), seen: ['tut.move', 'story.end10'] };
  const marked = markStory(save, 'intro');
  assert.deepEqual(save.seen, ['tut.move', 'story.end10']);
  assert.deepEqual(marked.seen, ['tut.move', 'story.end10', 'story.intro']);
  assert.equal(markStory(marked, 'intro'), marked);
  assert.equal(setFor({ kind: 'play', mission: 1 }, marked), null);
});

test('story cards: next', () => {
  let state: StoryState = startStory('intro');
  for (const [index, key] of STORY_SETS.intro.entries()) {
    assert.equal(state.kind, 'card');
    assert.equal(state.index, index);
    assert.equal(state.key, key);
    const previous: StoryCard = state;
    state = next(state);
    assert.notEqual(state, previous);
    assert.equal(previous.index, index);
  }
  assert.deepEqual(state, { kind: 'done', set: 'intro' });
});

test('story hold: skip all', () => {
  const held = press(startStory('intro'), 100);
  assert.equal(tick(held, 1099), null);
  assert.equal(tick(release(held, 1099), 1100), null);

  const done = tick(held, 1100);
  assert.ok(done);
  assert.deepEqual(done, { kind: 'done', set: 'intro' });
  assert.equal(tick(done, 1200), null);
  assert.equal(tick(startStory('part2'), 1300), null);
});

test('story hold: tap or skip', () => {
  const start = startStory('intro');
  for (const duration of [100, 600]) {
    assert.deepEqual(release(press(start, 0), duration), next(start));
  }
  const held = press(start, 0);
  const done = tick(held, 1000);
  assert.ok(done);
  assert.equal(release(done, 1200), done);
  assert.deepEqual(release(held, 1200), done);

  const once = release(press(start, 0), 100);
  assert.equal(once.kind, 'card');
  const twice = release(press(once, 110), 210);
  assert.equal(twice.kind, 'card');
  assert.equal(twice.key, 'story.3');
  const canceled = cancel(press(twice, 300));
  assert.equal(tick(canceled, 1500), null);
  assert.deepEqual(release(canceled, 1500), twice);
});

test('endings: cards wait two seconds and replays stay immediate', () => {
  const marked: string[] = [];
  const destinations: string[] = [];
  const story = createStoryController('intro', set => marked.push(set));
  const card = () => {
    const state = story.state;
    assert.equal(state.kind, 'card');
    return state;
  };

  story.start('part2', () => destinations.push('continue'), { waitMs: 2_000, nowMs: 1_000 });
  story.down(1_500);
  story.up(1_501);
  assert.equal(card().index, 0);
  story.down(2_900);
  assert.equal(card().pressedAt, null);
  story.tick(4_500);
  story.up(4_600);
  assert.equal(card().index, 0);

  story.down(4_700);
  story.up(4_710);
  assert.equal(card().index, 1);
  story.down(6_600);
  story.tick(7_800);
  story.up(7_818);
  assert.equal(card().index, 1);
  story.down(7_900);
  story.up(7_901);
  assert.equal(card().index, 2);
  story.down(9_900);
  story.up(9_900);
  assert.equal(card().index, 2);
  story.down(9_901);
  story.tick(10_900);
  assert.equal(card().index, 2);
  story.tick(10_901);
  assert.equal(story.state.kind, 'done');
  assert.deepEqual(marked, ['part2']);
  assert.deepEqual(destinations, ['continue']);

  const save = { ...newSave(), seen: ['story.intro', 'story.end20'] };
  const before = structuredClone(save);
  story.start('end20', () => destinations.push('unrelated'), { waitMs: 2_000, nowMs: 20_000 });
  story.replay(save, () => destinations.push('replay-back'));
  story.down(20_001);
  story.up(20_002);
  assert.equal(card().index, 1);
  story.down(20_003);
  story.tick(21_003);
  assert.equal(story.state.kind, 'done');
  assert.deepEqual(marked, ['part2']);
  assert.deepEqual(destinations, ['continue', 'replay-back']);
  assert.deepEqual(save, before);
});

test('story input: events', () => {
  const completed: { set: StorySet; at: number }[] = [];
  const story = createStoryController('intro', (set: StorySet, at: number) => { completed.push({ set, at }); });
  const cardKey = () => {
    const state = story.state;
    return state.kind === 'card' ? state.key : null;
  };
  story.enter();
  assert.equal(cardKey(), 'story.1');
  story.down(0);
  story.up(100);
  assert.equal(cardKey(), 'story.2');

  story.down(200);
  story.cancel(400);
  story.tick(1500);
  story.up(1600);
  assert.equal(cardKey(), 'story.2');

  story.down(1700);
  story.tick(2699);
  assert.equal(cardKey(), 'story.2');
  story.tick(2700);
  assert.equal(story.state.kind, 'done');
  story.tick(2800);
  story.up(2910);
  assert.deepEqual(completed, [{ set: 'intro', at: 2700 }]);

  story.start('part2');
  story.up(3000);
  assert.equal(cardKey(), 'story.p2.1');
});

test('story counter: text', () => {
  const card = next(startStory('part2'));
  assert.equal(card.kind, 'card');
  assert.deepEqual(cardText(card, key => 'line ' + key), { line: 'line story.p2.2', counter: '2 / 3' });
});

test('story fade: 300 ms', () => {
  assert.equal(STORY_FADE_MS, 300);
  assert.deepEqual([-5, 0, 150, 300, 900].map(fadeAlpha), [0, 0, .5, 1, 1]);
});

test('story flow: after intro', () => {
  const events: string[] = [];
  const controller = createStoryController('intro', set => events.push(set));
  controller.start('intro', () => events.push('missions'));
  for (let index = 0; index < 6; index++) {
    assert.deepEqual(events, []);
    controller.down(index * 100);
    controller.up(index * 100 + 15);
  }
  controller.up(700);
  assert.deepEqual(events, ['intro', 'missions']);
});

test('story flow: mission 11', () => {
  let save = markStory(newSave(), 'intro');
  const chosen = 11;
  const set = setFor({ kind: 'play', mission: chosen }, save);
  assert.equal(set, 'part2');
  const controller = createStoryController(set, name => { save = markStory(save, name); });
  const starts: number[] = [];
  controller.start(set, () => starts.push(chosen));
  for (const time of [0, 250, 500]) {
    assert.deepEqual(starts, []);
    controller.down(time);
    controller.up(time + 20);
  }
  assert.deepEqual(starts, [11]);
  assert.equal(setFor({ kind: 'play', mission: chosen }, save), null);
});

test('story flow: endings', () => {
  const go = () => {};
  const save = newSave();
  for (const [missionId, ending] of [[10, 'end10'], [20, 'end20']] as const) {
    const result = { missionId, won: true };
    assert.equal(afterResult(result, save, go), ending);
    assert.equal(afterResult(result, markStory(save, ending), go), go);
    assert.equal(afterResult({ missionId, won: false }, save, go), go);
  }
  assert.equal(afterResult({ missionId: 9, won: true }, save, go), go);
  assert.match(readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8'), /afterResult\(/);
});

test('story replay: unlocked only', () => {
  const save = { ...newSave(), seen: ['story.end10', 'story.intro'] };
  const before = structuredClone(save);
  const controller = createStoryController('intro', () => assert.fail('Replay must not mark progress'));
  const keys = [...STORY_SETS.intro, 'story.end1'];
  assert.deepEqual(replayKeys(save), keys);
  const destinations: string[] = [];
  const credits = () => destinations.push('credits');
  controller.replay(save, credits);
  for (const [i, key] of keys.entries()) {
    const card = controller.state;
    assert.equal(card.kind, 'card');
    assert.equal(card.key, key);
    assert.equal(cardText(card, k => k).counter, `${i + 1} / 7`);
    controller.down(i * 20);
    controller.up(i * 20 + 1);
  }
  controller.replay(save, credits);
  controller.down(900);
  controller.tick(1900);
  controller.up(1900);
  assert.deepEqual(destinations, ['credits', 'credits']);
  assert.deepEqual(save, before);
});

test('story music: chowki', () => {
  const { musicTrack } = createStoryController('intro');
  assert.equal(musicTrack, 'chowki');
  assert.ok(tracks.some(track => track.name === musicTrack));
});

test('story campaign: order', () => {
  let save = newSave();
  const walk = () => {
    const sets: StorySet[] = [];
    for (let mission = 1; mission <= 20; mission++) {
      for (const kind of ['play', 'won'] as const) {
        const set = setFor({ kind, mission }, save);
        if (kind === 'play' && mission === 10) assert.equal(set, null);
        if (set) {
          sets.push(set);
          save = markStory(save, set);
        }
      }
    }
    return sets;
  };
  assert.deepEqual(walk(), ['intro', 'end10', 'part2', 'end20']);
  assert.deepEqual(walk(), []);
});
