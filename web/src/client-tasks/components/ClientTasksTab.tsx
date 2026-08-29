import {
    useState,
} from 'react'

import type {
    Location,
} from '../../locations/types'

import {
    ClientTaskCatalogPanel,
} from './ClientTaskCatalogPanel'

import {
    TaskGroupsPanel,
} from './TaskGroupsPanel'

type Props = {
    clientId: string
    locations: Location[]
    canManage: boolean
}

type TasksSubTab =
    | 'catalog'
    | 'groups'

/**
 * Client-level configuration for reusable operational Tasks.
 *
 * Catalog definitions are the atomic building blocks. Task Groups compose
 * those definitions and scope them to Locations/Sites.
 */
export function ClientTasksTab({
    clientId,
    locations,
    canManage,
}: Props) {
    const [
        activeTab,
        setActiveTab,
    ] =
        useState<TasksSubTab>(
            'catalog',
        )

    return (
        <div className="space-y-5">
            <div className="rounded-xl border border-gray-200 bg-white p-1 shadow-xs">
                <div className="grid grid-cols-2 gap-1">
                    <SubTabButton
                        active={
                            activeTab ===
                            'catalog'
                        }
                        title="Task Catalog"
                        description="Reusable task definitions"
                        onClick={() =>
                            setActiveTab(
                                'catalog',
                            )
                        }
                    />

                    <SubTabButton
                        active={
                            activeTab ===
                            'groups'
                        }
                        title="Task Groups"
                        description="Checklists and Location/Site scope"
                        onClick={() =>
                            setActiveTab(
                                'groups',
                            )
                        }
                    />
                </div>
            </div>

            {activeTab ===
                'catalog' && (
                <ClientTaskCatalogPanel
                    clientId={
                        clientId
                    }
                    canManage={
                        canManage
                    }
                />
            )}

            {activeTab ===
                'groups' && (
                <TaskGroupsPanel
                    clientId={
                        clientId
                    }
                    locations={
                        locations
                    }
                    canManage={
                        canManage
                    }
                />
            )}
        </div>
    )
}

function SubTabButton({
    active,
    title,
    description,
    onClick,
}: {
    active: boolean
    title: string
    description: string
    onClick: () => void
}) {
    return (
        <button
            type="button"
            onClick={
                onClick
            }
            className={[
                'rounded-lg px-4 py-3 text-left transition',
                active
                    ? 'bg-gray-900 text-white'
                    : 'bg-white text-gray-700 hover:bg-gray-50',
            ].join(
                ' ',
            )}
        >
            <span className="block text-sm font-semibold">
                {title}
            </span>

            <span
                className={[
                    'mt-0.5 block text-xs',
                    active
                        ? 'text-gray-300'
                        : 'text-gray-500',
                ].join(
                    ' ',
                )}
            >
                {description}
            </span>
        </button>
    )
}
