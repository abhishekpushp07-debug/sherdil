import type { StillKey } from '../render/stills.ts';
import type { Save } from './save.ts';

export type StorySet = 'intro' | 'part2' | 'end10' | 'end20';

export const STORY_SETS = Object.freeze({
  intro: Object.freeze(['story.1', 'story.2', 'story.3', 'story.4', 'story.5', 'story.6'] as const),
  part2: Object.freeze(['story.p2.1', 'story.p2.2', 'story.p2.3'] as const),
  end10: Object.freeze(['story.end1'] as const),
  end20: Object.freeze(['story.end2'] as const),
} satisfies Record<StorySet, readonly [StillKey, ...StillKey[]]>);

export type StoryEvent =
  | { readonly kind: 'play'; readonly mission: number }
  | { readonly kind: 'won'; readonly mission: number };

export function setFor(event: StoryEvent, save: Save): StorySet | null {
  if (event.kind === 'play') {
    if (!save.seen.includes('story.intro')) return 'intro';
    if (event.mission === 11 && !save.seen.includes('story.part2')) return 'part2';
  }
  return null;
}
