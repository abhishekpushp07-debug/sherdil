import type { Scenario2 } from '../scenario.ts';
import { range } from './range.ts';
import { sight } from './sight.ts';

export const SCENARIOS = { range, sight } satisfies Record<string, () => Scenario2>;
