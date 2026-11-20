// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

/** Persisted only after the operator picks a flag. Does not rewrite ui.locale. */
export const UI_COUNTRY_STORAGE_KEY = 'steakos.ui.country'

/**
 * Flag-switch rows. `name` is English; the menu shows `countryNames.*`.
 * Switzerland is German (de_CH), not French or Italian.
 */
export const COUNTRIES = [
  { countryCode: 'DE', language: 'de', localeCode: 'de_DE', name: 'Germany' },
  { countryCode: 'AT', language: 'de', localeCode: 'de_AT', name: 'Austria' },
  { countryCode: 'CH', language: 'de', localeCode: 'de_CH', name: 'Switzerland' },
  { countryCode: 'US', language: 'en', localeCode: 'en_US', name: 'United States' },
  { countryCode: 'GB', language: 'en', localeCode: 'en_GB', name: 'United Kingdom' },
  { countryCode: 'CA', language: 'en', localeCode: 'en_CA', name: 'Canada' },
  { countryCode: 'AU', language: 'en', localeCode: 'en_AU', name: 'Australia' },
  { countryCode: 'NZ', language: 'en', localeCode: 'en_NZ', name: 'New Zealand' },
  { countryCode: 'IE', language: 'en', localeCode: 'en_IE', name: 'Ireland' },
  { countryCode: 'NG', language: 'en', localeCode: 'en_NG', name: 'Nigeria' },
  { countryCode: 'SG', language: 'en', localeCode: 'en_SG', name: 'Singapore' },
  { countryCode: 'ES', language: 'es', localeCode: 'es_ES', name: 'Spain' },
  { countryCode: 'MX', language: 'es', localeCode: 'es_MX', name: 'Mexico' },
  { countryCode: 'AR', language: 'es', localeCode: 'es_AR', name: 'Argentina' },
  { countryCode: 'CO', language: 'es', localeCode: 'es_CO', name: 'Colombia' },
  { countryCode: 'CL', language: 'es', localeCode: 'es_CL', name: 'Chile' },
  { countryCode: 'SV', language: 'es', localeCode: 'es_SV', name: 'El Salvador' },
  { countryCode: 'BR', language: 'pt', localeCode: 'pt_BR', name: 'Brazil' },
  { countryCode: 'PT', language: 'pt', localeCode: 'pt_PT', name: 'Portugal' },
  { countryCode: 'IN', language: 'hi', localeCode: 'hi_IN', name: 'India' },
  { countryCode: 'VN', language: 'vi', localeCode: 'vi_VN', name: 'Vietnam' },
  { countryCode: 'JP', language: 'ja', localeCode: 'ja_JP', name: 'Japan' },
]

export function countryByCode(countryCode) {
  if (!countryCode) return null
  return COUNTRIES.find((row) => row.countryCode === countryCode) || null
}

/** Match a full locale id (de_CH). Does not read or write storage. */
export function countryForLocaleCode(localeCode) {
  if (!localeCode) return null
  const code = String(localeCode).trim().replace('-', '_')
  if (!code) return null
  return COUNTRIES.find((row) => row.localeCode === code) || null
}

/** Valid stored country, or null when unset / unrecognized. Does not write. */
export function readStoredCountryCode() {
  try {
    const raw = localStorage.getItem(UI_COUNTRY_STORAGE_KEY)
    return countryByCode(raw) ? raw : null
  } catch {
    return null
  }
}

export function writeStoredCountryCode(countryCode) {
  try {
    if (countryByCode(countryCode)) {
      localStorage.setItem(UI_COUNTRY_STORAGE_KEY, countryCode)
    }
  } catch {
    /* ignore */
  }
}
