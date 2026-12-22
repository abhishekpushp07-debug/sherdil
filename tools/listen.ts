// node tools/listen.ts builds a standalone listening page.
import sounds from '../design/sfx.json' with { type: 'json' };
import { musicNew, setDuck, setTrack, startMusic, stopMusic, TRACKS, type MusicState, type TrackName } from '../src/audio/music.ts';
import { play, sfxNew } from '../src/audio/sfx.ts';

declare const LISTEN_PAGE: boolean;

const trackLabels: Readonly<Record<TrackName, string>> = {
  chowki: 'Chowki', ladai: 'Ladai', raat: 'Raat', sarhad: 'Sarhad', commander: 'Commander', jeet: 'Jeet',
};

function finished(state: MusicState): boolean {
  const { loop, context, startedAt } = state;
  return !!loop?.once && context.currentTime >= startedAt + loop.beats * 60 / TRACKS[loop.name].bpm;
}

function musicControls(audioReady: () => Promise<AudioContext | null>): void {
  const list = document.getElementById('tracks')!;
  const status = document.getElementById('music-status')!;
  const duck = document.getElementById('duck')!;
  const fast = document.getElementById('fast')!;
  const buttons = new Map<TrackName, HTMLButtonElement>();
  let music: MusicState | undefined;
  let ducked = false, fastBoss = false;
  let request = 0;
  const seed = 1999;

  function showTrack(): void {
    const name = music?.loop?.name;
    if (!name || !music) return;
    const ended = finished(music);
    const label = `${ended ? 'Finished' : 'Playing'} ${trackLabels[name]}`;
    if (status.textContent === label) return;
    status.textContent = label;
    for (const [track, button] of buttons) button.setAttribute('aria-pressed', String(track === name && !ended));
  }

  for (const name of Object.keys(trackLabels) as TrackName[]) {
    const button = document.createElement('button');
    button.type = 'button';
    button.dataset.track = name;
    button.textContent = trackLabels[name];
    button.setAttribute('aria-pressed', 'false');
    buttons.set(name, button);
    list.append(button);
    button.addEventListener('click', async () => {
      const selection = ++request;
      const context = await audioReady();
      if (selection !== request) return;
      if (!context) {
        status.textContent = 'Audio could not start on this device.';
        return;
      }

      const state = music ??= musicNew(context);
      setDuck(state, ducked);
      if (state.loop?.name === name && finished(state)) {
        stopMusic(state);
        state.loop = null;
      }
      setTrack(state, name, seed, fastBoss);
      startMusic(state, (tick, interval) => {
        const timer = window.setInterval(() => { tick(); showTrack(); }, interval);
        return () => window.clearInterval(timer);
      });
      showTrack();
    });
  }

  duck.addEventListener('click', () => {
    ducked = !ducked;
    duck.setAttribute('aria-pressed', String(ducked));
    if (music) setDuck(music, ducked);
  });
  fast.addEventListener('click', () => {
    fastBoss = !fastBoss;
    fast.setAttribute('aria-pressed', String(fastBoss));
    if (music && (music.pending?.name ?? music.loop?.name) === 'commander') {
      setTrack(music, 'commander', seed, fastBoss);
    }
  });
}

function openListeningPage(): void {
  const list = document.getElementById('sounds')!;
  const progress = document.getElementById('sound-progress')!;
  const status = document.getElementById('sound-status')!;
  let context: AudioContext | undefined;
  const effects = sfxNew(() => context ?? null);
  const played = new Set<string>();
  const pending = new Set<string>();
  let audition = Promise.resolve();

  // Start or resume audio directly from the button gesture before joining the queue.
  async function audioReady(): Promise<AudioContext | null> {
    try {
      context ??= new AudioContext();
      if (context.state !== 'running') await context.resume();
      return context.state === 'running' ? context : null;
    } catch {
      return null;
    }
  }

  musicControls(audioReady);
  progress.textContent = `0 of ${sounds.length}`;
  for (const { name, when, secs } of sounds) {
    const button = document.createElement('button');
    button.type = 'button';
    button.dataset.sound = name;
    const label = document.createElement('strong');
    label.textContent = name;
    const note = document.createElement('span');
    note.textContent = when;
    button.append(label, note);
    list.append(button);

    button.addEventListener('click', () => {
      if (pending.has(name)) return;
      pending.add(name);
      const ready = audioReady();
      audition = audition.then(async () => {
        if (!(await ready)) {
          status.textContent = 'Audio could not start on this device.';
          return;
        }
        if (!play(effects, name, performance.now())) {
          status.textContent = `Could not play ${name}. Try again in a moment.`;
          return;
        }
        played.add(name);
        progress.textContent = `${played.size} of ${sounds.length}`;
        status.textContent = `Playing ${name}`;
        button.dataset.played = 'true';
        button.classList.add('playing');
        // Isolate cues so that a quiet pickup or footstep stays audible after a burst.
        await new Promise<void>(resolve => window.setTimeout(resolve, Math.ceil(secs * 1000) + 50));
        button.classList.remove('playing');
        status.textContent = `Last played ${name}`;
      }).finally(() => pending.delete(name));
    });
  }
}

async function buildPage(): Promise<void> {
  const { buildSync } = await import('esbuild');
  const { mkdirSync, writeFileSync } = await import('node:fs');
  const script = buildSync({
    entryPoints: ['tools/listen.ts'], bundle: true, write: false, minify: true,
    format: 'iife', target: 'es2020', define: { LISTEN_PAGE: 'true' }, external: ['esbuild', 'node:fs'],
  }).outputFiles[0]!.text;
  const html = `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<link rel="icon" href="data:,">
<title>Sherdil audio check</title>
<style>
  :root { color-scheme: dark; font: 16px/1.5 system-ui,sans-serif; background: #0c1923; color: #edf1ee; }
  body { margin: 0; }
  main { max-width: 960px; margin: auto; padding: 32px clamp(16px,4vw,40px) 48px; }
  h1, h2, p { margin: 0; }
  h1 { color: #f2d6a0; font-size: clamp(28px,5vw,42px); letter-spacing: -.025em; }
  header p { color: #c1cbd0; margin: 8px 0 24px; }
  .section-head { position: sticky; top: 0; padding: 12px 0; background: #0c1923; }
  .row { display: flex; justify-content: space-between; align-items: center; gap: 12px; }
  h2 { font-size: 22px; }
  output { color: #f2d6a0; font-weight: 700; font-variant-numeric: tabular-nums; }
  #sound-status, #music-status { min-height: 1.5em; color: #c1cbd0; }
  .grid { display: grid; grid-template-columns: repeat(auto-fit,minmax(min(100%,210px),1fr)); gap: 10px; }
  button { display: grid; gap: 4px; align-content: start; min-height: 84px; padding: 12px 14px; border-radius: 8px;
    border: 1px solid #42505a; color: inherit; background: #142835; text-align: left; font: inherit; cursor: pointer; }
  button span { color: #c1cbd0; font-size: .88rem; }
  button:hover { background: #1c3646; }
  button:focus-visible { outline: 2px solid #f2d6a0; outline-offset: 2px; }
  button[data-played], button.playing { border-color: #bfa77b; }
  button.playing, button[aria-pressed="true"] { background: #35352d; }
  button[aria-pressed="true"] { border-color: #bfa77b; }
  .tracks { grid-template-columns: repeat(auto-fit,minmax(min(100%,94px),1fr)); }
  .tracks button, .music-tools button { align-content: center; min-height: 48px; padding: 8px 10px; font-weight: 650; }
  .tracks button { font-size: .875rem; padding-inline: 8px; }
  .music-tools { display: flex; flex-wrap: wrap; gap: 10px; margin: 12px 0 22px; }
</style>
</head>
<body><main>
<header>
  <h1>Sherdil audio check</h1>
  <p>Sound effects play one at a time. Use headphones for quiet cues such as <code>step_snow</code>.</p>
</header>
<section aria-labelledby="music-heading">
  <div class="row"><h2 id="music-heading">Music</h2><output id="music-status" aria-live="polite">Choose a track.</output></div>
  <div class="grid tracks" id="tracks"></div>
  <div class="music-tools">
    <button type="button" id="duck" aria-pressed="false">Duck music</button>
    <button type="button" id="fast" aria-pressed="false">Fast boss</button>
  </div>
</section>
<section aria-labelledby="sfx-heading">
  <div class="section-head">
    <div class="row"><h2 id="sfx-heading">Sound effects</h2><output id="sound-progress" aria-label="Sounds played"></output></div>
    <p id="sound-status" role="status">Choose a sound to start.</p>
  </div>
  <div class="grid" id="sounds"></div>
</section>
</main><script>${script}</script></body></html>`;
  mkdirSync('out', { recursive: true });
  writeFileSync('out/listen.html', html);
  console.log(`out/listen.html · ${Object.keys(TRACKS).length} tracks · ${sounds.length} sound effects`);
}

if (typeof LISTEN_PAGE === 'boolean' && LISTEN_PAGE) openListeningPage();
else void buildPage().catch((error: unknown) => {
  console.error(error);
  process.exitCode = 1;
});
