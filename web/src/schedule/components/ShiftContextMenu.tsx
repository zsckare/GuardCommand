import {
    useEffect,
    useRef,
} from 'react'

import type {
    Shift,
} from '../types'

type ShiftContextMenuProps = {
    shift: Shift
    x: number
    y: number

    onClose: () => void
    onEdit: (shift: Shift) => void
    onReassignEmployee: (shift: Shift) => void
    coverageNeeded: boolean
    onFindReplacement: (shift: Shift) => void
    onClockIn: (shift: Shift) => void
    onClockOut: (shift: Shift) => void
    onConfirmShift: (shift: Shift) => void
    onCancelShift: (shift: Shift) => void
}

/**
 * Context menu for operational Shift actions.
 *
 * The menu is intentionally state-aware so Schedule only exposes actions that
 * make sense for the current Shift lifecycle. Backend validation remains the
 * final source of truth for every mutation.
 */
export function ShiftContextMenu({
    shift,
    x,
    y,
    onClose,
    onEdit,
    onReassignEmployee,
    coverageNeeded,
    onFindReplacement,
    onClockIn,
    onClockOut,
    onConfirmShift,
    onCancelShift,
}: ShiftContextMenuProps) {
    const menuRef =
        useRef<HTMLDivElement | null>(null)

    useEffect(() => {
        function handlePointerDown(
            event: MouseEvent,
        ) {
            const target =
                event.target as Node

            if (
                menuRef.current &&
                !menuRef.current.contains(
                    target,
                )
            ) {
                onClose()
            }
        }

        function handleKeyDown(
            event: KeyboardEvent,
        ) {
            if (event.key === 'Escape') {
                onClose()
            }
        }

        window.addEventListener(
            'mousedown',
            handlePointerDown,
        )
        window.addEventListener(
            'keydown',
            handleKeyDown,
        )

        return () => {
            window.removeEventListener(
                'mousedown',
                handlePointerDown,
            )
            window.removeEventListener(
                'keydown',
                handleKeyDown,
            )
        }
    }, [onClose])

    const hasActiveBreak =
        shift.breaks.some(
            (breakItem) =>
                breakItem.employeeClockInUtc != null &&
                breakItem.employeeClockOutUtc == null,
        )

    const canClockIn =
        shift.publicationStatus === 'PUBLISHED' &&
        shift.lifecycleStatus === 'ACTIVE' &&
        shift.employeeId != null &&
        shift.employeeClockInUtc == null &&
        shift.employeeClockOutUtc == null &&
        !isPastShift(shift)

    const canClockOut =
        shift.publicationStatus === 'PUBLISHED' &&
        shift.lifecycleStatus === 'IN_PROGRESS' &&
        shift.employeeId != null &&
        shift.employeeClockInUtc != null &&
        shift.employeeClockOutUtc == null

    const canConfirmShift =
        shift.publicationStatus === 'PUBLISHED' &&
        shift.lifecycleStatus === 'ACTIVE' &&
        shift.employeeId != null &&
        shift.employeeClockInUtc == null &&
        shift.employeeClockOutUtc == null &&
        isPastShift(shift)

    const canReassignEmployee =
        shift.lifecycleStatus === 'ACTIVE' &&
        shift.employeeClockInUtc == null &&
        shift.employeeClockOutUtc == null

    const canCancelShift =
        shift.lifecycleStatus !== 'CANCELLED' &&
        shift.lifecycleStatus !== 'COMPLETED'

    const position =
        clampMenuPosition(
            x,
            y,
        )

    return (
        <div
            ref={menuRef}
            role="menu"
            className="fixed z-[80] min-w-52 rounded-xl border border-gray-200 bg-white p-1.5 shadow-xl"
            style={{
                left:
                    position.x,
                top:
                    position.y,
            }}
            onContextMenu={(event) => {
                event.preventDefault()
            }}
        >
            <MenuButton
                label="Edit Shift"
                onClick={() => {
                    onClose()
                    onEdit(shift)
                }}
            />

            {canReassignEmployee && (
                <MenuButton
                    label={
                        shift.employeeId
                            ? 'Reassign Employee'
                            : 'Assign Employee'
                    }
                    helper="Keep all other Shift details unchanged"
                    onClick={() => {
                        onClose()
                        onReassignEmployee(shift)
                    }}
                />
            )}

            {coverageNeeded && (
                <MenuButton
                    label="Find Replacement"
                    helper="Resolve through Dispatch / Coverage"
                    onClick={() => {
                        onClose()
                        onFindReplacement(shift)
                    }}
                />
            )}

            {(canClockIn ||
                canClockOut ||
                canConfirmShift) && (
                <div className="my-1 border-t border-gray-100" />
            )}

            {canClockIn && (
                <MenuButton
                    label="Clock In"
                    onClick={() => {
                        onClose()
                        onClockIn(shift)
                    }}
                />
            )}

            {canClockOut && (
                <MenuButton
                    label="Clock Out"
                    disabled={
                        hasActiveBreak
                    }
                    helper={
                        hasActiveBreak
                            ? 'End active break first'
                            : undefined
                    }
                    onClick={() => {
                        onClose()
                        onClockOut(shift)
                    }}
                />
            )}

            {canConfirmShift && (
                <MenuButton
                    label="Confirm Shift"
                    helper="Use scheduled start and end times"
                    onClick={() => {
                        onClose()
                        onConfirmShift(shift)
                    }}
                />
            )}

            {canCancelShift && (
                <>
                    <div className="my-1 border-t border-gray-100" />

                    <MenuButton
                        label="Cancel Shift"
                        danger
                        onClick={() => {
                            onClose()
                            onCancelShift(shift)
                        }}
                    />
                </>
            )}
        </div>
    )
}

type MenuButtonProps = {
    label: string
    helper?: string
    danger?: boolean
    disabled?: boolean
    onClick: () => void
}

function MenuButton({
    label,
    helper,
    danger = false,
    disabled = false,
    onClick,
}: MenuButtonProps) {
    return (
        <button
            type="button"
            role="menuitem"
            disabled={
                disabled
            }
            onClick={
                onClick
            }
            className={[
                'flex w-full flex-col rounded-lg px-3 py-2 text-left transition',
                'disabled:cursor-not-allowed disabled:opacity-50',
                danger
                    ? 'text-red-600 hover:bg-red-50'
                    : 'text-gray-700 hover:bg-gray-50',
            ].join(' ')}
        >
            <span className="text-sm font-medium">
                {label}
            </span>

            {helper && (
                <span className="mt-0.5 text-[11px] text-gray-400">
                    {helper}
                </span>
            )}
        </button>
    )
}

/**
 * Scheduled LocalDateTime values are intentionally parsed as browser-local
 * values because they represent wall-clock schedule time, not stored UTC.
 */
function isPastShift(
    shift: Shift,
): boolean {
    const end =
        new Date(
            shift.endLocalDateTime,
        )

    return end.getTime() < Date.now()
}

function clampMenuPosition(
    x: number,
    y: number,
): {
    x: number
    y: number
} {
    const menuWidth = 220
    const menuHeight = 320
    const margin = 12

    return {
        x:
            Math.min(
                x,
                window.innerWidth -
                    menuWidth -
                    margin,
            ),
        y:
            Math.min(
                y,
                window.innerHeight -
                    menuHeight -
                    margin,
            ),
    }
}
