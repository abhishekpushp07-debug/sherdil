// npm run build -> out/sherdil.html : the whole prototype in ONE file (no images, no sounds, no network).
import { buildSync } from 'esbuild';
import { mkdirSync, writeFileSync } from 'node:fs';

const js = buildSync({ entryPoints: ['src/web/main.ts'], bundle: true, minify: true, format: 'iife', target: 'es2020', write: false }).outputFiles[0]?.text ?? '';
const html = `<!doctype html><html lang="hi"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<title>Sherdil</title>
<style>html,body{margin:0;height:100%;background:#0d141c;overflow:hidden;touch-action:none}
canvas{display:block;margin:0 auto;height:100vh;height:100dvh;max-width:100vw;aspect-ratio:720/1280;object-fit:contain;touch-action:none}</style>
</head><body><canvas id="game" width="720" height="1280"></canvas><script>${js}</script></body></html>`;
mkdirSync('out', { recursive: true });
writeFileSync('out/sherdil.html', html);
writeFileSync('out/sher-choti.html', html); // Preserve the prototype build path.
console.log('out/sherdil.html', Math.round(Buffer.byteLength(html) / 1024), 'KB');
