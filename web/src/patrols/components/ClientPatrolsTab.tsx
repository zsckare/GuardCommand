import { Edit03, Plus, Trash01 } from '@untitledui/icons'
import { useState, type FormEvent, type ReactNode } from 'react'
import { ApiError } from '../../api/apiError'
import { useFeedback } from '../../components/ui/FeedbackProvider'
import type { Location } from '../../locations/types'
import { useSites } from '../../sites/hooks/useSites'
import type {
    ClientPatrolTemplate,
    ClientPatrolTemplateStatus,
} from '../api/clientPatrolsApi'
import {
    useClientPatrolTemplates,
    useCreateClientPatrolTemplate,
    useUpdateClientPatrolTemplate,
} from '../hooks/useClientPatrols'

type Props = {
    clientId: string
    locations: Location[]
    canManage: boolean
}

type CheckpointDraft = {
    key: string
    name: string
    instructions: string
    required: boolean
    requireNote: boolean
    requirePhoto: boolean
    requireGps: boolean
}

type AssignmentDraft = {
    locationId: string
    locationName: string
    siteId: string | null
    siteName: string | null
}

export function ClientPatrolsTab({ clientId, locations, canManage }: Props) {
    const patrolsQuery = useClientPatrolTemplates(clientId)
    const [editing, setEditing] = useState<ClientPatrolTemplate | null>(null)
    const [creating, setCreating] = useState(false)
    const [showArchived, setShowArchived] = useState(false)

    const active = (patrolsQuery.data ?? []).filter((item) => item.status === 'ACTIVE')
    const archived = (patrolsQuery.data ?? []).filter((item) => item.status === 'ARCHIVED')
    const visible = showArchived ? [...active, ...archived] : active

    return (
        <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
            <div className="flex flex-col gap-4 border-b border-gray-200 px-6 py-5 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <h2 className="text-base font-semibold text-gray-900">Patrol Templates</h2>
                    <p className="mt-1 text-sm text-gray-500">
                        Build reusable guard tours with ordered checkpoints and Location/Site scope.
                    </p>
                </div>
                {canManage && (
                    <button type="button" onClick={() => setCreating(true)} className="inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800">
                        <Plus className="size-4" /> New Patrol
                    </button>
                )}
            </div>

            <div className="flex items-center justify-between border-b border-gray-200 px-6 py-4">
                <p className="text-xs font-medium text-gray-500">{active.length} active · {archived.length} archived</p>
                {archived.length > 0 && (
                    <button type="button" onClick={() => setShowArchived((value) => !value)} className="text-xs font-semibold text-gray-600 hover:text-gray-900">
                        {showArchived ? 'Hide archived' : 'Show archived'}
                    </button>
                )}
            </div>

            {patrolsQuery.isLoading && <Message>Loading Patrol Templates...</Message>}
            {patrolsQuery.isError && (
                <Message>
                    {patrolsQuery.error instanceof ApiError ? patrolsQuery.error.message : 'Unable to load Patrol Templates.'}
                </Message>
            )}
            {!patrolsQuery.isLoading && !patrolsQuery.isError && visible.length === 0 && (
                <Message>No Patrol Templates yet. Create the first reusable guard tour.</Message>
            )}
            {visible.length > 0 && (
                <div className="divide-y divide-gray-200">
                    {visible.map((template) => (
                        <div key={template.id} className="flex flex-col gap-4 px-6 py-5 sm:flex-row sm:items-start sm:justify-between">
                            <div className="min-w-0">
                                <div className="flex flex-wrap items-center gap-2">
                                    <p className="text-sm font-semibold text-gray-900">{template.name}</p>
                                    <StatusBadge status={template.status} />
                                </div>
                                {template.description && <p className="mt-1 text-sm text-gray-500">{template.description}</p>}
                                <p className="mt-2 text-xs text-gray-500">
                                    {template.checkpoints.length} checkpoints · {template.assignments.length} assignments
                                </p>
                                {template.assignments.length > 0 && (
                                    <div className="mt-3 flex flex-wrap gap-2">
                                        {template.assignments.map((assignment) => (
                                            <span key={`${assignment.locationId}:${assignment.siteId ?? 'all'}`} className="rounded-full bg-gray-100 px-2.5 py-1 text-[11px] font-medium text-gray-600">
                                                {assignment.locationName}{assignment.siteName ? ` · ${assignment.siteName}` : ' · All Sites'}
                                            </span>
                                        ))}
                                    </div>
                                )}
                            </div>
                            {canManage && (
                                <button type="button" onClick={() => setEditing(template)} className="inline-flex h-9 shrink-0 items-center gap-1.5 rounded-lg border border-gray-300 bg-white px-3 text-xs font-semibold text-gray-700 hover:bg-gray-50">
                                    <Edit03 className="size-3.5" /> Edit
                                </button>
                            )}
                        </div>
                    ))}
                </div>
            )}

            {(creating || editing) && (
                <PatrolEditor
                    clientId={clientId}
                    template={editing}
                    locations={locations}
                    onClose={() => { setCreating(false); setEditing(null) }}
                />
            )}
        </div>
    )
}

function PatrolEditor({ clientId, template, locations, onClose }: {
    clientId: string
    template: ClientPatrolTemplate | null
    locations: Location[]
    onClose: () => void
}) {
    const { notify } = useFeedback()
    const createPatrol = useCreateClientPatrolTemplate(clientId)
    const updatePatrol = useUpdateClientPatrolTemplate(clientId)
    const [name, setName] = useState(template?.name ?? '')
    const [description, setDescription] = useState(template?.description ?? '')
    const [status, setStatus] = useState<ClientPatrolTemplateStatus>(template?.status ?? 'ACTIVE')
    const [checkpoints, setCheckpoints] = useState<CheckpointDraft[]>(() =>
        [...(template?.checkpoints ?? [])]
            .sort((a, b) => a.sortOrder - b.sortOrder)
            .map((item) => ({
                key: item.id,
                name: item.name,
                instructions: item.instructions ?? '',
                required: item.required,
                requireNote: item.requireNote,
                requirePhoto: item.requirePhoto,
                requireGps: item.requireGps,
            })),
    )
    const [assignments, setAssignments] = useState<AssignmentDraft[]>(() =>
        (template?.assignments ?? []).map((item) => ({ ...item })),
    )
    const [locationId, setLocationId] = useState('')
    const [siteId, setSiteId] = useState('')
    const [error, setError] = useState<string | null>(null)
    const sitesQuery = useSites(locationId)
    const isSaving = createPatrol.isPending || updatePatrol.isPending

    function addCheckpoint() {
        setCheckpoints((current) => [...current, { key: crypto.randomUUID(), name: '', instructions: '', required: true, requireNote: false, requirePhoto: false, requireGps: false }])
    }

    function moveCheckpoint(index: number, direction: -1 | 1) {
        const target = index + direction
        if (target < 0 || target >= checkpoints.length) return
        const next = [...checkpoints]
        ;[next[index], next[target]] = [next[target]!, next[index]!]
        setCheckpoints(next)
    }

    function addAssignment() {
        const location = locations.find((item) => item.id === locationId)
        if (!location) return
        const selectedSiteId = siteId || null
        if (assignments.some((item) => item.locationId === location.id && item.siteId === selectedSiteId)) {
            setError('That Location/Site assignment already exists.')
            return
        }
        const site = (sitesQuery.data ?? []).find((item) => item.id === siteId)
        setAssignments((current) => [...current, {
            locationId: location.id,
            locationName: location.name,
            siteId: selectedSiteId,
            siteName: site?.name ?? null,
        }])
        setLocationId('')
        setSiteId('')
        setError(null)
    }

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()
        if (!name.trim()) { setError('Patrol name is required.'); return }
        if (checkpoints.length === 0) { setError('Add at least one checkpoint.'); return }
        if (checkpoints.some((item) => !item.name.trim())) { setError('Every checkpoint needs a name.'); return }

        const input = {
            name: name.trim(),
            description: description.trim() || null,
            checkpoints: checkpoints.map((item, index) => ({
                name: item.name.trim(),
                instructions: item.instructions.trim() || null,
                sortOrder: index,
                required: item.required,
                requireNote: item.requireNote,
                requirePhoto: item.requirePhoto,
                requireGps: item.requireGps,
            })),
            assignments: assignments.map((item) => ({ locationId: item.locationId, siteId: item.siteId })),
        }

        try {
            if (template) {
                await updatePatrol.mutateAsync({ templateId: template.id, input: { ...input, status } })
            } else {
                await createPatrol.mutateAsync(input)
            }
            notify({ title: template ? 'Patrol Template updated' : 'Patrol Template created', tone: 'success' })
            onClose()
        } catch (caught) {
            setError(caught instanceof ApiError ? caught.message : 'Unable to save this Patrol Template.')
        }
    }

    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 px-4 py-6" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
            <form onSubmit={handleSubmit} className="flex max-h-[92vh] w-full max-w-3xl flex-col overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xl">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h3 className="text-base font-semibold text-gray-900">{template ? 'Edit Patrol Template' : 'New Patrol Template'}</h3>
                    <p className="mt-1 text-sm text-gray-500">Define the ordered checkpoints and where this patrol applies.</p>
                </div>
                <div className="space-y-6 overflow-y-auto px-6 py-6">
                    <label className="block"><span className="text-sm font-medium text-gray-700">Name</span><input value={name} onChange={(e) => setName(e.target.value)} maxLength={200} className="mt-2 h-11 w-full rounded-lg border border-gray-300 px-3 text-sm" placeholder="Night Patrol" /></label>
                    <label className="block"><span className="text-sm font-medium text-gray-700">Description</span><textarea value={description} onChange={(e) => setDescription(e.target.value)} rows={3} className="mt-2 w-full rounded-lg border border-gray-300 px-3 py-2 text-sm" /></label>
                    {template && <label className="block"><span className="text-sm font-medium text-gray-700">Status</span><select value={status} onChange={(e) => setStatus(e.target.value as ClientPatrolTemplateStatus)} className="mt-2 h-11 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm"><option value="ACTIVE">Active</option><option value="ARCHIVED">Archived</option></select></label>}

                    <section>
                        <div className="flex items-center justify-between"><div><p className="text-sm font-semibold text-gray-900">Checkpoints</p><p className="mt-1 text-xs text-gray-500">Guards will follow this order during the patrol.</p></div><button type="button" onClick={addCheckpoint} className="text-xs font-semibold text-gray-700">+ Add checkpoint</button></div>
                        <div className="mt-3 space-y-3">
                            {checkpoints.map((checkpoint, index) => (
                                <div key={checkpoint.key} className="rounded-lg border border-gray-200 p-4">
                                    <div className="flex gap-2">
                                        <div className="flex-1 space-y-2"><input value={checkpoint.name} onChange={(e) => setCheckpoints((current) => current.map((item) => item.key === checkpoint.key ? { ...item, name: e.target.value } : item))} className="h-10 w-full rounded-lg border border-gray-300 px-3 text-sm" placeholder="Main Entrance" /><textarea value={checkpoint.instructions} onChange={(e) => setCheckpoints((current) => current.map((item) => item.key === checkpoint.key ? { ...item, instructions: e.target.value } : item))} rows={2} className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm" placeholder="Instructions (optional)" /></div>
                                        <button type="button" onClick={() => setCheckpoints((current) => current.filter((item) => item.key !== checkpoint.key))} className="self-start rounded-lg p-2 text-gray-500 hover:bg-gray-100"><Trash01 className="size-4" /></button>
                                    </div>
                                    <div className="mt-3 flex flex-col gap-3 border-t border-gray-100 pt-3 sm:flex-row sm:items-start sm:justify-between">
                                        <div>
                                            <p className="text-xs font-semibold text-gray-700">Execution requirements</p>
                                            <div className="mt-2 flex flex-wrap gap-x-4 gap-y-2">
                                                <RequirementCheckbox label="Required" checked={checkpoint.required} onChange={(checked) => setCheckpoints((current) => current.map((item) => item.key === checkpoint.key ? { ...item, required: checked } : item))} />
                                                <RequirementCheckbox label="Require note" checked={checkpoint.requireNote} onChange={(checked) => setCheckpoints((current) => current.map((item) => item.key === checkpoint.key ? { ...item, requireNote: checked } : item))} />
                                                <RequirementCheckbox label="Require photo" checked={checkpoint.requirePhoto} onChange={(checked) => setCheckpoints((current) => current.map((item) => item.key === checkpoint.key ? { ...item, requirePhoto: checked } : item))} />
                                                <RequirementCheckbox label="Require GPS" checked={checkpoint.requireGps} onChange={(checked) => setCheckpoints((current) => current.map((item) => item.key === checkpoint.key ? { ...item, requireGps: checked } : item))} />
                                            </div>
                                        </div>
                                        <div className="flex shrink-0 gap-2"><button type="button" disabled={index === 0} onClick={() => moveCheckpoint(index, -1)} className="text-xs font-semibold text-gray-600 disabled:opacity-30">Up</button><button type="button" disabled={index === checkpoints.length - 1} onClick={() => moveCheckpoint(index, 1)} className="text-xs font-semibold text-gray-600 disabled:opacity-30">Down</button></div>
                                    </div>
                                </div>
                            ))}
                        </div>
                    </section>

                    <section>
                        <p className="text-sm font-semibold text-gray-900">Location / Site assignments</p>
                        <p className="mt-1 text-xs text-gray-500">Use All Sites when the patrol applies to the entire Location.</p>
                        <div className="mt-3 grid gap-2 sm:grid-cols-[1fr_1fr_auto]">
                            <select value={locationId} onChange={(e) => { setLocationId(e.target.value); setSiteId('') }} className="h-10 rounded-lg border border-gray-300 bg-white px-3 text-sm"><option value="">Select Location...</option>{locations.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select>
                            <select value={siteId} disabled={!locationId} onChange={(e) => setSiteId(e.target.value)} className="h-10 rounded-lg border border-gray-300 bg-white px-3 text-sm disabled:bg-gray-50"><option value="">All Sites</option>{(sitesQuery.data ?? []).map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select>
                            <button type="button" disabled={!locationId} onClick={addAssignment} className="h-10 rounded-lg border border-gray-300 px-3 text-xs font-semibold text-gray-700 disabled:opacity-40">Add</button>
                        </div>
                        <div className="mt-3 flex flex-wrap gap-2">{assignments.map((item) => <button type="button" key={`${item.locationId}:${item.siteId ?? 'all'}`} onClick={() => setAssignments((current) => current.filter((candidate) => candidate !== item))} className="rounded-full bg-gray-100 px-3 py-1 text-xs text-gray-600 hover:bg-gray-200">{item.locationName}{item.siteName ? ` · ${item.siteName}` : ' · All Sites'} ×</button>)}</div>
                    </section>

                    {error && <div className="rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}
                </div>
                <div className="flex justify-end gap-3 border-t border-gray-200 px-6 py-4"><button type="button" onClick={onClose} className="h-10 rounded-lg border border-gray-300 px-4 text-sm font-semibold text-gray-700">Cancel</button><button type="submit" disabled={isSaving} className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white disabled:opacity-50">{isSaving ? 'Saving...' : template ? 'Save Changes' : 'Create Patrol'}</button></div>
            </form>
        </div>
    )
}

function Message({ children }: { children: ReactNode }) {
    return <div className="px-6 py-14 text-center text-sm text-gray-500">{children}</div>
}

function StatusBadge({ status }: { status: ClientPatrolTemplateStatus }) {
    return <span className={['rounded-full px-2 py-0.5 text-[11px] font-semibold', status === 'ACTIVE' ? 'bg-green-50 text-green-700' : 'bg-gray-100 text-gray-600'].join(' ')}>{status === 'ACTIVE' ? 'Active' : 'Archived'}</span>
}

function RequirementCheckbox({ label, checked, onChange }: { label: string; checked: boolean; onChange: (checked: boolean) => void }) {
    return (
        <label className="flex items-center gap-2 text-xs text-gray-600">
            <input type="checkbox" checked={checked} onChange={(event) => onChange(event.target.checked)} />
            {label}
        </label>
    )
}
