// npm run build -> out/sherdil.html : offline game, including its renderer and licensed notices.
import { buildSync } from 'esbuild';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';

const js = buildSync({ entryPoints: ['src/web/main.ts'], bundle: true, loader: { '.webp': 'dataurl' }, minify: true, format: 'iife', target: 'es2020', write: false }).outputFiles[0]?.text ?? '';
const license = readFileSync('node_modules/three/LICENSE', 'utf8');
const html = `<!doctype html><html lang="hi-Latn"><head><meta charset="utf-8">
<!-- ${license} -->
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no,viewport-fit=cover">
<title>Sherdil</title>
<meta name="theme-color" content="#33475b">
<style>
:root{--sat:env(safe-area-inset-top,0px);--sar:env(safe-area-inset-right,0px);--sab:env(safe-area-inset-bottom,0px);--sal:env(safe-area-inset-left,0px)}
html,body{margin:0;height:100%;overflow:hidden;touch-action:none;overscroll-behavior:none;user-select:none;-webkit-user-select:none;-webkit-touch-callout:none;background:#33475b}
canvas{position:absolute;display:block;touch-action:none;user-select:none;-webkit-user-select:none}
#game{inset:0;width:100vw;height:100vh}
#valley{pointer-events:none}
</style>
</head><body><canvas id="game" width="720" height="1280"></canvas><script>${js}</script></body></html>`;
mkdirSync('out', { recursive: true });
writeFileSync('out/sherdil.html', html);
writeFileSync('out/sher-choti.html', html); // Preserve the prototype build path.
console.log('out/sherdil.html', Math.round(Buffer.byteLength(html) / 1024), 'KB');
