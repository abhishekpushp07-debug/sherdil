import { todayIst } from '../platform/clock.ts';
import type { Net } from '../platform/net.ts';
import type { PagePointer } from '../platform/page.ts';
import type { Storage } from '../platform/storage.ts';
import { boardLoader, boardQuery, ownRow, ownValue } from './records.ts';
import { drawRecordsScreen, recordsPointer, recordsScreenNew, recordsTap } from './records-screen.ts';
import type { Controller } from './router.ts';
import type { Save } from './save.ts';

type RecordsOptions = {
  getSave(): Save;
  t(key: string): string;
  net: Pick<Net, 'board'>;
  storage: Pick<Storage, 'get' | 'set'>;
  now(): number;
  invalidate(): void;
  routeSound(sound: 'tap'): void;
  backdrop?: HTMLImageElement;
};

type RecordsController = Controller & { pointer(event: PagePointer): void };
const stay = { kind: 'stay' } as const;
const pop = { kind: 'pop' } as const;

export function createRecordsController({ getSave, t, net, storage, now, invalidate, routeSound, backdrop }: RecordsOptions): RecordsController {
  const loader = boardLoader(net, storage);
  let state = recordsScreenNew();
  let pending: Promise<void> | undefined;

  function refresh(): void {
    const time = now();
    const query = boardQuery(state.tab, state.choices[state.tab], todayIst(time));
    const request = loader.open(query, time);
    pending = request;
    invalidate();
    void request.then(() => { if (pending === request) invalidate(); });
  }

  function back() {
    routeSound('tap');
    return pop;
  }

  return {
    enter() {
      state = { ...state, offset: 0, drag: null };
      refresh();
    },
    leave() {
      pending = undefined;
      loader.close();
    },
    pointer(event) {
      const next = recordsPointer(state, event, loader.view.rows.length);
      if (next.offset !== state.offset) invalidate();
      state = next;
    },
    action(content, x, y) {
      if (content === 'menu.back') return back();
      if (content !== 'records.touch' || x === undefined || y === undefined) return stay;
      const tap = recordsTap(state, x, y);
      state = tap.state;
      if (tap.action === 'back') return back();
      if (tap.action === 'reload') {
        routeSound('tap');
        refresh();
      }
      return stay;
    },
    draw(ctx) {
      const save = getSave();
      const view = loader.view;
      const value = ownValue(save, state.tab, state.choices[state.tab]);
      drawRecordsScreen(ctx, state, view, ownRow(view.rows, save.name, value), t, {
        numbers: save.comfort.numbers, ...(backdrop && { backdrop }),
      });
    },
  };
}
