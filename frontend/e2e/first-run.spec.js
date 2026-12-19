// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
/**
 * First-run surfaces are public: the intro tour, then the setup wizard.
 * A finished lab may show the setup finale instead of the empty wizard.
 */
import { test, expect } from '@playwright/test'

test.describe('first run', () => {
  test('tour opens and setup is the next public page', async ({ page }) => {
    await page.goto('/tour/', { waitUntil: 'domcontentloaded' })
    await expect(page.locator('body')).toContainText(/Phase 1 of 2|Intro/i)

    await page.goto('/setup', { waitUntil: 'domcontentloaded' })
    await expect(page.locator('body')).toContainText(/setup|company|einricht/i)
  })
})
