import type { ReactNode } from 'react'

import {
    useEffect,
    useState,
} from 'react'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../../auth/hooks/useAuth'
import {
    useBillingSettings,
    useUpdateBillingSettings,
} from '../hooks/useBillingSettings'
import type {
    UpdateCompanyBillingSettingsRequest,
} from '../types'

const emptyForm: UpdateCompanyBillingSettingsRequest = {
    legalName: null,
    addressLine1: null,
    addressLine2: null,
    city: null,
    state: null,
    postalCode: null,
    country: null,
    phone: null,
    billingEmail: null,
    logoUrl: null,
    invoicePrefix: 'INV',
    defaultDueDays: 30,
    invoiceFooter: null,
    paymentInstructions: null,
}

export function BillingSettingsPage() {
    const { hasPermission } = useAuth()
    const settingsQuery = useBillingSettings()
    const updateMutation = useUpdateBillingSettings()
    const [form, setForm] = useState(emptyForm)

    useEffect(() => {
        if (!settingsQuery.data) return
        const { id: _id, companyId: _companyId, ...values } = settingsQuery.data
        setForm(values)
    }, [settingsQuery.data])

    if (settingsQuery.isLoading) {
        return <div className="py-16 text-center text-sm text-gray-500">Loading Billing Settings...</div>
    }

    if (settingsQuery.isError) {
        return <ErrorBanner message={errorMessage(settingsQuery.error, 'Unable to load Billing Settings.')} />
    }

    const canUpdate = hasPermission('billing.settings.update')

    const set = <K extends keyof UpdateCompanyBillingSettingsRequest>(
        key: K,
        value: UpdateCompanyBillingSettingsRequest[K],
    ) => setForm((current) => ({ ...current, [key]: value }))

    return (
        <section className="mx-auto max-w-5xl space-y-6">
            <div>
                <p className="text-sm font-semibold text-blue-700">Billing</p>
                <h1 className="mt-1 text-2xl font-semibold text-gray-900">Company Billing Settings</h1>
                <p className="mt-2 max-w-3xl text-sm text-gray-500">
                    These defaults are snapshotted into new invoices. Editing them later will not rewrite historical invoice PDFs.
                </p>
            </div>

            {updateMutation.isError && (
                <ErrorBanner message={errorMessage(updateMutation.error, 'Unable to save Billing Settings.')} />
            )}

            {updateMutation.isSuccess && (
                <div className="rounded-xl border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-800">
                    Billing Settings saved.
                </div>
            )}

            <div className="rounded-xl border border-gray-200 bg-white shadow-xs">
                <Section title="Business identity" description="Seller information printed on newly generated invoices.">
                    <Field label="Legal / billing name">
                        <Input value={form.legalName ?? ''} disabled={!canUpdate} onChange={(v) => set('legalName', nullable(v))} />
                    </Field>
                    <Field label="Billing email">
                        <Input value={form.billingEmail ?? ''} disabled={!canUpdate} onChange={(v) => set('billingEmail', nullable(v))} />
                    </Field>
                    <Field label="Phone">
                        <Input value={form.phone ?? ''} disabled={!canUpdate} onChange={(v) => set('phone', nullable(v))} />
                    </Field>
                    <Field label="Logo URL" hint="Stored for future branding/upload integration. Invalid/unavailable logos do not change historical financial data.">
                        <Input value={form.logoUrl ?? ''} disabled={!canUpdate} onChange={(v) => set('logoUrl', nullable(v))} />
                    </Field>
                </Section>

                <Section title="Billing address" description="Company address displayed on invoice PDFs.">
                    <Field label="Address line 1">
                        <Input value={form.addressLine1 ?? ''} disabled={!canUpdate} onChange={(v) => set('addressLine1', nullable(v))} />
                    </Field>
                    <Field label="Address line 2">
                        <Input value={form.addressLine2 ?? ''} disabled={!canUpdate} onChange={(v) => set('addressLine2', nullable(v))} />
                    </Field>
                    <div className="grid gap-4 sm:grid-cols-2">
                        <Field label="City"><Input value={form.city ?? ''} disabled={!canUpdate} onChange={(v) => set('city', nullable(v))} /></Field>
                        <Field label="State"><Input value={form.state ?? ''} disabled={!canUpdate} onChange={(v) => set('state', nullable(v))} /></Field>
                        <Field label="Postal code"><Input value={form.postalCode ?? ''} disabled={!canUpdate} onChange={(v) => set('postalCode', nullable(v))} /></Field>
                        <Field label="Country"><Input value={form.country ?? ''} disabled={!canUpdate} onChange={(v) => set('country', nullable(v))} /></Field>
                    </div>
                </Section>

                <Section title="Invoice defaults" description="Applied when a new Draft invoice is generated.">
                    <div className="grid gap-4 sm:grid-cols-2">
                        <Field label="Invoice prefix" hint="Example: INV, ACME-INV">
                            <Input value={form.invoicePrefix} disabled={!canUpdate} onChange={(v) => set('invoicePrefix', v.toUpperCase())} />
                        </Field>
                        <Field label="Default due days" hint="0 means due on invoice date.">
                            <input
                                type="number"
                                min={0}
                                max={365}
                                value={form.defaultDueDays}
                                disabled={!canUpdate}
                                onChange={(event) => set('defaultDueDays', Number(event.target.value))}
                                className={inputClass}
                            />
                        </Field>
                    </div>
                    <Field label="Payment instructions">
                        <textarea value={form.paymentInstructions ?? ''} disabled={!canUpdate} onChange={(event) => set('paymentInstructions', nullable(event.target.value))} rows={4} className={inputClass} />
                    </Field>
                    <Field label="Invoice footer">
                        <textarea value={form.invoiceFooter ?? ''} disabled={!canUpdate} onChange={(event) => set('invoiceFooter', nullable(event.target.value))} rows={3} className={inputClass} />
                    </Field>
                </Section>

                {canUpdate && (
                    <div className="flex justify-end border-t border-gray-200 px-6 py-4">
                        <button
                            type="button"
                            disabled={updateMutation.isPending}
                            onClick={() => updateMutation.mutate(form)}
                            className="inline-flex h-10 items-center justify-center rounded-lg bg-blue-700 px-4 text-sm font-semibold text-white shadow-xs hover:bg-blue-800 disabled:opacity-50"
                        >
                            {updateMutation.isPending ? 'Saving...' : 'Save Billing Settings'}
                        </button>
                    </div>
                )}
            </div>
        </section>
    )
}

function Section({ title, description, children }: { title: string; description: string; children: ReactNode }) {
    return (
        <section className="space-y-4 border-b border-gray-200 px-6 py-6 last:border-b-0">
            <div>
                <h2 className="text-base font-semibold text-gray-900">{title}</h2>
                <p className="mt-1 text-sm text-gray-500">{description}</p>
            </div>
            {children}
        </section>
    )
}

function Field({ label, hint, children }: { label: string; hint?: string; children: ReactNode }) {
    return (
        <label className="block">
            <span className="text-sm font-medium text-gray-700">{label}</span>
            <div className="mt-1.5">{children}</div>
            {hint && <span className="mt-1 block text-xs text-gray-500">{hint}</span>}
        </label>
    )
}

function Input({ value, disabled, onChange }: { value: string; disabled: boolean; onChange: (value: string) => void }) {
    return <input value={value} disabled={disabled} onChange={(event) => onChange(event.target.value)} className={inputClass} />
}

const inputClass = 'block h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 shadow-xs outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100 disabled:bg-gray-50 disabled:text-gray-500'
const nullable = (value: string) => value.trim() ? value : null

function ErrorBanner({ message }: { message: string }) {
    return <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{message}</div>
}

function errorMessage(error: unknown, fallback: string) {
    return error instanceof ApiError ? error.message : fallback
}
