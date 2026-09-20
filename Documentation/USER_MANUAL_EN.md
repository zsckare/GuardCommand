# GuardCommand --- User Manual

**Manual version:** 1.0\
**Date:** September 20, 2026\
**Scope:** Administrative web application and Client Portal.

> This manual is based on the structure and functionality available in
> the current Backend and Web snapshots. Visible options depend on the
> permissions assigned to the user.

------------------------------------------------------------------------

## 1. Introduction

GuardCommand is a platform for managing security operations, including
employees, clients, locations, scheduling, coverage, time and
attendance, payroll, billing, compliance, training, reporting, and
client access.

The general system workflow is:

**Configuration → Employees and Clients → Schedule → Operations → Time &
Attendance → Payroll / Billing → Reports**

### 1.1 Access

1.  Open GuardCommand.
2.  Enter your credentials on the **Login** page.
3.  After authentication, the system displays only the options available
    to your user account.
4.  To sign out, use **Log out** at the bottom of the sidebar.

### 1.2 Permissions

GuardCommand uses permissions to control both navigation and available
operations. As a result, two users may see different modules, buttons,
or actions.

If an option described in this manual is not visible, first verify the
permissions assigned to the user's role.

------------------------------------------------------------------------

# 2. Main Navigation

The sidebar may contain:

-   **Overview**
-   **Companies**
-   **Employees**
-   **Time Off**
-   **Clients**
-   **Operations**
-   **Payroll**
-   **Billing**
-   **Compliance**
-   **HR**
-   **Reports**
-   **Profitability**
-   **Company Settings**

Groups such as Operations, Payroll, Billing, HR, Reports, and Company
Settings can be expanded or collapsed.

------------------------------------------------------------------------

# 3. Overview

**Overview** is the main page displayed after signing in.

Use it as the general entry point to GuardCommand. For day-to-day
operational work, **Operations → Command Center** is typically the most
important workspace.

------------------------------------------------------------------------

# 4. Companies

> Primarily available to users with platform-level permissions.

From **Companies**, authorized users can:

1.  View available companies.
2.  Create a company.
3.  Open company details.
4.  Review available company information and configuration.

In a typical single-tenant environment, most operational users do not
need to work directly with this module.

------------------------------------------------------------------------

# 5. Employees

## 5.1 Employee List

Open **Employees** to view employees in the company.

Depending on permissions, you can:

-   View employees.
-   Create an employee.
-   Open employee details.
-   Edit employee information.

## 5.2 Creating an Employee

1.  Open **Employees**.
2.  Select the action to create an employee.
3.  Enter the required information.
4.  Save the record.
5.  Open the employee details to complete additional information when
    needed.

## 5.3 Employee Detail

Employee Detail acts as the central location for information related to
an employee.

From here, HR functions and related information such as credentials,
training, and compensation are integrated according to the user's
permissions.

------------------------------------------------------------------------

# 6. HR --- Employee Management

Open **HR → HR Dashboard** to review the overall human resources status.

The professional HR module includes:

-   Employment information.
-   Emergency contacts.
-   Documents.
-   Employment history.
-   Internal notes.
-   Corrective actions.
-   Employee timeline.

## 6.1 Emergency Contacts

Use this section to maintain the employee's emergency contacts.

## 6.2 HR Documents

This section manages employee documentation. Available categories
include:

-   Employment Contract
-   Identification
-   Signed Policy
-   Tax/Payroll
-   Certification
-   Other

## 6.3 Employment History

Employment History can record events such as:

-   HIRED
-   POSITION_CHANGED
-   BRANCH_CHANGED
-   STATUS_CHANGED
-   COMPENSATION_CHANGED
-   LEAVE_STARTED
-   LEAVE_ENDED
-   TERMINATED
-   REHIRED

## 6.4 Corrective Actions

Corrective Actions can document:

-   Verbal Warning
-   Written Warning
-   Final Warning
-   Suspension
-   Other

Records may contain dates, descriptions, expectations or plans, status,
acknowledgement information, and related documentation.

## 6.5 Timeline

The Timeline provides a consolidated view of relevant employee events.
It should be used as a historical reference; source records remain owned
by their corresponding modules.

------------------------------------------------------------------------

# 7. Time Off

Open **Time Off** to review and manage available employee time-off
information according to your permissions.

Availability and time off may affect an employee's eligibility for
specific shifts.

------------------------------------------------------------------------

# 8. Clients

## 8.1 Client List

Open **Clients** to view registered clients.

Depending on permissions, you can:

-   Create clients.
-   Open client details.
-   Edit information.
-   Access locations and related configuration.

## 8.2 Locations and Sites

Shifts are associated with clients and locations. A location may contain
Sites when operations require an additional organizational level.

Before scheduling shifts, make sure the appropriate **Client → Location
→ Site** structure is configured correctly.

## 8.3 Contracts

Contracts maintain contractual configuration associated with a client.
GuardCommand uses contract versions to preserve change history.

------------------------------------------------------------------------

# 9. Operations --- Command Center

Open **Operations → Command Center**.

Command Center consolidates operational information requiring attention
and serves as a central workspace for supervisors.

It may summarize:

-   On Duty personnel.
-   Live Operations exceptions.
-   Coverage issues.
-   Pending Open Shift requests.
-   Pending Shift Swaps.
-   Compliance risks.
-   Recent incidents.
-   Recent operational activity.

Command Center cards and items provide navigation to the authoritative
module used to resolve each situation.

------------------------------------------------------------------------

# 10. Operations --- Live Operations

Open **Operations → Live Operations** to review shift execution.

Use this screen to compare scheduled operations with actual activity and
identify situations requiring review.

For deeper investigation of a shift, also use **Shift Activity** and
**Time & Attendance**.

------------------------------------------------------------------------

# 11. Operations --- Dispatch / Coverage

Open **Operations → Dispatch / Coverage**.

Coverage is used to manage shifts that require assignment or
replacement.

## 11.1 Suggested Officers

When searching for a replacement, GuardCommand evaluates candidates
using the central eligibility rules.

Factors include:

-   Active employee status.
-   Branch access.
-   Availability.
-   Schedule conflicts.
-   Required credentials.
-   Required training.
-   Projected weekly hours.
-   Projected overtime risk.

Eligible candidates are presented first. Projected overtime is treated
as a warning rather than necessarily being a blocker.

> Suggested Officers assists the supervisor; GuardCommand does not
> replace the supervisor's operational decision.

## 11.2 Assigning a Replacement

1.  Open the Coverage case.
2.  Review the suggested candidates.
3.  Review eligibility reasons and warnings.
4.  Select the employee.
5.  Confirm the assignment.

GuardCommand validates eligibility again when the assignment is
performed.

------------------------------------------------------------------------

# 12. Operations --- Open Shift Requests

Open **Operations → Open Shift Requests**.

An Open Shift is a published shift without an assigned employee that
employees can request through Self-Service.

The administrative screen allows authorized users to:

-   See who requested the shift.
-   Review current eligibility.
-   Review projected weekly hours.
-   Approve and assign the shift.
-   Reject the request.
-   Add a decision note.

Before approving a request, review any eligibility reasons displayed by
the system.

------------------------------------------------------------------------

# 13. Operations --- Shift Swaps

Open **Operations → Shift Swaps**.

The general workflow is:

1.  An employee requests a swap for one of their own shifts.
2.  Another eligible employee accepts the proposal.
3.  A supervisor reviews the request.
4.  The supervisor approves or rejects it.
5.  On approval, GuardCommand reassigns the shift and updates related
    calculations.

The replacement employee's eligibility is validated before the change is
completed.

------------------------------------------------------------------------

# 14. Operations --- Shift Activity

Open **Operations → Shift Activity** to review activity related to
shifts.

Select a record to open **Shift Activity Detail** when you need to
investigate a shift's history in greater detail.

------------------------------------------------------------------------

# 15. Schedule

Open **Operations → Schedule**.

Schedule is the primary module for building and publishing work
schedules.

## 15.1 Selecting a Period

Select the branch and week you want to manage. The schedule is displayed
within the selected range.

## 15.2 Creating a Shift

1.  Open the appropriate week.
2.  Start creating a Shift.
3.  Select the Client.
4.  Select the Location.
5.  Select a Site when applicable.
6.  Select an Employee, or leave the shift unassigned when required by
    the workflow.
7.  Enter the start and end date/time.
8.  Configure available billing options.
9.  Add notes when needed.
10. Configure breaks.
11. Save the shift.

GuardCommand validates eligibility when an employee is assigned.

## 15.3 Editing a Shift

Open the shift and use the edit action.

You can modify information such as:

-   Employee.
-   Client / Location / Site.
-   Start and end.
-   Billing options.
-   Notes.
-   Breaks.

Changes affecting payroll or billing trigger the corresponding system
updates.

## 15.4 Schedule Conflicts

GuardCommand can detect schedule conflicts to prevent incompatible
assignments.

In addition to conflicts, eligibility considers availability,
credentials, and training.

## 15.5 Shift Series

Use Shift Series to manage recurring shifts. GuardCommand keeps this
feature separate from **Copy Week**: Shift Series represents recurrence,
while Copy Week duplicates an existing weekly schedule.

------------------------------------------------------------------------

# 16. Schedule Health

Schedule includes tools for reviewing schedule health.

Use Schedule Health to identify situations requiring attention before
considering a week ready for operations.

------------------------------------------------------------------------

# 17. Professional Scheduling V2

## 17.1 Publish Preflight

Before publishing a week, GuardCommand runs a **Preflight**.

Preflight can detect:

-   Unassigned shifts.
-   Ineligible employees.
-   Schedule conflicts.
-   Required credentials.
-   Required training.
-   Projected overtime.

Results are primarily classified as:

-   **BLOCKING** --- must be resolved before publishing.
-   **WARNING** --- requires attention but does not necessarily prevent
    publishing.

Projected Overtime is treated as a warning.

## 17.2 Publishing a Week

1.  Open the week.
2.  Run/review Preflight.
3.  Resolve blockers.
4.  Review warnings.
5.  Confirm **Publish**.

The corresponding shifts move to published status.

## 17.3 Changes After Publishing

A published schedule has additional controls.

When editing a Shift that is already **PUBLISHED**, GuardCommand
requires a reason for the change.

1.  Open the published Shift.
2.  Make the required change.
3.  Enter a meaningful reason.
4.  Confirm the update.

The system preserves an audit record of the change, including the
previous and new state.

## 17.4 Copy Week

Copy Week allows an existing week to be used as the starting point for
another week.

1.  Open Scheduling V2.
2.  Select the source week.
3.  Select a date in the destination week.
4.  Run **Copy Week**.
5.  Review the result and warnings.

Copied shifts are created as **DRAFT**.

For previously assigned employees, GuardCommand reevaluates eligibility
using the new dates:

-   If the employee remains eligible, the assignment can be preserved.
-   If a blocking condition exists, the shift is copied without the
    employee assignment and a warning is generated.

Breaks are also moved to the corresponding dates.

> Copy Week does not replace Shift Series. Use Shift Series for
> recurrence and Copy Week to reuse a weekly schedule.

------------------------------------------------------------------------

# 18. Schedule Settings

Open **Company Settings → Schedule Settings**.

Use this section to manage available company-level Schedule
configuration.

Changes should be made carefully because they can affect how shifts are
created or processed.

------------------------------------------------------------------------

# 19. Payroll --- Holidays

Open **Payroll → Holidays**.

Depending on permissions, you can:

-   View holidays.
-   Create holidays.
-   Edit holidays.
-   Maintain configuration used by related calculations.

------------------------------------------------------------------------

# 20. Payroll --- Overtime Settings

Open **Payroll → Overtime Settings**.

This section manages overtime configuration available to the company.

Review changes carefully because they can affect future hour
classifications.

------------------------------------------------------------------------

# 21. Time & Attendance

Open **Payroll → Time & Attendance**.

This module is used to review attendance data quality before payroll.

The dashboard includes metrics such as:

-   Total Shifts.
-   Missing Punches.
-   Pending Review.
-   Approved.
-   Adjusted.
-   Blocking Exceptions.
-   Active Period Locks.

## 21.1 Punch Rules

GuardCommand preserves original Clock In and Clock Out punches.

Administrative corrections do not modify the original punches.
Corrections are applied to the appropriate processing layers so the
original history remains intact.

## 21.2 Missing Punches

A shift without a Clock In can be reviewed as a shift that was not
worked.

A shift with a Clock In but no Clock Out represents a blocking exception
that must be resolved before completing certain payroll processes.

## 21.3 Review Workflow

Timesheets can move through review states such as:

-   PENDING
-   APPROVED
-   REOPENED

Reopening an approved record requires a reason.

------------------------------------------------------------------------

# 22. Timesheets

Open **Payroll → Timesheets**.

The screen allows users to review:

-   Scheduled vs Actual.
-   Payroll Time.
-   Exceptions.
-   Adjustments.
-   Approval status.

Use the available filters to find specific employees, branches, or
periods.

## 22.1 Adjustments

When a correction is made, GuardCommand preserves the original punch and
records the corresponding adjustment.

## 22.2 Period Locking

A period can be locked when the relevant timesheets are approved and no
blocking Payroll exceptions remain.

After locking, payroll time should not be silently modified.

------------------------------------------------------------------------

# 23. Pay Periods

Open **Payroll → Pay Periods**.

Pay Periods define the date ranges used to organize payroll processing.

Verify that the correct period is selected before generating or
finalizing a Payroll Run.

------------------------------------------------------------------------

# 24. Payroll Runs

Open **Payroll → Payroll Runs**.

The professional Payroll workflow is:

**DRAFT → REVIEW → FINALIZED**

A run should not be finalized directly from DRAFT.

## 24.1 Creating and Reviewing a Run

1.  Select the Pay Period.
2.  Create or open the Payroll Run.
3.  Review the summary.
4.  Open Validation.
5.  Resolve blockers.
6.  Review warnings.
7.  Review earnings and adjustments.
8.  Move the Run to REVIEW.
9.  Finalize it when ready.

## 24.2 Hour Classification

Payroll consumes hours already classified by the system's shift-hours
calculation. It does not reclassify REG/OT/DBL during Payroll Run
processing.

Categories can include:

-   Regular.
-   Overtime.
-   Double Time.
-   Holiday.

## 24.3 Validation Center

Review exceptions before finalization.

Important examples:

-   Scheduled shift with no Clock In: may represent that the employee
    did not work; it should not automatically block payroll and may
    contribute 0 hours.
-   Clock In with no Clock Out: blocking exception.

## 24.4 Finalize

Finalize:

1.  Runs validations again.
2.  Preserves required snapshots.
3.  Marks corresponding sources as processed.
4.  Closes the period according to the Payroll workflow.

## 24.5 Void

A finalized Payroll Run may be voided according to permissions and
system rules.

Void requires a meaningful reason. The action is recorded in the Run
audit history.

## 24.6 Payroll History

Payroll History allows users to review previous payroll for an employee
when investigating prior payments or periods.

------------------------------------------------------------------------

# 25. Billing --- Invoices

Open **Billing → Invoices**.

From here, users can view invoices and open Invoice Detail.

Invoice Detail consolidates financial information associated with the
invoice, including lines and available status information.

------------------------------------------------------------------------

# 26. Generate Invoices

Open **Billing → Generate Invoices**.

Use this function to generate invoices from available
operational/billable information.

Before finalizing results, carefully review the period, clients,
locations, and data included in generation.

------------------------------------------------------------------------

# 27. Accounts Receivable

Open **Billing → Accounts Receivable**.

This section is used to track balances and collections.

It may include:

-   Finalized invoices.
-   Payments.
-   Credit Memos.
-   Balances.
-   Aging.
-   Collection activities.

Accounts Receivable information can be exported to CSV when the function
is available.

------------------------------------------------------------------------

# 28. Collections

Collection activities can be recorded within a finalized Invoice.

Supported activity types include:

-   NOTE
-   EMAIL
-   PHONE_CALL
-   PAYMENT_PROMISE
-   DISPUTE
-   OTHER

An activity can include:

-   Note.
-   Promised payment date.
-   Next follow-up.
-   User who recorded the activity.
-   Date/time.

------------------------------------------------------------------------

# 29. Billing Settings

Open **Billing → Billing Settings** to manage available company-level
financial configuration.

Changes in this section can affect future billing processes.

------------------------------------------------------------------------

# 30. Compliance

Open **Compliance** to review credential status.

The module includes:

-   Compliance Dashboard.
-   Employee Credentials.
-   Credential Types.
-   Compliance Requirements.

## 30.1 Credential Types

Open **Company Settings → Credential Types** to define credential types
managed by GuardCommand.

## 30.2 Employee Credentials

This area allows users to record and review employee credentials,
including validity information and documentation when applicable.

## 30.3 Compliance Requirements

Open **Company Settings → Compliance Requirements** to configure
credentials required for operations.

Required credentials are part of Schedule eligibility evaluation.

A missing, invalid, or expired credential may prevent an employee from
being assigned to a shift that requires it.

------------------------------------------------------------------------

# 31. Training

Open **HR → Training**.

The module manages:

-   Training Dashboard.
-   Training Courses.
-   Employee Training.
-   Training Requirements.

## 31.1 Courses

Courses can include validity and renewal rules.

## 31.2 Employee Training

Assignments can use states such as:

-   ASSIGNED
-   IN_PROGRESS
-   COMPLETED
-   WAIVED

The system can also determine effective states such as OVERDUE or
EXPIRED.

## 31.3 Training Requirements

Requirements can be configured for locations as REQUIRED or OPTIONAL.

REQUIRED training is part of Schedule eligibility.

------------------------------------------------------------------------

# 32. Reports

The **Reports** group contains four primary areas.

## 32.1 Operations

**Reports → Operations**

Provides operational reporting related to shifts, coverage, incidents,
and available patrol activity.

## 32.2 Labor & Payroll

**Reports → Labor & Payroll**

Includes labor information and categories such as REG/OT/DBL/HOL.

## 32.3 Billing & Financial

**Reports → Billing & Financial**

Includes financial information related to invoices and revenue.

## 32.4 Compliance & HR

**Reports → Compliance & HR**

Provides aggregated compliance and training information.

Reports use date filters and respect the corresponding permissions.

------------------------------------------------------------------------

# 33. Profitability

Open **Profitability** when your role has access.

This view relates finalized invoice revenue to labor cost from payroll.

Metrics can include:

-   Revenue.
-   Labor Cost.
-   Regular Cost.
-   Overtime Cost.
-   Double-Time Cost.
-   Gross Profit.
-   Gross Margin.
-   Billed Hours.
-   Paid Hours.

Use the available filters to analyze the required period.

------------------------------------------------------------------------

# 34. Notifications

GuardCommand includes a **Notifications** screen.

Notifications can inform users about relevant events generated by
different system workflows.

Review this section regularly when your operation uses internal
notifications.

------------------------------------------------------------------------

# 35. Company Settings

## 35.1 Audit Log

Open **Company Settings → Audit Log**.

Audit Log allows authorized users to review system-recorded activity for
investigation and traceability.

## 35.2 Branches

Open **Company Settings → Branches**.

Branches help separate operational scope. Different modules apply branch
scope to control what information a user can view or manage.

## 35.3 Additional Items

Open **Company Settings → Additional Items** to view and maintain
configurable additional items available in the system.

## 35.4 Roles

Open **Company Settings → Roles**.

Roles and permissions are managed here.

When modifying permissions, remember that they determine:

-   Which navigation options are visible.
-   Which pages the user can open.
-   Which operations the user can perform.

------------------------------------------------------------------------

# 36. Client Portal

GuardCommand provides a separate portal for clients.

Client Portal uses an identity and session separate from internal
administrative users.

Available sections can include:

-   Dashboard.
-   Schedule.
-   Live Operations.
-   DAR.
-   Incidents.
-   Patrols.
-   Post Orders.
-   Invoices.
-   Documents.

Each portal user is restricted to their company/client and enabled
features.

## 36.1 Schedule

Clients can review the schedule available to them. Officer information
is presented in a limited form according to portal rules.

## 36.2 Live Operations

Provides operational information available to the client.

## 36.3 DAR

Allows clients to review Daily Activity Reports available to them.

## 36.4 Incidents

The portal displays incidents available to the client according to the
status rules defined by the system.

## 36.5 Patrols

Allows clients to review available patrol information and checkpoint
details.

## 36.6 Post Orders

Allows clients to review active/current Post Orders available to them.

## 36.7 Invoices

Clients can review finalized invoices and available financial
information.

## 36.8 Documents

Allows clients to access documents shared with them.

------------------------------------------------------------------------

# 37. Recommended Workflows

## 37.1 Schedule → Operations

1.  Configure employees, clients, and locations.
2.  Create shifts.
3.  Review Schedule Health.
4.  Run Publish Preflight.
5.  Resolve blockers.
6.  Review warnings.
7.  Publish.
8.  Monitor execution through Command Center / Live Operations.
9.  Use Coverage for staffing exceptions.

## 37.2 Shift → Time & Attendance → Payroll

1.  Shift is published.
2.  Employee performs Clock In/Clock Out.
3.  Time & Attendance records/reviews execution.
4.  Supervisor resolves exceptions.
5.  Timesheets are approved.
6.  Period is locked when appropriate.
7.  Payroll Run consumes persisted hours.
8.  Validation Center verifies readiness.
9.  Run moves to REVIEW.
10. Run is FINALIZED.

## 37.3 Shift → Billing → Invoice

1.  Shift contains the appropriate billable configuration.
2.  Billing information is processed.
3.  Generate Invoices creates the corresponding billing.
4.  User reviews the Invoice.
5.  The finalized Invoice enters the financial/Accounts Receivable
    workflow.

## 37.4 Uncovered Shift → Coverage

1.  A Shift becomes unassigned or requires a replacement.
2.  Coverage identifies the case.
3.  GuardCommand presents candidates.
4.  Supervisor reviews eligibility and projected overtime.
5.  Supervisor selects an employee.
6.  GuardCommand validates again.
7.  Assignment is completed.

## 37.5 Credential / Training → Scheduling Eligibility

1.  Configure Credential Types / Training Courses.
2.  Configure Requirements.
3.  Record employee credentials and training.
4.  When assigning a Shift, GuardCommand evaluates requirements.
5.  A blocking requirement prevents assignment until resolved.

------------------------------------------------------------------------

# 38. Best Practices

-   Do not share user accounts.
-   Use Roles and Permissions according to the principle of least
    privilege.
-   Review Preflight before publishing a week.
-   Do not ignore warnings without reviewing their cause.
-   Use a descriptive reason when modifying a published Shift.
-   Resolve incomplete punches before Payroll.
-   Review Payroll Validation before finalizing.
-   Do not use Void without clearly documenting the reason.
-   Keep Credential and Training Requirements up to date.
-   Review Accounts Receivable and Collection Activities regularly.
-   Use Audit Log when investigating administrative changes.

------------------------------------------------------------------------

# 39. Troubleshooting

## I cannot see a menu option

The most likely cause is that your user does not have the required
permission. Ask an administrator to review your Role.

## I cannot assign an employee to a Shift

Review the eligibility reasons. Possible causes include:

-   Schedule conflict.
-   Lack of availability.
-   Required credential.
-   Required training.
-   Employee-related restriction.

## Preflight does not allow me to publish

Review items marked **BLOCKING**. Warnings should also be reviewed, but
not all warnings prevent publishing.

## I cannot modify a published Shift

Changes to a PUBLISHED Shift require a reason and are subject to backend
validation.

## Payroll shows a punch exception

Review Time & Attendance. A Clock In without a Clock Out is a condition
that must be resolved before continuing with the corresponding payroll
process.

## I cannot modify Payroll time

Check whether the period is locked or has already been processed.
GuardCommand protects periods against silent modifications after
processing.

## A client cannot see information in Client Portal

Verify:

1.  The user belongs to the correct client.
2.  The corresponding feature is enabled.
3.  The record has a status visible to the portal.

------------------------------------------------------------------------

# 40. Convention for Future Screenshots

Manual images can be organized as follows:

``` text
docs/
├── USER_MANUAL.md
└── images/
    ├── overview/
    ├── employees/
    ├── clients/
    ├── schedule/
    ├── operations/
    ├── time-attendance/
    ├── payroll/
    ├── billing/
    ├── compliance/
    ├── training/
    ├── reports/
    ├── client-portal/
    └── settings/
```

Example reference:

``` markdown
![Schedule - Publish Preflight](images/schedule/publish-preflight.png)
```

------------------------------------------------------------------------

# 41. Pending Scope

This document covers the administrative web application and Client
Portal available in the reviewed snapshots.

The employee mobile application should be documented in a subsequent
section/version using the current Flutter snapshot so screen names,
actions, and workflows match the application exactly.
