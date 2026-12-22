import assert from 'node:assert/strict';
import { test } from 'node:test';
import { boardFor } from '../../src/app/boards.ts';
import { missionById } from '../../src/core/data/missions.ts';

test('boards: m1 board', () => assert.equal(boardFor(missionById(1)), 'kills'));
test('boards: m2 board', () => assert.equal(boardFor(missionById(2)), 'time'));
test('boards: m3 board', () => assert.equal(boardFor(missionById(3)), 'time'));
test('boards: m4 board', () => assert.equal(boardFor(missionById(4)), 'time'));
test('boards: m5 board', () => assert.equal(boardFor(missionById(5)), 'kills'));
test('boards: m6 board', () => assert.equal(boardFor(missionById(6)), 'kills'));
test('boards: m7 board', () => assert.equal(boardFor(missionById(7)), 'kills'));
test('boards: m8 board', () => assert.equal(boardFor(missionById(8)), 'kills'));
test('boards: m9 board', () => assert.equal(boardFor(missionById(9)), 'time'));
test('boards: m10 board', () => assert.equal(boardFor(missionById(10)), 'time'));
test('boards: m11 board', () => assert.equal(boardFor(missionById(11)), 'kills'));
test('boards: m12 board', () => assert.equal(boardFor(missionById(12)), 'time'));
test('boards: m13 board', () => assert.equal(boardFor(missionById(13)), 'time'));
test('boards: m14 board', () => assert.equal(boardFor(missionById(14)), 'time'));
