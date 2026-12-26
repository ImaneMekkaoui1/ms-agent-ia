// Chrome et services locaux sur une base de démonstration dédiée. Voir README.
const { chromium } = require('node:module').createRequire(
  require('node:path').resolve('.local/package.json'),
)('playwright-core');
const assert = require('node:assert/strict');
const { execFileSync } = require('node:child_process');
const fs = require('node:fs');
process.loadEnvFile(process.env.EBANK_ENV || '.env');
const origin = process.env.PUBLIC_ORIGIN || 'http://localhost:4200';
const local = origin === 'http://localhost:4200';
if (!local) assert.match(origin, /^https:\/\/[a-z0-9.-]+(:\d+)?$/i);
const base = local ? 'http://localhost:9999' : origin + '/backend';
const url = origin + '/';
const evidence = process.env.EBANK_CAPTURES || 'screenshots';
fs.mkdirSync(evidence, { recursive: true });
const stage = process.argv[2];
assert(
  ['create', 'decide', 'verify', 'unlink'].includes(stage),
  'Étape attendue : create, decide, verify ou unlink',
);
function chat(values) {
  const log = fs.openSync('.local/live.log', 'w', 0o600);
  execFileSync(
    './mvnw',
    [
      '-B',
      '-ntp',
      '-f',
      'services.xml',
      '-pl',
      'ebank-bot',
      '-am',
      '-Dtest=TelegramMcpIT',
      '-Dsurefire.failIfNoSpecifiedTests=false',
      'test',
    ],
    {
      env: { ...process.env, DEMO_CHAT_ID: '8000000000000000', ...values },
      stdio: ['ignore', log, log],
    },
  );
  console.log('MCP OK');
}
(async () => {
  const browser = await chromium.launch({ channel: 'chrome', headless: true });
  try {
    const login = async (name) => {
      const ctx = await browser.newContext({ viewport: { width: 1370, height: 930 }, locale: 'fr-FR' });
      const p = await ctx.newPage();
      p.setDefaultTimeout(15000);
      p.on('pageerror', (e) => console.error('Page', e.message.slice(0, 100)));
      p.on('response', (r) => {
        if (r.url().startsWith(base) && r.status() >= 400)
          console.log('HTTP', r.status(), new URL(r.url()).pathname);
      });
      let auth;
      p.on('request', (r) => {
        if (r.url().startsWith(base + '/api/') && r.headers().authorization) auth = r.headers().authorization;
      });
      await p.goto(url);
      await p.locator('#username').waitFor();
      assert.equal(new URL(p.url()).origin, local ? 'http://localhost:8080' : origin);
      await p.locator('#username').fill(name);
      await p.locator('#password').fill(process.env[name.toUpperCase() + '_PASSWORD']);
      const loaded = p.waitForResponse(
        (r) =>
          r.url().startsWith(base + '/api/') && r.url().includes('credits') && r.request().method() === 'GET',
      );
      await p.locator('#kc-login').click();
      const response = await loaded;
      assert.equal(response.status(), 200);
      await p.locator('h1').waitFor();
      console.log(name, await p.locator('h1').innerText());
      p.api = (path, method = 'GET', body) =>
        ctx.request.fetch(base + path, { method, headers: { Authorization: auth }, data: body });
      return p;
    };
    const p = await login('salma');
    const get = async (p, path) => {
      const r = await p.api(path);
      assert.equal(r.status(), 200);
      return r.json();
    };
    let credits = await get(p, '/api/credits');
    console.log(
      'demandes',
      credits.map((c) => [c.channel, c.status]),
    );
    if (stage === 'create') {
      if (!credits.some((c) => c.channel === 'ANGULAR')) {
        await p.locator('[name=amount]').fill('25000');
        await p.locator('[name=months]').fill('24');
        const deposit = p.getByRole('button', { name: 'Déposer ma demande' });
        assert(await deposit.isDisabled());
        await p.locator('[name=confirmed]').check();
        await deposit.click();
        await p.locator('.success strong').waitFor();
        console.log('Angular confirmé', await p.locator('.success strong').innerText());
        await p.screenshot({ path: evidence + '/credit-depot.png', fullPage: true });
      }
      if (!credits.some((c) => c.channel === 'TELEGRAM')) {
        await p.getByText('Générer un code').click();
        const code = (await p.locator('code').innerText()).split(' ')[1];
        chat({ DEMO_LINK_CODE: code });
        await p.reload();
        await p.getByText(/Telegram ·/).waitFor();
      }
    }
    credits = await get(p, '/api/credits');
    assert.equal(credits.length, 2);
    const tg = credits.find((c) => c.channel === 'TELEGRAM');
    assert(tg && tg.subject === credits.find((c) => c.channel === 'ANGULAR').subject);
    console.log('Référence Telegram', tg.reference);
    const path = '/api/advisor/credits/' + tg.reference + '/decision';
    const data = { status: 'ACCEPTED', reason: 'Capacité de remboursement vérifiée' };
    assert.equal((await p.api('/api/advisor/credits')).status(), 403);
    assert.equal((await p.api(path, 'POST', data)).status(), 403);
    const other = await login('yassine');
    assert.equal((await other.api('/api/credits/' + tg.reference)).status(), 404);
    assert.equal((await get(other, '/api/credits')).length, 0);
    console.log('Accès client 403/403, isolation 404 OK');
    const a = await login('nora');
    const stats = await get(a, '/api/advisor/credits');
    assert.equal(stats.credits.length, 2);
    assert.equal(tg.amount, 18500);
    assert.equal(tg.months, 36);
    assert.equal((await get(a, '/customers')).length, 3);
    const accounts = await get(a, '/EBANK-SERVICE/accounts');
    assert.equal(accounts.length, 3);
    const detail = await get(
      a,
      '/EBANK-SERVICE/accounts/' + accounts.find((item) => item.customerId === 1).id,
    );
    assert.equal(detail.customer.name, 'Salma');
    console.log('Clients et comptes via Gateway OK');
    if (stage === 'create') {
      await a.locator('.request').filter({ hasText: tg.reference }).waitFor();
      await a.screenshot({ path: evidence + '/credit-conseiller.png', fullPage: true });
      assert.equal(stats.pending, 2);
    }
    if (stage === 'decide') {
      const row = a.locator('.request').filter({ hasText: tg.reference });
      await row.getByText('Traiter').click();
      assert(await row.getByText('Accepter').isDisabled());
      await row.locator('textarea').fill(data.reason);
      await row.getByText('Accepter').click();
      await row.locator('.ACCEPTED').waitFor();
      assert.equal((await a.api(path, 'POST', data)).status(), 409);
      const changed = await get(a, '/api/advisor/credits');
      assert.equal(changed.pending, 1);
      assert.equal(changed.accepted, 1);
      assert.equal(changed.rejected, 0);
      assert(changed.averageSeconds >= 0);
      console.log('Décision irréversible, délai moyen', changed.averageSeconds);
      await a.screenshot({ path: evidence + '/credit-decision.png', fullPage: true });
    }
    if (stage === 'unlink') {
      assert.equal((await p.api('/api/telegram/link', 'DELETE')).status(), 204);
      console.log('Compte de simulation dissocié');
    }
    if (stage === 'verify') {
      assert.equal(tg.status, 'ACCEPTED');
      for (let i = 0; i < 35; i++) {
        const response = await p.api('/api/notifications');
        if (response.status() === 200 && (await response.json()).some(n => n.reference === tg.reference)) break;
        await p.waitForTimeout(2000);
      }
      await p.getByRole('button', { name: 'Actualiser' }).click();
      const notices = await get(p, '/api/notifications');
      assert.equal(notices.length, 1);
      assert.equal(notices[0].reference, tg.reference);
      assert.equal((await get(other, '/api/notifications')).length, 0);
      await p.locator('.notice').waitFor();
      await p.screenshot({ path: evidence + '/credit-notification.png', fullPage: true });
      await p.setViewportSize({ width: 390, height: 844 });
      await p.screenshot({ path: evidence + '/credit-mobile.png', fullPage: true });
      assert(await p.evaluate(() => document.documentElement.scrollWidth <= innerWidth));
      console.log('1 notification privée, statut et mobile OK');
      chat({ DEMO_REFERENCE: tg.reference });
    }
  } finally {
    await browser.close();
  }
})().catch((err) => {
  console.error(
    err.message.slice(0, 450),
    err.stack
      .split('\n')
      .filter((s) => s.includes('verify.cjs'))
      .join('\n'),
  );
  process.exitCode = 1;
});
