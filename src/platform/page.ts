type Target = Pick<EventTarget, 'addEventListener'>;

export function watchPage(win: Target, doc: Target & { readonly hidden: boolean }, onAway: () => void, onBack: () => void): void {
  let pageHidden = false;
  const backIfVisible = (): void => {
    if (!pageHidden && !doc.hidden) onBack();
  };

  win.addEventListener('blur', onAway);
  win.addEventListener('focus', backIfVisible);
  win.addEventListener('pagehide', () => {
    pageHidden = true;
    onAway();
  });
  win.addEventListener('pageshow', () => {
    if (!pageHidden) return;
    pageHidden = false;
    backIfVisible();
  });
  doc.addEventListener('visibilitychange', () => {
    if (doc.hidden) onAway();
    else backIfVisible();
  });
}

export function watchBack(win: Target, onBack: () => void): void {
  win.addEventListener('keydown', event => {
    const key = event as KeyboardEvent;
    if (key.repeat || key.altKey || key.ctrlKey || key.metaKey) return;
    if ('key' in event && (event.key === 'Escape' || event.key === 'GoBack')) onBack();
  });
}

export function isDev(query: string): boolean {
  return new URLSearchParams(query).get('dev') === '1';
}

export function readScreen(win: Pick<Window, 'innerWidth' | 'innerHeight' | 'devicePixelRatio'>,
  style: Pick<CSSStyleDeclaration, 'getPropertyValue'>) {
  const inset = (key: string): number => {
    const value = Number.parseFloat(style.getPropertyValue(key));
    return Number.isFinite(value) ? value : 0;
  };
  return {
    width: win.innerWidth,
    height: win.innerHeight,
    ratio: win.devicePixelRatio,
    insets: { top: inset('--sat'), right: inset('--sar'), bottom: inset('--sab'), left: inset('--sal') },
  };
}

export function watchSize(win: Target & { readonly visualViewport?: Target | null }, onChange: () => void): void {
  win.addEventListener('resize', onChange);
  win.addEventListener('orientationchange', onChange);
  win.visualViewport?.addEventListener('resize', onChange);
}

export function watchContext(canvas: Target, onLost: () => void, onRestored: () => void): void {
  // Cancelling contextlost on a 2D canvas disables automatic restoration.
  canvas.addEventListener('contextlost', onLost);
  canvas.addEventListener('contextrestored', onRestored);
}

export function blockGestures(target: Target): void {
  const prevent = (event: Event): void => event.preventDefault();
  for (const type of ['contextmenu', 'gesturestart', 'dblclick']) {
    target.addEventListener(type, prevent, { passive: false });
  }
}

type Point = { x: number; y: number };
export type PagePointer = Point & { kind: 'down' | 'move' | 'up' | 'cancel'; id: number };

export function watchPointers(canvas: Target & { setPointerCapture?(id: number): void },
  toGame: (x: number, y: number) => Point | null, onEvent: (event: PagePointer) => void): void {
  const active = new Map<number, Point>();
  const emit = (kind: PagePointer['kind'], id: number, { x, y }: Point): void => onEvent({ kind, id, x, y });

  canvas.addEventListener('pointerdown', event => {
    const { button, clientX, clientY, pointerId, pointerType } = event as PointerEvent;
    if (button !== 0 && pointerType !== 'touch') return;
    const point = toGame(clientX, clientY);
    if (!point) return;
    active.set(pointerId, point);
    try { canvas.setPointerCapture?.(pointerId); }
    catch { /* A detached canvas or a stale pointer can lose the capture race. */ }
    emit('down', pointerId, point);
  });
  canvas.addEventListener('pointermove', event => {
    const { clientX, clientY, pointerId } = event as PointerEvent;
    if (!active.has(pointerId)) return;
    const point = toGame(clientX, clientY);
    if (!point) return;
    active.set(pointerId, point);
    emit('move', pointerId, point);
  });
  const finish = (kind: 'up' | 'cancel', event: Event): void => {
    const { clientX, clientY, pointerId } = event as PointerEvent;
    const previous = active.get(pointerId);
    if (!previous) return;
    active.delete(pointerId);
    const point = event.type === 'lostpointercapture' ? previous : toGame(clientX, clientY) ?? previous;
    emit(kind, pointerId, point);
  };
  canvas.addEventListener('pointerup', event => finish('up', event));
  canvas.addEventListener('pointercancel', event => finish('cancel', event));
  canvas.addEventListener('lostpointercapture', event => finish('cancel', event));
}

type GamepadSource = { getGamepads?(): ArrayLike<Pick<Gamepad, 'connected' | 'axes'> | null> };

export function padAxes(nav?: GamepadSource): readonly number[] {
  try {
    const pads = nav?.getGamepads?.();
    if (pads) for (let i = 0; i < pads.length; i++) {
      const pad = pads[i];
      if (pad?.connected) return pad.axes;
    }
  } catch { /* Gamepad access can be blocked by the browser. */ }
  return [];
}
