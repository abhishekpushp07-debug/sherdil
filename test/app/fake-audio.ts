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

function audioBuffer(channels: number, length: number, rate: number) {
  const pcm = Array.from({ length: channels }, () => new Float32Array(length));
  return { length, duration: length / rate, getChannelData(channel: number) { return pcm[channel]!; } };
}
const playerNode = () => ({ ...source(), buffer: null as ReturnType<typeof audioBuffer> | null });
const filterNode = () => ({ ...connections(), frequency: parameter(), type: 'lowpass' as BiquadFilterType });

export function fakeAudio(currentTime = 4, initialState: AudioContextState = 'running') {
  const gains: ReturnType<typeof gainNode>[] = [];
  const oscillators: ReturnType<typeof oscillatorNode>[] = [];
  const buffers: ReturnType<typeof audioBuffer>[] = [];
  const players: ReturnType<typeof playerNode>[] = [];
  const filters: ReturnType<typeof filterNode>[] = [];
  const destination = {};
  const lifecycle = { resumes: 0, suspends: 0 };
  const context = {
    currentTime, destination, sampleRate: 48_000, state: initialState,
    async resume() {
      lifecycle.resumes++;
      await Promise.resolve();
      context.state = 'running';
    },
    async suspend() {
      lifecycle.suspends++;
      await Promise.resolve();
      context.state = 'suspended';
    },
    createBuffer(channels: number, length: number, rate: number) {
      const buffer = audioBuffer(channels, length, rate);
      buffers.push(buffer);
      return buffer;
    },
    createBufferSource() {
      const player = playerNode();
      players.push(player);
      return player;
    },
    createBiquadFilter() {
      const filter = filterNode();
      filters.push(filter);
      return filter;
    },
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
  return { context: context as unknown as AudioContext, gains, oscillators, destination, buffers, players, filters, lifecycle };
}
