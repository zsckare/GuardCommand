import {
    useEffect,
    useMemo,
    useRef,
    useState,
} from 'react'

import {
    Clock,
} from '@untitledui/icons'

export type TimePickerProps = {
    value: string
    onChange: (value: string) => void
    disabled?: boolean
    intervalMinutes?: number
    placeholder?: string
    useMilitaryTime?: boolean
}

export function TimePicker({
    value,
    onChange,
    disabled = false,
    intervalMinutes = 15,
    placeholder = 'Select time',
    useMilitaryTime = false,
}: TimePickerProps) {
    const [open, setOpen] = useState(false)
    const [inputValue, setInputValue] =
        useState(
            formatTimeForDisplay(value, useMilitaryTime),
        )

    const rootRef =
        useRef<HTMLDivElement>(null)

    useEffect(
        () => {
            setInputValue(
                formatTimeForDisplay(value, useMilitaryTime),
            )
        },
        [value, useMilitaryTime],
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

    const options =
        useMemo(
            () =>
                buildTimeOptions(
                    intervalMinutes,
                    useMilitaryTime,
                ),
            [intervalMinutes, useMilitaryTime],
        )

    function commitInput() {
        const parsed =
            parseDisplayTime(
                inputValue,
            )

        if (parsed) {
            onChange(parsed)
            setInputValue(
                formatTimeForDisplay(parsed, useMilitaryTime),
            )
            return
        }

        setInputValue(
            formatTimeForDisplay(value, useMilitaryTime),
        )
    }

    return (
        <div
            ref={rootRef}
            className="relative"
        >
            <div className="relative">
                <Clock className="pointer-events-none absolute left-3 top-1/2 size-5 -translate-y-1/2 text-gray-500" />

                <input
                    type="text"
                    value={inputValue}
                    disabled={disabled}
                    placeholder={placeholder}
                    onFocus={() =>
                        setOpen(true)
                    }
                    onClick={() =>
                        setOpen(true)
                    }
                    onChange={(
                        event,
                    ) =>
                        setInputValue(
                            event.target.value,
                        )
                    }
                    onBlur={() => {
                        window.setTimeout(
                            commitInput,
                            100,
                        )
                    }}
                    onKeyDown={(
                        event,
                    ) => {
                        if (
                            event.key ===
                            'Enter'
                        ) {
                            event.preventDefault()
                            commitInput()
                            setOpen(false)
                        }

                        if (
                            event.key ===
                            'Escape'
                        ) {
                            setInputValue(
                                formatTimeForDisplay(value, useMilitaryTime),
                            )
                            setOpen(false)
                        }
                    }}
                    className="h-11 w-full rounded-lg border border-gray-300 bg-white py-2.5 pl-10 pr-3 text-sm text-gray-900 shadow-xs outline-none transition placeholder:text-gray-500 hover:border-gray-400 focus:border-brand-500 focus:ring-4 focus:ring-brand-100 disabled:cursor-not-allowed disabled:bg-gray-50 disabled:text-gray-500"
                />
            </div>

            {open && !disabled && (
                <div className="absolute left-0 z-50 mt-2 max-h-64 w-full min-w-[180px] overflow-y-auto rounded-xl border border-gray-200 bg-white p-1.5 shadow-lg">
                    {options.map(
                        (option) => {
                            const selected =
                                option.value ===
                                value

                            return (
                                <button
                                    key={
                                        option.value
                                    }
                                    type="button"
                                    onMouseDown={(
                                        event,
                                    ) =>
                                        event.preventDefault()
                                    }
                                    onClick={() => {
                                        onChange(
                                            option.value,
                                        )
                                        setInputValue(
                                            option.label,
                                        )
                                        setOpen(
                                            false,
                                        )
                                    }}
                                    className={[
                                        'flex w-full items-center justify-between rounded-lg px-3 py-2 text-left text-sm transition',
                                        selected
                                            ? 'bg-brand-50 font-semibold text-brand-700'
                                            : 'text-gray-700 hover:bg-gray-50',
                                    ].join(
                                        ' ',
                                    )}
                                >
                                    {option.label}

                                    {selected && (
                                        <span className="text-brand-600">
                                            ✓
                                        </span>
                                    )}
                                </button>
                            )
                        },
                    )}
                </div>
            )}
        </div>
    )
}

function buildTimeOptions(
    intervalMinutes: number,
    useMilitaryTime: boolean,
) {
    const safeInterval =
        intervalMinutes > 0
            ? intervalMinutes
            : 15

    const result: {
        value: string
        label: string
    }[] = []

    for (
        let minutes = 0;
        minutes < 24 * 60;
        minutes += safeInterval
    ) {
        const hour =
            Math.floor(
                minutes / 60,
            )

        const minute =
            minutes % 60

        const value =
            `${String(hour).padStart(2, '0')}:${String(minute).padStart(2, '0')}`

        result.push({
            value,
            label:
                formatTimeForDisplay(value, useMilitaryTime),
        })
    }

    return result
}

/**
 * Formats a canonical HH:mm value for the current Schedule preference.
 *
 * Formatea un valor canónico HH:mm según la preferencia actual de Schedule.
 *
 * Internal form/API values always remain HH:mm. Military time only changes
 * presentation, never persistence or validation.
 *
 * Los valores internos del formulario/API siempre permanecen HH:mm. El modo
 * militar solo cambia la presentación, nunca persistencia ni validación.
 */
function formatTimeForDisplay(
    value: string,
    useMilitaryTime: boolean,
) {
    const match =
        /^(\d{2}):(\d{2})$/
            .exec(value)

    if (!match) {
        return value
    }

    const hour =
        Number(match[1])

    const minute =
        match[2]

    if (useMilitaryTime) {
        return `${String(hour).padStart(2, '0')}${minute}`
    }

    const period =
        hour >= 12
            ? 'PM'
            : 'AM'

    const displayHour =
        hour % 12 || 12

    return `${String(displayHour).padStart(2, '0')}:${minute} ${period}`
}

function parseDisplayTime(
    value: string,
): string | null {
    const trimmed =
        value.trim()

    const twentyFourHour =
        /^([01]?\d|2[0-3]):([0-5]\d)$/
            .exec(trimmed)

    if (twentyFourHour) {
        return `${String(Number(twentyFourHour[1])).padStart(2, '0')}:${twentyFourHour[2]}`
    }

    const military =
        /^([01]\d|2[0-3])([0-5]\d)$/
            .exec(trimmed)

    if (military) {
        return `${military[1]}:${military[2]}`
    }

    const twelveHour =
        /^(1[0-2]|0?[1-9])(?::([0-5]\d))?\s*(am|pm)$/i
            .exec(trimmed)

    if (!twelveHour) {
        return null
    }

    let hour =
        Number(twelveHour[1])

    const minute =
        twelveHour[2] ??
        '00'

    const period =
        twelveHour[3]
            .toLowerCase()

    if (
        period === 'am' &&
        hour === 12
    ) {
        hour = 0
    }

    if (
        period === 'pm' &&
        hour !== 12
    ) {
        hour += 12
    }

    return `${String(hour).padStart(2, '0')}:${minute}`
}
