// src/schedule/settings/pages/ScheduleSettingsPage.tsx

import {
    GeneralScheduleSettingsTab,
} from '../components/GeneralScheduleSettingsTab'

export function ScheduleSettingsPage() {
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
                <nav className="-mb-px flex gap-6">
                    <button
                        type="button"
                        className="border-b-2 border-gray-900 px-1 pb-3 text-sm font-semibold text-gray-900"
                    >
                        General
                    </button>

                    {/*
           * Future tabs:
           *
           * Breaks
           * Rules
           * Notifications
           * Timekeeping
           */}
                </nav>
            </div>

            <GeneralScheduleSettingsTab />
        </section>
    )
}