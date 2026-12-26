const assert = require('node:assert/strict');

const origin = process.env.PUBLIC_ORIGIN || 'http://localhost:4200';
const local = origin === 'http://localhost:4200';
if (!local) assert.match(origin, /^https:\/\/[a-z0-9.-]+(:\d+)?$/i);
const base = local ? 'http://localhost:9999' : origin + '/backend';
const issuer = local ? 'http://localhost:8080' : origin + '/auth';

async function login(page, name) {
  await page.goto(origin + '/');
  // L'accueil contient plusieurs boutons de connexion. Utiliser celui de l'en-tête.
  await page.locator('header .login-cta').click();
  await page.locator('#username').waitFor();
  const url = new URL(page.url());
  assert.equal(url.origin + url.pathname, issuer + '/realms/ebank/protocol/openid-connect/auth');
  assert.equal(url.searchParams.get('client_id'), 'ebank-web');
  assert.equal(url.searchParams.get('redirect_uri'), origin + '/credits');
  assert.equal(url.searchParams.get('code_challenge_method'), 'S256');
  assert(url.searchParams.get('code_challenge'));
  await page.getByText('Connexion à votre espace', {exact: true}).waitFor();
  await page.locator('#username').fill(name);
  await page.locator('#password').fill(process.env[name.toUpperCase() + '_PASSWORD']);
  const endpoint = name === 'nora' ? '/api/advisor/credits' : '/api/credits';
  const [response] = await Promise.all([
    page.waitForResponse(r => r.url().split('?')[0] === base + endpoint && r.request().method() === 'GET'),
    page.locator('#kc-login').click(),
  ]);
  assert.equal(response.status(), 200);
  const auth = response.request().headers().authorization;
  assert(auth?.startsWith('Bearer '));
  await page.waitForURL(origin + '/credits');
  await page.locator('h1').waitFor();
  console.log('Angular + Keycloak PKCE', name, response.status());
  return auth.substring(7);
}

async function logout(page) {
  await page.getByRole('button', {name: 'Déconnexion'}).click();
  await page.waitForURL(origin + '/');
  await page.locator('header .login-cta').waitFor();
}

module.exports = { base, issuer, login, logout };
