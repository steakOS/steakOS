// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
/**
 * Sign-in with the lab user from the environment.
 *   STEAKOS_E2E_USER=admin STEAKOS_E2E_PASSWORD=… npm run test:e2e
 */
import { test, expect } from '@playwright/test'
import { e2eCredentials } from './env.js'

test.describe('login', () => {
  test('a known user reaches the app', async ({ page }) => {
    const { username, password } = e2eCredentials()
    await page.goto('/login/auth', { waitUntil: 'domcontentloaded' })
    await page.locator('#username, input[name="username"]').first().fill(username)
    await page.locator('#password, input[name="password"]').first().fill(password)
    await page.locator('#submit, button[type="submit"]').first().click()
    await page.waitForURL(/\/(dashboard|work|sales|app)/, { timeout: 45_000 })
    await expect(page.locator('body')).toBeVisible()
  })
})
