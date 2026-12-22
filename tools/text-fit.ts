import { fileURLToPath } from 'node:url';
import { fitText } from '../src/app/fitText.ts';
import { STILL_KEYS } from '../src/render/stills.ts';

type Measure = Parameters<typeof fitText>[0];
const lineHeight = 1.3;
const languages = ['Hinglish', 'Hindi', 'English'] as const;
const homePrompts = [
  { kind: 'text', content: 'home.endless.locked', w: 600, h: 60 },
  { kind: 'text', content: 'home.leave.ask', w: 600, h: 60 },
] as const;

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
  if (content === 'tutorial prompt') return keys.filter(key => /^(tut|foe)\./.test(key));
  if (content === 'story.N') return STILL_KEYS;
  if (keys.includes(content)) return [content];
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
  const storyKeys = new Set<string>();
  let checked = 0;
  let homeChecked = 0;
  let lessonsChecked = 0;
  for (const screen of SCREENS) {
    const elements = screen.id === 'home' ? [...screen.elements, ...homePrompts] : screen.elements;
    for (const [index, element] of elements.entries()) {
      const storyLine = element.content === 'story.N';
      const homePrompt = screen.id === 'home' && index >= screen.elements.length;
      const lesson = element.content === 'tutorial prompt';
      const largeCaption = storyLine || homePrompt;
      const bold = largeCaption || element.kind === 'button';
      // Same nominal sizes and horizontal padding as drawScreen, including inspector labels.
      const size = lesson ? 31 : largeCaption ? 40 : bold ? 30 : element.kind === 'text' ? 28 : 22;
      const width = element.w - (lesson ? 50 : 2 * Math.min(12, element.w / 8));
      for (const key of screenKeys(element.content, keys)) {
        const row = STRINGS[key];
        if (!row) continue;
        for (const lang of [0, 1, 2] as const) {
          const measure: Measure = (line, px) => {
            context.font = `${lesson ? 600 : bold ? 700 : 500} ${px}px ${families}`;
            return context.measureText(line).width;
          };
          const fitted = fitLabel(measure, row[lang], width, element.h, size);
          checked++;
          if (homePrompt) homeChecked++;
          if (lesson) lessonsChecked++;
          if (fittedOverflows(measure, fitted, width, element.h)) {
            issues.push(`${screen.id} element ${index + 1}, ${languages[lang]}, ${key}, ${fitted.size.toFixed(2)}px`);
          }
        }
        if (element.content === 'story.N') storyKeys.add(key);
      }
    }
  }
  console.log(`checked ${checked} strings`);
  console.log(`${storyKeys.size} story keys checked`);
  if (storyKeys.size !== STILL_KEYS.length) issues.push(`story.N: expected to check ${STILL_KEYS.length} story keys`);
  console.log(`${lessonsChecked} tutorial prompt translations checked`);
  if (lessonsChecked !== 12 * languages.length) issues.push('Expected four instructions and eight enemy prompts in all three languages');
  const homeExpected = homePrompts.length * languages.length;
  console.log(`${homeChecked} home prompt translations checked`);
  if (homeChecked !== homeExpected) issues.push(`home prompts: expected to check ${homeExpected} translations`);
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
