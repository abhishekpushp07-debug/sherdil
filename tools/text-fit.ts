import { fileURLToPath } from 'node:url';
import { fitText } from '../src/app/fitText.ts';

type Measure = Parameters<typeof fitText>[0];
const lineHeight = 1.3;
const languages = ['Hinglish', 'Hindi', 'English'] as const;

function fitLabel(measure: Measure, text: string, width: number, height: number, size: number) {
  return fitText(measure, text, width, Math.min(size, height / lineHeight));
}

function fittedOverflows(measure: Measure, fitted: ReturnType<typeof fitText>, width: number, height: number): boolean {
  return fitted.lines.length * fitted.size * lineHeight > height + 1e-8
    || fitted.lines.some(line => !(measure(line, fitted.size) <= width));
}

export function overflows(
  measure: Measure, text: string, { w, h }: { readonly w: number; readonly h: number }, size: number,
): boolean {
  if (!text) return false;
  if (!Number.isFinite(w) || !Number.isFinite(h) || !Number.isFinite(size) || w <= 0 || h <= 0 || size <= 0) return true;
  return fittedOverflows(measure, fitLabel(measure, text, w, h, size), w, h);
}

function screenKeys(content: string, keys: readonly string[]): readonly string[] {
  if (keys.includes(content)) return [content];
  if (content === 'story.N') return keys.filter(key => /^story\.(?:\d+|p2\.\d+|end[12])$/.test(key));
  if (content.startsWith('mN.')) return keys.filter(key => key.replace(/^m\d+\./, 'mN.') === content);
  return [];
}

async function main(): Promise<void> {
  const { createCanvas, GlobalFonts } = await import('@napi-rs/canvas');
  const devanagari = GlobalFonts.has('Noto Sans Devanagari') ? 'Noto Sans Devanagari'
    : GlobalFonts.families.find(({ family }) => /devanagari/i.test(family))?.family;
  if (!devanagari) throw new Error('No Devanagari font found. Install Noto Sans Devanagari before measuring Hindi.');

  const { SCREENS } = await import('../src/app/screens.ts');
  const { STRINGS } = await import('../src/core/data/strings.ts');
  const context = createCanvas(1, 1).getContext('2d');
  const families = `system-ui, ${JSON.stringify(devanagari)}, "Noto Sans", "Inter", sans-serif`;
  const keys = Object.keys(STRINGS);
  const issues: string[] = [];
  let checked = 0;
  for (const screen of SCREENS) {
    for (const [index, element] of screen.elements.entries()) {
      const bold = element.kind === 'button';
      // Same nominal sizes and horizontal padding as drawScreen, including inspector labels.
      const size = bold ? 30 : element.kind === 'text' ? 28 : 22;
      const width = element.w - 2 * Math.min(12, element.w / 8);
      for (const key of screenKeys(element.content, keys)) {
        const row = STRINGS[key];
        if (!row) continue;
        for (const lang of [0, 1, 2] as const) {
          const measure: Measure = (line, px) => {
            context.font = `${bold ? 700 : 500} ${px}px ${families}`;
            return context.measureText(line).width;
          };
          const fitted = fitLabel(measure, row[lang], width, element.h, size);
          checked++;
          if (fittedOverflows(measure, fitted, width, element.h)) {
            issues.push(`${screen.id} element ${index + 1}, ${languages[lang]}, ${key}, ${fitted.size.toFixed(2)}px`);
          }
        }
      }
    }
  }
  console.log(`checked ${checked} strings`);
  if (issues.length === 0) console.log('0 overflows');
  else {
    console.log(issues.join('\n'));
    process.exitCode = 1;
  }
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  try { await main(); }
  catch (error) {
    console.error(error instanceof Error ? error.message : String(error));
    process.exitCode = 1;
  }
}
