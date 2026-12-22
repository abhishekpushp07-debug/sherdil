import assert from 'node:assert/strict';
import { test } from 'node:test';
import { dispatch, tap, type Command, type Controller, type RouterState } from '../../src/app/router.ts';

function controller(id: string, calls: string[], action: (content: string) => Command): Controller {
  return {
    enter() { calls.push(`enter ${id}`); },
    leave() { calls.push(`leave ${id}`); },
    action(content) {
      calls.push(`action ${id} ${content}`);
      return action(content);
    },
  };
}

test('router: tap calls enter, leave, action', () => {
  const calls: string[] = [];
  const state: RouterState = {
    stack: ['home'],
    controllers: {
      home: controller('home', calls, content => content === 'browse' ? { kind: 'push', id: 'shop' } : { kind: 'stay' }),
      shop: controller('shop', calls, () => ({ kind: 'replace', id: 'settings' })),
      settings: controller('settings', calls, () => ({ kind: 'pop' })),
    },
  };
  assert.equal(dispatch(state, 'stay'), state);
  assert.deepEqual(calls, ['action home stay']);

  calls.length = 0;
  const shop = dispatch(state, 'browse');
  assert.deepEqual(shop.stack, ['home', 'shop']);
  assert.deepEqual(calls, ['action home browse', 'leave home', 'enter shop']);

  calls.length = 0;
  const settings = dispatch(shop, 'configure');
  assert.deepEqual(settings.stack, ['home', 'settings']);
  assert.deepEqual(calls, ['action shop configure', 'leave shop', 'enter settings']);

  calls.length = 0;
  assert.deepEqual(dispatch(settings, 'back').stack, ['home']);
  assert.deepEqual(calls, ['action settings back', 'leave settings', 'enter home']);
  assert.deepEqual(state.stack, ['home']);
});

test('router: taps during a fade are ignored', () => {
  const calls: string[] = [];
  const button = { kind: 'button', x: 10, y: 10, w: 40, h: 40 } as const;
  const state: RouterState = {
    stack: ['home'],
    controllers: {
      home: controller('home', calls, () => ({ kind: 'push', id: 'shop' })),
      shop: controller('shop', calls, () => ({ kind: 'stay' })),
    },
    screens: [
      { id: 'home', title: '', how: '', elements: [{ ...button, content: 'browse' }] },
      { id: 'shop', title: '', how: '', elements: [{ ...button, content: 'lower' }, { ...button, content: 'inspect' }] },
    ],
  };
  const shop = tap(state, 25, 25, 0);
  assert.deepEqual(shop.stack, ['home', 'shop']);
  assert.equal(shop.changedAt, 0);
  assert.equal(shop.pressed, null);

  calls.length = 0;
  assert.equal(tap(shop, 25, 25, 50), shop);
  assert.equal(tap(shop, 0, 0, 150), shop);
  assert.deepEqual(calls, []);

  const pressed = tap(shop, 25, 25, 150);
  assert.deepEqual(calls, ['action shop inspect']);
  assert.deepEqual(pressed.pressed, { content: 'inspect', at: 150 });
  assert.equal(pressed.changedAt, 0);
  assert.deepEqual(tap(shop, 25, 25, 120).pressed, { content: 'inspect', at: 120 });
});
