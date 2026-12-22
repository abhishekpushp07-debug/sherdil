// Bake the two default poses for devices without WebGL. Bundle as SentryPlates
// with esbuild --bundle --global-name=SentryPlates --loader:.webp=dataurl.
// In a browser, await SentryPlates.render() for the two WebP data URLs.
import { PCFShadowMap, WebGLRenderer } from 'three';
import dawn from '../art/valley/dawn.webp';
import cabin from '../art/valley/epilogue.webp';
import { chowki } from '../src/render/valley/chowki.ts';
import { establish } from '../src/render/valley/portrait.ts';
import { release } from '../src/render/valley/release.ts';

async function image(source: string) {
  const plate = new Image();
  plate.src = source;
  await plate.decode();
  return plate;
}

export async function render() {
  const renderer = new WebGLRenderer({ antialias:true });
  renderer.setSize(720,1280);
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = PCFShadowMap;
  const title = establish(await image(dawn));
  title.advance(Infinity);
  renderer.render(title.scene,title.camera);
  const portrait = renderer.domElement.toDataURL('image/webp',.88);
  release(title.scene);
  const home = chowki(await image(cabin));
  home.advance(0,0);
  renderer.render(home.scene,home.camera);
  const first = document.createElement('canvas');
  first.width = 720;
  first.height = 640;
  first.getContext('2d')!.drawImage(renderer.domElement,0,0);
  home.dispose();
  release(home.scene);
  renderer.dispose();
  return { portrait, chowki: first.toDataURL('image/webp',.89) };
}
