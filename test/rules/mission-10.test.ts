import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertCampaignBossShield, assertClearWeather, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings } from './mission-world.ts';

const mission = missionById(10);

test('m10: record matches design', () => assertMissionRecord(mission));

test('m10: map is fair', () => assertMapFair(mission));

test('m10: goal', () => assertCampaignBossShield(mission));

test('m10: weather', () => assertClearWeather(mission));

test('m10: first arrivals', () => assertFirstArrivals(mission));

test('m10: crates and radio', () => assertMissionSchedule(mission, [['gussa', 60], ['hawai', 150], ['tiranga', 240], ['gussa', 300]], [1, 200]));

test('m10: strings', () => assertMissionStrings(mission.id));
