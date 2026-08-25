/*
 * New Employees enter the onboarding
 * lifecycle as PENDING.
 *
 * PENDING:
 *   Employee exists but has not completed
 *   account activation.
 *
 * ACTIVE:
 *   Employee can authenticate.
 *
 * DISABLED:
 *   Authentication access was explicitly
 *   disabled.
 */

ALTER TABLE employees
    ALTER COLUMN access_status
        SET DEFAULT 'PENDING';