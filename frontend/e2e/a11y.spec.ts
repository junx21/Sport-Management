import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';

/**
 * NFR-U2: automatic WCAG 2.1 AA check (axe-core) of the main screens at 360 px.
 * A screen fails if axe finds a "serious" or "critical" violation; every violation is
 * printed with its rule and the affected elements so it can be traced to frontend/src.
 * This file runs before smoke.spec.ts and only reads data.
 */
const PASSWORD = 'Sportivo2026';
const COACH = 'coach@sportivo.com';   // Spanish UI
const PARENT = 'parent@sportivo.com'; // English UI

const WCAG_21_AA = ['wcag2a', 'wcag2aa', 'wcag21aa'];

async function login(page: Page, email: string) {
  await page.goto('/login');
  await page.getByLabel(/E-mail|Correo/).fill(email);
  await page.getByLabel(/^(Password|Contraseña)$/).fill(PASSWORD);
  await page.getByRole('button', { name: /^(Log in|Entrar)$/ }).click();
  await expect(page).toHaveURL(/\/calendar/);
}

async function openNextMatch(page: Page, list: RegExp) {
  await page.getByRole('button', { name: list }).click();
  await page.getByRole('link', { name: /AD Moratalaz/ }).first().click();
  await expect(page).toHaveURL(/\/events\/\d+$/);
}

async function expectNoSeriousViolations(page: Page, screen: string) {
  const results = await new AxeBuilder({ page }).withTags(WCAG_21_AA).analyze();
  console.log(`${screen}: ${results.violations.length} violations, ${results.passes.length} rules passed, `
    + `${results.incomplete.length} to review by hand ${JSON.stringify(results.incomplete.map((r) => r.id))}`);
  for (const v of results.violations) {
    const nodes = v.nodes.map((n) => `    ${n.target.join(' ')}`).join('\n');
    console.log(`${screen}: [${v.impact}] ${v.id} - ${v.help} (${v.helpUrl})\n${nodes}`);
  }
  const blocking = results.violations
    .filter((v) => v.impact === 'serious' || v.impact === 'critical')
    .map((v) => ({ rule: v.id, impact: v.impact, elements: v.nodes.map((n) => n.target.join(' ')) }));
  expect(blocking, `${screen}: serious or critical WCAG 2.1 AA violations`).toEqual([]);
}

test('NFR-U2 login screen', async ({ page }) => {
  await page.goto('/login');
  await expect(page.getByRole('button', { name: /^(Log in|Entrar)$/ })).toBeVisible();
  await expectNoSeriousViolations(page, 'login');
});

test('NFR-U2 calendar (list view)', async ({ page }) => {
  await login(page, PARENT);
  await page.getByRole('button', { name: /^List$/ }).click();
  await expect(page.getByRole('link', { name: /AD Moratalaz/ }).first()).toBeVisible();
  await expectNoSeriousViolations(page, 'calendar (list)');
});

test('NFR-U2 calendar (month view)', async ({ page }) => {
  await login(page, COACH);
  await page.getByRole('button', { name: /^Mes$/ }).click();
  await expect(page.getByRole('gridcell').first()).toBeVisible();
  await expectNoSeriousViolations(page, 'calendar (month)');
});

test('NFR-U2 detail of the next match', async ({ page }) => {
  await login(page, PARENT);
  await openNextMatch(page, /^List$/);
  await expect(page.getByTestId(/^answer-/).first()).toBeVisible();
  await expect(page.getByRole('heading', { name: 'My call-up' })).toBeVisible();
  await expectNoSeriousViolations(page, 'match detail');
});

test('NFR-U2 alerts', async ({ page }) => {
  await login(page, PARENT);
  await page.getByRole('link', { name: /Alerts/ }).click();
  await expect(page.locator('.notification-list li').first()).toBeVisible();
  await expectNoSeriousViolations(page, 'alerts');
});

test('NFR-U2 call-up builder (coach)', async ({ page }) => {
  await login(page, COACH);
  await openNextMatch(page, /^Lista$/);
  await page.getByRole('link', { name: 'Convocatoria' }).click();
  await expect(page.locator('fieldset.group > legend').first()).toBeVisible();
  await expectNoSeriousViolations(page, 'call-up builder');
});
