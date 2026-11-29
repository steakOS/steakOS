// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Bot, Minus } from 'lucide-react'
import { agentsApi } from '../api/client'

/**
 * Chat with the Coordinator. Older lines scroll off the top. The headline pill is busy/active.
 */
export default function AicChatModal({ open, onMinimize }) {
  const { t } = useTranslation('common')
  const [view, setView] = useState(null)
  const [text, setText] = useState('')
  const [sending, setSending] = useState(false)
  const [err, setErr] = useState('')
  const scroller = useRef(null)

  useEffect(() => {
    if (!open) return undefined
    let stop = false
    const tick = () => {
      agentsApi
        .aic()
        .then((next) => {
          if (!stop) setView(next)
        })
        .catch((e) => {
          if (!stop) setErr(e.message || String(e))
        })
    }
    agentsApi
      .aicGreet()
      .then((next) => {
        if (!stop) setView(next)
      })
      .catch((e) => {
        if (!stop) setErr(e.message || String(e))
      })
    const id = setInterval(tick, 2000)
    return () => {
      stop = true
      clearInterval(id)
    }
  }, [open])

  useEffect(() => {
    const node = scroller.current
    if (!node) return
    node.scrollTop = node.scrollHeight
  }, [view?.chat, open])

  if (!open) return null

  const busyN = Array.isArray(view?.busy) ? view.busy.length : 0
  const activeN = busyN + (Array.isArray(view?.idle) ? view.idle.length : 0)

  const send = async () => {
    const line = text.trim()
    if (!line || sending) return
    setSending(true)
    setErr('')
    try {
      const res = await agentsApi.aicChat(line)
      setText('')
      setView((prev) => ({ ...(prev || {}), chat: res.chat || prev?.chat }))
    } catch (e) {
      setErr(e.message || String(e))
    } finally {
      setSending(false)
    }
  }

  return (
    <div
      role="dialog"
      aria-label={t('shell.aicTitle', { defaultValue: 'Coordinator' })}
      style={{
        position: 'fixed',
        top: 64,
        right: 16,
        width: 'min(420px, calc(100vw - 32px))',
        height: 'min(70vh, 640px)',
        zIndex: 40,
        display: 'flex',
        flexDirection: 'column',
        background: 'var(--surface, #fff)',
        border: '1px solid var(--line, #e5e7eb)',
        borderRadius: 12,
        boxShadow: '0 12px 40px rgba(0,0,0,0.12)',
      }}
    >
      <div style={{ display: 'flex', alignItems: 'center', gap: 8, padding: '0.65rem 0.75rem', borderBottom: '1px solid var(--line, #e5e7eb)' }}>
        <Bot size={18} aria-hidden="true" />
        <strong>{t('shell.aicTitle', { defaultValue: 'Coordinator' })}</strong>
        <span
          className="mono"
          style={{
            fontSize: 12,
            padding: '2px 8px',
            borderRadius: 999,
            background: 'var(--surface-2, #f3f4f6)',
          }}
        >
          {`busy:${busyN}/${activeN}`}
        </span>
        <span style={{ flex: 1 }} />
        <button
          type="button"
          className="btn btn-ghost"
          onClick={onMinimize}
          aria-label={t('shell.aicMinimize', { defaultValue: 'Minimize' })}
        >
          <Minus size={16} />
        </button>
      </div>
      {view?.hermesToken ? (
        <form
          onSubmit={(e) => {
            e.preventDefault()
            agentsApi.aicAckToken().then(() => setView((prev) => ({ ...(prev || {}), hermesToken: null })))
          }}
          style={{ display: 'flex', gap: 8, padding: '0.45rem 0.75rem', borderBottom: '1px solid var(--line, #e5e7eb)' }}
        >
          <input readOnly className="mono" value={view.hermesToken} aria-label="Hermes token" onFocus={(e) => e.target.select()} style={{ flex: 1 }} />
          <button type="submit" className="btn btn-ghost">
            {t('shell.aicHideToken', { defaultValue: 'Hide' })}
          </button>
        </form>
      ) : null}
      <div ref={scroller} style={{ flex: 1, overflowY: 'auto', padding: '0.75rem' }}>
        {(view?.chat || []).map((line, i) => {
          const mine = line.role === 'user'
          return (
            <div
              key={`${line.at}-${i}`}
              style={{
                display: 'flex',
                justifyContent: mine ? 'flex-end' : 'flex-start',
                marginBottom: 8,
              }}
            >
              <div
                style={{
                  maxWidth: '85%',
                  padding: '0.4rem 0.65rem',
                  borderRadius: 12,
                  background: mine ? 'var(--surface-2, #eef2ff)' : 'var(--surface-2, #f3f4f6)',
                  whiteSpace: 'pre-wrap',
                }}
              >
                {line.text}
              </div>
            </div>
          )
        })}
      </div>
      <form
        onSubmit={(e) => {
          e.preventDefault()
          send()
        }}
        style={{ display: 'flex', gap: 8, padding: '0.65rem 0.75rem', borderTop: '1px solid var(--line, #e5e7eb)' }}
      >
        <input
          value={text}
          onChange={(e) => setText(e.target.value)}
          aria-label={t('shell.aicCompose', { defaultValue: 'Message the Coordinator' })}
          style={{ flex: 1 }}
        />
        <button type="submit" className="btn btn-primary" disabled={sending}>
          {t('shell.aicSend', { defaultValue: 'Send' })}
        </button>
      </form>
      {err ? <p className="banner-warn" style={{ margin: '0 0.75rem 0.65rem' }}>{err}</p> : null}
    </div>
  )
}
