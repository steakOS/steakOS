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
      .aic()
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

  const send = async (raw) => {
    const line = (raw ?? text).trim()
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

  const clear = async () => {
    if (sending) return
    setSending(true)
    setErr('')
    setView((prev) => ({ ...(prev || {}), chat: [] }))
    try {
      const res = await agentsApi.aicClear()
      setView((prev) => ({ ...(prev || {}), chat: res.chat || [] }))
    } catch (e) {
      setErr(e.message || String(e))
    } finally {
      setSending(false)
    }
  }

  const lines = view?.chat || []
  const waiting = lines.length > 0 && lines[lines.length - 1].role === 'user'
  const last = [...lines].reverse().find((line) => line.role !== 'user')
  const lastText = last?.text || ''
  const askYes = /May I add it to the task list|Reply yes to open the task/i.test(lastText)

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
            height: 20,
            boxSizing: 'border-box',
            display: 'inline-flex',
            alignItems: 'center',
            padding: '0 8px',
            borderRadius: 999,
            background: 'var(--surface-2, #f3f4f6)',
          }}
        >
          {`busy:${busyN}/${activeN}`}
        </span>
        <button
          type="button"
          className="mono"
          onClick={clear}
          disabled={sending}
          style={{
            fontSize: 12,
            height: 20,
            boxSizing: 'border-box',
            display: 'inline-flex',
            alignItems: 'center',
            padding: '0 8px',
            borderRadius: 999,
            border: 'none',
            background: 'var(--surface-2, #f3f4f6)',
            cursor: sending ? 'default' : 'pointer',
          }}
        >
          {t('shell.aicClear', { defaultValue: 'Clear' })}
        </button>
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
      <div ref={scroller} style={{ flex: 1, overflowY: 'auto', padding: '0.75rem' }}>
        {lines.map((line, i) => {
          const mine = line.role === 'user'
          const when = line.at ? new Date(line.at).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : ''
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
                  borderRadius: mine ? '12px 12px 4px 12px' : '12px 12px 12px 4px',
                  background: mine ? '#d9fdd3' : '#fff',
                  border: mine ? 'none' : '1px solid var(--line, #e5e7eb)',
                  whiteSpace: 'pre-wrap',
                  overflowWrap: 'anywhere',
                  wordBreak: 'break-word',
                }}
              >
                {mine ? null : (
                  <div style={{ fontSize: 11, fontWeight: 600, marginBottom: 2 }}>
                    {t('shell.aicTitle', { defaultValue: 'Coordinator' })}
                  </div>
                )}
                {line.text}
                {when ? (
                  <div style={{ fontSize: 10, opacity: 0.65, textAlign: 'right', marginTop: 2 }}>{when}</div>
                ) : null}
              </div>
            </div>
          )
        })}
        {waiting ? (
          <div style={{ display: 'flex', justifyContent: 'flex-start', marginBottom: 8 }}>
            <div
              style={{
                maxWidth: '85%',
                padding: '0.4rem 0.65rem',
                borderRadius: '12px 12px 12px 4px',
                background: '#fff',
                border: '1px solid var(--line, #e5e7eb)',
                color: '#6b7280',
              }}
            >
              Waiting for Hermes.
            </div>
          </div>
        ) : null}
      </div>
      {askYes ? (
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', padding: '0 0.75rem 0.35rem' }}>
          <button type="button" className="btn btn-ghost" disabled={sending} onClick={() => send('yes')}>
            {t('shell.aicYes', { defaultValue: 'Yes' })}
          </button>
          <button type="button" className="btn btn-ghost" disabled={sending} onClick={() => send('no')}>
            {t('shell.aicNo', { defaultValue: 'No' })}
          </button>
        </div>
      ) : null}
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
          placeholder={t('shell.aicCompose', { defaultValue: 'Message' })}
          aria-label={t('shell.aicCompose', { defaultValue: 'Message the Coordinator' })}
          style={{ flex: 1, borderRadius: 18, padding: '0.45rem 0.75rem' }}
        />
        <button type="submit" className="btn btn-primary" disabled={sending}>
          {t('shell.aicSend', { defaultValue: 'Send' })}
        </button>
      </form>
      {err ? <p className="banner-warn" style={{ margin: '0 0.75rem 0.65rem' }}>{err}</p> : null}
    </div>
  )
}
