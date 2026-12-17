import { expect, test, type Browser, type Locator, type Page } from '@playwright/test';

/**
 * System tests of Section 5.2.3 (ST-01, ST-07, ST-03) against the real system started with
 * `docker compose up` and the demo data of the dev profile. The files run in alphabetical
 * order with one worker, so smoke.spec.ts has already published the call-up of the next match.
 * Every measured time is printed with console.log so it can be copied into the report.
 */
const PASSWORD = 'Sportivo2026';
const COACH = 'coach@sportivo.com';   // Spanish UI
const PARENT = 'parent@sportivo.com'; // English UI, mother of Lucas Martín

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

/** A second phone: its own browser context with the same device options as the project. */
async function newPhone(browser: Browser): Promise<Page> {
  const { baseURL, viewport, locale, userAgent, deviceScaleFactor, isMobile, hasTouch } = test.info().project.use;
  const context = await browser.newContext({ baseURL, viewport, locale, userAgent, deviceScaleFactor, isMobile, hasTouch });
  return context.newPage();
}

const lucasPanel = (page: Page) => page.getByTestId(/^answer-/).filter({ hasText: 'Lucas Martín' });
const format = (ms: number) => `${(ms / 1000).toFixed(2)} s (${Math.round(ms)} ms)`;

/** Players in a status group of the call-up builder, read from its legend "Duda (3)"; 0 if the group is hidden. */
async function groupSize(legends: Locator, label: string): Promise<number> {
  for (const text of await legends.allTextContents()) {
    const match = /^(.*)\((\d+)\)$/.exec(text.trim());
    if (match && match[1].trim() === label) return Number(match[2]);
  }
  return 0;
}

test('ST-01 a parent answers from a notification in at most 2 taps (NFR-U1)', async ({ page }) => {
  expect(page.viewportSize()?.width).toBe(360);
  await login(page, PARENT);

  // preparation, not counted: Lucas is "Doubtful", so the tap on "Available" really changes the answer
  await openNextMatch(page, /^List$/);
  const doubtful = lucasPanel(page).getByRole('button', { name: 'Doubtful', exact: true });
  await doubtful.click();
  await expect(doubtful).toHaveAttribute('aria-pressed', 'true');

  // the parent opens the list of alerts: the taps are counted from here
  await page.getByRole('link', { name: /Alerts/ }).click();
  await expect(page).toHaveURL(/\/notifications$/);
  let taps = 0;
  const tap = async (target: Locator) => {
    taps += 1;
    await target.tap();
  };

  // tap 1: the availability reminder of the next match opens the event
  await tap(page.getByRole('button', { name: /Reminder: answer your availability for .*AD Moratalaz/ }).first());
  await expect(page).toHaveURL(/\/events\/\d+$/);

  // tap 2: "Available"
  const available = lucasPanel(page).getByRole('button', { name: 'Available', exact: true });
  await tap(available);
  await expect(available).toHaveAttribute('aria-pressed', 'true');
  console.log(`ST-01: ${taps} taps from the list of alerts`);
  expect(taps).toBeLessThanOrEqual(2);

  // the answer is stored on the server, not only on the screen
  await page.reload();
  await expect(lucasPanel(page).getByRole('button', { name: 'Available', exact: true })).toHaveAttribute('aria-pressed', 'true');
});

test('ST-07 the coach sees the count change in less than 2 s (G3)', async ({ browser }) => {
  const coach = await newPhone(browser);
  const parent = await newPhone(browser);
  try {
    // the coach has the call-up builder of the next match open (live updates by Server-Sent Events,
    // polling every 1.5 s while the stream is not connected; ADR-07)
    await login(coach, COACH);
    await openNextMatch(coach, /^Lista$/);
    await coach.getByRole('link', { name: 'Convocatoria' }).click();
    await expect(coach).toHaveURL(/\/callup$/);
    const legends = coach.locator('fieldset.group > legend');
    await expect(legends.first()).toBeVisible();

    // the parent, on another phone, changes the answer of Lucas Martín to the other status
    await login(parent, PARENT);
    await openNextMatch(parent, /^List$/);
    const wasAvailable = await lucasPanel(parent).getByRole('button', { name: 'Available', exact: true })
      .getAttribute('aria-pressed') === 'true';
    const [answer, group] = wasAvailable ? ['Doubtful', 'Duda'] : ['Available', 'Disponible'];
    const before = await groupSize(legends, group);
    const expected = legends.filter({ hasText: new RegExp(`^\\s*${group}\\s*\\(${before + 1}\\)\\s*$`) });

    await coach.bringToFront();
    const start = performance.now();
    await lucasPanel(parent).getByRole('button', { name: answer, exact: true }).tap();
    await expected.waitFor({ state: 'visible', timeout: 10_000 });
    const elapsed = performance.now() - start;

    console.log(`ST-07: ${format(elapsed)} (${group}: ${before} -> ${before + 1})`);
    await expect(lucasPanel(parent).getByRole('button', { name: answer, exact: true })).toHaveAttribute('aria-pressed', 'true');
    expect(elapsed).toBeLessThan(2_000);
  } finally {
    await coach.context().close();
    await parent.context().close();
  }
});

test('ST-03 editing a match with a published call-up alerts the players in less than 5 s (G5)', async ({ browser }) => {
  const coach = await newPhone(browser);
  const parent = await newPhone(browser);
  try {
    // the parent sees the published call-up and then opens the list of alerts
    await login(parent, PARENT);
    await openNextMatch(parent, /^List$/);
    await expect(parent.getByRole('heading', { name: 'My call-up' })).toBeVisible();
    await parent.getByRole('link', { name: /Alerts/ }).click();
    await expect(parent).toHaveURL(/\/notifications$/);
    const items = parent.locator('.notification-list li');
    await expect(items.first()).toBeVisible();
    const changed = parent.getByRole('button', { name: /Event changed: .*AD Moratalaz/ });
    const before = await changed.count();

    // the coach moves the kick-off of the next match by 30 minutes
    await login(coach, COACH);
    await openNextMatch(coach, /^Lista$/);
    await coach.getByRole('link', { name: 'Editar' }).click();
    await expect(coach).toHaveURL(/\/edit$/);
    const startsAt = coach.getByLabel('Inicio', { exact: true });
    const current = await startsAt.inputValue(); // yyyy-MM-ddTHH:mm
    const minutes = current.endsWith(':30') ? ':00' : ':30';
    await startsAt.fill(current.replace(/:\d\d$/, minutes));

    const start = performance.now();
    await coach.getByRole('button', { name: 'Guardar' }).click();
    await expect(coach).toHaveURL(/\/events\/\d+$/);

    // the parent refreshes the list of alerts until the new one is there
    let elapsed = -1;
    while (performance.now() - start < 15_000) {
      await Promise.all([
        parent.waitForResponse((r) => r.url().endsWith('/api/notifications') && r.request().method() === 'GET'),
        parent.reload(),
      ]);
      await expect(items.first()).toBeVisible();
      if (await changed.count() > before) {
        elapsed = performance.now() - start;
        break;
      }
      await parent.waitForTimeout(200);
    }

    console.log(`ST-03: ${elapsed < 0 ? 'no alert after 15 s' : format(elapsed)}`);
    expect(elapsed).toBeGreaterThanOrEqual(0);
    expect(elapsed).toBeLessThan(5_000);
  } finally {
    await coach.context().close();
    await parent.context().close();
  }
});
