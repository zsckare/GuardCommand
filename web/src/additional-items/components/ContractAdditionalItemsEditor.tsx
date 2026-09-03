import { Plus, Trash01 } from '@untitledui/icons'
import { useMemo, useState } from 'react'

import { ApiError } from '../../api/apiError'
import { useLocations } from '../../locations/hooks/useLocations' 
import { useAdditionalItems } from '../api/useAdditionalItems'

/**
 * Editable representation of one Location-scoped Additional Item.
 *
 * The same catalog item may appear at different Locations, so callers should
 * key their Record by buildContractAdditionalItemKey(locationId, itemId).
 */
export type SelectedContractAdditionalItem = {
    locationId: string
    additionalItemId: string
    quantity: number
    unitPrice: string
}

export function buildContractAdditionalItemKey(
    locationId: string,
    additionalItemId: string,
) {
    return `${locationId}:${additionalItemId}`
}

type Props = {
    clientId: string
    value: Record<string, SelectedContractAdditionalItem>
    onChange: (value: Record<string, SelectedContractAdditionalItem>) => void
}

export function ContractAdditionalItemsEditor({
    clientId,
    value,
    onChange,
}: Props) {
    const itemsQuery = useAdditionalItems()
    const locationsQuery = useLocations(clientId)

    const [locationId, setLocationId] = useState('')
    const [additionalItemId, setAdditionalItemId] = useState('')

    const locations = locationsQuery.data ?? []
    const catalogItems = itemsQuery.data ?? []

    const selectedKeys = useMemo(
        () => new Set(Object.keys(value)),
        [value],
    )

    const availableItems = useMemo(() => {
        if (!locationId) {
            return catalogItems
        }

        return catalogItems.filter(
            (item) =>
                !selectedKeys.has(
                    buildContractAdditionalItemKey(locationId, item.id),
                ),
        )
    }, [catalogItems, locationId, selectedKeys])

    function addItem() {
        if (!locationId || !additionalItemId) {
            return
        }

        const key = buildContractAdditionalItemKey(
            locationId,
            additionalItemId,
        )

        if (value[key]) {
            return
        }

        onChange({
            ...value,
            [key]: {
                locationId,
                additionalItemId,
                quantity: 1,
                unitPrice: '0.00',
            },
        })

        setAdditionalItemId('')
    }

    function updateItem(
        key: string,
        changes: Partial<SelectedContractAdditionalItem>,
    ) {
        const current = value[key]
        if (!current) {
            return
        }

        onChange({
            ...value,
            [key]: {
                ...current,
                ...changes,
            },
        })
    }

    function moveItemToLocation(
        key: string,
        nextLocationId: string,
    ) {
        const current = value[key]
        if (!current || !nextLocationId) {
            return
        }

        const nextKey = buildContractAdditionalItemKey(
            nextLocationId,
            current.additionalItemId,
        )

        if (nextKey !== key && value[nextKey]) {
            return
        }

        const next = { ...value }
        delete next[key]
        next[nextKey] = {
            ...current,
            locationId: nextLocationId,
        }
        onChange(next)
    }

    function removeItem(key: string) {
        const next = { ...value }
        delete next[key]
        onChange(next)
    }

    const loading =
        itemsQuery.isLoading || locationsQuery.isLoading

    const loadError =
        itemsQuery.isError
            ? itemsQuery.error
            : locationsQuery.isError
                ? locationsQuery.error
                : null

    return (
        <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
            <div className="border-b border-gray-200 px-6 py-5">
                <h2 className="text-base font-semibold text-gray-900">
                    Additional Items
                </h2>
                <p className="mt-1 text-sm text-gray-500">
                    Configure billable items by Location. Sites inherit the Additional Items configured for their Location.
                </p>
            </div>

            <div className="space-y-5 px-6 py-6">
                {loading && (
                    <p className="text-sm text-gray-500">
                        Loading Locations and Additional Items...
                    </p>
                )}

                {loadError && (
                    <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3">
                        <p className="text-sm font-semibold text-red-800">
                            Unable to load Additional Items configuration
                        </p>
                        <p className="mt-1 text-sm text-red-700">
                            {loadError instanceof ApiError
                                ? loadError.message
                                : 'An unexpected error occurred.'}
                        </p>
                    </div>
                )}

                {!loading && !loadError && (
                    <div className="grid gap-3 lg:grid-cols-[minmax(0,1fr)_minmax(0,1fr)_auto]">
                        <select
                            value={locationId}
                            onChange={(event) => {
                                setLocationId(event.target.value)
                                setAdditionalItemId('')
                            }}
                            className={inputClassName}
                        >
                            <option value="">Select a Location</option>
                            {locations.map((location) => (
                                <option key={location.id} value={location.id}>
                                    {location.name}
                                </option>
                            ))}
                        </select>

                        <select
                            value={additionalItemId}
                            onChange={(event) => setAdditionalItemId(event.target.value)}
                            disabled={!locationId || availableItems.length === 0}
                            className={inputClassName}
                        >
                            <option value="">
                                {!locationId
                                    ? 'Select a Location first'
                                    : availableItems.length === 0
                                        ? 'All items added to this Location'
                                        : 'Select an Additional Item'}
                            </option>
                            {availableItems.map((item) => (
                                <option key={item.id} value={item.id}>
                                    {item.name}
                                </option>
                            ))}
                        </select>

                        <button
                            type="button"
                            onClick={addItem}
                            disabled={!locationId || !additionalItemId}
                            className="inline-flex h-10 items-center justify-center gap-2 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white shadow-xs hover:bg-gray-800 disabled:cursor-not-allowed disabled:bg-gray-300"
                        >
                            <Plus className="size-4" />
                            Add
                        </button>
                    </div>
                )}

                {Object.keys(value).length === 0 ? (
                    <div className="rounded-lg border border-dashed border-gray-300 px-4 py-8 text-center">
                        <Plus className="mx-auto size-5 text-gray-400" />
                        <p className="mt-2 text-sm font-medium text-gray-700">
                            No Additional Items selected
                        </p>
                    </div>
                ) : (
                    <div className="space-y-3">
                        {Object.entries(value).map(([key, selected]) => {
                            const catalogItem = catalogItems.find(
                                (item) => item.id === selected.additionalItemId,
                            )
                            const location = locations.find(
                                (candidate) => candidate.id === selected.locationId,
                            )

                            return (
                                <div
                                    key={key}
                                    className="rounded-lg border border-gray-200 p-4"
                                >
                                    <div className="flex items-start justify-between gap-4">
                                        <div className="min-w-0">
                                            <div className="flex flex-wrap items-center gap-2">
                                                <p className="text-sm font-semibold text-gray-900">
                                                    {catalogItem?.name ?? 'Additional Item'}
                                                </p>
                                                <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-600">
                                                    {location?.name ?? 'Location unavailable'}
                                                </span>
                                            </div>
                                            {catalogItem?.description && (
                                                <p className="mt-1 text-sm text-gray-500">
                                                    {catalogItem.description}
                                                </p>
                                            )}
                                        </div>

                                        <button
                                            type="button"
                                            onClick={() => removeItem(key)}
                                            className="inline-flex size-9 shrink-0 items-center justify-center rounded-lg border border-gray-300 bg-white text-gray-500 shadow-xs hover:bg-gray-50 hover:text-gray-700"
                                            aria-label="Remove Additional Item"
                                        >
                                            <Trash01 className="size-4" />
                                        </button>
                                    </div>

                                    <div className="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                                        <label className="block">
                                            <span className="mb-1.5 block text-sm font-medium text-gray-700">
                                                Location
                                            </span>
                                            <select
                                                value={selected.locationId}
                                                onChange={(event) =>
                                                    moveItemToLocation(key, event.target.value)
                                                }
                                                className={inputClassName}
                                            >
                                                <option value="">Assign a Location</option>
                                                {locations.map((candidate) => {
                                                    const targetKey =
                                                        buildContractAdditionalItemKey(
                                                            candidate.id,
                                                            selected.additionalItemId,
                                                        )
                                                    const alreadyUsed =
                                                        targetKey !== key && Boolean(value[targetKey])

                                                    return (
                                                        <option
                                                            key={candidate.id}
                                                            value={candidate.id}
                                                            disabled={alreadyUsed}
                                                        >
                                                            {candidate.name}
                                                        </option>
                                                    )
                                                })}
                                            </select>
                                        </label>

                                        <label className="block">
                                            <span className="mb-1.5 block text-sm font-medium text-gray-700">
                                                Quantity
                                            </span>
                                            <input
                                                type="number"
                                                min={1}
                                                step={1}
                                                value={selected.quantity}
                                                onChange={(event) =>
                                                    updateItem(key, {
                                                        quantity: Number(event.target.value),
                                                    })
                                                }
                                                className={inputClassName}
                                            />
                                        </label>

                                        <label className="block">
                                            <span className="mb-1.5 block text-sm font-medium text-gray-700">
                                                Unit price
                                            </span>
                                            <input
                                                type="number"
                                                min={0}
                                                step="0.01"
                                                value={selected.unitPrice}
                                                onChange={(event) =>
                                                    updateItem(key, {
                                                        unitPrice: event.target.value,
                                                    })
                                                }
                                                className={inputClassName}
                                            />
                                        </label>

                                        <div>
                                            <span className="mb-1.5 block text-sm font-medium text-gray-700">
                                                Line total
                                            </span>
                                            <div className="flex h-10 items-center rounded-lg bg-gray-50 px-3 text-sm font-semibold text-gray-900">
                                                {formatCurrency(
                                                    selected.quantity * Number(selected.unitPrice || 0),
                                                )}
                                            </div>
                                        </div>
                                    </div>
                                </div>
                            )
                        })}
                    </div>
                )}
            </div>
        </div>
    )
}

function formatCurrency(value: number) {
    return new Intl.NumberFormat('en-US', {
        style: 'currency',
        currency: 'USD',
    }).format(Number.isFinite(value) ? value : 0)
}

const inputClassName =
    'h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100 disabled:bg-gray-50 disabled:text-gray-400'
