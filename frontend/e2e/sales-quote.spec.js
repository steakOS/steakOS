// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
/**
 * One sales document surface: the quotes list on the sales desk.
 */
import { test, expect } from '@playwright/test'
import { e2eCredentials } from './env.js'

test.describe('sales quote', () => {
  test('quotes list is the sales document surface', async ({ page }) => {
    const { username, password } = e2eCredentials()
    await page.goto('/login/auth', { waitUntil: 'domcontentloaded' })
    await page.locator('#username, input[name="username"]').first().fill(username)
    await page.locator('#password, input[name="password"]').first().fill(password)
    await page.locator('#submit, button[type="submit"]').first().click()
    await page.waitForURL(/\/(dashboard|work|sales|app)/, { timeout: 45_000 })

    await page.goto('/sales?tab=quotes', { waitUntil: 'domcontentloaded' })
    const root = page.locator('.desk-shell-root')
    await expect(root).toBeVisible({ timeout: 30_000 })
    await expect(root).toHaveAttribute('data-help-desk', 'sales')
    await expect(root).toHaveAttribute('data-help-tab', 'quotes')
    await expect(root).toHaveAttribute('data-help-process', 'SALES_QUOTE_TO_ORDER')
    await expect(page.locator('.desk-shell-list')).toBeVisible()
  })
})
