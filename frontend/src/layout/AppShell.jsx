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

import { useEffect, useMemo, useState } from 'react'
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import {
  LayoutDashboard,
  ListTodo,
  BarChart3,
  LogOut,
  ChevronRight,
  ChevronDown,
  Info,
  Database,
  Settings,
  HelpCircle,
  Upload,
  Wrench,
  Building2,
  Users,
  ShieldCheck,
  KeyRound,
  Plug,
  AlertTriangle,
  Bot,
} from 'lucide-react'
import { domainGroups } from '../config/domainRegistry'
import { deskAllowed, PACKAGE_DESK } from '../config/deskCatalog'
import { setupApi, versionApi, meApi, agentsApi } from '../api/client'
import HelpDrawer from '../components/HelpDrawer'
import CommandPalette from '../components/CommandPalette'
import AicChatModal from '../components/AicChatModal'
import GlobalSearch from '../components/GlobalSearch'
import CountryFlagSwitch from '../components/CountryFlagSwitch'
import { useLocaleBootstrap } from '../hooks/useLocaleBootstrap'
import useNarrowViewport from '../hooks/useNarrowViewport'
import { postLogout } from '../i18n'
import { domainResourceLabel } from '../utils/domainLabels'
import { allowsSilverSurfaces } from '../utils/silverSurfaces'
import {
  systemLinks,
  helpNavLinks,
  featureLinksForPackage,
} from '../nav/featureLinks'

/**
 * ADR-044 — read HelpContext that DeskShell stamps on `.desk-shell-root`
 * via data-help-* so AppShell HelpDrawer can resolve without prop drilling.
 */
function readDeskShellHelpContext(pathname) {
  if (typeof document === 'undefined') return null
  const el = document.querySelector('.desk-shell-root[data-help-desk]')
  if (!el) return null
  const ctx = {
    path: pathname || el.getAttribute('data-help-path') || '/',
    desk: el.getAttribute('data-help-desk'),
  }
  const tab = el.getAttribute('data-help-tab')
  const resource = el.getAttribute('data-help-resource')
  const objectId = el.getAttribute('data-help-object-id')
  const status = el.getAttribute('data-help-status')
  const processCode = el.getAttribute('data-help-process')
  if (tab) ctx.tab = tab
  if (resource) ctx.resource = resource
  if (objectId) ctx.objectId = objectId
  if (status) ctx.status = status
  if (processCode) ctx.processCode = processCode
  return ctx
}

/** IRON → Iron for chrome labels */
function formatTierLabel(tier) {
  if (!tier) return ''
  const t = String(tier)
  const label = t.charAt(0).toUpperCase() + t.slice(1).toLowerCase()
  if (t.toUpperCase() === 'GOLD') return `${label} · Alpha`
  return label
}

function groupContainsPath(group, pathname) {
  if (!pathname) return false
  if (group.package === 'finance' && pathname.startsWith('/finance/')) {
    return true
  }
  if (group.package === 'sales' && (pathname === '/sales' || pathname.startsWith('/sales/'))) {
    return true
  }
  if (group.package === 'procurement' && (pathname === '/scm/buyers' || pathname.startsWith('/scm/buyers'))) {
    return true
  }
  if (
    group.package === 'production' &&
    (pathname === '/scm/shopfloor' || pathname.startsWith('/scm/shopfloor'))
  ) {
    return true
  }
  if (
    group.package === 'delivery' &&
    (pathname === '/delivery' || pathname.startsWith('/delivery/'))
  ) {
    return true
  }
  if (
    group.package === 'service' &&
    (pathname === '/aftersales' || pathname.startsWith('/aftersales/'))
  ) {
    return true
  }
  if (group.package === 'human' && (pathname === '/hr' || pathname.startsWith('/hr/'))) {
    return true
  }
  if (
    group.package === 'digital' &&
    (pathname === '/digital' || pathname.startsWith('/digital/'))
  ) {
    return true
  }
  if (
    group.package === 'capability' &&
    (pathname === '/capability' || pathname.startsWith('/capability/'))
  ) {
    return true
  }
  if (
    group.package === 'agents' &&
    (pathname === '/agents' || pathname.startsWith('/agents/'))
  ) {
    return true
  }
  if (
    group.package === 'strategy' &&
    (pathname === '/strategy' || pathname.startsWith('/strategy/'))
  ) {
    return true
  }
  if (
    group.package === 'development' &&
    (pathname === '/development' || pathname.startsWith('/development/'))
  ) {
    return true
  }
  if (
    group.package === 'asset' &&
    (pathname === '/assets' || pathname.startsWith('/assets/'))
  ) {
    return true
  }
  if (
    group.package === 'grrc' &&
    (pathname === '/grrc' || pathname.startsWith('/grrc/'))
  ) {
    return true
  }
  if (
    group.package === 'stakeholder' &&
    (pathname === '/stakeholder' || pathname.startsWith('/stakeholder/'))
  ) {
    return true
  }
  return group.resources.some(
    (r) => pathname === r.path || pathname.startsWith(`${r.path}/`),
  )
}

function isFinanceMasterDataPath(pathname) {
  return pathname?.startsWith('/domains/finance/')
}

function isStrategyMasterDataPath(pathname) {
  return pathname?.startsWith('/domains/strategy/')
}

function isDevelopmentMasterDataPath(pathname) {
  return pathname?.startsWith('/domains/development/')
}

function isAssetMasterDataPath(pathname) {
  return pathname?.startsWith('/domains/asset/')
}

function isSalesMasterDataPath(pathname) {
  return pathname?.startsWith('/domains/sales/')
}

function isScmMasterDataPath(pathname) {
  return (
    pathname?.startsWith('/domains/procurement/') ||
    pathname?.startsWith('/domains/production/') ||
    pathname?.startsWith('/domains/supplychain/')
  )
}

function isDeliveryMasterDataPath(pathname) {
  return pathname?.startsWith('/domains/delivery/')
}

function isAfterSalesMasterDataPath(pathname) {
  return pathname?.startsWith('/domains/service/')
}

function isHrMasterDataPath(pathname) {
  return pathname?.startsWith('/domains/human/')
}

function isDigitalMasterDataPath(pathname) {
  return pathname?.startsWith('/domains/digital/')
}

function isCapabilityMasterDataPath(pathname) {
  return pathname?.startsWith('/domains/capability/')
}

function isAgentsMasterDataPath(pathname) {
  return pathname?.startsWith('/domains/agents/')
}

function NavGroup({ group, open, onToggle, showAdvanced = false, enabledDesks = null }) {
  const location = useLocation()
  const { t } = useTranslation(['common', 'domain', 'sales'])
  let resources = (group.resources || []).map((r) => ({
    ...r,
    name: domainResourceLabel(
      (keys, opts) => t(keys, { ns: 'domain', ...opts }),
      group.package,
      r.name,
    ),
  }))
  if (group.package === 'capability' && Array.isArray(enabledDesks) && enabledDesks.length) {
    resources = resources.filter((r) => {
      const quality = /quality/i.test(`${r.path || ''} ${r.name || ''}`)
      return quality ? enabledDesks.includes('quality') : enabledDesks.includes('capability')
    })
  }

  let featureLinks = featureLinksForPackage(group.package, t, { showAdvanced })
  if ((group.package === 'sales' || group.package === 'finance' || group.package === 'delivery') && Array.isArray(enabledDesks) && enabledDesks.length) {
    featureLinks = featureLinks.filter((link) => deskAllowed(link.path, enabledDesks))
  }
  if (group.package === 'capability' && Array.isArray(enabledDesks) && enabledDesks.length) {
    featureLinks = featureLinks.filter((link) => {
      const quality = String(link.path || '').startsWith('/capability/quality')
      return quality ? enabledDesks.includes('quality') : enabledDesks.includes('capability')
    })
  }
  const nestMasterData =
    group.package === 'finance' ||
    group.package === 'sales' ||
    group.package === 'procurement' ||
    group.package === 'production' ||
    group.package === 'delivery' ||
    group.package === 'service' ||
    group.package === 'human' ||
    group.package === 'digital' ||
    group.package === 'capability' ||
    group.package === 'agents' ||
    group.package === 'strategy' ||
    group.package === 'development' ||
    group.package === 'asset'
  const isMasterDataPath =
    group.package === 'finance'
      ? isFinanceMasterDataPath
      : group.package === 'sales'
        ? isSalesMasterDataPath
        : group.package === 'procurement' || group.package === 'production'
          ? isScmMasterDataPath
          : group.package === 'delivery'
            ? isDeliveryMasterDataPath
            : group.package === 'service'
              ? isAfterSalesMasterDataPath
              : group.package === 'human'
                ? isHrMasterDataPath
                : group.package === 'digital'
                  ? isDigitalMasterDataPath
                  : group.package === 'capability'
                    ? isCapabilityMasterDataPath
                    : group.package === 'agents'
                      ? isAgentsMasterDataPath
                      : group.package === 'strategy'
                        ? isStrategyMasterDataPath
                        : group.package === 'development'
                          ? isDevelopmentMasterDataPath
                          : group.package === 'asset'
                            ? isAssetMasterDataPath
                            : () => false

  const [masterOpen, setMasterOpen] = useState(() =>
    nestMasterData && isMasterDataPath(location.pathname),
  )

  // Auto-expand Data Products when viewing nested domain CRUD routes
  useEffect(() => {
    if (nestMasterData && isMasterDataPath(location.pathname)) {
      setMasterOpen(true)
    }
  }, [location.pathname, nestMasterData])

  return (
    <div className={`nav-section ${open ? 'is-open' : 'is-collapsed'}`}>
      <button
        type="button"
        className="nav-group-toggle"
        onClick={onToggle}
        aria-expanded={open}
        aria-controls={`nav-group-${group.package}`}
      >
        <span className="nav-group-label">
          {t(`groups.${group.package}`, { ns: 'common', defaultValue: group.label })}
        </span>
        {open ? <ChevronDown size={16} /> : <ChevronRight size={16} />}
      </button>

      {open && (
        <div className="nav-group-items" id={`nav-group-${group.package}`}>
          {featureLinks.map((r) => {
            const Icon = r.icon
            return (
              <NavLink
                key={r.path}
                to={r.path}
                className={({ isActive }) => `nav-link feature ${isActive ? 'active' : ''}`}
              >
                {Icon ? <Icon size={14} /> : null}
                {r.name}
              </NavLink>
            )
          })}

          {nestMasterData ? (
            <div className={`nav-sub ${masterOpen ? 'is-open' : ''}`}>
              <button
                type="button"
                className="nav-sub-toggle"
                onClick={() => setMasterOpen((v) => !v)}
                aria-expanded={masterOpen}
                aria-controls={`nav-${group.package}-master-data`}
              >
                <span className="nav-sub-toggle-label">
                  <Database size={14} />
                  {t('nav.masterData', { ns: 'common' })}
                </span>
                {masterOpen ? <ChevronDown size={14} /> : <ChevronRight size={14} />}
              </button>
              {masterOpen && (
                <div className="nav-sub-items" id={`nav-${group.package}-master-data`}>
                  {resources.map((r) => {
                    const Icon = r.icon
                    return (
                      <NavLink
                        key={r.name}
                        to={r.path}
                        className={({ isActive }) =>
                          `nav-link nav-link-nested ${isActive ? 'active' : ''}`
                        }
                      >
                        {Icon ? <Icon size={14} /> : null}
                        {r.name}
                      </NavLink>
                    )
                  })}
                </div>
              )}
            </div>
          ) : (
            resources.map((r) => {
              const Icon = r.icon
              return (
                <NavLink
                  key={r.name}
                  to={r.path}
                  className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
                >
                  {Icon ? <Icon size={14} /> : null}
                  {r.name}
                </NavLink>
              )
            })
          )}
        </div>
      )}
    </div>
  )
}

export default function AppShell() {
  const location = useLocation()
  const navigate = useNavigate()
  const { t } = useTranslation('common')
  const { locale, changeLocale } = useLocaleBootstrap()
  const narrow = useNarrowViewport()
  const [navOpen, setNavOpen] = useState(false)
  /** Accordion: at most one primary nav group open (Task 7626). */
  const [openPackage, setOpenPackage] = useState(null)
  const [versionLabel, setVersionLabel] = useState(null)
  const [templateTier, setTemplateTier] = useState(null)
  const [enabledFamilies, setEnabledFamilies] = useState(null)
  const [enabledDesks, setEnabledDesks] = useState(null)
  const [systemOpen, setSystemOpen] = useState(() =>
    location.pathname.startsWith('/settings') ||
    location.pathname.startsWith('/system/integrations') ||
      location.pathname.startsWith('/security') ||
      location.pathname.startsWith('/users') ||
      location.pathname.startsWith('/roles') ||
      location.pathname.startsWith('/company') ||
      location.pathname.startsWith('/system'),
  )
  // Help is for every role (Admin, CEO, desk, read-only) — default open so it is not missed
  const [helpNavOpen, setHelpNavOpen] = useState(true)
  const [helpOpen, setHelpOpen] = useState(false)
  const [aicOpen, setAicOpen] = useState(false)
  const [aicBusy, setAicBusy] = useState(0)
  const [hermesAgentAi, setHermesAgentAi] = useState(null)
  useEffect(() => {
    let stop = false
    const tick = () => {
      agentsApi
        .aic()
        .then((view) => {
          if (stop) return
          setHermesAgentAi(!!view?.agentAi)
          setAicBusy(Array.isArray(view?.busy) ? view.busy.length : 0)
          if (!view?.agentAi) setAicOpen(false)
        })
        .catch(() => {
          if (!stop) setAicBusy(0)
        })
    }
    tick()
    const id = setInterval(tick, 5000)
    return () => {
      stop = true
      clearInterval(id)
    }
  }, [])
  const [helpTopic, setHelpTopic] = useState(null)
  // Snapshot DeskShell HelpContext when opening help (ADR-044); refresh on route change
  const deskHelpContext = useMemo(
    () => (helpOpen ? readDeskShellHelpContext(location.pathname) : null),
    [helpOpen, location.pathname, location.search],
  )
  const [cmdOpen, setCmdOpen] = useState(false)
  const [readOnly, setReadOnly] = useState(false)
  const [meUsername, setMeUsername] = useState(null)
  const [activeCompany, setActiveCompany] = useState(null)
  const [meCompanyCurrency, setMeCompanyCurrency] = useState(null)
  const [isAdmin, setIsAdmin] = useState(false)
  const [isCeo, setIsCeo] = useState(false)

  const elevated = isAdmin || isCeo
  const showAdvanced = allowsSilverSurfaces(templateTier)

  // D6: always start closed when entering narrow; leave closed when leaving narrow
  useEffect(() => {
    if (narrow) setNavOpen(false)
    else setNavOpen(false)
  }, [narrow])

  // D5: close drawer on route change (any navigation)
  useEffect(() => {
    setNavOpen(false)
  }, [location.pathname])

  // Deep-link Help: /path?help=<helpKey> opens the drawer on that topic
  useEffect(() => {
    const params = new URLSearchParams(location.search)
    const help = params.get('help')
    if (help) {
      setHelpTopic(help)
      setHelpOpen(true)
    }
  }, [location.pathname, location.search])

  // Lock body scroll while mobile drawer open
  useEffect(() => {
    if (!narrow || !navOpen) return undefined
    const prev = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => {
      document.body.style.overflow = prev
    }
  }, [narrow, navOpen])

  useEffect(() => {
    const onKey = (e) => {
      const mod = e.metaKey || e.ctrlKey
      if (mod && e.key.toLowerCase() === 'k') {
        e.preventDefault()
        setCmdOpen((v) => !v)
      }
      if (mod && e.key === '/') {
        e.preventDefault()
        setHelpTopic(null)
        setHelpOpen(true)
      }
      if (e.key === 'Escape') {
        setCmdOpen(false)
        setHelpOpen(false)
        setHelpTopic(null)
        setNavOpen(false)
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [])

  // Primary work/intelligence only — admin catalogs moved to System hub (OI-U10).
  // core/My work is a top-level link (not a dropdown); Task list lives under System.
  const primaryGroups = useMemo(
    () =>
      [...domainGroups]
        .filter(
          (g) =>
            g.primary !== false &&
            g.navRole !== 'admin' &&
            g.package !== 'core',
        )
        .sort((a, b) => a.order - b.order),
    [],
  )

  const [permissions, setPermissions] = useState(null)

  const visibleGroups = useMemo(() => {
    let groups = primaryGroups
    // Pack intersection (R5): prefer navFamilies from /api/me (Admin/CEO = full metal pack)
    const pack =
      (Array.isArray(permissions?.navFamilies) && permissions.navFamilies.length
        ? permissions.navFamilies
        : enabledFamilies) || null
    if (Array.isArray(enabledDesks) && enabledDesks.length) {
      groups = groups.filter((g) => {
        if (g.package === 'capability') {
          return enabledDesks.includes('capability') || enabledDesks.includes('quality')
        }
        const desk = PACKAGE_DESK[g.package] || g.family
        if (!desk) return true
        return enabledDesks.includes(desk)
      })
    } else if (pack && pack.length) {
      groups = groups.filter((g) => {
        if (!g.family) return true
        return pack.includes(g.family)
      })
    }
    // PDR-025: desk See from effective permissions when present
    if (permissions?.desks) {
      groups = groups.filter((g) => {
        const fam = g.family
        if (!fam) return true
        const cell = permissions.desks[fam]
        return cell?.see !== false
      })
    } else if (!elevated) {
      // Legacy fallback before permissions load
      groups = groups.filter((g) => g.package !== 'agents')
    }
    if (hermesAgentAi === false) {
      groups = groups.filter((g) => g.package !== 'agents')
    }
    return groups
  }, [primaryGroups, enabledFamilies, enabledDesks, permissions, elevated, hermesAgentAi])

  useEffect(() => {
    if (!enabledDesks || !enabledDesks.length) return
    if (deskAllowed(location.pathname, enabledDesks)) return
    const canEdit = isAdmin || isCeo
    navigate('/dashboard', {
      replace: true,
      state: {
        deskOff: true,
        settings: canEdit ? '/settings' : null,
      },
    })
  }, [location.pathname, enabledDesks, isAdmin, isCeo, navigate])

  useEffect(() => {
    if (hermesAgentAi !== false) return
    const path = location.pathname || ''
    if (path === '/agents' || path.startsWith('/agents/') || path.startsWith('/domains/agents/')) {
      navigate('/dashboard', { replace: true })
    }
  }, [hermesAgentAi, location.pathname, navigate])

  const sysLinks = useMemo(() => {
    const sys = permissions?.system
    if (sys) {
      const links = [
        { name: t('nav.settings'), path: '/settings', icon: Settings },
        {
          name: t('nav.integrations', { defaultValue: 'Integrations' }),
          path: '/system/integrations',
          icon: Plug,
        },
      ]
      if (sys.securitySelf !== false) {
        links.push({
          name: t('nav.security', { defaultValue: 'Security' }),
          path: '/security',
          icon: ShieldCheck,
        })
      }
      links.push({ name: t('nav.company'), path: '/company', icon: Building2 })
      {
        // Danger zone: matrix.configuration (Admin/CEO). Pre-v3 matrices omit the key → elevated.
        const hasConfigKey = Object.prototype.hasOwnProperty.call(sys, 'configuration')
        const showConfiguration = hasConfigKey ? !!sys.configuration : elevated
        if (showConfiguration) {
          links.push({
            name: t('nav.configuration', { defaultValue: 'Configuration' }),
            path: '/system/configuration',
            icon: AlertTriangle,
          })
        }
      }
      if (sys.users) {
        links.push(
          {
            name: t('nav.users', { defaultValue: 'Users' }),
            path: '/users',
            icon: Users,
          },
          {
            name: t('nav.roles', { defaultValue: 'Roles' }),
            path: '/roles',
            icon: KeyRound,
          },
        )
      }
      if (sys.import) {
        links.push({ name: t('nav.import'), path: '/system/import', icon: Upload })
      }
      if (sys.catalogs) {
        links.push({ name: t('nav.catalogs'), path: '/system/catalogs', icon: Wrench })
      }
      return links
    }
    return systemLinks(t, { isAdmin: elevated, isCeo: elevated && isCeo })
  }, [t, elevated, isCeo, permissions])
  const helpLinks = useMemo(() => helpNavLinks(t), [t])

  // Auto-expand the group that owns the current route (accordion: only that group)
  useEffect(() => {
    const match = visibleGroups.find((g) => groupContainsPath(g, location.pathname))
    const onSystem =
      location.pathname.startsWith('/settings') ||
      location.pathname.startsWith('/security') ||
      location.pathname.startsWith('/users') ||
      location.pathname.startsWith('/roles') ||
      location.pathname.startsWith('/company') ||
      location.pathname.startsWith('/system')
    if (match) {
      setOpenPackage(match.package)
      setSystemOpen(false)
    } else if (onSystem) {
      setOpenPackage(null)
      setSystemOpen(true)
    }
    if (location.pathname === '/help' || location.pathname.startsWith('/help/')) {
      setHelpNavOpen(true)
    }
  }, [location.pathname, visibleGroups])

  useEffect(() => {
    let cancelled = false
    versionApi
      .get()
      .then((v) => {
        if (!cancelled) setVersionLabel(v.V || v.displayLabel)
      })
      .catch(() => {
        /* non-fatal for shell */
      })
    setupApi
      .status()
      .then((s) => {
        if (!cancelled) {
          setTemplateTier(s.templateTier)
          // Prefer /api/me nav pack (Admin/CEO = full metal); do not clobber if already set
          setEnabledFamilies((prev) =>
            Array.isArray(prev) && prev.length ? prev : s.enabledFamilies || null,
          )
          if (Array.isArray(s.enabledDesks) && s.enabledDesks.length) {
            setEnabledDesks((prev) => (Array.isArray(prev) && prev.length ? prev : s.enabledDesks))
          }
        }
      })
      .catch(() => {})
    return () => {
      cancelled = true
    }
  }, [])

  // Refresh identity on route changes (e.g. after /totp → dashboard) so Admin/CEO nav unlocks
  useEffect(() => {
    let cancelled = false
    const applyMe = (me) => {
      if (!me || typeof me !== 'object') return
      const auths = Array.isArray(me.authorities) ? me.authorities : []
      const admin = !!(me.isAdmin || auths.includes('ROLE_ADMIN'))
      const ceo = !!(me.isCeo || auths.includes('ROLE_CEO'))
      setReadOnly(!!(me.readOnly || auths.includes('ROLE_READ_ONLY')))
      setMeUsername(me.username || null)
      setIsAdmin(admin)
      setIsCeo(ceo)
      if (me.permissions) setPermissions(me.permissions)
      if (me.templateTier) setTemplateTier(me.templateTier)
      if (Array.isArray(me.enabledFamilies) && me.enabledFamilies.length) {
        setEnabledFamilies(me.enabledFamilies)
      }
      if (Array.isArray(me.enabledDesks) && me.enabledDesks.length) {
        setEnabledDesks(me.enabledDesks)
      }
      if (me.activeCompany) setActiveCompany(me.activeCompany)
      else setActiveCompany(null)
      setMeCompanyCurrency(
        me.companyCurrency || me.activeCompany?.companyCurrency || null,
      )
      if (me.totpRequired && !window.location.pathname.startsWith('/totp')) {
        window.location.href = '/totp'
      }
    }
    meApi
      .get()
      .then((me) => {
        if (!cancelled) applyMe(me)
      })
      .catch(() => {})
    return () => {
      cancelled = true
    }
  }, [location.pathname])

  const toggle = (pkg) => {
    setOpenPackage((prev) => {
      const next = prev === pkg ? null : pkg
      if (next != null) setSystemOpen(false)
      return next
    })
  }

  const toggleSystem = () => {
    setSystemOpen((wasOpen) => {
      const next = !wasOpen
      if (next) setOpenPackage(null)
      return next
    })
  }

  const shellClass = [
    'app-shell',
    narrow ? 'is-narrow' : 'is-wide',
    narrow && navOpen ? 'nav-open' : '',
  ]
    .filter(Boolean)
    .join(' ')

  return (
    <div className={shellClass}>
      {narrow && navOpen && (
        <button
          type="button"
          className="nav-backdrop"
          aria-label={t('nav.closeMenu', { defaultValue: 'Close menu' })}
          onClick={() => setNavOpen(false)}
        />
      )}

      <aside className="sidebar" id="app-nav" aria-hidden={narrow && !navOpen ? true : undefined}>
        <NavLink to="/dashboard" className="sidebar-brand" onClick={() => setNavOpen(false)}>
          <img
            src="/logo_nav.png"
            alt=""
            width={28}
            height={28}
            className="sidebar-brand-steak"
            aria-hidden="true"
          />
          <span className="sidebar-brand-text">steakOS</span>
        </NavLink>

        <div className="sidebar-scroll">
          <div className="nav-section">
            <NavLink
              to="/dashboard"
              className={({ isActive }) => `nav-link top ${isActive ? 'active' : ''}`}
            >
              <LayoutDashboard size={16} /> {t('nav.dashboard')}
            </NavLink>
            <NavLink
              to="/work"
              className={({ isActive }) => `nav-link top ${isActive ? 'active' : ''}`}
              end
            >
              <ListTodo size={16} /> {t('pages.work.nav', { defaultValue: 'My work' })}
            </NavLink>
            {showAdvanced && (!enabledDesks || enabledDesks.includes('analytics')) && (
              <NavLink
                to="/analytics"
                className={({ isActive }) => `nav-link top ${isActive ? 'active' : ''}`}
              >
                <BarChart3 size={16} /> {t('nav.analytics', { defaultValue: 'Analytics' })}
              </NavLink>
            )}
          </div>

          {visibleGroups.map((group) => (
            <NavGroup
              key={group.package}
              group={group}
              open={openPackage === group.package}
              onToggle={() => toggle(group.package)}
              showAdvanced={showAdvanced}
              enabledDesks={enabledDesks}
            />
          ))}

          <div className={`nav-section ${systemOpen ? 'is-open' : 'is-collapsed'}`}>
            <button
              type="button"
              className="nav-group-toggle"
              onClick={toggleSystem}
              aria-expanded={systemOpen}
            >
              <span className="nav-group-label">{t('nav.system')}</span>
              {systemOpen ? <ChevronDown size={16} /> : <ChevronRight size={16} />}
            </button>
            {systemOpen && (
              <div className="nav-group-items">
                {sysLinks.map((r) => {
                  const Icon = r.icon
                  return (
                    <NavLink
                      key={r.path}
                      to={r.path}
                      className={({ isActive }) =>
                        `nav-link feature ${isActive ? 'active' : ''}`
                      }
                    >
                      {Icon ? <Icon size={14} /> : null}
                      {r.name}
                    </NavLink>
                  )
                })}
              </div>
            )}
          </div>
        </div>

        {/* Pinned footer: Help visible to all roles (Admin, CEO, desk, read-only) */}
        <div className="sidebar-footer">
          <div className={`nav-section nav-section-help ${helpNavOpen ? 'is-open' : 'is-collapsed'}`}>
            <button
              type="button"
              className="nav-group-toggle"
              onClick={() => setHelpNavOpen((v) => !v)}
              aria-expanded={helpNavOpen}
            >
              <span className="nav-group-label">
                {t('nav.helpGroup', { defaultValue: 'Help' })}
              </span>
              {helpNavOpen ? <ChevronDown size={16} /> : <ChevronRight size={16} />}
            </button>
            {helpNavOpen && (
              <div className="nav-group-items">
                {helpLinks.map((r) => {
                  const Icon = r.icon
                  if (r.external) {
                    return (
                      <a key={r.path} href={r.path} className="nav-link feature">
                        {Icon ? <Icon size={14} /> : null}
                        {r.name}
                      </a>
                    )
                  }
                  return (
                    <NavLink
                      key={r.path}
                      to={r.path}
                      end={r.path === '/help'}
                      className={({ isActive }) =>
                        `nav-link feature ${isActive ? 'active' : ''}`
                      }
                    >
                      {Icon ? <Icon size={14} /> : null}
                      {r.name}
                    </NavLink>
                  )
                })}
              </div>
            )}
          </div>

          <div
            className="sidebar-version"
            title={t('shell.versionTitle', {
              defaultValue: 'Product version + template tier (VERSIONS.md / setup)',
            })}
          >
            <div className="sidebar-version-body">
              <div className="sidebar-version-line">{versionLabel || 'steakOS'}</div>
              {templateTier && (
                <div className="sidebar-tier-line">
                  {t('shell.templatePrefix', {
                    defaultValue: 'Template · {{tier}}',
                    tier: formatTierLabel(templateTier),
                  })}
                </div>
              )}
            </div>
            <NavLink
              to="/about"
              className={({ isActive }) =>
                `sidebar-about-icon${isActive ? ' is-active' : ''}`
              }
              title={t('nav.about')}
              aria-label={t('nav.about')}
            >
              <Info size={16} />
            </NavLink>
          </div>
        </div>
      </aside>

      <div className="main-col">
        <header className="topbar">
          <div className="topbar-leading">
            {narrow && (
              <button
                type="button"
                className={`nav-steak-toggle${navOpen ? ' is-open' : ''}`}
                aria-expanded={navOpen}
                aria-controls="app-nav"
                title={
                  navOpen
                    ? t('nav.closeMenu', { defaultValue: 'Close menu' })
                    : t('nav.openMenu', { defaultValue: 'Open menu' })
                }
                aria-label={
                  navOpen
                    ? t('nav.closeMenu', { defaultValue: 'Close menu' })
                    : t('nav.openMenu', { defaultValue: 'Open menu' })
                }
                onClick={() => setNavOpen((v) => !v)}
              >
                <img
                  src="/logo_nav.png"
                  alt=""
                  width={28}
                  height={28}
                  className="topbar-brand-mark"
                  aria-hidden="true"
                />
              </button>
            )}
            <div className="topbar-meta">
              <span className="topbar-meta-full">
                steakOS
                {templateTier ? ` · ${formatTierLabel(templateTier)}` : ''}
                {locale ? ` · ${locale}` : ''}
                {versionLabel ? ` · ${versionLabel}` : ''}
              </span>
              <span className="topbar-meta-compact">
                {templateTier ? formatTierLabel(templateTier) : 'steakOS'}
                {locale ? ` · ${locale}` : ''}
              </span>
            </div>
          </div>
          {hermesAgentAi ? (
            <button
              type="button"
              className="btn btn-ghost"
              title={t('shell.aicTitle', { defaultValue: 'Chat' })}
              aria-label={t('shell.aicTitle', { defaultValue: 'Chat' })}
              onClick={() => setAicOpen((open) => !open)}
              style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}
            >
              <Bot size={16} aria-hidden="true" />
              {aicBusy > 0 ? <span className="mono">{aicBusy}</span> : null}
            </button>
          ) : null}
          <GlobalSearch narrow={narrow} />
          <div className="topbar-actions">
            <button
              type="button"
              className="btn btn-ghost"
              title="Ctrl+K"
              onClick={() => setCmdOpen(true)}
            >
              ⌘K
            </button>
            <CountryFlagSwitch localeCode={locale} onLocaleChange={changeLocale} />
            {(activeCompany?.companyCurrency || meCompanyCurrency) && (
              <span
                className="mono"
                title={t('shell.companyCurrencyHint', {
                  defaultValue:
                    'Company currency. A country flag changes the language only, not this currency. To use another currency, open Settings and change Currencies we use. Posted amounts stay in the currency they were written in.',
                })}
                style={{
                  fontSize: 13,
                  fontWeight: 600,
                  padding: '4px 8px',
                  borderRadius: 6,
                  background: 'var(--surface-2, #f3f4f6)',
                  letterSpacing: '0.02em',
                }}
              >
                {activeCompany?.companyCurrency || meCompanyCurrency}
              </span>
            )}
            <button
              type="button"
              className="btn btn-ghost"
              title={t('shell.help', { defaultValue: 'Help' })}
              onClick={() => {
                setHelpTopic(null)
                setHelpOpen(true)
              }}
            >
              <HelpCircle size={16} />
            </button>
            <button
              type="button"
              className="btn btn-ghost"
              title={t('shell.signOut', { defaultValue: 'Sign out' })}
              onClick={() => {
                postLogout()
              }}
            >
              <LogOut size={16} /> <span className="topbar-logout-label">{t('nav.logout')}</span>
            </button>
          </div>
        </header>
        <main className="content">
          {/* Path crumbs removed — nav already shows desk/tab location. */}
          {activeCompany?.demo || activeCompany?.kind === 'DEMO' ? (
            <div
              className="banner-info"
              role="status"
              style={{ marginBottom: '0.75rem' }}
            >
              Demo company: <strong>{activeCompany.name}</strong> — showcase data; live company is
              separate.
              {isAdmin ? (
                <>
                  {' '}
                  Admin: <Link to="/settings">reset this demo</Link> under Settings.
                </>
              ) : null}
            </div>
          ) : null}
          {readOnly && (
            <div
              className="banner-info"
              role="status"
              style={{ marginBottom: '0.75rem' }}
            >
              {t('auth.readOnlyBanner', {
                user: meUsername || 'demo',
                defaultValue:
                  'Read-only session ({{user}}): all features are visible; create, edit, delete, and admin actions are blocked.',
              })}
            </div>
          )}
          {location.state?.deskOff && (
            <div className="banner-info" role="status" style={{ marginBottom: '0.75rem' }}>
              {t('shell.deskOff', {
                defaultValue: 'That desk is turned off for this company.',
              })}
              {location.state.settings ? (
                <>
                  {' '}
                  <Link to={location.state.settings}>
                    {t('shell.deskOffSettings', { defaultValue: 'Turn it on in Settings.' })}
                  </Link>
                </>
              ) : null}
            </div>
          )}
          <Outlet />
        </main>
      </div>
      <AicChatModal open={aicOpen} onMinimize={() => setAicOpen(false)} />
      <HelpDrawer
        open={helpOpen}
        initialTopic={helpTopic}
        helpContext={deskHelpContext}
        onClose={() => {
          setHelpOpen(false)
          setHelpTopic(null)
          // Drop ?help= from URL without remounting the page
          if (location.search.includes('help=')) {
            const params = new URLSearchParams(location.search)
            params.delete('help')
            const qs = params.toString()
            navigate({ pathname: location.pathname, search: qs ? `?${qs}` : '' }, { replace: true })
          }
        }}
      />
      <CommandPalette
        open={cmdOpen}
        onClose={() => setCmdOpen(false)}
        showAdvanced={showAdvanced}
        elevated={elevated}
        enabledDesks={enabledDesks}
      />
    </div>
  )
}

