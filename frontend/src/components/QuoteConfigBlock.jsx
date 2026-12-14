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

import { useTranslation } from 'react-i18next'

/**
 * Optional quote configuration: note and bill of materials id.
 * Props: { form, onChange }. onChange receives a partial field patch.
 */
export default function QuoteConfigBlock({ form, onChange }) {
  const { t } = useTranslation('sales')
  const setField = (name, value) => onChange?.({ [name]: value })

  return (
    <fieldset>
      <legend>{t('quote.configuration', { defaultValue: 'Configuration' })}</legend>
      <label>
        {t('quote.configurationNote', { defaultValue: 'Note' })}
        <textarea
          name="configurationNote"
          rows={3}
          maxLength={4000}
          value={form?.configurationNote ?? ''}
          onChange={(e) => setField('configurationNote', e.target.value)}
        />
      </label>
      <label>
        {t('quote.bomId', { defaultValue: 'Bill of materials id' })}
        <input
          type="number"
          name="bomId"
          value={form?.bomId ?? ''}
          onChange={(e) => setField('bomId', e.target.value)}
        />
      </label>
    </fieldset>
  )
}
