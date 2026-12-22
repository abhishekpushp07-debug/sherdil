import { box, PAL, text, type Ctx } from '../render/primitives.ts';
import type { ScreenDef } from './screens.ts';

export function drawScreen(c: Ctx, screen: ScreenDef, label: (content: string) => string): void {
  for (const { kind, content, x, y, w, h } of screen.elements) {
    switch (kind) {
      case 'panel':
        box(c, x, y, w, h, '#193743', undefined, 12);
        break;
      case 'text':
        text(c, label(content), x + w / 2, y + h / 2, 28, PAL.white, 'center');
        break;
      case 'button':
      case 'bar':
      case 'icon':
      case 'list':
        break;
    }
  }
}
