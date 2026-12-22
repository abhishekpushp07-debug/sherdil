// node tools/listen.ts builds a standalone listening page.
import sounds from '../design/sfx.json' with { type: 'json' };
import { play, sfxNew } from '../src/audio/sfx.ts';

declare const LISTEN_PAGE: boolean;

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
  async function audioReady(): Promise<boolean> {
    try {
      context ??= new AudioContext();
      if (context.state !== 'running') await context.resume();
      return context.state === 'running';
    } catch {
      return false;
    }
  }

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
  #sound-status { min-height: 1.5em; color: #c1cbd0; }
  .grid { display: grid; grid-template-columns: repeat(auto-fit,minmax(min(100%,210px),1fr)); gap: 10px; }
  button { display: grid; gap: 4px; align-content: start; min-height: 84px; padding: 12px 14px; border-radius: 8px;
    border: 1px solid #42505a; color: inherit; background: #142835; text-align: left; font: inherit; cursor: pointer; }
  button span { color: #c1cbd0; font-size: .88rem; }
  button:hover { background: #1c3646; }
  button:focus-visible { outline: 2px solid #f2d6a0; outline-offset: 2px; }
  button[data-played], button.playing { border-color: #bfa77b; }
  button.playing { background: #35352d; }
</style>
</head>
<body><main>
<header>
  <h1>Sherdil audio check</h1>
  <p>Sounds play one at a time at game volume. Use headphones or raise your device volume for quiet sounds such as <code>step_snow</code>.</p>
</header>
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
  console.log(`out/listen.html · ${sounds.length} sound effects`);
}

if (typeof LISTEN_PAGE === 'boolean' && LISTEN_PAGE) openListeningPage();
else void buildPage().catch((error: unknown) => {
  console.error(error);
  process.exitCode = 1;
});
