// Lancer depuis la racine. Aucun jeton n'est écrit dans la collection ou les captures.
const { chromium } = require('../.local/node_modules/playwright-core');
const newman = require('../.local/node_modules/newman');
const assert = require('node:assert/strict');
const { execFileSync } = require('node:child_process');
const fs = require('node:fs');
process.loadEnvFile(process.env.EBANK_ENV || '.env');
const origin = process.env.PUBLIC_ORIGIN || 'http://localhost:4200';
const local = origin === 'http://localhost:4200';
const base = local ? 'http://localhost:9999' : origin + '/backend';
const issuer = local ? 'http://localhost:8080' : origin;
const modes = new Set(process.argv.slice(2));
const capture = modes.has('capture');
if (!local) assert.match(origin, /^https:\/\/[a-z0-9.-]+(:\d+)?$/i);

async function login(browser, name) {
  const page = await browser.newPage({ viewport: { width: 1370, height: 930 }, locale: 'fr-FR' });
  page.setDefaultTimeout(30000);
  await page.goto(origin);
  await page.locator('#username').waitFor();
  assert.equal(new URL(page.url()).origin, issuer);
  await page.locator('#username').fill(name);
  await page.locator('#password').fill(process.env[name.toUpperCase() + '_PASSWORD']);
  const loaded = page.waitForResponse(r => r.url().startsWith(base + '/api/') &&
    r.url().includes('credits') && r.request().method() === 'GET');
  await page.locator('#kc-login').click();
  const response = await loaded;
  assert.equal(response.status(), 200);
  const auth = response.request().headers().authorization;
  assert(auth?.startsWith('Bearer '));
  await page.locator('h1').waitFor();
  console.log('Angular + Keycloak PKCE', name, response.status());
  return { page, token: auth.substring(7) };
}

function collection(folder, variables) {
  if (capture && folder === 'REST') fs.rmSync('.local/newman-rest.html', {force: true});
  return new Promise((resolve, reject) => {
    newman.run({
      collection: require('../postman/ebank.postman_collection.json'), folder,
      ignoreRedirects: true,
      envVar: Object.entries(variables).map(([key, value]) => ({ key, value })),
      timeoutRequest: 90000,
      reporters: capture && folder === 'REST' ? ['htmlextra'] : [],
      reporter: { htmlextra: {
        export: '.local/newman-rest.html', skipSensitiveData: true,
        title: 'E-Bank · Postman / Newman · REST',
      } },
    }, (error, summary) => {
      if (error) return reject(new Error('Erreur Newman'));
      for (const { item, response } of summary.run.executions) {
        console.log('Postman', response?.code || 'ERREUR', item.name);
      }
      console.log(folder, summary.run.stats.assertions.total, 'assertions,', summary.run.failures.length, 'échec(s)');
      resolve(summary.run.failures.length === 0);
    });
  });
}

async function swagger(browser, port, route, token) {
  const page = await browser.newPage({ viewport: {width: 1350, height: 900} });
  const server = 'http://localhost:' + port;
  await page.goto(server + '/swagger-ui/index.html');
  const operation = page.locator('.opblock-get').filter({has: page.locator('[data-path="' + route + '"]')}).first();
  await operation.waitFor();
  await page.evaluate(jwt => window.ui.preauthorizeApiKey('keycloak', jwt), token);
  await operation.locator('.opblock-summary').click();
  await operation.getByRole('button', { name: 'Try it out' }).click();
  const receipt = page.waitForResponse(r => r.url() === server + route);
  await operation.getByRole('button', { name: 'Execute' }).click();
  const response = await receipt;
  assert.equal(response.status(), 200);
  assert((await response.json()).length > 0);
  console.log('Swagger UI', route, response.status());
  const result = operation.locator('.live-responses-table');
  await result.waitFor();
  if (capture) {
    // Le bloc curl de Swagger contient l'autorisation. Ne capturer que la réponse.
    assert(!(await result.innerText()).includes(token));
    await result.screenshot({path: 'screenshots/swagger-' + route.slice(1) + '-docker.png'});
  }
  await page.close();
}

async function mcp(client, advisor) {
  const credentials = Buffer.from('ebank-bot:' + process.env.BOT_CLIENT_SECRET).toString('base64');
  const token = await fetch(issuer + '/realms/ebank/protocol/openid-connect/token', {
    method: 'POST', body: new URLSearchParams({grant_type: 'client_credentials'}),
    headers: {Authorization: 'Basic ' + credentials}
  });
  assert.equal(token.status, 200);
  const bot = (await token.json()).access_token;
  for (const port of [8056, 8057, 8059]) {
    for (const [role, jwt, expected] of [
      ['anonyme', '', 401], ['client', client, 403],
      port === 8059 ? ['conseiller', advisor, 403] : ['bot', bot, 403]
    ]) {
      const response = await fetch('http://localhost:' + port + '/mcp', {
        method: 'POST', headers: jwt ? { Authorization: 'Bearer ' + jwt } : {}
      });
      console.log('MCP', port, role, response.status);
      assert.equal(response.status, expected);
    }
  }
  const log = fs.openSync('.local/bank-mcp.log', 'w', 0o600);
  try {
    execFileSync('./mvnw', ['-B', '-ntp', '-f', 'services.xml', '-pl', 'ebank-bot', '-am',
      '-Dtest=BankMcpIT', '-Dsurefire.failIfNoSpecifiedTests=false', 'test'], {
      env: { ...process.env, ADVISOR_JWT: advisor }, stdio: ['ignore', log, log]
    });
  } finally { fs.closeSync(log); }
  console.log(fs.readFileSync('.local/bank-mcp.log', 'utf8').split('\n').filter(line => line.startsWith('MCP OK ')).join('\n'));
}

(async () => {
  const choices = ['rest', 'ai', 'discord', 'google', 'swagger', 'mcp', 'fallback'];
  if (!choices.some(choice => modes.has(choice)) || [...modes].some(m => !choices.includes(m) && m !== 'capture')) {
    throw new Error('Arguments invalides');
  }
  for (const [mode, folder, secret, key] of [
    ['discord', 'Discord', 'DISCORD_TOKEN', 'discordToken'],
    ['google', 'Google', 'GEMINI_API_KEY', 'geminiApiKey'],
  ]) {
    if (!modes.has(mode)) continue;
    if (!process.env[secret]) {
      console.error(folder, 'non testé, variable absente', secret);
      process.exitCode = 1;
      continue;
    }
    const variables = { [key]: process.env[secret] };
    if (mode === 'google' && process.env.GEMINI_MODEL) variables.geminiModel = process.env.GEMINI_MODEL;
    if (!await collection(folder, variables)) process.exitCode = 1;
  }
  if (!['rest', 'ai', 'swagger', 'mcp', 'fallback'].some(m => modes.has(m))) return;
  const browser = await chromium.launch({channel: 'chrome'});
  try {
    const client = await login(browser, 'salma');
    const advisor = await login(browser, 'nora');
    const auth = { baseUrl: base, clientToken: client.token, advisorToken: advisor.token };
    if (modes.has('fallback')) {
      const accounts = base + '/EBANK-SERVICE/accounts';
      const fetchAccount = async path => {
        const response = await advisor.page.request.get(accounts + path, {
          headers: {Authorization: 'Bearer ' + advisor.token},
        });
        assert.equal(response.status(), 200);
        return response.json();
      };
      const [account] = await fetchAccount('');
      const detail = await fetchAccount('/' + account.id);
      assert.equal(detail.customer.id, account.customerId);
      assert.equal(detail.customer.name, 'default');
      assert.equal(detail.customer.email, 'noEmail');
      console.log('Feign 200, repli default/noEmail confirmé');
    }
    if (modes.has('rest')) assert(await collection('REST', auth));
    if (capture && modes.has('rest')) {
      const report = fs.readFileSync('.local/newman-rest.html', 'utf8');
      assert(!report.includes(client.token) && !report.includes(advisor.token));
      const page = await browser.newPage({ viewport: { width: 1370, height: 910 } });
      await page.goto(require('node:url').pathToFileURL('.local/newman-rest.html').href);
      await page.screenshot({path: 'screenshots/newman-rest-docker.png', fullPage: true});
      await page.close();
    }
    if (modes.has('swagger')) {
      await swagger(browser, 8056, '/customers', advisor.token);
      await swagger(browser, 8057, '/accounts', advisor.token);
    }
    if (modes.has('mcp')) await mcp(client.token, advisor.token);
    if (modes.has('ai')) assert(await collection('Gemini', auth));
  } finally {
    await browser.close();
  }
})().catch(err => {
  console.error(err.name, err.stack.split('\n').filter(line => line.includes('check-api.cjs')).join('\n'));
  process.exitCode = 1;
});
