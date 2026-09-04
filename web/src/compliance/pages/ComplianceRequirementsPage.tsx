import { useState, type ReactNode } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'

import { useClients } from '@/clients/hooks/useClients'
import { useLocations } from '@/locations/hooks/useLocations'
import { useSites } from '@/sites/hooks/useSites'
import { complianceApi }  from '../api/api'

/**
 * Configures assignment credentials at Location or Site scope.
 *
 * Site requirements are more specific than Location requirements. The backend
 * eligibility engine evaluates both scopes for the target Shift.
 */
export function ComplianceRequirementsPage() {
    const queryClient = useQueryClient()
    const clients = useClients()
    const [clientId, setClientId] = useState('')
    const [locationId, setLocationId] = useState('')
    const [siteId, setSiteId] = useState('')
    const [credentialTypeId, setCredentialTypeId] = useState('')
    const [requirementLevel, setRequirementLevel] = useState('REQUIRED')

    const locations = useLocations(clientId)
    const sites = useSites(locationId)
    const types = useQuery({
        queryKey: ['compliance', 'credential-types'],
        queryFn: complianceApi.types,
    })
    const requirements = useQuery({
        queryKey: ['compliance', 'requirements', locationId, siteId],
        queryFn: () => complianceApi.requirements({ locationId, siteId: siteId || undefined }),
        enabled: Boolean(locationId),
    })

    const create = useMutation({
        mutationFn: () => complianceApi.createRequirement({
            credentialTypeId,
            locationId,
            siteId: siteId || undefined,
            requirementLevel,
        }),
        onSuccess: async () => {
            setCredentialTypeId('')
            await queryClient.invalidateQueries({
                queryKey: ['compliance', 'requirements', locationId, siteId],
            })
        },
    })

    return (
        <section className="mx-auto max-w-6xl space-y-6">
            <header>
                <h1 className="text-2xl font-semibold text-gray-900">Assignment Requirements</h1>
                <p className="mt-1 text-sm text-gray-500">
                    Require credentials for a Location or narrow them to a specific Site.
                </p>
            </header>

            <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
                <div className="grid gap-4 md:grid-cols-3">
                    <Select label="Client" value={clientId} onChange={(value) => {
                        setClientId(value)
                        setLocationId('')
                        setSiteId('')
                    }}>
                        <option value="">Select client</option>
                        {(clients.data ?? []).map((client) => <option key={client.id} value={client.id}>{client.name}</option>)}
                    </Select>

                    <Select label="Location" value={locationId} onChange={(value) => {
                        setLocationId(value)
                        setSiteId('')
                    }}>
                        <option value="">Select location</option>
                        {(locations.data ?? []).map((location) => <option key={location.id} value={location.id}>{location.name}</option>)}
                    </Select>

                    <Select label="Site (optional)" value={siteId} onChange={setSiteId}>
                        <option value="">All sites / Location level</option>
                        {(sites.data ?? []).map((site) => <option key={site.id} value={site.id}>{site.name}</option>)}
                    </Select>
                </div>
            </div>

            {locationId && (
                <div className="rounded-xl border border-gray-200 bg-white p-6 shadow-xs">
                    <h2 className="font-semibold text-gray-900">Add requirement</h2>
                    <div className="mt-4 grid gap-4 md:grid-cols-[1fr_220px_auto] md:items-end">
                        <Select label="Credential" value={credentialTypeId} onChange={setCredentialTypeId}>
                            <option value="">Select credential</option>
                            {(types.data ?? []).filter((type) => type.active).map((type) => (
                                <option key={type.id} value={type.id}>{type.name}</option>
                            ))}
                        </Select>
                        <Select label="Level" value={requirementLevel} onChange={setRequirementLevel}>
                            <option value="REQUIRED">REQUIRED</option>
                            <option value="OPTIONAL">OPTIONAL</option>
                        </Select>
                        <button
                            type="button"
                            disabled={!credentialTypeId || create.isPending}
                            onClick={() => create.mutate()}
                            className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white disabled:opacity-50"
                        >
                            Add requirement
                        </button>
                    </div>
                    {create.isError && (
                        <p className="mt-3 text-sm text-red-600">
                            {create.error instanceof Error ? create.error.message : 'Unable to add requirement.'}
                        </p>
                    )}
                </div>
            )}

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
                <table className="w-full text-left text-sm">
                    <thead className="bg-gray-50 text-gray-600">
                        <tr><th className="px-5 py-3">Credential</th><th>Scope</th><th>Level</th></tr>
                    </thead>
                    <tbody>
                        {(requirements.data ?? []).map((item) => (
                            <tr key={item.id} className="border-t border-gray-100">
                                <td className="px-5 py-4 font-medium">{item.credentialTypeName}</td>
                                <td>{item.siteId ? 'Site' : 'Location'}</td>
                                <td>{item.requirementLevel}</td>
                            </tr>
                        ))}
                    </tbody>
                </table>
                {!locationId && <p className="p-6 text-sm text-gray-500">Select a Location to review its requirements.</p>}
            </div>
        </section>
    )
}

function Select({
    label,
    value,
    onChange,
    children,
}: {
    label: string
    value: string
    onChange: (value: string) => void
    children: ReactNode
}) {
    return (
        <label className="text-sm font-medium text-gray-700">
            {label}
            <select
                className="mt-1 h-10 w-full rounded-lg border border-gray-300 px-3"
                value={value}
                onChange={(event) => onChange(event.target.value)}
            >
                {children}
            </select>
        </label>
    )
}
