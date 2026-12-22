import type { Scenario2 } from '../scenario.ts';
import { range } from './range.ts';

export const SCENARIOS = { range } satisfies Record<string, () => Scenario2>;
