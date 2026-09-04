import {
    useEffect,
    useRef,
    useState,
    type ChangeEvent,
    type ReactNode,
} from 'react'

import { useAuth } from '../../auth/hooks/useAuth'
import { useFeedback } from '../../components/ui/FeedbackProvider'
import {
    useBillingLogo,
    useBillingSettings,
    useRemoveBillingLogo,
    useUpdateBillingSettings,
    useUploadBillingLogo,
} from '../hooks/useBillingSettings'
import type {
    UpdateCompanyBillingSettingsRequest,
} from '../types'

const MAX_LOGO_BYTES = 5 * 1024 * 1024
const ALLOWED_LOGO_TYPES = new Set([
    'image/png',
    'image/jpeg',
    'image/webp',
])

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
    invoicePrefix: 'INV',
    defaultDueDays: 30,
    invoiceFooter: null,
    paymentInstructions: null,
}

export function BillingSettingsPage() {
    const { hasPermission } = useAuth()
    const { confirm, notify } = useFeedback()

    const settingsQuery = useBillingSettings()
    const settings = settingsQuery.data
    const logoQuery = useBillingLogo(settings?.hasLogo ?? false)

    const updateMutation = useUpdateBillingSettings()
    const uploadLogoMutation = useUploadBillingLogo()
    const removeLogoMutation = useRemoveBillingLogo()

    const [form, setForm] = useState(emptyForm)
    const [logoPreviewUrl, setLogoPreviewUrl] = useState<string | null>(null)
    const fileInputRef = useRef<HTMLInputElement | null>(null)

    useEffect(() => {
        if (!settings) return

        setForm({
            legalName: settings.legalName,
            addressLine1: settings.addressLine1,
            addressLine2: settings.addressLine2,
            city: settings.city,
            state: settings.state,
            postalCode: settings.postalCode,
            country: settings.country,
            phone: settings.phone,
            billingEmail: settings.billingEmail,
            invoicePrefix: settings.invoicePrefix,
            defaultDueDays: settings.defaultDueDays,
            invoiceFooter: settings.invoiceFooter,
            paymentInstructions: settings.paymentInstructions,
        })
    }, [settings])

    useEffect(() => {
        if (!logoQuery.data) {
            setLogoPreviewUrl(null)
            return
        }

        const objectUrl = URL.createObjectURL(logoQuery.data)
        setLogoPreviewUrl(objectUrl)

        return () => {
            URL.revokeObjectURL(objectUrl)
        }
    }, [logoQuery.data])

    if (settingsQuery.isLoading) {
        return (
            <div className="py-16 text-center text-sm text-gray-500">
                Loading Billing Settings...
            </div>
        )
    }

    if (settingsQuery.isError || !settings) {
        return (
            <ErrorBanner
                message={errorMessage(
                    settingsQuery.error,
                    'Unable to load Billing Settings.',
                )}
            />
        )
    }

    const canUpdate = hasPermission('billing.settings.update')
    const logoBusy = uploadLogoMutation.isPending || removeLogoMutation.isPending

    const set = <K extends keyof UpdateCompanyBillingSettingsRequest>(
        key: K,
        value: UpdateCompanyBillingSettingsRequest[K],
    ) => setForm((current) => ({ ...current, [key]: value }))

    const handleLogoSelected = async (
        event: ChangeEvent<HTMLInputElement>,
    ) => {
        const file = event.target.files?.[0]
        event.target.value = ''

        if (!file) return

        if (!ALLOWED_LOGO_TYPES.has(file.type)) {
            notify({
                title: 'Unsupported logo format',
                message: 'Choose a PNG, JPG/JPEG, or WebP image.',
                tone: 'error',
            })
            return
        }

        if (file.size > MAX_LOGO_BYTES) {
            notify({
                title: 'Logo is too large',
                message: 'The maximum logo size is 5 MB.',
                tone: 'error',
            })
            return
        }

        try {
            await uploadLogoMutation.mutateAsync(file)
            notify({
                title: settings.hasLogo ? 'Logo replaced' : 'Logo uploaded',
                message: 'New invoices will snapshot this logo.',
                tone: 'success',
            })
        } catch (error) {
            notify({
                title: 'Unable to upload logo',
                message: errorMessage(error, 'Unable to upload the Billing logo.'),
                tone: 'error',
            })
        }
    }

    const handleRemoveLogo = async () => {
        const confirmed = await confirm({
            title: 'Remove billing logo?',
            description:
                'The logo will no longer be used on newly generated invoices. Historical invoices that already snapshotted this logo will keep it.',
            confirmLabel: 'Remove Logo',
            tone: 'danger',
        })

        if (!confirmed) return

        try {
            await removeLogoMutation.mutateAsync()
            notify({
                title: 'Logo removed',
                message: 'New invoices will use the default GuardCommand mark.',
                tone: 'success',
            })
        } catch (error) {
            notify({
                title: 'Unable to remove logo',
                message: errorMessage(error, 'Unable to remove the Billing logo.'),
                tone: 'error',
            })
        }
    }

    return (
        <section className="mx-auto max-w-5xl space-y-6">
            <div>
                <p className="text-sm font-semibold text-blue-700">Billing</p>
                <h1 className="mt-1 text-2xl font-semibold text-gray-900">
                    Company Billing Settings
                </h1>
                <p className="mt-2 max-w-3xl text-sm text-gray-500">
                    These defaults are snapshotted into new invoices. Editing
                    them later will not rewrite historical invoice PDFs.
                </p>
            </div>

            {updateMutation.isError && (
                <ErrorBanner
                    message={errorMessage(
                        updateMutation.error,
                        'Unable to save Billing Settings.',
                    )}
                />
            )}

            {updateMutation.isSuccess && (
                <div className="rounded-xl border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-800">
                    Billing Settings saved.
                </div>
            )}

            <div className="rounded-xl border border-gray-200 bg-white shadow-xs">
                <Section
                    title="Business identity"
                    description="Seller information printed on newly generated invoices."
                >
                    <Field label="Legal / billing name">
                        <Input
                            value={form.legalName ?? ''}
                            disabled={!canUpdate}
                            onChange={(value) => set('legalName', nullable(value))}
                        />
                    </Field>
                    <Field label="Billing email">
                        <Input
                            value={form.billingEmail ?? ''}
                            disabled={!canUpdate}
                            onChange={(value) => set('billingEmail', nullable(value))}
                        />
                    </Field>
                    <Field label="Phone">
                        <Input
                            value={form.phone ?? ''}
                            disabled={!canUpdate}
                            onChange={(value) => set('phone', nullable(value))}
                        />
                    </Field>

                    <div>
                        <span className="text-sm font-medium text-gray-700">
                            Company logo
                        </span>
                        <div className="mt-2 flex flex-col gap-4 rounded-xl border border-gray-200 bg-gray-50 p-4 sm:flex-row sm:items-center">
                            <div className="flex h-24 w-full items-center justify-center overflow-hidden rounded-lg border border-gray-200 bg-white sm:w-48">
                                {settings.hasLogo ? (
                                    logoQuery.isLoading ? (
                                        <span className="text-xs text-gray-400">
                                            Loading logo...
                                        </span>
                                    ) : logoPreviewUrl ? (
                                        <img
                                            src={logoPreviewUrl}
                                            alt="Company billing logo"
                                            className="max-h-20 max-w-44 object-contain"
                                        />
                                    ) : (
                                        <span className="px-3 text-center text-xs text-red-600">
                                            Unable to preview logo.
                                        </span>
                                    )
                                ) : (
                                    <div className="text-center">
                                        <div className="mx-auto flex h-10 w-10 items-center justify-center rounded-lg bg-blue-950 text-sm font-bold text-white">
                                            GC
                                        </div>
                                        <p className="mt-2 text-xs text-gray-400">
                                            Default mark
                                        </p>
                                    </div>
                                )}
                            </div>

                            <div className="min-w-0 flex-1">
                                <p className="text-sm font-medium text-gray-900">
                                    {settings.hasLogo
                                        ? settings.logoFileName ?? 'Company logo'
                                        : 'No custom logo uploaded'}
                                </p>
                                <p className="mt-1 text-xs text-gray-500">
                                    PNG, JPG/JPEG or WebP. Maximum 5 MB. The image
                                    is stored by GuardCommand and snapshotted by
                                    new invoices.
                                </p>
                                {settings.hasLogo && settings.logoFileSizeBytes != null && (
                                    <p className="mt-1 text-xs text-gray-400">
                                        {formatFileSize(settings.logoFileSizeBytes)}
                                        {settings.logoMimeType
                                            ? ` · ${settings.logoMimeType}`
                                            : ''}
                                    </p>
                                )}

                                {canUpdate && (
                                    <div className="mt-3 flex flex-wrap gap-2">
                                        <input
                                            ref={fileInputRef}
                                            type="file"
                                            accept="image/png,image/jpeg,image/webp"
                                            className="hidden"
                                            onChange={handleLogoSelected}
                                        />
                                        <button
                                            type="button"
                                            disabled={logoBusy}
                                            onClick={() => fileInputRef.current?.click()}
                                            className="inline-flex h-9 items-center justify-center rounded-lg border border-gray-300 bg-white px-3 text-sm font-semibold text-gray-700 shadow-xs hover:bg-gray-50 disabled:opacity-50"
                                        >
                                            {uploadLogoMutation.isPending
                                                ? 'Uploading...'
                                                : settings.hasLogo
                                                    ? 'Replace Logo'
                                                    : 'Upload Logo'}
                                        </button>
                                        {settings.hasLogo && (
                                            <button
                                                type="button"
                                                disabled={logoBusy}
                                                onClick={handleRemoveLogo}
                                                className="inline-flex h-9 items-center justify-center rounded-lg border border-red-200 bg-white px-3 text-sm font-semibold text-red-700 shadow-xs hover:bg-red-50 disabled:opacity-50"
                                            >
                                                {removeLogoMutation.isPending
                                                    ? 'Removing...'
                                                    : 'Remove Logo'}
                                            </button>
                                        )}
                                    </div>
                                )}
                            </div>
                        </div>
                    </div>
                </Section>

                <Section
                    title="Billing address"
                    description="Company address displayed on invoice PDFs."
                >
                    <Field label="Address line 1">
                        <Input
                            value={form.addressLine1 ?? ''}
                            disabled={!canUpdate}
                            onChange={(value) => set('addressLine1', nullable(value))}
                        />
                    </Field>
                    <Field label="Address line 2">
                        <Input
                            value={form.addressLine2 ?? ''}
                            disabled={!canUpdate}
                            onChange={(value) => set('addressLine2', nullable(value))}
                        />
                    </Field>
                    <div className="grid gap-4 sm:grid-cols-2">
                        <Field label="City">
                            <Input
                                value={form.city ?? ''}
                                disabled={!canUpdate}
                                onChange={(value) => set('city', nullable(value))}
                            />
                        </Field>
                        <Field label="State">
                            <Input
                                value={form.state ?? ''}
                                disabled={!canUpdate}
                                onChange={(value) => set('state', nullable(value))}
                            />
                        </Field>
                        <Field label="Postal code">
                            <Input
                                value={form.postalCode ?? ''}
                                disabled={!canUpdate}
                                onChange={(value) => set('postalCode', nullable(value))}
                            />
                        </Field>
                        <Field label="Country">
                            <Input
                                value={form.country ?? ''}
                                disabled={!canUpdate}
                                onChange={(value) => set('country', nullable(value))}
                            />
                        </Field>
                    </div>
                </Section>

                <Section
                    title="Invoice defaults"
                    description="Applied when a new Draft invoice is generated."
                >
                    <div className="grid gap-4 sm:grid-cols-2">
                        <Field label="Invoice prefix" hint="Example: INV, ACME-INV">
                            <Input
                                value={form.invoicePrefix}
                                disabled={!canUpdate}
                                onChange={(value) =>
                                    set('invoicePrefix', value.toUpperCase())
                                }
                            />
                        </Field>
                        <Field
                            label="Default due days"
                            hint="0 means due on invoice date."
                        >
                            <input
                                type="number"
                                min={0}
                                max={365}
                                value={form.defaultDueDays}
                                disabled={!canUpdate}
                                onChange={(event) =>
                                    set('defaultDueDays', Number(event.target.value))
                                }
                                className={inputClass}
                            />
                        </Field>
                    </div>
                    <Field label="Payment instructions">
                        <textarea
                            value={form.paymentInstructions ?? ''}
                            disabled={!canUpdate}
                            onChange={(event) =>
                                set(
                                    'paymentInstructions',
                                    nullable(event.target.value),
                                )
                            }
                            rows={4}
                            className={inputClass}
                        />
                    </Field>
                    <Field label="Invoice footer">
                        <textarea
                            value={form.invoiceFooter ?? ''}
                            disabled={!canUpdate}
                            onChange={(event) =>
                                set('invoiceFooter', nullable(event.target.value))
                            }
                            rows={3}
                            className={inputClass}
                        />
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
                            {updateMutation.isPending
                                ? 'Saving...'
                                : 'Save Billing Settings'}
                        </button>
                    </div>
                )}
            </div>
        </section>
    )
}

function Section({
    title,
    description,
    children,
}: {
    title: string
    description: string
    children: ReactNode
}) {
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

function Field({
    label,
    hint,
    children,
}: {
    label: string
    hint?: string
    children: ReactNode
}) {
    return (
        <label className="block">
            <span className="text-sm font-medium text-gray-700">{label}</span>
            <div className="mt-1.5">{children}</div>
            {hint && (
                <span className="mt-1 block text-xs text-gray-500">{hint}</span>
            )}
        </label>
    )
}

function Input({
    value,
    disabled,
    onChange,
}: {
    value: string
    disabled: boolean
    onChange: (value: string) => void
}) {
    return (
        <input
            value={value}
            disabled={disabled}
            onChange={(event) => onChange(event.target.value)}
            className={inputClass}
        />
    )
}

const inputClass =
    'block min-h-10 w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 shadow-xs outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100 disabled:bg-gray-50 disabled:text-gray-500'

const nullable = (value: string) =>
    value.trim() ? value : null

function formatFileSize(bytes: number): string {
    if (bytes < 1024) return `${bytes} B`
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

function ErrorBanner({ message }: { message: string }) {
    return (
        <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">
            {message}
        </div>
    )
}

function errorMessage(error: unknown, fallback: string) {
    return error instanceof Error ? error.message : fallback
}
