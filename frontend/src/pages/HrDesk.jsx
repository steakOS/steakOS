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

import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import {
  Users,
  RefreshCw,
  Plus,
  Check,
  UserPlus,
  Clock,
  Wallet,
  Target,
  FileText,
  Briefcase,
  UserCog,
  Eye,
  Pencil,
  GraduationCap,
  Gift,
  BarChart3,
} from 'lucide-react'
import { hrApi, meApi, domainsApi } from '../api/client'
import { isGoldMetal } from '../utils/silverSurfaces'
import { useGoldDomainRegister } from '../components/GoldDeskDomainRegister'
import DeskProcessSlot from '../components/desk/DeskProcessSlot'
import ContentRail from '../components/ContentRail'
import ContentChannelIcons from '../components/ContentChannelIcons'
import { hasMasterFormSpec } from '../forms/masterFormSpecs'
import useRecordView from '../hooks/useRecordView'
import PendingContentComposer, {
  attachPendingContent,
} from '../components/PendingContentComposer'
import { fetchContentMap } from '../utils/contentSummary'
import ResponsiveDataList from '../components/ResponsiveDataList'
import RowActionSlots from '../components/RowActionSlots'
import ListPager from '../components/ListPager'
import ListSortHeader from '../components/ListSortHeader'
import DeskNewFab from '../components/DeskNewFab'
import DeskShell from '../components/desk/DeskShell'
import ConfirmDialog from '../components/ConfirmDialog'
import useDeskSelection, { scrollSelectedIntoView } from '../hooks/useDeskSelection'
import useDeskMemory from '../hooks/useDeskMemory'
import useDeskKeyboard from '../hooks/useDeskKeyboard'
import useNarrowViewport from '../hooks/useNarrowViewport'

const TAB_DEFS = [
  { id: 'files', labelKey: 'hr.tabs.files', icon: Users },
  { id: 'candidates', labelKey: 'hr.tabs.candidates', icon: UserPlus },
  { id: 'time', labelKey: 'hr.tabs.time', icon: Clock },
  { id: 'payroll', labelKey: 'hr.tabs.payroll', icon: Wallet },
  { id: 'plans', labelKey: 'hr.tabs.plans', icon: Briefcase },
  { id: 'goals', labelKey: 'hr.tabs.goals', icon: Target },
  { id: 'policies', labelKey: 'hr.tabs.policies', icon: FileText },
  { id: 'parties', labelKey: 'hr.tabs.parties', icon: UserCog },
]

const HR_GOLD_TABS = new Set(['courses', 'training', 'benefits', 'workforce'])

/** Current calendar month as YYYY-MM (payroll period key). */
function currentPayrollPeriod() {
  const d = new Date()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  return `${d.getFullYear()}-${m}`
}

/**
 * HR desk — DeskShell master–detail (ADR-047 / Nielsen). HR0–HR8.
 */
const ROW_ACTION_CLASS = 'btn btn-ghost btn-danger'
const ACTION_TH = (t) => t('wb.action', { ns: 'common', defaultValue: 'Action' })

export default function HrDesk() {
  const { t } = useTranslation(['desks', 'common', 'content'])
  const loadAllRef = useRef(null)
  const resetGoldRef = useRef(() => {})
  const dirtyRef = useRef(false)
  const { viewModal, openView, openEdit } = useRecordView({
    modalEdit: true,
    canModalEdit: ({ pkg, resource }) => hasMasterFormSpec(pkg, resource),
    onSaved: () => {
      loadAllRef.current?.().catch(() => {})
    },
  })
  const renderRowActions = useCallback(
    (pkg, resource, record) => {
      if (!record?.id && record?.id !== 0) return null
      const canEdit = hasMasterFormSpec(pkg, resource)
      return (
        <RowActionSlots
          view={
            <button
              type="button"
              className={ROW_ACTION_CLASS}
              title={t('view.open', { ns: 'common' })}
              aria-label={t('view.open', { ns: 'common' })}
              onClick={(e) => {
                e.stopPropagation()
                openView(pkg, resource, record)
              }}
            >
              <Eye size={14} />
            </button>
          }
          edit={
            canEdit ? (
              <button
                type="button"
                className={ROW_ACTION_CLASS}
                title={t('actions.edit', { ns: 'common' })}
                aria-label={t('actions.edit', { ns: 'common' })}
                onClick={(e) => {
                  e.stopPropagation()
                  openEdit(pkg, resource, record)
                }}
              >
                <Pencil size={14} />
              </button>
            ) : null
          }
          delete={null}
        />
      )
    },
    [openEdit, openView, t],
  )
  const narrow = useNarrowViewport()
  const [gold, setGold] = useState(null)
  const tabs = useMemo(() => {
    const base = TAB_DEFS.map((d) => ({ id: d.id, label: t(d.labelKey), icon: d.icon }))
    if (gold !== true) return base
    return [
      ...base,
      { id: 'courses', label: t('hr.tabs.courses'), icon: GraduationCap },
      { id: 'training', label: t('hr.tabs.training'), icon: GraduationCap },
      { id: 'benefits', label: t('hr.tabs.benefits'), icon: Gift },
      { id: 'workforce', label: t('hr.tabs.workforce'), icon: BarChart3 },
    ]
  }, [t, gold])

  const [tab, setTab] = useState(() => {
    if (typeof window === 'undefined') return 'files'
    const urlTab = new URLSearchParams(window.location.search).get('tab')
    if (urlTab) return urlTab
    try {
      const raw = window.localStorage.getItem('steakos.desk.default.hr')
      const parsed = raw ? JSON.parse(raw) : null
      if (parsed?.tab) return String(parsed.tab)
    } catch {
      /* ignore */
    }
    return 'files'
  })
  const [selectedId, setSelectedId] = useState(() => {
    if (typeof window === 'undefined') return null
    const id = new URLSearchParams(window.location.search).get('id')
    return id || null
  })
  const [newExpanded, setNewExpanded] = useState(false)
  const [companyId, setCompanyId] = useState('default')
  const [discardOpen, setDiscardOpen] = useState(false)
  const [pendingNav, setPendingNav] = useState(null)

  const { loadMemory, saveMemory } = useDeskMemory({ deskKey: 'hr', companyId })

  useDeskSelection({
    deskKey: 'hr',
    defaultTab: 'files',
    tab,
    setTab,
    selectedId,
    setSelectedId,
  })

  useEffect(() => {
    saveMemory({ tab })
  }, [tab, saveMemory])

  useEffect(() => {
    if (companyId === 'default') return
    const mem = loadMemory()
    const urlTab = new URLSearchParams(window.location.search).get('tab')
    if (!urlTab && mem?.tab && mem.tab !== tab) {
      setTab(mem.tab)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [companyId])

  useEffect(() => {
    let cancelled = false
    meApi
      .get()
      .then((me) => {
        if (cancelled) return
        const cid = me?.activeCompanyId ?? me?.activeCompany?.id
        if (cid != null && cid !== '') setCompanyId(String(cid))
        setGold(isGoldMetal(me?.templateTier))
      })
      .catch(() => {})
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    if (params.get('new') === '1') {
      setNewExpanded(true)
      params.delete('new')
      const qs = params.toString()
      window.history.replaceState(
        null,
        '',
        `${window.location.pathname}${qs ? `?${qs}` : ''}`,
      )
    }
  }, [])

  const [files, setFiles] = useState([])
  const [partyCustomers, setPartyCustomers] = useState([])
  const [candidates, setCandidates] = useState([])
  const [timeEntries, setTimeEntries] = useState([])
  const [payrolls, setPayrolls] = useState([])
  const [plans, setPlans] = useState([])
  const [goals, setGoals] = useState([])
  const [policies, setPolicies] = useState([])
  const [parties, setParties] = useState([])
  /** Dropdown options (not paged) — max 100 until typeahead. */
  const [fileOptions, setFileOptions] = useState([])
  const [selectedCandidate, setSelectedCandidate] = useState(null)
  const [selectedPayroll, setSelectedPayroll] = useState(null)
  const [filesPage, setFilesPage] = useState({ max: 25, offset: 0, total: 0 })
  const [candPage, setCandPage] = useState({ max: 25, offset: 0, total: 0 })
  const [timePage, setTimePage] = useState({ max: 25, offset: 0, total: 0 })
  const [payPage, setPayPage] = useState({ max: 25, offset: 0, total: 0 })
  const [planPage, setPlanPage] = useState({ max: 25, offset: 0, total: 0 })
  const [goalPage, setGoalPage] = useState({ max: 25, offset: 0, total: 0 })
  const [policyPage, setPolicyPage] = useState({ max: 25, offset: 0, total: 0 })
  const [partyPage, setPartyPage] = useState({ max: 25, offset: 0, total: 0 })
  const [filesSort, setFilesSort] = useState('id')
  const [filesOrder, setFilesOrder] = useState('desc')
  const [candSort, setCandSort] = useState('id')
  const [candOrder, setCandOrder] = useState('desc')
  const [timeSort, setTimeSort] = useState('id')
  const [timeOrder, setTimeOrder] = useState('desc')
  const [paySort, setPaySort] = useState('id')
  const [payOrder, setPayOrder] = useState('desc')
  const [planSort, setPlanSort] = useState('id')
  const [planOrder, setPlanOrder] = useState('desc')
  const [goalSort, setGoalSort] = useState('id')
  const [goalOrder, setGoalOrder] = useState('desc')
  const [policySort, setPolicySort] = useState('name')
  const [policyOrder, setPolicyOrder] = useState('asc')
  const [partySort, setPartySort] = useState('id')
  const [partyOrder, setPartyOrder] = useState('desc')

  useEffect(() => {
    let cancelled = false
    domainsApi
      .list('sales', 'Customer', { max: 100 })
      .then((data) => {
        if (cancelled) return
        const items = Array.isArray(data?.items) ? data.items : []
        setPartyCustomers(items.filter((row) => row?.employeeRole === true))
      })
      .catch(() => {
        if (!cancelled) setPartyCustomers([])
      })
    return () => {
      cancelled = true
    }
  }, [])

  const FILE_SORT_MENU = useMemo(
    () => [
      { value: 'name', label: t('wb.name', { ns: 'common' }) },
      { value: 'username', label: 'User' },
      { value: 'employmentStatus', label: t('wb.status', { ns: 'common' }) },
      { value: 'employmentKind', label: t('wb.kind', { ns: 'common' }) },
      { value: 'id', label: 'Id' },
    ],
    [t],
  )
  const CAND_SORT_MENU = useMemo(
    () => [
      { value: 'name', label: t('wb.name', { ns: 'common' }) },
      { value: 'roleLabel', label: t('wb.role', { ns: 'common' }) },
      { value: 'stage', label: t('hr.stage') },
      { value: 'id', label: 'Id' },
    ],
    [t],
  )
  const TIME_SORT_MENU = useMemo(
    () => [
      { value: 'name', label: t('wb.name', { ns: 'common' }) },
      { value: 'hours', label: t('wb.hours', { ns: 'common' }) },
      { value: 'timeKind', label: t('wb.kind', { ns: 'common' }) },
      { value: 'id', label: 'Id' },
    ],
    [t],
  )
  const PAY_SORT_MENU = useMemo(
    () => [
      { value: 'period', label: t('wb.period', { ns: 'common' }) },
      { value: 'totalEur', label: 'EUR' },
      { value: 'payrollStatus', label: t('wb.status', { ns: 'common' }) },
      { value: 'id', label: 'Id' },
    ],
    [t],
  )
  const PLAN_SORT_MENU = useMemo(
    () => [
      { value: 'name', label: t('wb.name', { ns: 'common' }) },
      { value: 'plannedCount', label: t('hr.count') },
      { value: 'roleLabel', label: t('wb.role', { ns: 'common' }) },
      { value: 'id', label: 'Id' },
    ],
    [t],
  )
  const GOAL_SORT_MENU = useMemo(
    () => [
      { value: 'name', label: t('wb.name', { ns: 'common' }) },
      { value: 'progress', label: '%' },
      { value: 'goalStatus', label: t('wb.status', { ns: 'common' }) },
      { value: 'id', label: 'Id' },
    ],
    [t],
  )
  const POLICY_SORT_MENU = useMemo(
    () => [
      { value: 'name', label: t('wb.name', { ns: 'common' }) },
      { value: 'code', label: t('wb.code', { ns: 'common' }) },
      { value: 'policyKind', label: t('wb.kind', { ns: 'common' }) },
      { value: 'id', label: 'Id' },
    ],
    [t],
  )
  const PARTY_SORT_MENU = useMemo(
    () => [
      { value: 'name', label: t('wb.name', { ns: 'common' }) },
      { value: 'partyKind', label: t('wb.kind', { ns: 'common' }) },
      { value: 'username', label: 'User' },
      { value: 'id', label: 'Id' },
    ],
    [t],
  )

  const onFilesSortChange = useCallback(({ sort: s, order: o }) => {
    setFilesSort(s || 'id')
    setFilesOrder(o === 'asc' ? 'asc' : 'desc')
    setFilesPage((pg) => ({ ...pg, offset: 0 }))
  }, [])
  const onCandSortChange = useCallback(({ sort: s, order: o }) => {
    setCandSort(s || 'id')
    setCandOrder(o === 'asc' ? 'asc' : 'desc')
    setCandPage((pg) => ({ ...pg, offset: 0 }))
  }, [])
  const onTimeSortChange = useCallback(({ sort: s, order: o }) => {
    setTimeSort(s || 'id')
    setTimeOrder(o === 'asc' ? 'asc' : 'desc')
    setTimePage((pg) => ({ ...pg, offset: 0 }))
  }, [])
  const onPaySortChange = useCallback(({ sort: s, order: o }) => {
    setPaySort(s || 'id')
    setPayOrder(o === 'asc' ? 'asc' : 'desc')
    setPayPage((pg) => ({ ...pg, offset: 0 }))
  }, [])
  const onPlanSortChange = useCallback(({ sort: s, order: o }) => {
    setPlanSort(s || 'id')
    setPlanOrder(o === 'asc' ? 'asc' : 'desc')
    setPlanPage((pg) => ({ ...pg, offset: 0 }))
  }, [])
  const onGoalSortChange = useCallback(({ sort: s, order: o }) => {
    setGoalSort(s || 'id')
    setGoalOrder(o === 'asc' ? 'asc' : 'desc')
    setGoalPage((pg) => ({ ...pg, offset: 0 }))
  }, [])
  const onPolicySortChange = useCallback(({ sort: s, order: o }) => {
    setPolicySort(s || 'name')
    setPolicyOrder(o === 'asc' ? 'asc' : 'desc')
    setPolicyPage((pg) => ({ ...pg, offset: 0 }))
  }, [])
  const onPartySortChange = useCallback(({ sort: s, order: o }) => {
    setPartySort(s || 'id')
    setPartyOrder(o === 'asc' ? 'asc' : 'desc')
    setPartyPage((pg) => ({ ...pg, offset: 0 }))
  }, [])

  const [candContentMap, setCandContentMap] = useState({})
  const [fileContentMap, setFileContentMap] = useState({})
  const [pendingCandContent, setPendingCandContent] = useState([])
  const [pendingFileContent, setPendingFileContent] = useState([])
  const [error, setError] = useState(null)
  const [info, setInfo] = useState(null)
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(null)

  const [fileForm, setFileForm] = useState({
    name: '',
    email: '',
    username: '',
    employmentKind: 'EMPLOYEE',
  })
  const [candForm, setCandForm] = useState({
    name: '',
    description: '',
    email: '',
    roleLabel: '',
    source: '',
  })
  const [timeForm, setTimeForm] = useState({
    hrFileId: '',
    hours: '8',
    timeKind: 'WORK',
    name: '',
  })
  const [payForm, setPayForm] = useState(() => ({
    period: currentPayrollPeriod(),
    name: '',
  }))
  const [payLineForm, setPayLineForm] = useState({
    hrFileId: '',
    amountEur: '1000',
    amountSats: '',
  })
  const [planForm, setPlanForm] = useState({
    name: '',
    description: '',
    plannedCount: '1',
    roleLabel: '',
  })
  const [goalForm, setGoalForm] = useState({
    name: '',
    description: '',
    hrFileId: '',
    progress: '0',
  })
  const [policyForm, setPolicyForm] = useState({
    name: '',
    code: '',
    policyKind: 'OTHER',
    description: '',
  })
  const [partyForm, setPartyForm] = useState({
    name: '',
    partyKind: 'BUSINESS_PARTNER',
    username: '',
  })

  const loadAll = useCallback(async () => {
    const [f, fPick, c, t, p, pl, g, po, pa] = await Promise.all([
      hrApi.files.list({ max: filesPage.max, offset: filesPage.offset, sort: filesSort, order: filesOrder }),
      hrApi.files.list({ max: 100, offset: 0 }),
      hrApi.candidates.list({ max: candPage.max, offset: candPage.offset, sort: candSort, order: candOrder }),
      hrApi.time.list({ max: timePage.max, offset: timePage.offset, sort: timeSort, order: timeOrder }),
      hrApi.payrolls.list({ max: payPage.max, offset: payPage.offset, sort: paySort, order: payOrder }),
      hrApi.plans.list({ max: planPage.max, offset: planPage.offset, sort: planSort, order: planOrder }),
      hrApi.goals.list({ max: goalPage.max, offset: goalPage.offset, sort: goalSort, order: goalOrder }),
      hrApi.policies.list({ max: policyPage.max, offset: policyPage.offset, sort: policySort, order: policyOrder }),
      hrApi.parties.list({ max: partyPage.max, offset: partyPage.offset, sort: partySort, order: partyOrder }),
    ])
    const filesItems = f.items || []
    const candItems = c.items || []
    setFiles(filesItems)
    setFileOptions(fPick.items || [])
    setCandidates(candItems)
    setTimeEntries(t.items || [])
    setPayrolls(p.items || [])
    setPlans(pl.items || [])
    setGoals(g.items || [])
    setPolicies(po.items || [])
    setParties(pa.items || [])
    setFilesPage((pg) => ({
      ...pg,
      max: f.max ?? pg.max,
      offset: f.offset ?? pg.offset,
      total: f.total ?? filesItems.length,
    }))
    setCandPage((pg) => ({
      ...pg,
      max: c.max ?? pg.max,
      offset: c.offset ?? pg.offset,
      total: c.total ?? candItems.length,
    }))
    setTimePage((pg) => ({
      ...pg,
      max: t.max ?? pg.max,
      offset: t.offset ?? pg.offset,
      total: t.total ?? (t.items || []).length,
    }))
    setPayPage((pg) => ({
      ...pg,
      max: p.max ?? pg.max,
      offset: p.offset ?? pg.offset,
      total: p.total ?? (p.items || []).length,
    }))
    setPlanPage((pg) => ({
      ...pg,
      max: pl.max ?? pg.max,
      offset: pl.offset ?? pg.offset,
      total: pl.total ?? (pl.items || []).length,
    }))
    setGoalPage((pg) => ({
      ...pg,
      max: g.max ?? pg.max,
      offset: g.offset ?? pg.offset,
      total: g.total ?? (g.items || []).length,
    }))
    setPolicyPage((pg) => ({
      ...pg,
      max: po.max ?? pg.max,
      offset: po.offset ?? pg.offset,
      total: po.total ?? (po.items || []).length,
    }))
    setPartyPage((pg) => ({
      ...pg,
      max: pa.max ?? pg.max,
      offset: pa.offset ?? pg.offset,
      total: pa.total ?? (pa.items || []).length,
    }))
    const [fm, cm] = await Promise.all([
      fetchContentMap('human', 'HRFile', filesItems),
      fetchContentMap('human', 'Candidate', candItems),
    ])
    setFileContentMap(fm)
    setCandContentMap(cm)
  }, [
    filesPage.max,
    filesPage.offset,
    filesSort,
    filesOrder,
    candPage.max,
    candPage.offset,
    candSort,
    candOrder,
    timePage.max,
    timePage.offset,
    timeSort,
    timeOrder,
    payPage.max,
    payPage.offset,
    paySort,
    payOrder,
    planPage.max,
    planPage.offset,
    planSort,
    planOrder,
    goalPage.max,
    goalPage.offset,
    goalSort,
    goalOrder,
    policyPage.max,
    policyPage.offset,
    policySort,
    policyOrder,
    partyPage.max,
    partyPage.offset,
    partySort,
    partyOrder,
  ])
  loadAllRef.current = loadAll

  const selectCandidate = useCallback(async (id) => {
    if (!id) {
      setSelectedCandidate(null)
      return
    }
    setSelectedCandidate(await hrApi.candidates.get(id))
  }, [])

  const selectPayroll = useCallback(async (id) => {
    if (!id) {
      setSelectedPayroll(null)
      return
    }
    setSelectedPayroll(await hrApi.payrolls.get(id))
  }, [])

  useEffect(() => {
    let cancelled = false
    const run = async () => {
      try {
        if (tab === 'candidates') {
          if (selectedId) await selectCandidate(selectedId)
          else if (!cancelled) setSelectedCandidate(null)
          if (!cancelled) setSelectedPayroll(null)
        } else if (tab === 'payroll') {
          if (selectedId) await selectPayroll(selectedId)
          else if (!cancelled) setSelectedPayroll(null)
          if (!cancelled) setSelectedCandidate(null)
        } else if (!cancelled) {
          setSelectedCandidate(null)
          setSelectedPayroll(null)
        }
      } catch (e) {
        if (!cancelled) setError(e.message || String(e))
      }
    }
    run()
    return () => {
      cancelled = true
    }
  }, [tab, selectedId, selectCandidate, selectPayroll])

  useEffect(() => {
    if (!selectedId) return
    const rid = window.requestAnimationFrame(() => {
      scrollSelectedIntoView('.desk-shell-list')
    })
    return () => window.cancelAnimationFrame(rid)
  }, [selectedId, tab, selectedCandidate?.id, selectedPayroll?.id])

  const refresh = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      await loadAll()
      if (tab === 'candidates' && selectedId) await selectCandidate(selectedId)
      if (tab === 'payroll' && selectedId) await selectPayroll(selectedId)
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }, [loadAll, selectCandidate, selectPayroll, selectedId, tab])

  useEffect(() => {
    setLoading(true)
    loadAll()
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }, [loadAll])

  const statusClass = (s) => {
    if (['ACTIVE', 'HIRED', 'DONE', 'SUBMITTED', 'POSTED', 'READY'].includes(s)) {
      return 'badge badge-ok'
    }
    if (['EXITED', 'REJECTED', 'CANCELLED', 'CLOSED', 'WITHDRAWN'].includes(s)) {
      return 'badge badge-muted'
    }
    if (['SCREEN', 'OFFER', 'OPEN', 'ON_LEAVE'].includes(s)) return 'badge badge-warn'
    return 'badge badge-draft'
  }

  const onCreateFile = async (e) => {
    e.preventDefault()
    setBusy('file')
    setError(null)
    setInfo(null)
    try {
      const f = await hrApi.files.create({
        ...fileForm,
        username: fileForm.username || undefined,
      })
      if (pendingFileContent.length) {
        await attachPendingContent('human', 'HRFile', f.id, pendingFileContent)
        setPendingFileContent([])
      }
      setInfo(
        `HR file for ${f.name} · user ${f.username} (enabled: ${f.userEnabled ? 'yes' : 'no — deactivated'})`,
      )
      setFileForm({ name: '', email: '', username: '', employmentKind: 'EMPLOYEE' })
      setNewExpanded(false)
      await loadAll()
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(null)
    }
  }

  const onCreateCand = async (e) => {
    e.preventDefault()
    setBusy('cand')
    setError(null)
    setInfo(null)
    try {
      const c = await hrApi.candidates.create(candForm)
      if (pendingCandContent.length) {
        await attachPendingContent('human', 'Candidate', c.id, pendingCandContent)
        setPendingCandContent([])
      }
      setInfo(t('toast.namedStatus', { ns: 'common', what: t('labels.customer', { ns: 'common' }), name: c.name, status: c.stage }))
      setCandForm({ name: '', description: '', email: '', roleLabel: '', source: '' })
      setNewExpanded(false)
      await loadAll()
      setTab('candidates')
      setSelectedId(String(c.id))
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(null)
    }
  }

  const runCand = async (action, stage) => {
    if (!selectedCandidate?.id) return
    setBusy(action)
    setError(null)
    setInfo(null)
    try {
      if (action === 'advance') {
        const c = await hrApi.candidates.advance(selectedCandidate.id, stage)
        setSelectedCandidate(c)
        setInfo(t('toast.namedStatus', { ns: 'common', what: '', name: c.name, status: c.stage }))
      } else if (action === 'hire') {
        const r = await hrApi.candidates.hire(selectedCandidate.id)
        setSelectedCandidate(r.candidate)
        setInfo(
          `Hired → ${r.hrFile?.username || r.hrFile?.displayName || 'employee'}` +
            ` (enabled: ${r.hrFile?.userEnabled ? 'yes' : 'no'})`,
        )
      } else if (action === 'reject') {
        const c = await hrApi.candidates.reject(selectedCandidate.id)
        setSelectedCandidate(c)
        setInfo(t('toast.rejected', { ns: 'common', name: c.name }))
      }
      await loadAll()
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(null)
    }
  }

  const onCreateTime = async (e) => {
    e.preventDefault()
    setBusy('time')
    setError(null)
    setInfo(null)
    try {
      const entry = await hrApi.time.create(timeForm)
      setInfo(
        t('toast.timeLogged', {
          ns: 'common',
          hours: entry.hours,
          person: entry.hrFileName || '—',
        }),
      )
      setTimeForm({ hrFileId: '', hours: '8', timeKind: 'WORK', name: '' })
      setNewExpanded(false)
      await loadAll()
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(null)
    }
  }

  const onCreatePay = async (e) => {
    e.preventDefault()
    setBusy('pay')
    setError(null)
    setInfo(null)
    try {
      // Always send YYYY-MM — empty string must not become omitted/null on the server
      let period = (payForm.period || '').trim() || currentPayrollPeriod()
      if (period.length > 7) period = period.slice(0, 7)
      const p = await hrApi.payrolls.create({
        period,
        name: payForm.name?.trim() || undefined,
      })
      setInfo(t('toast.payrollOpened', { ns: 'common', period: p.period }))
      setPayForm({ period: currentPayrollPeriod(), name: '' })
      setNewExpanded(false)
      await loadAll()
      setTab('payroll')
      setSelectedId(String(p.id))
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(null)
    }
  }

  const onAddPayLine = async (e) => {
    e.preventDefault()
    if (!selectedPayroll?.id) return
    setBusy('payLine')
    setError(null)
    try {
      const existing = selectedPayroll._lines || []
      const lines = [
        ...existing,
        {
          hrFileId: payLineForm.hrFileId,
          amountEur: payLineForm.amountEur,
          amountSats: payLineForm.amountSats || undefined,
        },
      ]
      const r = await hrApi.payrolls.setLines(selectedPayroll.id, lines)
      setSelectedPayroll({ ...r.payroll, _lines: r.lines })
      setInfo(t('toast.linesSet', { ns: 'common', total: Number(r.payroll.totalEur).toFixed(2) }))
      await loadAll()
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(null)
    }
  }

  const runPay = async (action) => {
    if (!selectedPayroll?.id) return
    setBusy(action)
    setError(null)
    setInfo(null)
    try {
      if (action === 'ready') {
        const p = await hrApi.payrolls.ready(selectedPayroll.id)
        setSelectedPayroll(p)
        setInfo(t('toast.payrollReady', { ns: 'common', period: p.period }))
      } else if (action === 'submit') {
        const r = await hrApi.payrolls.submit(selectedPayroll.id)
        setSelectedPayroll({ ...r.payroll, _lines: r.lines })
        setInfo(
          `Submitted ${r.payroll.period} → Finance (${(r.lines || []).length} lines; recognize/pay on Finance desk)`,
        )
      } else if (action === 'close') {
        const p = await hrApi.payrolls.close(selectedPayroll.id)
        setSelectedPayroll(p)
        setInfo(t('toast.closed', { ns: 'common', number: p.period }))
      }
      await loadAll()
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(null)
    }
  }

  const onCreatePlan = async (e) => {
    e.preventDefault()
    setBusy('plan')
    setError(null)
    try {
      const p = await hrApi.plans.create(planForm)
      setInfo(t('toast.planCreated', { ns: 'common', name: p.name, count: p.plannedCount }))
      setPlanForm({ name: '', description: '', plannedCount: '1', roleLabel: '' })
      setNewExpanded(false)
      await loadAll()
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(null)
    }
  }

  const onCreateGoal = async (e) => {
    e.preventDefault()
    setBusy('goal')
    setError(null)
    try {
      const g = await hrApi.goals.create({
        ...goalForm,
        hrFileId: goalForm.hrFileId || undefined,
      })
      setInfo(t('toast.namedCreated', { ns: 'common', what: t('labels.goal', { ns: 'common' }), name: g.name }))
      setGoalForm({ name: '', description: '', hrFileId: '', progress: '0' })
      setNewExpanded(false)
      await loadAll()
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(null)
    }
  }

  const onCreatePolicy = async (e) => {
    e.preventDefault()
    setBusy('policy')
    setError(null)
    try {
      const p = await hrApi.policies.create(policyForm)
      setInfo(t('toast.namedCreated', { ns: 'common', what: t('labels.policy', { ns: 'common' }), name: p.name }))
      setPolicyForm({ name: '', code: '', policyKind: 'OTHER', description: '' })
      setNewExpanded(false)
      await loadAll()
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(null)
    }
  }

  const onCreateParty = async (e) => {
    e.preventDefault()
    setBusy('party')
    setError(null)
    try {
      const p = await hrApi.parties.create({
        ...partyForm,
        username: partyForm.username || undefined,
      })
      setInfo(
        `Party ${p.name} (${p.partyKind}) · user ${p.username} · no HRFile · enabled: ${p.userEnabled ? 'yes' : 'no'}`,
      )
      setPartyForm({ name: '', partyKind: 'BUSINESS_PARTNER', username: '' })
      setNewExpanded(false)
      await loadAll()
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(null)
    }
  }
  const resetCreateForms = useCallback(() => {
    setFileForm({ name: '', email: '', username: '', employmentKind: 'EMPLOYEE' })
    setCandForm({ name: '', description: '', email: '', roleLabel: '', source: '' })
    setTimeForm({ hrFileId: '', hours: '8', timeKind: 'WORK', name: '' })
    setPayForm({ period: currentPayrollPeriod(), name: '' })
    setPlanForm({ name: '', description: '', plannedCount: '1', roleLabel: '' })
    setGoalForm({ name: '', description: '', hrFileId: '', progress: '0' })
    setPolicyForm({ name: '', code: '', policyKind: 'OTHER', description: '' })
    setPartyForm({ name: '', partyKind: 'BUSINESS_PARTNER', username: '' })
    setPendingFileContent([])
    setPendingCandContent([])
    resetGoldRef.current()
  }, [])

  const createDirty = useMemo(() => {
    if (tab === 'files') {
      return Boolean(
        (fileForm.name || '').trim() ||
          (fileForm.email || '').trim() ||
          (fileForm.username || '').trim() ||
          fileForm.employmentKind !== 'EMPLOYEE' ||
          pendingFileContent.length,
      )
    }
    if (tab === 'candidates') {
      return Boolean(
        (candForm.name || '').trim() ||
          (candForm.description || '').trim() ||
          (candForm.email || '').trim() ||
          (candForm.roleLabel || '').trim() ||
          (candForm.source || '').trim() ||
          pendingCandContent.length,
      )
    }
    if (tab === 'time') {
      return Boolean(
        timeForm.hrFileId ||
          (timeForm.name || '').trim() ||
          timeForm.hours !== '8' ||
          timeForm.timeKind !== 'WORK',
      )
    }
    if (tab === 'payroll') {
      return Boolean((payForm.name || '').trim() || payForm.period !== currentPayrollPeriod())
    }
    if (tab === 'plans') {
      return Boolean(
        (planForm.name || '').trim() ||
          (planForm.description || '').trim() ||
          (planForm.roleLabel || '').trim() ||
          planForm.plannedCount !== '1',
      )
    }
    if (tab === 'goals') {
      return Boolean(
        (goalForm.name || '').trim() ||
          (goalForm.description || '').trim() ||
          goalForm.hrFileId ||
          goalForm.progress !== '0',
      )
    }
    if (tab === 'policies') {
      return Boolean(
        (policyForm.name || '').trim() ||
          (policyForm.code || '').trim() ||
          (policyForm.description || '').trim() ||
          policyForm.policyKind !== 'OTHER',
      )
    }
    if (tab === 'parties') {
      return Boolean(
        (partyForm.name || '').trim() ||
          (partyForm.username || '').trim() ||
          partyForm.partyKind !== 'BUSINESS_PARTNER',
      )
    }
    return false
  }, [
    tab,
    fileForm,
    candForm,
    timeForm,
    payForm,
    planForm,
    goalForm,
    policyForm,
    partyForm,
    pendingFileContent,
    pendingCandContent,
  ])

  const applyCollapseCreate = useCallback(() => {
    setNewExpanded(false)
    resetCreateForms()
  }, [resetCreateForms])

  const requestToggleNew = useCallback(() => {
    if (newExpanded && dirtyRef.current) {
      setPendingNav({ type: 'collapse' })
      setDiscardOpen(true)
      return
    }
    if (newExpanded) applyCollapseCreate()
    else setNewExpanded(true)
  }, [newExpanded, createDirty, applyCollapseCreate])

  const keyboardIds = useMemo(() => {
    if (tab === 'candidates') return candidates.map((c) => c.id)
    if (tab === 'payroll') return payrolls.map((p) => p.id)
    return []
  }, [tab, candidates, payrolls])

  useDeskKeyboard({
    enabled: !newExpanded && (tab === 'candidates' || tab === 'payroll'),
    itemIds: keyboardIds,
    selectedId,
    setSelectedId,
    onToggleNew: requestToggleNew,
  })

  const requestTabChange = useCallback(
    (nextTab) => {
      if (nextTab === tab) return
      if (newExpanded && dirtyRef.current) {
        setPendingNav({ type: 'tab', tab: nextTab })
        setDiscardOpen(true)
        return
      }
      setTab(nextTab)
      setSelectedId(null)
      setNewExpanded(false)
      resetCreateForms()
    },
    [tab, newExpanded, createDirty, resetCreateForms],
  )

  const confirmDiscard = useCallback(() => {
    const nav = pendingNav
    setDiscardOpen(false)
    setPendingNav(null)
    applyCollapseCreate()
    if (nav?.type === 'tab' && nav.tab) {
      setTab(nav.tab)
      setSelectedId(null)
    }
  }, [pendingNav, applyCollapseCreate])

  const cancelDiscard = useCallback(() => {
    setDiscardOpen(false)
    setPendingNav(null)
  }, [])

  const newLabel = useMemo(() => {
    if (tab === 'files') return t('hr.newFile')
    if (tab === 'candidates') return t('hr.newCandidate')
    if (tab === 'time') return t('hr.logTime', { defaultValue: 'Log time' })
    if (tab === 'payroll') return t('hr.openPayroll', { defaultValue: 'Open payroll' })
    if (tab === 'plans') return t('hr.createPlan')
    if (tab === 'goals') return t('hr.createGoal')
    if (tab === 'policies') return t('hr.createPolicy')
    if (tab === 'parties') return t('hr.provisionParty', { defaultValue: 'Provision party' })
    if (tab === 'courses') return t('hr.newCourse', { defaultValue: 'New course' })
    if (tab === 'training') return t('hr.newTraining', { defaultValue: 'New training record' })
    if (tab === 'benefits') return t('hr.newBenefit', { defaultValue: 'New benefit' })
    if (tab === 'workforce') return t('hr.newMeasure', { defaultValue: 'New measure' })
    return t('desk.new', { ns: 'common', defaultValue: 'New' })
  }, [tab, t])

  const hasSelection = useMemo(() => {
    if (tab === 'candidates') return Boolean(selectedCandidate?.id)
    if (tab === 'payroll') return Boolean(selectedPayroll?.id)
    return false
  }, [tab, selectedCandidate?.id, selectedPayroll?.id])

  const helpContext = useMemo(() => {
    const base = { desk: 'hr', tab, processCode: 'HR_CANDIDATE_HIRE' }
    if (tab === 'candidates' && selectedCandidate) {
      return {
        ...base,
        resource: 'Candidate',
        objectId: selectedCandidate.id,
        status: selectedCandidate.stage,
      }
    }
    if (tab === 'payroll' && selectedPayroll) {
      return {
        ...base,
        resource: 'Payroll',
        objectId: selectedPayroll.id,
        status: selectedPayroll.payrollStatus,
      }
    }
    return base
  }, [tab, selectedCandidate, selectedPayroll])

  const processStatus = tab === 'candidates' ? selectedCandidate?.stage : null

  const processSlot = (
    <DeskProcessSlot processCode="HR_CANDIDATE_HIRE" status={processStatus} />
  )

  const collapsedContentRail = (pkg, resource, id, onChanged) => (
    <details className="content-rail-collapse" style={{ marginTop: '1.25rem' }}>
      <summary className="btn btn-ghost" style={{ cursor: 'pointer', listStyle: 'inside' }}>
        {t('desk.attachmentsNotes', { ns: 'common', defaultValue: 'Attachments & notes' })}
      </summary>
      <ContentRail package={pkg} resource={resource} id={id} onChanged={onChanged} />
    </details>
  )

  const fileCreatePanel = (
    <form className="form-grid" onSubmit={onCreateFile}>
      <p className="muted" style={{ fontSize: '0.85rem', marginTop: 0 }}>
        Creates/links a User (deactivated if new). Names encrypted at rest.
      </p>
      <label>
        Name *
        <input
          required
          value={fileForm.name}
          onChange={(e) => setFileForm((f) => ({ ...f, name: e.target.value }))}
        />
      </label>
      <div className="form-row-2">
        <label>
          Email
          <input
            value={fileForm.email}
            onChange={(e) => setFileForm((f) => ({ ...f, email: e.target.value }))}
          />
        </label>
        <label>
          Username (optional)
          <input
            value={fileForm.username}
            onChange={(e) => setFileForm((f) => ({ ...f, username: e.target.value }))}
            placeholder={t('wb.autoIfEmpty', { ns: 'common' })}
          />
        </label>
      </div>
      <label>
        Kind
        <select
          value={fileForm.employmentKind}
          onChange={(e) => setFileForm((f) => ({ ...f, employmentKind: e.target.value }))}
        >
          {['EMPLOYEE', 'CONTRACTOR', 'TEMP_WITH_FILE', 'FOUNDER', 'OTHER'].map((k) => (
            <option key={k} value={k}>
              {k}
            </option>
          ))}
        </select>
      </label>
      <PendingContentComposer
        package="human"
        resource="HRFile"
        pending={pendingFileContent}
        onChange={setPendingFileContent}
      />
      <button type="submit" className="btn btn-primary" disabled={!!busy}>
        <Plus size={16} /> {t('hr.createFile')}
      </button>
    </form>
  )

  const candCreatePanel = (
    <form className="form-grid" onSubmit={onCreateCand}>
      <label>
        Name *
        <input
          required
          value={candForm.name}
          onChange={(e) => setCandForm((f) => ({ ...f, name: e.target.value }))}
        />
      </label>
      <label>
        Description
        <textarea
          rows={2}
          value={candForm.description}
          onChange={(e) => setCandForm((f) => ({ ...f, description: e.target.value }))}
        />
      </label>
      <label>
        Email
        <input
          value={candForm.email}
          onChange={(e) => setCandForm((f) => ({ ...f, email: e.target.value }))}
        />
      </label>
      <div className="form-row-2">
        <label>
          Role
          <input
            value={candForm.roleLabel}
            onChange={(e) => setCandForm((f) => ({ ...f, roleLabel: e.target.value }))}
          />
        </label>
        <label>
          Source
          <input
            value={candForm.source}
            onChange={(e) => setCandForm((f) => ({ ...f, source: e.target.value }))}
          />
        </label>
      </div>
      <PendingContentComposer
        package="human"
        resource="Candidate"
        pending={pendingCandContent}
        onChange={setPendingCandContent}
        title={t('pending.titleCv', { ns: 'content' })}
        hint={t('pending.hintCv', { ns: 'content' })}
      />
      <button type="submit" className="btn btn-primary" disabled={!!busy}>
        <Plus size={16} /> {t('hr.createCandidate')}
      </button>
    </form>
  )

  const timeCreatePanel = (
    <form className="form-grid" onSubmit={onCreateTime}>
      <label>
        Person (HR file) *
        <select
          required
          value={timeForm.hrFileId}
          onChange={(e) => setTimeForm((f) => ({ ...f, hrFileId: e.target.value }))}
        >
          <option value="">— select —</option>
          {fileOptions
            .filter((f) => f.employmentStatus === 'ACTIVE')
            .map((f) => (
              <option key={f.id} value={f.id}>
                {f.name}
              </option>
            ))}
        </select>
      </label>
      <div className="form-row-2">
        <label>
          Hours *
          <input
            required
            value={timeForm.hours}
            onChange={(e) => setTimeForm((f) => ({ ...f, hours: e.target.value }))}
          />
        </label>
        <label>
          Kind
          <select
            value={timeForm.timeKind}
            onChange={(e) => setTimeForm((f) => ({ ...f, timeKind: e.target.value }))}
          >
            {['WORK', 'LEAVE', 'OTHER'].map((k) => (
              <option key={k} value={k}>
                {k}
              </option>
            ))}
          </select>
        </label>
      </div>
      <button type="submit" className="btn btn-primary" disabled={!!busy}>
        <Plus size={16} /> Post time
      </button>
    </form>
  )

  const payCreatePanel = (
    <form className="form-grid" onSubmit={onCreatePay}>
      <label>
        Period (YYYY-MM) *
        <input
          type="month"
          required
          value={payForm.period}
          onChange={(e) => setPayForm((f) => ({ ...f, period: e.target.value }))}
        />
      </label>
      <label>
        Label (optional)
        <input
          value={payForm.name}
          onChange={(e) => setPayForm((f) => ({ ...f, name: e.target.value }))}
          placeholder={`Payroll ${payForm.period || currentPayrollPeriod()}`}
        />
      </label>
      <button type="submit" className="btn btn-primary" disabled={!!busy}>
        <Plus size={16} /> Open payroll
      </button>
    </form>
  )

  const planCreatePanel = (
    <form className="form-grid" onSubmit={onCreatePlan}>
      <label>
        Name *
        <input
          required
          value={planForm.name}
          onChange={(e) => setPlanForm((f) => ({ ...f, name: e.target.value }))}
        />
      </label>
      <label>
        Description
        <textarea
          rows={2}
          value={planForm.description}
          onChange={(e) => setPlanForm((f) => ({ ...f, description: e.target.value }))}
        />
      </label>
      <div className="form-row-2">
        <label>
          Count
          <input
            value={planForm.plannedCount}
            onChange={(e) => setPlanForm((f) => ({ ...f, plannedCount: e.target.value }))}
          />
        </label>
        <label>
          Role
          <input
            value={planForm.roleLabel}
            onChange={(e) => setPlanForm((f) => ({ ...f, roleLabel: e.target.value }))}
          />
        </label>
      </div>
      <button type="submit" className="btn btn-primary" disabled={!!busy}>
        <Plus size={16} /> {t('hr.createPlan')}
      </button>
    </form>
  )

  const goalCreatePanel = (
    <form className="form-grid" onSubmit={onCreateGoal}>
      <label>
        Name *
        <input
          required
          value={goalForm.name}
          onChange={(e) => setGoalForm((f) => ({ ...f, name: e.target.value }))}
        />
      </label>
      <label>
        Description
        <textarea
          rows={2}
          value={goalForm.description}
          onChange={(e) => setGoalForm((f) => ({ ...f, description: e.target.value }))}
        />
      </label>
      <label>
        Owner (HR file)
        <select
          value={goalForm.hrFileId}
          onChange={(e) => setGoalForm((f) => ({ ...f, hrFileId: e.target.value }))}
        >
          <option value="">— optional —</option>
          {fileOptions.map((f) => (
            <option key={f.id} value={f.id}>
              {f.name}
            </option>
          ))}
        </select>
      </label>
      <button type="submit" className="btn btn-primary" disabled={!!busy}>
        <Plus size={16} /> {t('hr.createGoal')}
      </button>
    </form>
  )

  const policyCreatePanel = (
    <form className="form-grid" onSubmit={onCreatePolicy}>
      <label>
        Name *
        <input
          required
          value={policyForm.name}
          onChange={(e) => setPolicyForm((f) => ({ ...f, name: e.target.value }))}
        />
      </label>
      <div className="form-row-2">
        <label>
          Code
          <input
            value={policyForm.code}
            onChange={(e) => setPolicyForm((f) => ({ ...f, code: e.target.value }))}
          />
        </label>
        <label>
          Kind
          <select
            value={policyForm.policyKind}
            onChange={(e) => setPolicyForm((f) => ({ ...f, policyKind: e.target.value }))}
          >
            {['LEAVE', 'CONDUCT', 'SAFETY', 'OTHER'].map((k) => (
              <option key={k} value={k}>
                {k}
              </option>
            ))}
          </select>
        </label>
      </div>
      <label>
        Text
        <textarea
          rows={3}
          value={policyForm.description}
          onChange={(e) => setPolicyForm((f) => ({ ...f, description: e.target.value }))}
        />
      </label>
      <button type="submit" className="btn btn-primary" disabled={!!busy}>
        <Plus size={16} /> {t('hr.createPolicy')}
      </button>
    </form>
  )

  const partyCreatePanel = (
    <form className="form-grid" onSubmit={onCreateParty}>
      <p className="muted" style={{ fontSize: '0.85rem', marginTop: 0 }}>
        Business partners, external workers, students, temps — User access without full employment
        file. New Users deactivated.
      </p>
      <label>
        Name *
        <input
          required
          value={partyForm.name}
          onChange={(e) => setPartyForm((f) => ({ ...f, name: e.target.value }))}
        />
      </label>
      <label>
        Kind
        <select
          value={partyForm.partyKind}
          onChange={(e) => setPartyForm((f) => ({ ...f, partyKind: e.target.value }))}
        >
          {['BUSINESS_PARTNER', 'EXTERNAL_WORKER', 'STUDENT', 'TEMPORARY', 'OTHER'].map((k) => (
            <option key={k} value={k}>
              {k}
            </option>
          ))}
        </select>
      </label>
      <label>
        Username (optional)
        <input
          value={partyForm.username}
          onChange={(e) => setPartyForm((f) => ({ ...f, username: e.target.value }))}
        />
      </label>
      <button type="submit" className="btn btn-primary" disabled={!!busy}>
        <Plus size={16} /> Provision party
      </button>
    </form>
  )

  useEffect(() => {
    if (!HR_GOLD_TABS.has(tab)) return
    if (gold == null) return
    if (!gold) {
      setTab('files')
      setNewExpanded(false)
    }
  }, [tab, gold])

  const goldRegOpts = {
    openView,
    selectedId,
    onError: (message) => setError(message),
    onInfo: (message) => setInfo(message),
    onCreated: () => setNewExpanded(false),
    pageSize: 100,
  }
  const coursesReg = useGoldDomainRegister({
    ...goldRegOpts,
    pkg: 'human',
    resource: 'TrainingCourse',
    enabled: gold === true && tab === 'courses',
    empty: t('hr.emptyCourses', { defaultValue: 'No courses yet.' }),
  })
  const trainingReg = useGoldDomainRegister({
    ...goldRegOpts,
    pkg: 'human',
    resource: 'TrainingRecord',
    enabled: gold === true && tab === 'training',
    empty: t('hr.emptyTraining', { defaultValue: 'No training records yet.' }),
    sortField: 'id',
    nameField: 'personName',
    primaryOf: (row) => row.personName || '—',
    primaryLabel: t('hr.person', { defaultValue: 'Person' }),
    secondaryOf: (row) => row.completed || '—',
    secondaryLabel: t('hr.completed', { defaultValue: 'Completed' }),
  })
  const benefitsReg = useGoldDomainRegister({
    ...goldRegOpts,
    pkg: 'human',
    resource: 'EmployeeBenefit',
    enabled: gold === true && tab === 'benefits',
    empty: t('hr.emptyBenefits', { defaultValue: 'No benefits yet.' }),
    secondaryOf: (row) => row.payForm || '—',
    secondaryLabel: t('hr.payForm', { defaultValue: 'Pay form' }),
  })
  const workforceReg = useGoldDomainRegister({
    ...goldRegOpts,
    pkg: 'human',
    resource: 'WorkforceMeasure',
    enabled: gold === true && tab === 'workforce',
    empty: t('hr.emptyWorkforce', { defaultValue: 'No workforce measures yet.' }),
    secondaryOf: (row) => [row.period, row.measureValue].filter(Boolean).join(' · ') || '—',
    secondaryLabel: t('hr.measureValue', { defaultValue: 'Value' }),
  })
  const resetCourses = coursesReg.reset
  const resetTraining = trainingReg.reset
  const resetBenefits = benefitsReg.reset
  const resetWorkforce = workforceReg.reset
  resetGoldRef.current = () => {
    resetCourses()
    resetTraining()
    resetBenefits()
    resetWorkforce()
  }
  dirtyRef.current =
    createDirty ||
    (tab === 'courses' && coursesReg.dirty) ||
    (tab === 'training' && trainingReg.dirty) ||
    (tab === 'benefits' && benefitsReg.dirty) ||
    (tab === 'workforce' && workforceReg.dirty)

  const newPanel =
    tab === 'files'
      ? fileCreatePanel
      : tab === 'candidates'
        ? candCreatePanel
        : tab === 'time'
          ? timeCreatePanel
          : tab === 'payroll'
            ? payCreatePanel
            : tab === 'plans'
              ? planCreatePanel
              : tab === 'goals'
                ? goalCreatePanel
                : tab === 'policies'
                  ? policyCreatePanel
                  : tab === 'parties'
                    ? partyCreatePanel
                    : gold === true && tab === 'courses'
                      ? coursesReg.createPanel
                      : gold === true && tab === 'training'
                        ? trainingReg.createPanel
                        : gold === true && tab === 'benefits'
                          ? benefitsReg.createPanel
                          : gold === true && tab === 'workforce'
                            ? workforceReg.createPanel
                            : null

  const filesList = (
    <>
      <ResponsiveDataList
        items={files}
        empty="—"
        loading={loading}
        sortFields={FILE_SORT_MENU}
        sort={filesSort}
        order={filesOrder}
        onSortChange={onFilesSortChange}
        fields={[
          { id: 'name', primary: true, render: (f) => f.name },
          {
            id: 'user',
            secondary: true,
            render: (f) => (
              <span className="mono">
                {f.username}
                {!f.userEnabled && (
                  <span className="badge badge-muted" style={{ marginLeft: 6 }}>
                    off
                  </span>
                )}
              </span>
            ),
          },
          {
            id: 'status',
            meta: true,
            render: (f) => (
              <span className={statusClass(f.employmentStatus)}>{f.employmentStatus}</span>
            ),
          },
          {
            id: 'kind',
            priority: 'low',
            render: (f) => f.employmentKind,
          },
        ]}
        actions={(f) => renderRowActions('human', 'HRFile', f)}
      >
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr>
                <ListSortHeader
                  field="name"
                  label={t('wb.name', { ns: 'common' })}
                  sort={filesSort}
                  order={filesOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onFilesSortChange}
                />
                <ListSortHeader
                  field="username"
                  label="User"
                  sort={filesSort}
                  order={filesOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onFilesSortChange}
                />
                <ListSortHeader
                  field="employmentKind"
                  label={t('wb.kind', { ns: 'common' })}
                  sort={filesSort}
                  order={filesOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onFilesSortChange}
                  className="col-priority-low"
                />
                <th className="col-priority-low">{t('wb.content', { ns: 'common' })}</th>
                <ListSortHeader
                  field="employmentStatus"
                  label={t('wb.status', { ns: 'common' })}
                  sort={filesSort}
                  order={filesOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onFilesSortChange}
                />
                <th>{ACTION_TH(t)}</th>
              </tr>
            </thead>
            <tbody>
              {files.map((f) => (
                <tr key={f.id}>
                  <td>{f.name}</td>
                  <td className="mono">
                    {f.username}
                    {!f.userEnabled && (
                      <span className="badge badge-muted" style={{ marginLeft: 6 }}>
                        off
                      </span>
                    )}
                  </td>
                  <td className="col-priority-low">{f.employmentKind}</td>
                  <td className="col-priority-low">
                    <ContentChannelIcons summary={fileContentMap[f.id]} />
                  </td>
                  <td>
                    <span className={statusClass(f.employmentStatus)}>{f.employmentStatus}</span>
                  </td>
                  <td style={{ whiteSpace: 'nowrap' }}>
                    {renderRowActions('human', 'HRFile', f)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ResponsiveDataList>
      <ListPager
        total={filesPage.total}
        max={filesPage.max}
        offset={filesPage.offset}
        disabled={loading}
        onOffset={(o) => setFilesPage((pg) => ({ ...pg, offset: o }))}
        onMax={(m) => setFilesPage((pg) => ({ ...pg, max: m, offset: 0 }))}
      />
    </>
  )

  const candidatesList = (
    <>
      <ResponsiveDataList
        items={candidates}
        empty="—"
        loading={loading}
        sortFields={CAND_SORT_MENU}
        sort={candSort}
        order={candOrder}
        onSortChange={onCandSortChange}
        selectedKey={selectedCandidate?.id}
        onSelect={(c) => setSelectedId(String(c.id))}
        fields={[
          { id: 'name', primary: true, render: (c) => c.name },
          {
            id: 'role',
            secondary: true,
            render: (c) => c.roleLabel || '—',
          },
          {
            id: 'stage',
            meta: true,
            render: (c) => <span className={statusClass(c.stage)}>{c.stage}</span>,
          },
        ]}
        actions={(c) => renderRowActions('human', 'Candidate', c)}
      >
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr>
                <ListSortHeader
                  field="name"
                  label={t('wb.name', { ns: 'common' })}
                  sort={candSort}
                  order={candOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onCandSortChange}
                />
                <ListSortHeader
                  field="roleLabel"
                  label={t('wb.role', { ns: 'common' })}
                  sort={candSort}
                  order={candOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onCandSortChange}
                />
                <th className="col-priority-low">{t('wb.content', { ns: 'common' })}</th>
                <ListSortHeader
                  field="stage"
                  label={t('hr.stage')}
                  sort={candSort}
                  order={candOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onCandSortChange}
                />
                <th>{ACTION_TH(t)}</th>
              </tr>
            </thead>
            <tbody>
              {candidates.map((c) => (
                <tr
                  key={c.id}
                  data-selected={selectedCandidate?.id === c.id ? 'true' : undefined}
                  className={selectedCandidate?.id === c.id ? 'row-selected' : 'row-click'}
                  onClick={() => setSelectedId(String(c.id))}
                >
                  <td>{c.name}</td>
                  <td>{c.roleLabel || '—'}</td>
                  <td className="col-priority-low" onClick={(e) => e.stopPropagation()}>
                    <ContentChannelIcons summary={candContentMap[c.id]} />
                  </td>
                  <td>
                    <span className={statusClass(c.stage)}>{c.stage}</span>
                  </td>
                  <td style={{ whiteSpace: 'nowrap' }} onClick={(e) => e.stopPropagation()}>
                    {renderRowActions('human', 'Candidate', c)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ResponsiveDataList>
      <ListPager
        total={candPage.total}
        max={candPage.max}
        offset={candPage.offset}
        disabled={loading}
        onOffset={(o) => setCandPage((pg) => ({ ...pg, offset: o }))}
        onMax={(m) => setCandPage((pg) => ({ ...pg, max: m, offset: 0 }))}
      />
    </>
  )

  const timeList = (
    <>
      <ResponsiveDataList
        items={timeEntries}
        empty="—"
        loading={loading}
        sortFields={TIME_SORT_MENU}
        sort={timeSort}
        order={timeOrder}
        onSortChange={onTimeSortChange}
        fields={[
          {
            id: 'name',
            primary: true,
            render: (row) => row.hrFileName || '—',
          },
          {
            id: 'hours',
            secondary: true,
            render: (row) => row.hours,
          },
          {
            id: 'kind',
            meta: true,
            render: (row) => row.timeKind,
          },
        ]}
        actions={(row) => renderRowActions('human', 'TimeTrack', row)}
      >
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr>
                <ListSortHeader
                  field="name"
                  label={t('wb.name', { ns: 'common' })}
                  sort={timeSort}
                  order={timeOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onTimeSortChange}
                />
                <ListSortHeader
                  field="hours"
                  label={t('wb.hours', { ns: 'common' })}
                  sort={timeSort}
                  order={timeOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onTimeSortChange}
                />
                <ListSortHeader
                  field="timeKind"
                  label={t('wb.kind', { ns: 'common' })}
                  sort={timeSort}
                  order={timeOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onTimeSortChange}
                  className="col-priority-low"
                />
                <th>{ACTION_TH(t)}</th>
              </tr>
            </thead>
            <tbody>
              {timeEntries.map((row) => (
                <tr key={row.id}>
                  <td>{row.hrFileName || '—'}</td>
                  <td>{row.hours}</td>
                  <td className="col-priority-low">{row.timeKind}</td>
                  <td style={{ whiteSpace: 'nowrap' }}>
                    {renderRowActions('human', 'TimeTrack', row)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ResponsiveDataList>
      <ListPager
        total={timePage.total}
        max={timePage.max}
        offset={timePage.offset}
        disabled={loading}
        onOffset={(o) => setTimePage((pg) => ({ ...pg, offset: o }))}
        onMax={(m) => setTimePage((pg) => ({ ...pg, max: m, offset: 0 }))}
      />
    </>
  )

  const payrollList = (
    <>
      <ResponsiveDataList
        items={payrolls}
        empty="—"
        loading={loading}
        sortFields={PAY_SORT_MENU}
        sort={paySort}
        order={payOrder}
        onSortChange={onPaySortChange}
        selectedKey={selectedPayroll?.id}
        onSelect={(p) => setSelectedId(String(p.id))}
        fields={[
          {
            id: 'period',
            primary: true,
            render: (p) => <span className="mono">{p.period}</span>,
          },
          {
            id: 'status',
            secondary: true,
            render: (p) => (
              <span className={statusClass(p.payrollStatus)}>{p.payrollStatus}</span>
            ),
          },
          {
            id: 'eur',
            meta: true,
            render: (p) => Number(p.totalEur || 0).toFixed(2),
          },
        ]}
        actions={(p) => renderRowActions('human', 'Payroll', p)}
      >
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr>
                <ListSortHeader
                  field="period"
                  label={t('wb.period', { ns: 'common' })}
                  sort={paySort}
                  order={payOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onPaySortChange}
                />
                <ListSortHeader
                  field="totalEur"
                  label="EUR"
                  sort={paySort}
                  order={payOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onPaySortChange}
                />
                <ListSortHeader
                  field="payrollStatus"
                  label={t('wb.status', { ns: 'common' })}
                  sort={paySort}
                  order={payOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onPaySortChange}
                />
                <th>{ACTION_TH(t)}</th>
              </tr>
            </thead>
            <tbody>
              {payrolls.map((p) => (
                <tr
                  key={p.id}
                  data-selected={selectedPayroll?.id === p.id ? 'true' : undefined}
                  className={selectedPayroll?.id === p.id ? 'row-selected' : 'row-click'}
                  onClick={() => setSelectedId(String(p.id))}
                >
                  <td className="mono">{p.period}</td>
                  <td>{Number(p.totalEur || 0).toFixed(2)}</td>
                  <td>
                    <span className={statusClass(p.payrollStatus)}>{p.payrollStatus}</span>
                  </td>
                  <td style={{ whiteSpace: 'nowrap' }} onClick={(e) => e.stopPropagation()}>
                    {renderRowActions('human', 'Payroll', p)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ResponsiveDataList>
      <ListPager
        total={payPage.total}
        max={payPage.max}
        offset={payPage.offset}
        disabled={loading}
        onOffset={(o) => setPayPage((pg) => ({ ...pg, offset: o }))}
        onMax={(m) => setPayPage((pg) => ({ ...pg, max: m, offset: 0 }))}
      />
    </>
  )

  const plansList = (
    <>
      <ResponsiveDataList
        items={plans}
        empty="—"
        loading={loading}
        sortFields={PLAN_SORT_MENU}
        sort={planSort}
        order={planOrder}
        onSortChange={onPlanSortChange}
        fields={[
          { id: 'name', primary: true, render: (p) => p.name },
          {
            id: 'role',
            secondary: true,
            render: (p) => p.roleLabel || '—',
          },
          {
            id: 'count',
            meta: true,
            render: (p) => p.plannedCount,
          },
        ]}
        actions={(p) => renderRowActions('human', 'HeadcountPlan', p)}
      >
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr>
                <ListSortHeader
                  field="name"
                  label={t('wb.name', { ns: 'common' })}
                  sort={planSort}
                  order={planOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onPlanSortChange}
                />
                <ListSortHeader
                  field="plannedCount"
                  label={t('hr.count')}
                  sort={planSort}
                  order={planOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onPlanSortChange}
                />
                <ListSortHeader
                  field="roleLabel"
                  label={t('wb.role', { ns: 'common' })}
                  sort={planSort}
                  order={planOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onPlanSortChange}
                  className="col-priority-low"
                />
                <th>{ACTION_TH(t)}</th>
              </tr>
            </thead>
            <tbody>
              {plans.map((p) => (
                <tr key={p.id}>
                  <td>{p.name}</td>
                  <td>{p.plannedCount}</td>
                  <td className="col-priority-low">{p.roleLabel || '—'}</td>
                  <td style={{ whiteSpace: 'nowrap' }}>
                    {renderRowActions('human', 'HeadcountPlan', p)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ResponsiveDataList>
      <ListPager
        total={planPage.total}
        max={planPage.max}
        offset={planPage.offset}
        disabled={loading}
        onOffset={(o) => setPlanPage((pg) => ({ ...pg, offset: o }))}
        onMax={(m) => setPlanPage((pg) => ({ ...pg, max: m, offset: 0 }))}
      />
    </>
  )

  const goalsList = (
    <>
      <ResponsiveDataList
        items={goals}
        empty="—"
        loading={loading}
        sortFields={GOAL_SORT_MENU}
        sort={goalSort}
        order={goalOrder}
        onSortChange={onGoalSortChange}
        fields={[
          { id: 'name', primary: true, render: (g) => g.name },
          {
            id: 'owner',
            secondary: true,
            render: (g) => g.hrFileName || '—',
          },
          {
            id: 'status',
            meta: true,
            render: (g) => <span className={statusClass(g.goalStatus)}>{g.goalStatus}</span>,
          },
          {
            id: 'progress',
            priority: 'low',
            render: (g) => g.progress,
          },
        ]}
        actions={(g) => renderRowActions('human', 'Goal', g)}
      >
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr>
                <ListSortHeader
                  field="name"
                  label={t('wb.name', { ns: 'common' })}
                  sort={goalSort}
                  order={goalOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onGoalSortChange}
                />
                <th className="col-priority-low">{t('hr.owner')}</th>
                <ListSortHeader
                  field="progress"
                  label="%"
                  sort={goalSort}
                  order={goalOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onGoalSortChange}
                  className="col-priority-low"
                />
                <ListSortHeader
                  field="goalStatus"
                  label={t('wb.status', { ns: 'common' })}
                  sort={goalSort}
                  order={goalOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onGoalSortChange}
                />
                <th>{ACTION_TH(t)}</th>
              </tr>
            </thead>
            <tbody>
              {goals.map((g) => (
                <tr key={g.id}>
                  <td>{g.name}</td>
                  <td className="col-priority-low">{g.hrFileName || '—'}</td>
                  <td className="col-priority-low">{g.progress}</td>
                  <td>
                    <span className={statusClass(g.goalStatus)}>{g.goalStatus}</span>
                  </td>
                  <td style={{ whiteSpace: 'nowrap' }}>
                    {renderRowActions('human', 'Goal', g)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ResponsiveDataList>
      <ListPager
        total={goalPage.total}
        max={goalPage.max}
        offset={goalPage.offset}
        disabled={loading}
        onOffset={(o) => setGoalPage((pg) => ({ ...pg, offset: o }))}
        onMax={(m) => setGoalPage((pg) => ({ ...pg, max: m, offset: 0 }))}
      />
    </>
  )

  const policiesList = (
    <>
      <ResponsiveDataList
        items={policies}
        empty="—"
        loading={loading}
        sortFields={POLICY_SORT_MENU}
        sort={policySort}
        order={policyOrder}
        onSortChange={onPolicySortChange}
        fields={[
          { id: 'name', primary: true, render: (p) => p.name },
          {
            id: 'kind',
            secondary: true,
            render: (p) => p.policyKind,
          },
          {
            id: 'code',
            meta: true,
            render: (p) => <span className="mono">{p.code || '—'}</span>,
          },
        ]}
        actions={(p) => renderRowActions('human', 'Policy', p)}
      >
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr>
                <ListSortHeader
                  field="name"
                  label={t('wb.name', { ns: 'common' })}
                  sort={policySort}
                  order={policyOrder}
                  defaultSort="name"
                  defaultOrder="asc"
                  onSortChange={onPolicySortChange}
                />
                <ListSortHeader
                  field="code"
                  label={t('wb.code', { ns: 'common' })}
                  sort={policySort}
                  order={policyOrder}
                  defaultSort="name"
                  defaultOrder="asc"
                  onSortChange={onPolicySortChange}
                  className="col-priority-low"
                />
                <ListSortHeader
                  field="policyKind"
                  label={t('wb.kind', { ns: 'common' })}
                  sort={policySort}
                  order={policyOrder}
                  defaultSort="name"
                  defaultOrder="asc"
                  onSortChange={onPolicySortChange}
                />
                <th>{ACTION_TH(t)}</th>
              </tr>
            </thead>
            <tbody>
              {policies.map((p) => (
                <tr key={p.id}>
                  <td>{p.name}</td>
                  <td className="mono col-priority-low">{p.code || '—'}</td>
                  <td>{p.policyKind}</td>
                  <td style={{ whiteSpace: 'nowrap' }}>
                    {renderRowActions('human', 'Policy', p)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ResponsiveDataList>
      <ListPager
        total={policyPage.total}
        max={policyPage.max}
        offset={policyPage.offset}
        disabled={loading}
        onOffset={(o) => setPolicyPage((pg) => ({ ...pg, offset: o }))}
        onMax={(m) => setPolicyPage((pg) => ({ ...pg, max: m, offset: 0 }))}
      />
    </>
  )

  const partiesList = (
    <>
      <ResponsiveDataList
        items={parties}
        empty="—"
        loading={loading}
        sortFields={PARTY_SORT_MENU}
        sort={partySort}
        order={partyOrder}
        onSortChange={onPartySortChange}
        fields={[
          { id: 'name', primary: true, render: (p) => p.name },
          {
            id: 'kind',
            secondary: true,
            render: (p) => p.partyKind,
          },
          {
            id: 'user',
            meta: true,
            render: (p) => (
              <span className="mono">
                {p.username}
                {!p.userEnabled && (
                  <span className="badge badge-muted" style={{ marginLeft: 6 }}>
                    off
                  </span>
                )}
              </span>
            ),
          },
        ]}
        actions={(p) => renderRowActions('human', 'PartyAccess', p)}
      >
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr>
                <ListSortHeader
                  field="name"
                  label={t('wb.name', { ns: 'common' })}
                  sort={partySort}
                  order={partyOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onPartySortChange}
                />
                <ListSortHeader
                  field="partyKind"
                  label={t('wb.kind', { ns: 'common' })}
                  sort={partySort}
                  order={partyOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onPartySortChange}
                  className="col-priority-low"
                />
                <ListSortHeader
                  field="username"
                  label="User"
                  sort={partySort}
                  order={partyOrder}
                  defaultSort="id"
                  defaultOrder="desc"
                  onSortChange={onPartySortChange}
                />
                <th>{ACTION_TH(t)}</th>
              </tr>
            </thead>
            <tbody>
              {parties.map((p) => (
                <tr key={p.id}>
                  <td>{p.name}</td>
                  <td className="col-priority-low">{p.partyKind}</td>
                  <td className="mono">
                    {p.username}
                    {!p.userEnabled && (
                      <span className="badge badge-muted" style={{ marginLeft: 6 }}>
                        off
                      </span>
                    )}
                  </td>
                  <td style={{ whiteSpace: 'nowrap' }}>
                    {renderRowActions('human', 'PartyAccess', p)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ResponsiveDataList>
      <ListPager
        total={partyPage.total}
        max={partyPage.max}
        offset={partyPage.offset}
        disabled={loading}
        onOffset={(o) => setPartyPage((pg) => ({ ...pg, offset: o }))}
        onMax={(m) => setPartyPage((pg) => ({ ...pg, max: m, offset: 0 }))}
      />
    </>
  )

  const list =
    tab === 'files'
      ? filesList
      : tab === 'candidates'
        ? candidatesList
        : tab === 'time'
          ? timeList
          : tab === 'payroll'
            ? payrollList
            : tab === 'plans'
              ? plansList
              : tab === 'goals'
                ? goalsList
                : tab === 'policies'
                  ? policiesList
                  : tab === 'parties'
                    ? partiesList
                    : gold === true && tab === 'courses'
                      ? coursesReg.list
                      : gold === true && tab === 'training'
                        ? trainingReg.list
                        : gold === true && tab === 'benefits'
                          ? benefitsReg.list
                          : gold === true && tab === 'workforce'
                            ? workforceReg.list
                            : null

  let detail = null
  let detailFooter = null

  if (tab === 'candidates' && selectedCandidate) {
    detail = (
      <>
        <div className="inv-detail-hero">
          <div>
            <div className="about-display" style={{ fontSize: '1.35rem' }}>
              {selectedCandidate.name}
            </div>
            <div className="muted">
              <span className={statusClass(selectedCandidate.stage)}>{selectedCandidate.stage}</span>
              {selectedCandidate.hrFileId ? ' · hired' : ''}
            </div>
          </div>
        </div>
        {collapsedContentRail('human', 'Candidate', selectedCandidate.id, async () =>
          setCandContentMap(await fetchContentMap('human', 'Candidate', candidates)),
        )}
      </>
    )
    detailFooter = (
      <>
        {selectedCandidate.stage === 'APPLIED' && (
          <button
            type="button"
            className="btn"
            disabled={!!busy}
            onClick={() => runCand('advance', 'SCREEN')}
          >
            → Screen
          </button>
        )}
        {['APPLIED', 'SCREEN'].includes(selectedCandidate.stage) && (
          <button
            type="button"
            className="btn"
            disabled={!!busy}
            onClick={() => runCand('advance', 'OFFER')}
          >
            → Offer
          </button>
        )}
        {!['HIRED', 'REJECTED', 'WITHDRAWN'].includes(selectedCandidate.stage) && (
          <button
            type="button"
            className="btn btn-primary"
            disabled={!!busy}
            onClick={() => runCand('hire')}
          >
            <Check size={16} /> Hire → HRFile + User
          </button>
        )}
        {!['HIRED', 'REJECTED'].includes(selectedCandidate.stage) && (
          <button
            type="button"
            className="btn btn-ghost"
            disabled={!!busy}
            onClick={() => runCand('reject')}
          >
            Reject
          </button>
        )}
      </>
    )
  }

  if (tab === 'payroll' && selectedPayroll) {
    detail = (
      <>
        <div className="inv-detail-hero">
          <div>
            <div className="about-display" style={{ fontSize: '1.35rem' }}>
              {selectedPayroll.period}
            </div>
            <div className="muted">
              <span className={statusClass(selectedPayroll.payrollStatus)}>
                {selectedPayroll.payrollStatus}
              </span>
            </div>
          </div>
          <div className="inv-amount">
            {Number(selectedPayroll.totalEur || 0).toFixed(2)} EUR
            {selectedPayroll.totalSats != null && (
              <div className="muted mono" style={{ fontSize: '0.8rem' }}>
                {selectedPayroll.totalSats} sats
              </div>
            )}
          </div>
        </div>
        {['OPEN', 'READY'].includes(selectedPayroll.payrollStatus) && (
          <form className="form-grid" onSubmit={onAddPayLine}>
            <h3 className="section-label">{t('hr.setLines')}</h3>
            <label>
              Person *
              <select
                required
                value={payLineForm.hrFileId}
                onChange={(e) => setPayLineForm((f) => ({ ...f, hrFileId: e.target.value }))}
              >
                <option value="">—</option>
                {fileOptions.map((f) => (
                  <option key={f.id} value={f.id}>
                    {f.name}
                  </option>
                ))}
              </select>
            </label>
            <div className="form-row-2">
              <label>
                Amount EUR
                <input
                  value={payLineForm.amountEur}
                  onChange={(e) => setPayLineForm((f) => ({ ...f, amountEur: e.target.value }))}
                />
              </label>
              <label>
                Sats
                <input
                  value={payLineForm.amountSats}
                  onChange={(e) => setPayLineForm((f) => ({ ...f, amountSats: e.target.value }))}
                />
              </label>
            </div>
            <button type="submit" className="btn" disabled={!!busy}>
              Set single line
            </button>
          </form>
        )}
      </>
    )
    detailFooter = (
      <>
        {selectedPayroll.payrollStatus === 'OPEN' && (
          <button type="button" className="btn" disabled={!!busy} onClick={() => runPay('ready')}>
            Mark ready
          </button>
        )}
        {['OPEN', 'READY'].includes(selectedPayroll.payrollStatus) && (
          <button
            type="button"
            className="btn btn-primary"
            disabled={!!busy}
            onClick={() => runPay('submit')}
            title={t('hr.submitFinanceTitle', {
              defaultValue: 'Submit → Finance',
            })}
          >
            {t('hr.submitFinance', { defaultValue: 'Submit' })}
          </button>
        )}
        {selectedPayroll.payrollStatus !== 'CLOSED' && (
          <button
            type="button"
            className="btn btn-ghost"
            disabled={!!busy}
            onClick={() => runPay('close')}
          >
            Close
          </button>
        )}
      </>
    )
  }

  const emptyTitle =
    tab === 'candidates'
      ? t('hr.selectCandidate')
      : tab === 'payroll'
        ? t('hr.selectPeriod')
        : t('desk.emptyTitle', { ns: 'common', defaultValue: 'Select an item' })

  const emptyBody =
    tab === 'candidates' || tab === 'payroll'
      ? t('desk.emptyBody', { ns: 'common' })
      : t('desk.emptyBodyMasters', {
          ns: 'common',
          defaultValue: 'Use + New to create, or View on a row for the full record.',
        })

  return (
    <div className="page hr-desk-page">
      {error && <div className="banner-error">{error}</div>}
      {info && <div className="banner-info">{info}</div>}
      {viewModal}

      <div className="toolbar" style={{ marginBottom: '0.75rem' }}>
        <button type="button" className="btn" onClick={refresh} disabled={loading || !!busy}>
          <RefreshCw size={16} /> {t('actions.refresh', { ns: 'common' })}
        </button>
        <Link className="btn btn-secondary" to="/finance/payroll">
          Finance payroll →
        </Link>
      </div>

      <section className="card" style={{ marginBottom: '1rem' }}>
        <h2 className="section-label" style={{ margin: 0 }}>
          {t('partyLens.title', { ns: 'desks', defaultValue: 'Same party' })}
        </h2>
        {partyCustomers.length === 0 ? (
          <p className="muted" style={{ margin: '0.5rem 0 0' }}>
            {t('partyLens.empty', {
              ns: 'desks',
              defaultValue: 'No parties with this role yet. Set the role on the customer.',
            })}
          </p>
        ) : (
          <ul className="inv-list">
            {partyCustomers.map((row) => (
              <li key={row.id}>
                <button
                  type="button"
                  className="btn btn-ghost"
                  onClick={() => openView('sales', 'Customer', row)}
                >
                  {row.name || '—'}
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>

      <DeskShell
        // ADR-050 Wave D: split for process detail (candidates/payroll/time); col2 gated by hasSelection.
        layout="split"
        title={
          <>
            <Users size={28} style={{ verticalAlign: 'middle', marginRight: 8 }} />
            {t('hr.title')}
          </>
        }
        tabs={tabs}
        activeTab={tab}
        onTabChange={requestTabChange}
        newLabel={newLabel}
        newExpanded={newExpanded}
        onToggleNew={requestToggleNew}
        newPanel={newPanel}
        list={list}
        hasSelection={hasSelection}
        emptyTitle={emptyTitle}
        emptyBody={emptyBody}
        detail={detail}
        detailFooter={detailFooter}
        processSlot={processSlot}
        helpContext={helpContext}
        narrowSheetOpen={narrow && hasSelection}
        onCloseSheet={() => setSelectedId(null)}
      />

      <DeskNewFab label={newLabel} onClick={() => !newExpanded && requestToggleNew()} />

      <ConfirmDialog
        open={discardOpen}
        title={t('desk.discardCreateTitle', {
          ns: 'common',
          defaultValue: 'Discard create form?',
        })}
        body={t('desk.discardCreateBody', {
          ns: 'common',
          defaultValue: 'You have unsaved changes in the create form. Discard them?',
        })}
        confirmLabel={t('desk.discard', { ns: 'common', defaultValue: 'Discard' })}
        tone="danger"
        onConfirm={confirmDiscard}
        onCancel={cancelDiscard}
      />
    </div>
  )
}
