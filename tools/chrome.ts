// A private Chrome profile and one local tab per capture. No persistent browser state.
import { spawn } from 'node:child_process';
import { once } from 'node:events';
import { constants, accessSync, mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { delimiter, join } from 'node:path';
import { createServer } from 'node:http';
import { setTimeout as delay } from 'node:timers/promises';

export type Size = { width: number; height: number };
type Page = {
  evaluate<T = unknown>(expression: string): Promise<T>;
  screenshot(): Promise<Buffer>;
};

function executable(): string {
  if (process.env.CHROME) return process.env.CHROME;
  for (const name of ['google-chrome', 'chromium', 'chromium-browser']) {
    for (const dir of (process.env.PATH ?? '').split(delimiter)) {
      try {
        const path = join(dir, name);
        accessSync(path, constants.X_OK);
        return path;
      } catch { /* Search the rest of PATH. */ }
    }
  }
  throw new Error('Chrome not found. Set CHROME to the browser executable.');
}

export async function discoverPage(origin: string, timeoutMs = 10000): Promise<string> {
  // DevTools can start listening before Chrome publishes the initial about:blank page.
  const signal = AbortSignal.timeout(timeoutMs);
  try {
    for (;;) {
      const response = await fetch(`${origin}/json/list`, { signal });
      if (!response.ok) throw new Error(`Chrome /json/list: HTTP ${response.status}`);
      const tabs = await response.json() as { type: string; webSocketDebuggerUrl?: string }[];
      const url = tabs.find(t => t.type === 'page' && t.webSocketDebuggerUrl)?.webSocketDebuggerUrl;
      if (url) return url;
      await delay(50, undefined, { signal });
    }
  } catch (error) {
    if (signal.aborted) throw new Error('Chrome did not open a page before the startup deadline', { cause: error });
    throw error;
  }
}

async function connect(origin: string) {
  const socket = new WebSocket(await discoverPage(origin));
  await once(socket, 'open', { signal: AbortSignal.timeout(10000) });
  let sequence = 0;
  const pending = new Map<number, (result: unknown, error?: string) => void>();
  socket.onmessage = event => {
    const { id, method, result, error } = JSON.parse(event.data);
    pending.get(method === 'Page.loadEventFired' ? 0 : id)?.(result, error?.message);
  };
  socket.onclose = () => {
    for (const finish of pending.values()) finish(null, 'Chrome closed');
  };

  function send<T = unknown>(method: string, params = {}): Promise<T> {
    const id = method === 'Page.loadEventFired' ? 0 : ++sequence;
    return new Promise((resolve, reject) => {
      // Software WebGL can spend over 30 seconds drawing or reading back a single frame.
      const renders = method === 'Runtime.evaluate' || method === 'Page.captureScreenshot';
      const timer = setTimeout(() => pending.get(id)?.(null, 'timeout'), renders ? 180000 : 30000);
      pending.set(id, (result, error) => {
        clearTimeout(timer);
        pending.delete(id);
        if (error) reject(new Error(`${method}: ${error}`));
        else resolve(result as T);
      });
      if (id) socket.send(JSON.stringify({ id, method, params }));
    });
  }
  return send;
}

export async function withChrome<T>(file: string, size: Size, run: (page: Page) => Promise<T>): Promise<T> {
  const chrome = executable();
  // Local file navigation is disabled in some managed browsers. Serve only this bundle.
  const html = readFileSync(file);
  const server = createServer((request, response) => {
    if (request.url === '/') response.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' }).end(html);
    else response.writeHead(404).end();
  });
  const profile = mkdtempSync(join(tmpdir(), 'sherdil-chrome-'));
  const child = spawn(chrome, [
    '--headless=new', '--use-angle=swiftshader', '--enable-unsafe-swiftshader',
    '--remote-debugging-port=0', `--user-data-dir=${profile}`, '--hide-scrollbars', 'about:blank',
  ], { stdio: ['ignore', 'ignore', 'pipe'] });
  const closed = new Promise<void>(resolve => child.once('close', () => resolve()));
  try {
    const origin = await new Promise<string>((resolve, reject) => {
      let log = '';
      const timeout = setTimeout(() => reject(new Error(`Chrome startup timeout: ${log}`)), 15000);
      child.once('error', reject);
      child.once('close', () => {
        clearTimeout(timeout);
        reject(new Error(`Chrome failed to start: ${log}`));
      });
      child.stderr.on('data', chunk => {
        log = (log + chunk).slice(-4096);
        const address = /DevTools listening on ws:\/\/([^/]+)\//.exec(log);
        if (address) {
          clearTimeout(timeout);
          resolve(`http://${address[1]}`);
        }
      });
    });
    server.listen(0, '127.0.0.1');
    await once(server, 'listening');
    const address = server.address();
    if (!address || typeof address === 'string') throw new Error('No capture port');
    const send = await connect(origin);
    await send('Emulation.setDeviceMetricsOverride', { ...size, deviceScaleFactor: 1, mobile: false });
    await send('Page.enable');
    const [nav] = await Promise.all([
      send<{ errorText?: string }>('Page.navigate', { url: `http://127.0.0.1:${address.port}/` }),
      send('Page.loadEventFired'),
    ]);
    if (nav.errorText) throw new Error(nav.errorText);
    return await run({
      async evaluate<T>(expression: string) {
        const { result, exceptionDetails } = await send<{
          result: { value: T }; exceptionDetails?: { text: string; exception?: { description: string } };
        }>('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true });
        if (exceptionDetails) throw new Error(exceptionDetails.exception?.description ?? exceptionDetails.text);
        return result.value;
      },
      async screenshot() {
        const { data } = await send<{ data: string }>('Page.captureScreenshot', { format: 'png' });
        return Buffer.from(data, 'base64');
      },
    });
  } finally {
    server.close();
    child.kill();
    const force = setTimeout(() => child.kill('SIGKILL'), 3000);
    await closed;
    clearTimeout(force);
    rmSync(profile, { recursive: true, force: true, maxRetries: 5 });
  }
}
