type Automation = { kind: 'set' | 'ramp'; value: number; at: number };

function parameter() {
  const calls: Automation[] = [];
  return {
    calls,
    setValueAtTime(value: number, at: number) { calls.push({ kind: 'set', value, at }); },
    exponentialRampToValueAtTime(value: number, at: number) { calls.push({ kind: 'ramp', value, at }); },
  };
}

function connections() {
  const outputs: unknown[] = [];
  return {
    outputs,
    connect(output: unknown) { outputs.push(output); },
    disconnect() { outputs.length = 0; },
  };
}

function source() {
  const starts: number[] = [], stops: number[] = [];
  return {
    ...connections(), starts, stops, onended: null as (() => void) | null,
    start(at: number) { starts.push(at); },
    stop(at: number) { stops.push(at); },
  };
}

const gainNode = () => ({ ...connections(), gain: parameter() });
const oscillatorNode = () => ({ ...source(), frequency: parameter(), type: 'sine' as OscillatorType });

export function fakeAudio(currentTime = 4) {
  const gains: ReturnType<typeof gainNode>[] = [];
  const oscillators: ReturnType<typeof oscillatorNode>[] = [];
  const destination = {};
  const context = {
    currentTime, destination,
    createGain() {
      const gain = gainNode();
      gains.push(gain);
      return gain;
    },
    createOscillator() {
      const oscillator = oscillatorNode();
      oscillators.push(oscillator);
      return oscillator;
    },
  };
  return { context: context as unknown as AudioContext, gains, oscillators, destination };
}
