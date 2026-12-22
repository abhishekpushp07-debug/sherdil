function node() {
  const edges: unknown[] = [];
  return {
    edges,
    connect(to: unknown) { edges.push(to); return to; },
    disconnect() { edges.length = 0; },
  };
}

function parameter() {
  const points: { kind: 'set' | 'linear'; value: number; time: number }[] = [];
  return {
    value: 0,
    points,
    cancelScheduledValues(_time: number) {},
    setValueAtTime(value: number, time: number) { points.push({ kind: 'set', value, time }); },
    linearRampToValueAtTime(value: number, time: number) { points.push({ kind: 'linear', value, time }); },
  };
}

function source() {
  const starts: number[] = [], stops: number[] = [];
  return {
    ...node(), starts, stops, onended: null as (() => void) | null,
    start(at: number) { starts.push(at); },
    stop(at: number) { stops.push(at); },
  };
}

const oscillator = () => ({ ...source(), type: 'sine' as OscillatorType, frequency: parameter() });
const noise = () => ({ ...source(), buffer: null as AudioBuffer | null, loop: false });
const gain = () => ({ ...node(), gain: parameter() });
const filter = () => ({ ...node(), type: 'lowpass' as BiquadFilterType, frequency: parameter(), Q: parameter() });

export function fakeAudio() {
  const oscillators: ReturnType<typeof oscillator>[] = [];
  const noiseSources: ReturnType<typeof noise>[] = [];
  const gains: ReturnType<typeof gain>[] = [];
  const filters: ReturnType<typeof filter>[] = [];
  const buffers: { duration: number; getChannelData(): Float32Array }[] = [];
  const clock = { now: 0, state: 'running' as AudioContextState };
  const destination = node();
  const context = {
    destination,
    get currentTime() { return clock.now; },
    get state() { return clock.state; },
    createOscillator() { const next = oscillator(); oscillators.push(next); return next; },
    createBufferSource() { const next = noise(); noiseSources.push(next); return next; },
    createGain() { const next = gain(); gains.push(next); return next; },
    createBiquadFilter() { const next = filter(); filters.push(next); return next; },
    createBuffer(_channels: number, length: number, sampleRate: number) {
      const samples = new Float32Array(length);
      const next = { duration: length / sampleRate, getChannelData: () => samples };
      buffers.push(next);
      return next;
    },
  } as unknown as AudioContext;
  return { context, clock, destination, oscillators, noiseSources, gains, filters, buffers };
}
