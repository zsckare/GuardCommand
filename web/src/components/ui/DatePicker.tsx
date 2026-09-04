import {
    useEffect,
    useMemo,
    useRef,
    useState,
} from 'react'

import {
    Calendar,
    ChevronLeft,
    ChevronRight,
} from '@untitledui/icons'

type DatePickerProps = {
    value: string
    onChange: (value: string) => void
    disabled?: boolean
    placeholder?: string
    min?: string
    max?: string
    ariaLabel?: string
}

const weekdayLabels = [
    'Su',
    'Mo',
    'Tu',
    'We',
    'Th',
    'Fr',
    'Sa',
]

export function DatePicker({
    value,
    onChange,
    disabled = false,
    placeholder = 'Select date',
    min,
    max,
    ariaLabel,
}: DatePickerProps) {
    const [open, setOpen] = useState(false)
    const rootRef = useRef<HTMLDivElement>(null)

    const selectedDate =
        parseDateValue(value)

    const [visibleMonth, setVisibleMonth] =
        useState(() =>
            startOfMonth(
                selectedDate ??
                new Date(),
            ),
        )

    useEffect(
        () => {
            if (selectedDate) {
                setVisibleMonth(
                    startOfMonth(
                        selectedDate,
                    ),
                )
            }
        },
        [value],
    )

    useEffect(
        () => {
            function handlePointerDown(
                event: MouseEvent,
            ) {
                if (
                    rootRef.current &&
                    !rootRef.current.contains(
                        event.target as Node,
                    )
                ) {
                    setOpen(false)
                }
            }

            document.addEventListener(
                'mousedown',
                handlePointerDown,
            )

            return () =>
                document.removeEventListener(
                    'mousedown',
                    handlePointerDown,
                )
        },
        [],
    )

    const days =
        useMemo(
            () =>
                calendarDays(
                    visibleMonth,
                ),
            [visibleMonth],
        )

    return (
        <div
            ref={rootRef}
            className="relative"
        >
            <button
                type="button"
                disabled={disabled}
                aria-label={ariaLabel}
                onClick={() =>
                    setOpen(
                        (current) =>
                            !current,
                    )
                }
                className="flex h-11 w-full items-center gap-2 rounded-lg border border-gray-300 bg-white px-3 text-left text-sm shadow-xs outline-none transition hover:border-gray-400 focus:border-brand-500 focus:ring-4 focus:ring-brand-100 disabled:cursor-not-allowed disabled:bg-gray-50 disabled:text-gray-500"
            >
                <Calendar className="size-5 shrink-0 text-gray-500" />

                <span
                    className={
                        value
                            ? 'text-gray-900'
                            : 'text-gray-500'
                    }
                >
                    {selectedDate
                        ? formatDisplayDate(
                            selectedDate,
                        )
                        : placeholder}
                </span>
            </button>

            {open && !disabled && (
                <div className="absolute left-0 z-50 mt-2 w-[304px] rounded-xl border border-gray-200 bg-white p-4 shadow-lg">
                    <div className="flex items-center justify-between">
                        <button
                            type="button"
                            aria-label="Previous month"
                            onClick={() =>
                                setVisibleMonth(
                                    addMonths(
                                        visibleMonth,
                                        -1,
                                    ),
                                )
                            }
                            className="flex size-9 items-center justify-center rounded-lg text-gray-500 transition hover:bg-gray-100 hover:text-gray-700"
                        >
                            <ChevronLeft className="size-5" />
                        </button>

                        <div className="text-sm font-semibold text-gray-900">
                            {visibleMonth.toLocaleDateString(
                                'en-US',
                                {
                                    month:
                                        'long',
                                    year:
                                        'numeric',
                                },
                            )}
                        </div>

                        <button
                            type="button"
                            aria-label="Next month"
                            onClick={() =>
                                setVisibleMonth(
                                    addMonths(
                                        visibleMonth,
                                        1,
                                    ),
                                )
                            }
                            className="flex size-9 items-center justify-center rounded-lg text-gray-500 transition hover:bg-gray-100 hover:text-gray-700"
                        >
                            <ChevronRight className="size-5" />
                        </button>
                    </div>

                    <div className="mt-4 grid grid-cols-7 gap-y-1">
                        {weekdayLabels.map(
                            (label) => (
                                <div
                                    key={
                                        label
                                    }
                                    className="flex h-8 items-center justify-center text-xs font-medium text-gray-500"
                                >
                                    {label}
                                </div>
                            ),
                        )}

                        {days.map(
                            (day) => {
                                const dayValue =
                                    formatDateValue(
                                        day,
                                    )

                                const selected =
                                    dayValue ===
                                    value

                                const today =
                                    dayValue ===
                                    formatDateValue(
                                        new Date(),
                                    )

                                const inMonth =
                                    day.getMonth() ===
                                    visibleMonth.getMonth()

                                const selectable =
                                    (!min || dayValue >= min) &&
                                    (!max || dayValue <= max)

                                return (
                                    <button
                                        key={
                                            dayValue
                                        }
                                        type="button"
                                        disabled={!selectable}
                                        onClick={() => {
                                            if (!selectable) {
                                                return
                                            }

                                            onChange(
                                                dayValue,
                                            )
                                            setOpen(
                                                false,
                                            )
                                        }}
                                        className={[
                                            'mx-auto flex size-9 items-center justify-center rounded-full text-sm transition',
                                            selected
                                                ? 'bg-brand-600 font-semibold text-white'
                                                : inMonth
                                                    ? 'text-gray-700 hover:bg-gray-100'
                                                    : 'text-gray-400 hover:bg-gray-50',
                                            today &&
                                            !selected
                                                ? 'font-semibold ring-1 ring-inset ring-brand-600'
                                                : '',
                                            !selectable
                                                ? 'cursor-not-allowed opacity-35 hover:bg-transparent'
                                                : '',
                                        ].join(
                                            ' ',
                                        )}
                                    >
                                        {day.getDate()}
                                    </button>
                                )
                            },
                        )}
                    </div>

                    <div className="mt-3 flex items-center justify-between border-t border-gray-100 pt-3">
                        <button
                            type="button"
                            disabled={
                                (min != null && formatDateValue(new Date()) < min) ||
                                (max != null && formatDateValue(new Date()) > max)
                            }
                            onClick={() => {
                                const today =
                                    new Date()
                                const todayValue =
                                    formatDateValue(today)

                                if (
                                    (min && todayValue < min) ||
                                    (max && todayValue > max)
                                ) {
                                    return
                                }

                                setVisibleMonth(
                                    startOfMonth(
                                        today,
                                    ),
                                )
                                onChange(
                                    todayValue,
                                )
                                setOpen(false)
                            }}
                            className="rounded-lg px-2 py-1.5 text-sm font-semibold text-brand-700 transition hover:bg-brand-50 disabled:cursor-not-allowed disabled:opacity-40"
                        >
                            Today
                        </button>

                        {value && (
                            <button
                                type="button"
                                onClick={() => {
                                    onChange('')
                                    setOpen(false)
                                }}
                                className="rounded-lg px-2 py-1.5 text-sm font-semibold text-gray-600 transition hover:bg-gray-100"
                            >
                                Clear
                            </button>
                        )}
                    </div>
                </div>
            )}
        </div>
    )
}

function parseDateValue(
    value: string,
): Date | null {
    const match =
        /^(\d{4})-(\d{2})-(\d{2})$/
            .exec(value)

    if (!match) {
        return null
    }

    return new Date(
        Number(match[1]),
        Number(match[2]) - 1,
        Number(match[3]),
    )
}

function formatDateValue(
    date: Date,
) {
    const year =
        date.getFullYear()

    const month =
        String(
            date.getMonth() + 1,
        ).padStart(2, '0')

    const day =
        String(
            date.getDate(),
        ).padStart(2, '0')

    return `${year}-${month}-${day}`
}

function formatDisplayDate(
    date: Date,
) {
    return date.toLocaleDateString(
        'en-US',
        {
            month: 'short',
            day: 'numeric',
            year: 'numeric',
        },
    )
}

function startOfMonth(
    date: Date,
) {
    return new Date(
        date.getFullYear(),
        date.getMonth(),
        1,
    )
}

function addMonths(
    date: Date,
    amount: number,
) {
    return new Date(
        date.getFullYear(),
        date.getMonth() +
            amount,
        1,
    )
}

function calendarDays(
    month: Date,
) {
    const first =
        startOfMonth(month)

    const start =
        new Date(
            first.getFullYear(),
            first.getMonth(),
            1 - first.getDay(),
        )

    return Array.from(
        { length: 42 },
        (_, index) =>
            new Date(
                start.getFullYear(),
                start.getMonth(),
                start.getDate() +
                    index,
            ),
    )
}
