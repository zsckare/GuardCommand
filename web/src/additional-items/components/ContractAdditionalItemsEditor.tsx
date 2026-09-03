import { Plus, Trash01 } from '@untitledui/icons'

import { ApiError } from '../../api/apiError' 
import { useAdditionalItems } from '../api/useAdditionalItems'

export type SelectedContractAdditionalItem = {
    additionalItemId: string
    quantity: number
    unitPrice: string
}

type Props = {
    value: Record<string, SelectedContractAdditionalItem>
    onChange: (value: Record<string, SelectedContractAdditionalItem>) => void
}

export function ContractAdditionalItemsEditor({ value, onChange }: Props) {
    const itemsQuery = useAdditionalItems()

    const selectedIds = new Set(Object.keys(value))
    const availableItems = (itemsQuery.data ?? []).filter(
        (item) => !selectedIds.has(item.id),
    )

    function addItem(additionalItemId: string) {
        if (!additionalItemId) {
            return
        }

        onChange({
            ...value,
            [additionalItemId]: {
                additionalItemId,
                quantity: 1,
                unitPrice: '0.00',
            },
        })
    }

    function updateItem(
        additionalItemId: string,
        changes: Partial<SelectedContractAdditionalItem>,
    ) {
        const current = value[additionalItemId]
        if (!current) {
            return
        }

        onChange({
            ...value,
            [additionalItemId]: {
                ...current,
                ...changes,
            },
        })
    }

    function removeItem(additionalItemId: string) {
        const next = { ...value }
        delete next[additionalItemId]
        onChange(next)
    }

    return (
        <div className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-xs">
            <div className="border-b border-gray-200 px-6 py-5">
                <h2 className="text-base font-semibold text-gray-900">
                    Additional Items
                </h2>
                <p className="mt-1 text-sm text-gray-500">
                    Add reusable billable items and define the quantity and unit price for this contract version.
                </p>
            </div>

            <div className="space-y-5 px-6 py-6">
                {itemsQuery.isLoading && (
                    <p className="text-sm text-gray-500">Loading Additional Items...</p>
                )}

                {itemsQuery.isError && (
                    <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3">
                        <p className="text-sm font-semibold text-red-800">
                            Unable to load Additional Items
                        </p>
                        <p className="mt-1 text-sm text-red-700">
                            {itemsQuery.error instanceof ApiError
                                ? itemsQuery.error.message
                                : 'An unexpected error occurred.'}
                        </p>
                    </div>
                )}

                {!itemsQuery.isLoading && !itemsQuery.isError && (
                    <div className="flex flex-col gap-3 sm:flex-row">
                        <select
                            defaultValue=""
                            onChange={(event) => {
                                addItem(event.target.value)
                                event.target.value = ''
                            }}
                            disabled={availableItems.length === 0}
                            className="h-10 flex-1 rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-700 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100 disabled:bg-gray-50 disabled:text-gray-400"
                        >
                            <option value="">
                                {availableItems.length === 0
                                    ? 'All catalog items have been added'
                                    : 'Select an Additional Item'}
                            </option>
                            {availableItems.map((item) => (
                                <option key={item.id} value={item.id}>
                                    {item.name}
                                </option>
                            ))}
                        </select>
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
                        {Object.values(value).map((selected) => {
                            const catalogItem = itemsQuery.data?.find(
                                (item) => item.id === selected.additionalItemId,
                            )

                            return (
                                <div
                                    key={selected.additionalItemId}
                                    className="rounded-lg border border-gray-200 p-4"
                                >
                                    <div className="flex items-start justify-between gap-4">
                                        <div className="min-w-0">
                                            <p className="text-sm font-semibold text-gray-900">
                                                {catalogItem?.name ?? 'Additional Item'}
                                            </p>
                                            {catalogItem?.description && (
                                                <p className="mt-1 text-sm text-gray-500">
                                                    {catalogItem.description}
                                                </p>
                                            )}
                                        </div>

                                        <button
                                            type="button"
                                            onClick={() => removeItem(selected.additionalItemId)}
                                            className="inline-flex size-9 shrink-0 items-center justify-center rounded-lg border border-gray-300 bg-white text-gray-500 shadow-xs hover:bg-gray-50 hover:text-gray-700"
                                            aria-label="Remove Additional Item"
                                        >
                                            <Trash01 className="size-4" />
                                        </button>
                                    </div>

                                    <div className="mt-4 grid gap-4 sm:grid-cols-3">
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
                                                    updateItem(selected.additionalItemId, {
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
                                                    updateItem(selected.additionalItemId, {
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
    'h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none focus:border-gray-400 focus:ring-2 focus:ring-gray-100'
