import { expect, test } from '@playwright/test';

test('protects customer routes and displays simulator guidance', async ({ page }) => {
  await page.goto('/unknown');
  await expect(page.getByRole('heading', { name: 'Page not found' })).toBeVisible();
  await page.goto('/transfer');
  await expect(page).toHaveURL(/\/login$/);
  await expect(page.getByRole('heading', { name: 'Sign in' })).toBeVisible();
  await expect(page.getByText('Educational banking simulator. No real bank affiliation or real-money transactions.')).toBeVisible();
});

test('opens a fictional account, checks balance, and signs out', async ({ page }, testInfo) => {
  const suffix = Date.now().toString(36) + Math.random().toString(36).slice(2, 7);
  await page.goto('/register');
  await page.getByLabel('First name').fill('Demo');
  await page.getByLabel('Last name').fill('Customer');
  await page.getByLabel('Username').fill('sample-' + suffix);
  await page.getByLabel('Fictional email').fill(suffix + '@example.invalid');
  await page.getByLabel('Fictional mobile number').fill('6' + String(Math.floor(Math.random() * 1e9)).padStart(9, '0'));
  await page.getByLabel('Password', { exact: true }).fill('FictionalPass123!');
  await page.getByLabel('Confirm password').fill('FictionalPass123!');
  await page.getByRole('button', { name: 'Open account' }).click();
  await expect(page).toHaveURL(/\/dashboard$/);
  if (process.env.PLAYWRIGHT_SCREENSHOT_DIR) {
    await expect(page.getByText('Recent Transactions')).toBeVisible();
    const filename = testInfo.project.name === 'desktop' ? 'alder-dashboard.png' : 'alder-dashboard-mobile.png';
    await page.screenshot({ path: process.env.PLAYWRIGHT_SCREENSHOT_DIR + '/' + filename, fullPage: true, scale: 'css' });
  }
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(page.viewportSize()?.width ?? 0);
  const toggle = page.getByRole('button', { name: 'Toggle navigation' });
  if (await toggle.isVisible()) await toggle.click();
  await page.getByRole('link', { name: 'My Accounts' }).click();
  await expect(page.getByRole('cell', { name: '₹0.00', exact: true })).toBeVisible();
  if (await toggle.isVisible()) await toggle.click();
  await page.getByRole('button', { name: 'Sign Out', exact: true }).first().click();
  await expect(page).toHaveURL(/\/login$/);
});
