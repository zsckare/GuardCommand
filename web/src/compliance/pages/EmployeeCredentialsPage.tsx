import {
    useState,
} from 'react'

import type {
    ReactNode,
} from 'react'

import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    Link,
    useParams,
} from 'react-router-dom'

import {
    useAuth,
} from '@/auth/hooks/useAuth'

import {
    DatePicker,
} from '@/components/ui/DatePicker'

import {
    useFeedback,
} from '@/components/ui/FeedbackProvider'

import {
    complianceApi,
} from '../api/api'

import type {
    EmployeeCredential,
} from '../types'

type CredentialForm = {
    credentialTypeId: string
    credentialNumber: string
    issuedDate: string
    expirationDate: string
    issuingAuthority: string
    notes: string
}

const emptyForm: CredentialForm = {
    credentialTypeId: '',
    credentialNumber: '',
    issuedDate: '',
    expirationDate: '',
    issuingAuthority: '',
    notes: '',
}

/**
 * Employee credential administration including document storage.
 *
 * Documents are uploaded separately after the credential record exists. The
 * backend stores only metadata/storage keys and keeps the binary behind the
 * ComplianceCredentialFileStorage abstraction.
 */
export function EmployeeCredentialsPage() {
    const {
        employeeId = '',
    } = useParams()

    const queryClient =
        useQueryClient()

    const {
        hasPermission,
    } = useAuth()

    const {
        notify,
    } = useFeedback()

    const canUpdate =
        hasPermission(
            'compliance.credential.update',
        )

    const [
        form,
        setForm,
    ] =
        useState<CredentialForm>(
            emptyForm,
        )

    const [
        uploadingCredentialId,
        setUploadingCredentialId,
    ] =
        useState<string | null>(
            null,
        )

    const credentials =
        useQuery({
            queryKey: [
                'compliance',
                'employee',
                employeeId,
            ],
            queryFn: () =>
                complianceApi.credentials(
                    employeeId,
                ),
            enabled:
                Boolean(employeeId),
        })

    const types =
        useQuery({
            queryKey: [
                'compliance',
                'types',
            ],
            queryFn:
                complianceApi.types,
        })

    const create =
        useMutation({
            mutationFn: () =>
                complianceApi.createCredential({
                    employeeId,
                    ...form,
                }),
            onSuccess: async () => {
                setForm(
                    emptyForm,
                )

                notify({
                    tone: 'success',
                    title:
                        'Credential added',
                    message:
                        'The employee credential is ready for document upload.',
                })

                await refresh()
            },
        })

    const removeDocument =
        useMutation({
            mutationFn: (
                credentialId: string,
            ) =>
                complianceApi
                    .removeCredentialDocument(
                        credentialId,
                    ),
            onSuccess: async () => {
                notify({
                    tone: 'success',
                    title:
                        'Document removed',
                    message:
                        'The credential record was preserved.',
                })

                await refresh()
            },
        })

    async function refresh() {
        await queryClient.invalidateQueries({
            queryKey: [
                'compliance',
                'employee',
                employeeId,
            ],
        })
    }

    async function uploadDocument(
        credential:
            EmployeeCredential,
        file: File,
    ) {
        setUploadingCredentialId(
            credential.id,
        )

        try {
            await complianceApi
                .uploadCredentialDocument(
                    credential.id,
                    file,
                )

            notify({
                tone: 'success',
                title:
                    credential.hasDocument
                        ? 'Document replaced'
                        : 'Document uploaded',
                message:
                    file.name,
            })

            await refresh()
        } finally {
            setUploadingCredentialId(
                null,
            )
        }
    }

    async function downloadDocument(
        credential:
            EmployeeCredential,
    ) {
        const blob =
            await complianceApi
                .credentialDocument(
                    credential.id,
                )

        const url =
            URL.createObjectURL(
                blob,
            )

        const anchor =
            document.createElement(
                'a',
            )

        anchor.href = url
        anchor.download =
            credential.originalFileName ??
            'credential-document'
        anchor.click()

        URL.revokeObjectURL(
            url,
        )
    }

    return (
        <section className="mx-auto max-w-5xl space-y-6">
            <Link
                to={`/employees/${employeeId}`}
                className="text-sm font-semibold text-gray-600 hover:text-gray-900"
            >
                ← Employee
            </Link>

            <header>
                <h1 className="text-2xl font-semibold text-gray-950">
                    Employee Credentials
                </h1>
                <p className="mt-1 text-sm text-gray-500">
                    Licenses, certifications, expiration status and supporting documents used by Scheduling Eligibility.
                </p>
            </header>

            {canUpdate && (
                <div className="rounded-xl border border-gray-200 bg-white p-5">
                    <h2 className="font-semibold text-gray-950">
                        Add credential
                    </h2>

                    <div className="mt-4 grid gap-4 md:grid-cols-2 lg:grid-cols-3">
                        <Field label="Credential Type">
                            <select
                                className={inputClasses}
                                value={
                                    form.credentialTypeId
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setForm({
                                        ...form,
                                        credentialTypeId:
                                            event.target.value,
                                    })
                                }
                            >
                                <option value="">
                                    Select Credential Type
                                </option>
                                {(types.data ?? []).map(
                                    (type) => (
                                        <option
                                            key={
                                                type.id
                                            }
                                            value={
                                                type.id
                                            }
                                        >
                                            {type.name}
                                        </option>
                                    ),
                                )}
                            </select>
                        </Field>

                        <Field label="Credential number">
                            <input
                                className={inputClasses}
                                value={
                                    form.credentialNumber
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setForm({
                                        ...form,
                                        credentialNumber:
                                            event.target.value,
                                    })
                                }
                            />
                        </Field>

                        <Field label="Issuing authority">
                            <input
                                className={inputClasses}
                                value={
                                    form.issuingAuthority
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setForm({
                                        ...form,
                                        issuingAuthority:
                                            event.target.value,
                                    })
                                }
                            />
                        </Field>

                        <Field label="Issued date">
                            <DatePicker
                                value={
                                    form.issuedDate
                                }
                                max={
                                    form.expirationDate ||
                                    undefined
                                }
                                onChange={(
                                    value,
                                ) =>
                                    setForm({
                                        ...form,
                                        issuedDate:
                                            value,
                                    })
                                }
                                ariaLabel="Credential issued date"
                            />
                        </Field>

                        <Field label="Expiration date">
                            <DatePicker
                                value={
                                    form.expirationDate
                                }
                                min={
                                    form.issuedDate ||
                                    undefined
                                }
                                onChange={(
                                    value,
                                ) =>
                                    setForm({
                                        ...form,
                                        expirationDate:
                                            value,
                                    })
                                }
                                ariaLabel="Credential expiration date"
                            />
                        </Field>

                        <Field label="Notes">
                            <input
                                className={inputClasses}
                                value={
                                    form.notes
                                }
                                onChange={(
                                    event,
                                ) =>
                                    setForm({
                                        ...form,
                                        notes:
                                            event.target.value,
                                    })
                                }
                            />
                        </Field>
                    </div>

                    {create.isError && (
                        <p className="mt-3 text-sm text-red-600">
                            Unable to add Credential. Verify required dates and duplicate records.
                        </p>
                    )}

                    <button
                        type="button"
                        disabled={
                            !form.credentialTypeId ||
                            create.isPending
                        }
                        onClick={() =>
                            create.mutate()
                        }
                        className="mt-4 rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"
                    >
                        {create.isPending
                            ? 'Adding...'
                            : 'Add Credential'}
                    </button>
                </div>
            )}

            <div className="grid gap-4">
                {(credentials.data ?? []).map(
                    (credential) => (
                        <CredentialCard
                            key={
                                credential.id
                            }
                            credential={
                                credential
                            }
                            canUpdate={
                                canUpdate
                            }
                            uploading={
                                uploadingCredentialId ===
                                credential.id
                            }
                            removing={
                                removeDocument.isPending
                            }
                            onUpload={(
                                file,
                            ) =>
                                uploadDocument(
                                    credential,
                                    file,
                                )
                            }
                            onDownload={() =>
                                downloadDocument(
                                    credential,
                                )
                            }
                            onRemove={() =>
                                removeDocument.mutate(
                                    credential.id,
                                )
                            }
                        />
                    ),
                )}
            </div>
        </section>
    )
}

function CredentialCard({
    credential,
    canUpdate,
    uploading,
    removing,
    onUpload,
    onDownload,
    onRemove,
}: {
    credential:
        EmployeeCredential
    canUpdate: boolean
    uploading: boolean
    removing: boolean
    onUpload:
        (file: File) => void
    onDownload: () => void
    onRemove: () => void
}) {
    return (
        <article className="rounded-xl border border-gray-200 bg-white p-5">
            <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <h2 className="font-semibold text-gray-950">
                        {credential.credentialTypeName}
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        {credential.credentialNumber ||
                            'No credential number'}
                        {' · '}
                        {credential.issuingAuthority ||
                            'No issuing authority'}
                    </p>
                </div>

                <StatusBadge
                    status={
                        credential.status
                    }
                />
            </div>

            <div className="mt-4 grid gap-3 text-sm sm:grid-cols-3">
                <Info
                    label="Issued"
                    value={
                        credential.issuedDate ??
                        '—'
                    }
                />
                <Info
                    label="Expires"
                    value={
                        credential.expirationDate ??
                        '—'
                    }
                />
                <Info
                    label="Document"
                    value={
                        credential.originalFileName ??
                        'No document'
                    }
                />
            </div>

            {credential.notes && (
                <p className="mt-4 rounded-lg bg-gray-50 px-3 py-2 text-sm text-gray-700">
                    {credential.notes}
                </p>
            )}

            <div className="mt-4 flex flex-wrap gap-2 border-t border-gray-100 pt-4">
                {credential.hasDocument && (
                    <button
                        type="button"
                        onClick={
                            onDownload
                        }
                        className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50"
                    >
                        View / Download
                    </button>
                )}

                {canUpdate && (
                    <label className="cursor-pointer rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50">
                        {uploading
                            ? 'Uploading...'
                            : credential.hasDocument
                                ? 'Replace Document'
                                : 'Upload Document'}
                        <input
                            type="file"
                            accept="application/pdf,image/jpeg,image/png"
                            disabled={
                                uploading
                            }
                            className="hidden"
                            onChange={(
                                event,
                            ) => {
                                const file =
                                    event.target
                                        .files?.[0]

                                if (file) {
                                    onUpload(
                                        file,
                                    )
                                }

                                event.target.value =
                                    ''
                            }}
                        />
                    </label>
                )}

                {canUpdate &&
                    credential.hasDocument && (
                    <button
                        type="button"
                        onClick={
                            onRemove
                        }
                        disabled={
                            removing
                        }
                        className="rounded-lg border border-red-200 bg-white px-3 py-2 text-sm font-semibold text-red-700 hover:bg-red-50 disabled:opacity-50"
                    >
                        Remove Document
                    </button>
                )}
            </div>

            <p className="mt-3 text-xs text-gray-400">
                PDF, JPEG or PNG · maximum 10 MB
            </p>
        </article>
    )
}

function Field({
    label,
    children,
}: {
    label: string
    children: ReactNode
}) {
    return (
        <label className="block">
            <span className="mb-1 block text-sm font-medium text-gray-700">
                {label}
            </span>
            {children}
        </label>
    )
}

function Info({
    label,
    value,
}: {
    label: string
    value: string
}) {
    return (
        <div>
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-400">
                {label}
            </p>
            <p className="mt-1 text-gray-700">
                {value}
            </p>
        </div>
    )
}

function StatusBadge({
    status,
}: {
    status: string
}) {
    const classes =
        status === 'ACTIVE'
            ? 'bg-emerald-50 text-emerald-700'
            : status === 'EXPIRING_SOON'
                ? 'bg-amber-50 text-amber-700'
                : 'bg-red-50 text-red-700'

    return (
        <span
            className={`w-fit rounded-full px-3 py-1 text-xs font-semibold ${classes}`}
        >
            {status.replaceAll(
                '_',
                ' ',
            )}
        </span>
    )
}

const inputClasses =
    'h-11 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 outline-none focus:border-brand-500'
