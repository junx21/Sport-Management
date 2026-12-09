import { expect, test, type Page } from '@playwright/test';

/** Demo users of db/seed/V1000__demo_data.sql. */
const PASSWORD = 'Sportivo2026';
const COACH = 'coach@sportivo.com';   // Spanish UI
const PARENT = 'parent@sportivo.com'; // English UI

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

test('UC-01 login and calendar', async ({ page }) => {
  await login(page, COACH);
  await expect(page.getByRole('heading', { name: 'Calendario' })).toBeVisible();
});

test('UC-08 a parent answers availability with one tap', async ({ page }) => {
  await login(page, PARENT);
  await openNextMatch(page, /^List$/);
  const panel = page.getByTestId(/^answer-/).first();
  await panel.getByRole('button', { name: 'Available', exact: true }).click();
  await expect(panel.getByRole('button', { name: 'Available', exact: true })).toHaveAttribute('aria-pressed', 'true');
});

test('UC-10 the coach publishes the call-up', async ({ page }) => {
  page.on('dialog', (dialog) => dialog.accept()); // confirms players without an answer
  await login(page, COACH);
  await openNextMatch(page, /^Lista$/);
  await page.getByRole('link', { name: 'Convocatoria' }).click();
  const boxes = page.getByRole('checkbox');
  await expect(boxes.first()).toBeVisible();
  for (let i = 0; i < 11; i++) {
    if (!(await boxes.nth(i).isChecked())) await boxes.nth(i).check();
  }
  await page.getByLabel('Lugar').fill('Puerta 2 del campo');
  const tomorrow = new Date(Date.now() + 86_400_000);
  const pad = (n: number) => String(n).padStart(2, '0');
  await page.getByLabel('Hora').fill(`${tomorrow.getFullYear()}-${pad(tomorrow.getMonth() + 1)}-${pad(tomorrow.getDate())}T09:00`);
  await page.getByRole('button', { name: /Publicar (convocatoria|cambios)/ }).click();
  await expect(page.getByText('Convocatoria publicada')).toBeVisible();
});

test('UC-12 the parent sees the published call-up (Figure 5.3)', async ({ page }) => {
  await login(page, PARENT);
  await openNextMatch(page, /^List$/);
  const card = page.locator('.card', { has: page.getByRole('heading', { name: 'My call-up' }) });
  await expect(card).toBeVisible();
  await expect(card.getByText('Lucas Martín')).toBeVisible();
  await expect(card.getByText(/^(Called up|Not called up|Starter|Substitute)/)).toBeVisible();
  await expect(card.getByText(/Meet at Puerta 2 del campo/)).toBeVisible();
});
