// npm run build -> out/sherdil.html : offline game, including its renderer and licensed notices.
import { buildSync } from 'esbuild';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';

const js = buildSync({ entryPoints: ['src/web/main.ts'], bundle: true, loader: { '.webp': 'dataurl' }, minify: true, format: 'iife', target: 'es2020', write: false }).outputFiles[0]?.text ?? '';
const license = readFileSync('node_modules/three/LICENSE', 'utf8');
const html = `<!doctype html><html lang="hi-Latn"><head><meta charset="utf-8">
<!-- ${license} -->
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<title>Sherdil</title>
<meta name="theme-color" content="#091923">
<style>
html,body{margin:0;height:100%;overflow:hidden;touch-action:none;background:#091923}
body{display:grid;place-items:center;height:100dvh;background:radial-gradient(ellipse at 50% 32%,#264353,transparent 70%)}
canvas{grid-area:1/1;display:block;width:min(100vw,56.25vh);width:min(100vw,56.25dvh);height:auto;aspect-ratio:9/16;
box-shadow:0 0 72px #030a1280;touch-action:none;user-select:none;-webkit-user-select:none}
#valley{pointer-events:none;box-shadow:none}
</style>
</head><body><canvas id="game" width="720" height="1280"></canvas><script>${js}</script></body></html>`;
mkdirSync('out', { recursive: true });
writeFileSync('out/sherdil.html', html);
writeFileSync('out/sher-choti.html', html); // Preserve the prototype build path.
console.log('out/sherdil.html', Math.round(Buffer.byteLength(html) / 1024), 'KB');
