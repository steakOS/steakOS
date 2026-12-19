// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors

/** Lab login for Playwright. Never fall back to a built-in password. */
export function e2eCredentials() {
  const username = process.env.STEAKOS_E2E_USER || 'admin'
  const password = process.env.STEAKOS_E2E_PASSWORD
  if (!password) {
    throw new Error(
      'STEAKOS_E2E_PASSWORD is not set. Refusing to run with a built-in password.',
    )
  }
  return { username, password }
}
