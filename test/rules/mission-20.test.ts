import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertCampaignBossShield, assertClearWeather, assertFirstArrivals, assertMapFair, assertMissionRecord } from './mission-world.ts';

const mission = missionById(20);

test('m20: record matches design', () => assertMissionRecord(mission));

test('m20: map is fair', () => assertMapFair(mission));

test('m20: goal', () => assertCampaignBossShield(mission));

test('m20: weather', () => assertClearWeather(mission));

test('m20: first arrivals', () => assertFirstArrivals(mission));
