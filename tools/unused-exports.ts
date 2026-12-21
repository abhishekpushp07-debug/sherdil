import { readdirSync, readFileSync } from 'node:fs';
import { dirname, extname, join, resolve, sep } from 'node:path';
import { API } from 'typescript/sync';
import {
  canHaveModifiers, isClassDeclaration, isEnumDeclaration, isExportAssignment, isExportDeclaration,
  isFunctionDeclaration, isIdentifier, isImportDeclaration, isInterfaceDeclaration, isModuleDeclaration,
  isNamedExports, isNamedImports, isOmittedExpression, isStringLiteral, isTypeAliasDeclaration,
  isVariableStatement, SyntaxKind, type BindingName, type SourceFile,
} from 'typescript/ast';

type Link = { to: string; names: string[] | '*' | 'named' };
type Module = { names: Set<string>; links: Link[]; used: Set<string> };
type Unused = { file: string; name: string };

function bindingNames(name: BindingName): string[] {
  if (isIdentifier(name)) return [name.text];
  return name.elements.flatMap((part) => isOmittedExpression(part) || !part.name ? [] : bindingNames(part.name));
}

function moduleInfo(source: SourceFile, targetFor: (specifier: string) => string | undefined): Module {
  const names = new Set<string>();
  const links: Link[] = [];
  for (const node of source.statements) {
    if (isImportDeclaration(node)) {
      const clause = node.importClause;
      if (!clause || !isStringLiteral(node.moduleSpecifier)) continue;
      const to = targetFor(node.moduleSpecifier.text);
      if (to === undefined) continue;
      const bindings = clause.namedBindings;
      if (bindings && !isNamedImports(bindings)) links.push({ to, names: '*' });
      else {
        const imported = bindings?.elements.map((item) => (item.propertyName ?? item.name).text) ?? [];
        if (clause.name) imported.push('default');
        links.push({ to, names: imported });
      }
      continue;
    }
    if (isExportDeclaration(node)) {
      const specifier = node.moduleSpecifier;
      const to = specifier && isStringLiteral(specifier) ? targetFor(specifier.text) : undefined;
      const clause = node.exportClause;
      if (clause && isNamedExports(clause)) {
        for (const item of clause.elements) names.add(item.name.text);
        if (to !== undefined) links.push({ to, names: clause.elements.map((item) => (item.propertyName ?? item.name).text) });
      } else {
        if (clause) names.add(clause.name.text);
        if (to !== undefined) links.push({ to, names: clause ? '*' : 'named' });
      }
      continue;
    }
    if (isExportAssignment(node)) {
      if (!node.isExportEquals) names.add('default');
      continue;
    }
    if (!canHaveModifiers(node) || !node.modifiers?.some((modifier) => modifier.kind === SyntaxKind.ExportKeyword)) continue;
    if (node.modifiers.some((modifier) => modifier.kind === SyntaxKind.DefaultKeyword)) names.add('default');
    else if (isVariableStatement(node)) {
      for (const declaration of node.declarationList.declarations) {
        for (const name of bindingNames(declaration.name)) names.add(name);
      }
    } else if (isFunctionDeclaration(node) || isClassDeclaration(node) || isEnumDeclaration(node) ||
      isInterfaceDeclaration(node) || isTypeAliasDeclaration(node) || isModuleDeclaration(node)) {
      if (node.name && isIdentifier(node.name)) names.add(node.name.text);
    }
  }
  return { names, links, used: new Set() };
}

function readModules(files: Readonly<Record<string, string>>): Map<string, Module> {
  const paths = new Map(Object.keys(files).map((file) => [resolve(file), file]));
  const modules = new Map<string, Module>();
  const api = new API();
  try {
    for (const [file, text] of Object.entries(files)) {
      const absolute = resolve(file);
      const source = api.createSourceFile(absolute, text);
      try {
        const mod = moduleInfo(source.sourceFile, (specifier) => {
          if (!/^\.\.?\//.test(specifier)) return undefined;
          const target = resolve(dirname(absolute), specifier);
          const extension = extname(target);
          const mapped = extension === '.js' ? target.slice(0, -3) + '.ts' : target + '.ts';
          const resolved = paths.get(target) ?? paths.get(mapped) ?? paths.get(join(target, 'index.ts'));
          return resolved === file ? undefined : resolved;
        });
        modules.set(file, mod);
      } finally {
        source.dispose();
      }
    }
  } finally {
    api.close();
  }
  return modules;
}

export function findUnused(files: Readonly<Record<string, string>>): Unused[] {
  const modules = readModules(files);
  // Star re-exports forward named exports across chains and cycles, but exclude default.
  let changed: boolean;
  do {
    changed = false;
    for (const mod of modules.values()) for (const link of mod.links) {
      if (link.names !== 'named') continue;
      for (const name of modules.get(link.to)!.names) {
        if (name === 'default' || mod.names.has(name)) continue;
        mod.names.add(name);
        changed = true;
      }
    }
  } while (changed);

  for (const mod of modules.values()) for (const link of mod.links) {
    const source = modules.get(link.to)!;
    const names = typeof link.names === 'string' ? source.names : link.names;
    for (const name of names) {
      if (link.names !== 'named' || name !== 'default') source.used.add(name);
    }
  }

  const unused: Unused[] = [];
  for (const [file, mod] of modules) for (const name of mod.names) {
    if (!mod.used.has(name)) unused.push({ file, name });
  }
  return unused.sort((a, b) => a.file.localeCompare(b.file) || a.name.localeCompare(b.name));
}

const allowed: Readonly<Record<string, readonly string[]>> = {
  // Briefing map tools can annotate markers returned by the shared map API.
  'src/app/map.ts': ['MapMarker'],
  // Standalone pilots can call the movement and choice policies independently.
  'src/core/bot.ts': ['botMove', 'botPick'],
  // Keep the shared rail action available for combat callers and tests.
  'src/core/combat.ts': ['rail'],
  // Keep shared interpolation, vector construction and seeded integer sampling for later work.
  'src/core/geom.ts': ['lerp', 'v'],
  'src/core/rng.ts': ['rndInt'],
  // Replay and benchmark callers can share the run limit and sample shape.
  'src/core/run.ts': ['MAX_SECONDS', 'Sample'],
  // Core contracts for mission data, combat events and world components.
  'src/core/types.ts': ['Attack', 'Blast', 'Goal', 'Pattern', 'Pickup', 'Player', 'Radio', 'Saathi', 'Shot', 'Status', 'Timers'],
  // Render model shapes for journal, navigation, icon, status and preview callers.
  'src/render/collection.ts': ['CollectionMilestone'],
  'src/render/destination.ts': ['Destination'],
  'src/render/icons.ts': ['IconId'],
  'src/render/navigation.ts': ['Cue'],
  'src/render/status.ts': ['ObjectiveStatus'],
  'src/render/stills.ts': ['StillKey'],
  'src/render/valley/soldier-mesh.ts': ['Point'],
  // Compile-only examples deliberately export values so noUnusedLocals does not mask the intended type errors.
  'test/types.test-d.ts': [
    'weaponId', 'enemyKind', 'survival', 'unknownWeaponId', 'unknownEnemyKind', 'survivalWithoutSeconds',
    'fireEvent', 'heal', 'gameStatus', 'fireWithoutWeapon', 'healWithId', 'unknownStatus', 'incompleteStatus',
    'baseLevel', 'tooMany', 'badPierce',
  ],
  // Benchmark and convention-check contracts support focused tools and tests.
  'tools/bench.ts': ['BenchArgs', 'benchRun', 'mean', 'mostAlive', 'parseArgs', 'percentile'],
  'tools/constitution-check.ts': ['Violation'],
};

function main(): void {
  const files: Record<string, string> = {};
  for (const folder of ['src', 'test', 'tools', 'server']) {
    for (const entry of readdirSync(folder, { recursive: true, withFileTypes: true })) {
      if (!entry.isFile() || !entry.name.endsWith('.ts')) continue;
      const path = join(entry.parentPath, entry.name);
      files[path.split(sep).join('/')] = readFileSync(path, 'utf8');
    }
  }
  const unused = findUnused(files).filter(({ file, name }) => !allowed[file]?.includes(name));
  if (!unused.length) console.log('no unused exports');
  for (const { file, name } of unused) console.log(`${file}: ${name}`);
}

if (import.meta.main) main();
