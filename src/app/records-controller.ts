import { todayIst } from '../platform/clock.ts';
import type { Net } from '../platform/net.ts';
import type { PagePointer } from '../platform/page.ts';
import type { Storage } from '../platform/storage.ts';
import { boardLoader, boardQuery, ownRow, ownValue, renamePlayer } from './records.ts';
import { drawRecordsScreen, editRecordName, RECORD_LIST_BOX, recordsFocusBoxes, recordsPointer, recordsScreenNew,
  recordsScroll, recordsTap } from './records-screen.ts';
import type { Controller } from './router.ts';
import type { Save } from './save.ts';

type RecordsOptions = {
  getSave(): Save;
  t(key: string): string;
  net: Pick<Net, 'board' | 'setName'>;
  storage: Pick<Storage, 'get' | 'set'>;
  now(): number;
  invalidate(): void;
  routeSound(sound: 'tap' | 'locked'): void;
  /** Commits the candidate name and publishes it to getSave on success. */
  writeName?(name: string): boolean;
  ask?: Parameters<typeof editRecordName>[2];
  backdrop?: HTMLImageElement;
  campaign?: HTMLImageElement;
};

type RecordsController = Controller & {
  pointer(event: PagePointer): void;
  scroll(delta: number): void;
  cancelPointer(): void;
  key(key: string, backward: boolean): 'handled' | { x: number; y: number } | undefined;
};
const stay = { kind: 'stay' } as const;
const pop = { kind: 'pop' } as const;
const keyboardScroll: Readonly<Record<string, number | undefined>> = {
  ArrowUp: -59, ArrowDown: 59, PageUp: -RECORD_LIST_BOX.h, PageDown: RECORD_LIST_BOX.h,
  Home: -Number.MAX_SAFE_INTEGER, End: Number.MAX_SAFE_INTEGER,
};

export function createRecordsController({
  getSave, t, net, storage, now, invalidate, routeSound, backdrop, campaign, writeName, ask,
}: RecordsOptions): RecordsController {
  const loader = boardLoader(net, storage);
  let state = recordsScreenNew();
  let pending: Promise<void> | undefined;
  let session = 0;
  let notice: string | undefined;
  let focus = -1;

  function scroll(delta: number) {
    const next = recordsScroll(state, delta, loader.view.rows.length);
    if (next === state) return;
    state = next;
    invalidate();
  }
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

  function edit(): void {
    if (!writeName) return;
    const save = getSave();
    const result = editRecordName(save.name, t, ask);
    notice = undefined;
    if (result.kind === 'refused') notice = result.notice;
    if (result.kind === 'accepted' && result.name !== save.name) {
      const edited = session;
      const saved = renamePlayer(save, result.name, next => writeName(next.name), net, () => {
        if (session === edited && getSave().name === result.name) refresh();
      });
      if (saved.kind === 'failed') notice = t('save.unavailable');
    }
    routeSound(notice ? 'locked' : 'tap');
    invalidate();
  }

  return {
    enter() {
      session++;
      notice = undefined;
      focus = -1;
      state = { ...state, offset: 0, drag: null };
      refresh();
    },
    leave() {
      session++;
      pending = undefined;
      loader.close();
    },
    scroll,
    pointer(event) {
      const next = recordsPointer(state, event, loader.view.rows.length);
      if (next.offset !== state.offset) invalidate();
      if (event.kind === 'down' && focus >= 0) {
        focus = -1;
        invalidate();
      }
      state = next;
    },
    cancelPointer() {
      if (state.drag) state = { ...state, drag: null };
    },
    key(key, backward) {
      if (key === 'Tab' || key === 'Enter' || key === ' ') {
        const controls = recordsFocusBoxes(state);
        if (key === 'Tab') {
          const direction = backward ? -1 : 1;
          focus = focus < 0 ? (backward ? controls.length - 1 : 0)
            : (focus + direction + controls.length) % controls.length;
          invalidate();
          return 'handled';
        }
        const target = controls[focus];
        if (target) return { x: target.x + target.w / 2, y: target.y + target.h / 2 };
        focus = 0;
        invalidate();
        return 'handled';
      }
      const delta = Object.hasOwn(keyboardScroll, key) ? keyboardScroll[key] : undefined;
      if (delta !== undefined) {
        scroll(delta);
        return 'handled';
      }
      return undefined;
    },
    action(content, x, y) {
      if (content === 'menu.back') return back();
      if (content !== 'records.touch' || x === undefined || y === undefined) return stay;
      const tap = recordsTap(state, x, y);
      state = tap.state;
      if (tap.action === 'back') return back();
      if (tap.action === 'reload') {
        notice = undefined;
        routeSound('tap');
        refresh();
      }
      if (tap.action === 'edit') edit();
      return stay;
    },
    draw(ctx) {
      const save = getSave();
      const view = loader.view;
      const value = ownValue(save, state.tab, state.choices[state.tab]);
      drawRecordsScreen(ctx, state, view, ownRow(view.rows, save.name, value), t, {
        local: save, numbers: save.comfort.numbers, focus, ...(campaign && { campaign }), ...(backdrop && { backdrop }), ...(notice && { notice }),
      });
    },
  };
}
