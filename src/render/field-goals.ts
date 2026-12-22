import { clamp } from '../core/geom.ts';
import { seconds } from '../core/sim.ts';
import type { World } from '../core/types.ts';
import { hudClock } from './field-header.ts';
import { objectiveStatus } from './status.ts';

function progressPercent(remaining: number, total: number): number {
  return total > 0 ? Math.floor(clamp((total - remaining) / total, 0, 1) * 100) : 0;
}

export function goalText(world: World, t: (key: string) => string, compact = false): string {
  const status = objectiveStatus(world);
  const objective = world.m.objective;
  switch (status.kind) {
    case 'survive': return `${t('goal.survive')} ${hudClock(objective, seconds(world))}`;
    case 'endless': return t('menu.endless');
    case 'deliver': {
      const line = `${t('goal.deliver')} ${status.stop ?? status.total}/${status.total}`;
      if (status.stop === null || objective.kind !== 'deliver') return line;
      const progress = progressPercent(status.holdSeconds, objective.holdSeconds);
      return progress > 0 ? `${line} · ${progress}%` : line;
    }
    case 'destroy': return `${t('goal.destroy')} ${status.remaining}`;
    case 'rescue': {
      const returned = status.casualty === null ? status.total : status.casualty - 1;
      const count = `${returned}/${status.total}`;
      const line = compact ? count : `${t('goal.rescue')} ${count}`;
      if (status.phase !== 'lift' || objective.kind !== 'rescue') return line;
      return `${line} · ${progressPercent(status.liftSeconds, objective.liftSeconds)}%`;
    }
    case 'hold': {
      const line = `${t('hud.past')} ${status.leaks}/${status.maxLeaks}`;
      if (compact || status.graceSeconds === null) return line;
      return `${line} · ${t('hud.return')} ${Math.ceil(status.graceSeconds)} ${t('hud.seconds')}`;
    }
    case 'climb': return `${t('goal.climb')} ${status.meters} ${t('hud.meters')}`;
    case 'boss': {
      if (status.shielded) {
        let bunkers = 0;
        for (const enemy of world.enemies) if (enemy.kind === 'bunker' && enemy.hp > 0) bunkers++;
        if (compact) return `${t('hud.bunkers')} ${bunkers}`;
        return `${t('goal.boss')} · ${bunkers}`;
      }
      const commander = world.enemies.find(enemy => enemy.kind === 'boss' && enemy.hp > 0);
      const health = commander ? Math.ceil(clamp(commander.hp / commander.maxHp, 0, 1) * 100) : 0;
      return `${t('hud.boss')} ${health}%`;
    }
  }
}
