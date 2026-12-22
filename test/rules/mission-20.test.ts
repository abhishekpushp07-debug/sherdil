import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertCampaignBossShield, assertClearWeather, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings } from './mission-world.ts';

const mission = missionById(20);

test('m20: record matches design', () => assertMissionRecord(mission));

test('m20: map is fair', () => assertMapFair(mission));

test('m20: goal', () => assertCampaignBossShield(mission));

test('m20: weather', () => assertClearWeather(mission));

test('m20: first arrivals', () => assertFirstArrivals(mission));

// Isolate the authored drops from boss reinforcements.

test('m20: crates and radio', () => assertMissionSchedule({ ...mission, maxAlive: mission.placed.length }, [['gussa', 50], ['hawai', 130], ['tiranga', 210], ['gussa', 290], ['hawai', 370]], [1, 240]));

test('m20: strings', () => assertMissionStrings(mission.id));
