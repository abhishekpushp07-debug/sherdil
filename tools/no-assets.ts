import { readdirSync } from 'node:fs';
import { extname, join } from 'node:path';
import { pathToFileURL } from 'node:url';

const ASSET_EXTENSIONS = new Set([
  '.apng', '.avif', '.bmp', '.dds', '.gif', '.heic', '.heif', '.ico', '.jfif', '.jpeg', '.jpg', '.jxl',
  '.ktx', '.ktx2', '.png', '.tif', '.tiff', '.webp',
  '.aac', '.aif', '.aiff', '.flac', '.m4a', '.mid', '.midi', '.mp3', '.oga', '.ogg', '.opus', '.wav', '.wma',
  '.eot', '.otf', '.otc', '.ttc', '.ttf', '.woff', '.woff2',
]);

export function isAsset(path: string): boolean {
  return ASSET_EXTENSIONS.has(extname(path).toLowerCase());
}

export function findAssets(folders: readonly string[]): string[] {
  const found = new Set<string>();
  function walk(folder: string): void {
    for (const entry of readdirSync(folder, { withFileTypes: true })) {
      const path = join(folder, entry.name);
      if (entry.isDirectory()) walk(path);
      else if (entry.isFile() && isAsset(path)) found.add(path);
    }
  }
  for (const folder of folders) walk(folder);
  return [...found].sort();
}

function main(folders: string[]): void {
  const assets = findAssets(folders.length ? folders : ['src', 'design']);
  if (assets.length === 0) {
    console.log('No assets found.');
    return;
  }
  for (const path of assets) console.log(path);
  process.exitCode = 1;
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) main(process.argv.slice(2));
