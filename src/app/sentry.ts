import type { PagePointer } from '../platform/page.ts';

const TAU = 2*Math.PI;
const shortest = (r: number) => Math.atan2(Math.sin(r),Math.cos(r));

// The home clock supplies the automatic turn, which is already frozen when
// motion is reduced. Manual turns and camera moves share this one offset.
export function sentryControl() {
  let close = false;
  let held = 0, offset = 0;
  let start = -Infinity, from = 0;
  let finger: { id: number; x: number; y: number; initial: number; dragging: boolean } | undefined;

  function amount(now: number, reduced: boolean) {
    const t = reduced ? 1 : Math.max(0,Math.min(1,(now-start)/480));
    return t*t*t*(10+t*(6*t-15));
  }
  function read(now: number, spin: number, reduced: boolean) {
    const t = amount(now,reduced);
    return { zoom: from+(Number(close)-from)*t, angle: close ? held : spin+offset };
  }
  function toggle(now: number, spin: number, reduced: boolean) {
    const before = read(now,spin,reduced);
    finger = undefined;
    close = !close;
    from = before.zoom;
    start = now;
    if (close) held = shortest(before.angle);
    else offset = shortest(before.angle-spin);
  }
  function pointer(e: PagePointer, now: number, spin: number, reduced: boolean) {
    if (e.kind === 'down') {
      if (finger) return true;
      if (e.y<86 || e.y>585 || e.x<0 || e.x>720) return false;
      finger = { id:e.id, x:e.x, y:e.y, initial:read(now,spin,reduced).angle, dragging:false };
      return true;
    }
    if (finger?.id !== e.id) return false;
    if (e.kind === 'cancel') { finger = undefined; return true; }
    const dx = e.x-finger.x;
    const moved = Math.abs(dx)>14 || Math.abs(e.y-finger.y)>14;
    if (!finger.dragging && moved) {
      if (Math.abs(dx)<Math.abs(e.y-finger.y)) { finger=undefined; return true; }
      if (!close) {
        from = read(now,spin,reduced).zoom;
        close = true;
        start = now;
      }
      finger.dragging = true;
    }
    if (finger.dragging) held = shortest(finger.initial+dx*TAU/760);
    if (e.kind === 'up') {
      if (!finger.dragging) {
        const side = finger.x<360 ? -1 : 1;
        const onArrow = Math.abs(finger.x-360-side*306)<=49 && Math.abs(finger.y-328)<=49;
        if (close && onArrow) held = shortest(held+side*Math.PI/12);
        else toggle(now,spin,reduced);
      }
      finger = undefined;
    }
    return true;
  }
  function back(now: number, spin: number, reduced: boolean) {
    if (!close) return false;
    toggle(now,spin,reduced);
    return true;
  }
  function cancel() { finger = undefined; }
  function key(key: string, now: number, spin: number, reduced: boolean) {
    const k = key.toLowerCase();
    if (k==='i') toggle(now,spin,reduced);
    else if (close && (k==='a'||k==='d')) {
      cancel();
      held = shortest(held+(k==='a' ? -1 : 1)*Math.PI/12);
    } else return false;
    return true;
  }
  return { read, toggle, pointer, cancel, key, back, get close() { return close; } };
}
