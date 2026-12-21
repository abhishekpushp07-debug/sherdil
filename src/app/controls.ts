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
export type Controls = Readonly<{ stick: Stick | null }>;

const STICK_RADIUS = 60;

export function createControls(): Controls {
  return { stick: null };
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
