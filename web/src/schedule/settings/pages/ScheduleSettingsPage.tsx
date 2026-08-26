// src/schedule/settings/pages/ScheduleSettingsPage.tsx

import {
    useSearchParams,
} from 'react-router-dom'

import {
    BreakTypesTab,
} from '../components/BreakTypesTab'

import {
    GeneralScheduleSettingsTab,
} from '../components/GeneralScheduleSettingsTab'

type ScheduleSettingsTab =
    | 'general'
    | 'break-types'

export function ScheduleSettingsPage() {

    const [
        searchParams,
        setSearchParams,
    ] = useSearchParams()

    const activeTab =
        parseTab(
            searchParams.get(
                'tab',
            ),
        )

    function changeTab(
        tab: ScheduleSettingsTab,
    ) {
        setSearchParams({
            tab,
        })
    }

    return (
        <section className="mx-auto max-w-5xl">

            <div className="mb-8">

                <h1 className="text-2xl font-semibold text-gray-900">
                    Schedule Settings
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Configure company-wide schedule
                    behavior and defaults.
                </p>

            </div>

            <div className="mb-6 border-b border-gray-200">

                <nav
                    className="-mb-px flex gap-6"
                    aria-label="Schedule settings tabs"
                >

                    <TabButton
                        active={
                            activeTab ===
                            'general'
                        }
                        onClick={() =>
                            changeTab(
                                'general',
                            )
                        }
                    >
                        General
                    </TabButton>

                    <TabButton
                        active={
                            activeTab ===
                            'break-types'
                        }
                        onClick={() =>
                            changeTab(
                                'break-types',
                            )
                        }
                    >
                        Break Types
                    </TabButton>

                </nav>

            </div>

            {activeTab ===
                'general' && (
                    <GeneralScheduleSettingsTab />
                )}

            {activeTab ===
                'break-types' && (
                    <BreakTypesTab />
                )}

        </section>
    )
}

function TabButton({
    active,
    onClick,
    children,
}: {
    active: boolean
    onClick: () => void
    children: React.ReactNode
}) {

    return (
        <button
            type="button"
            onClick={onClick}
            className={[
                'border-b-2 px-1 pb-3 text-sm font-semibold transition-colors',

                active
                    ? 'border-gray-900 text-gray-900'
                    : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700',
            ].join(' ')}
        >
            {children}
        </button>
    )
}

function parseTab(
    value: string | null,
): ScheduleSettingsTab {

    if (
        value ===
        'break-types'
    ) {
        return 'break-types'
    }

    return 'general'
}