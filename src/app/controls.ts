type Point = Readonly<{ x: number; y: number }>;
type ClientPoint = { clientX: number; clientY: number };
type Bounds = { left: number; top: number; width: number; height: number };
type View = { w: number; h: number };

const DEFAULT_VIEW: View = { w: 720, h: 1280 };

export function toView(
  { clientX, clientY }: ClientPoint,
  { left, top, width, height }: Bounds,
  { w, h }: View = DEFAULT_VIEW,
  allowOutside = false,
): Point | null {
  if (width <= 0 || height <= 0 || w <= 0 || h <= 0) return null;
  const scale = Math.min(width / w, height / h);
  const viewWidth = w * scale;
  const viewHeight = h * scale;
  const viewLeft = left + (width - viewWidth) / 2;
  const viewTop = top + (height - viewHeight) / 2;
  const x = (clientX - viewLeft) / scale;
  const y = (clientY - viewTop) / scale;
  if (!Number.isFinite(x) || !Number.isFinite(y)) return null;
  if (allowOutside) return { x, y };
  if (clientX < viewLeft || clientX > viewLeft + viewWidth ||
      clientY < viewTop || clientY > viewTop + viewHeight) return null;
  return { x: Math.min(x, w), y: Math.min(y, h) };
}

type Stick = Readonly<{ pointerId: number; origin: Point; handle: Point }>;
export type Controls = Readonly<{ stick: Stick | null; keys: ReadonlySet<string> }>;

const STICK_RADIUS = 60;
const MOVEMENT_KEYS = new Set(['arrowright', 'd', 'arrowleft', 'a', 'arrowdown', 's', 'arrowup', 'w']);

export function createControls(): Controls {
  return { stick: null, keys: new Set() };
}

export function startStick(controls: Controls, pointerId: number, { x, y }: Point): Controls {
  if (controls.stick) return controls;
  const origin = { x, y };
  return { ...controls, stick: { pointerId, origin, handle: origin } };
}

export function moveStick(controls: Controls, pointerId: number, { x, y }: Point): Controls {
  const { stick } = controls;
  if (stick?.pointerId !== pointerId) return controls;
  const dx = x - stick.origin.x;
  const dy = y - stick.origin.y;
  const distance = Math.hypot(dx, dy);
  const handle = distance <= STICK_RADIUS ? { x, y } : {
    x: stick.origin.x + dx / distance * STICK_RADIUS,
    y: stick.origin.y + dy / distance * STICK_RADIUS,
  };
  return { ...controls, stick: { ...stick, handle } };
}

export function releaseStick(controls: Controls, pointerId: number): Controls {
  if (controls.stick?.pointerId !== pointerId) return controls;
  return { ...controls, stick: null };
}

export function setMovementKey(controls: Controls, key: string, down: boolean): Controls {
  const normalized = key.toLowerCase();
  if (!MOVEMENT_KEYS.has(normalized) || controls.keys.has(normalized) === down) return controls;
  const keys = new Set(controls.keys);
  if (down) keys.add(normalized);
  else keys.delete(normalized);
  return { ...controls, keys };
}

export function movement({ stick, keys }: Controls): Point {
  if (stick) return {
    x: (stick.handle.x - stick.origin.x) / STICK_RADIUS,
    y: (stick.handle.y - stick.origin.y) / STICK_RADIUS,
  };

  const x = Number(keys.has('arrowright') || keys.has('d')) - Number(keys.has('arrowleft') || keys.has('a'));
  const y = Number(keys.has('arrowdown') || keys.has('s')) - Number(keys.has('arrowup') || keys.has('w'));
  const scale = x !== 0 && y !== 0 ? Math.SQRT1_2 : 1;
  return { x: x * scale, y: y * scale };
}
