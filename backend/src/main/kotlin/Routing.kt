package com

import com.modules.audit.AuditRepository
import com.modules.additionalitem.AdditionalItemRepository
import com.modules.additionalitem.AdditionalItemService
import com.modules.additionalitem.additionalItemRoutes
import com.modules.audit.AuditService
import com.modules.audit.GlobalAuditPlugin
import com.modules.audit.auditRoutes
import com.modules.attendance.AttendanceRepository
import com.modules.attendance.AttendanceService
import com.modules.auth.AuthService
import com.modules.auth.CredentialsRepository
import com.modules.auth.CredentialsService
import com.modules.auth.EmailVerificationRepository
import com.modules.auth.EmailVerificationService
import com.modules.auth.RefreshTokenRepository
import com.modules.auth.SessionRepository
import com.modules.auth.authRoutes
import com.modules.authorization.AuthorizationRepository
import com.modules.authorization.AuthorizationService
import com.modules.authorization.EmployeeRoleRepository
import com.modules.authorization.EmployeeRoleService
import com.modules.authorization.PermissionRepository
import com.modules.authorization.RoleRepository
import com.modules.authorization.RoleService
import com.modules.authorization.SystemRoleService
import com.modules.authorization.roleRoutes
import com.modules.billing.invoice.BillingFinancePdfService
import com.modules.billing.invoice.BillingFinanceRepository
import com.modules.billing.invoice.BillingFinanceService
import com.modules.billing.invoice.InvoicePdfService
import com.modules.billing.invoice.InvoiceService
import com.modules.billing.invoice.billingFinanceRoutes
import com.modules.billing.invoice.invoiceRoutes
import com.modules.billing.settings.CompanyBillingSettingsService
import com.modules.billing.settings.LocalCompanyBillingLogoFileStorage
import com.modules.billing.settings.companyBillingSettingsRoutes
import com.modules.branch.BranchRepository
import com.modules.branch.BranchScopeService
import com.modules.branch.BranchService
import com.modules.branch.branchRoutes
import com.modules.client.ClientRepository
import com.modules.client.ClientService
import com.modules.clientportal.ClientPortalRepository
import com.modules.clientportal.ClientPortalAuthService
import com.modules.clientportal.ClientPortalAdminService
import com.modules.clientportal.ClientPortalService
import com.modules.clientportal.LocalClientPortalDocumentFileStorage
import com.modules.clientportal.clientPortalRoutes
import com.modules.clientportal.clientPortalAdminRoutes
import com.modules.client.clientRoutes
import com.modules.clienttasks.ClientTaskCatalogRepository
import com.modules.clienttasks.ClientTaskCatalogService
import com.modules.clienttasks.ClientTaskGroupRepository
import com.modules.clienttasks.ClientTaskGroupService
import com.modules.clienttasks.clientTaskGroupRoutes
import com.modules.clienttasks.ShiftTaskGroupAssignmentRepository
import com.modules.clienttasks.ShiftTaskGroupAssignmentService
import com.modules.clienttasks.shiftTaskGroupAssignmentRoutes
import com.modules.clienttasks.clientTaskCatalogRoutes
import com.modules.company.CompanyAdministratorService
import com.modules.company.CompanyProvisioningService
import com.modules.company.CompanyRepository
import com.modules.company.CompanyService
import com.modules.company.companyAdministratorRoutes
import com.modules.company.companyRoutes
import com.modules.compliance.ComplianceRepository
import com.modules.compliance.LocalComplianceCredentialFileStorage
import com.modules.compliance.ComplianceService
import com.modules.compliance.complianceRoutes
import com.modules.training.TrainingRepository
import com.modules.training.TrainingService
import com.modules.training.LocalTrainingFileStorage
import com.modules.training.trainingRoutes
import com.modules.payroll.core.PayrollRepository
import com.modules.payroll.core.PayrollService
import com.modules.payroll.core.PayrollRegisterPdfService
import com.modules.payroll.core.payrollCoreRoutes
import com.modules.selfservice.EligibilityRepository
import com.modules.selfservice.EmployeeShiftEligibilityService
import com.modules.selfservice.SelfServiceRepository
import com.modules.selfservice.SelfServiceService
import com.modules.selfservice.selfServiceRoutes
import com.modules.mobile.experience.MobileExperienceRepository
import com.modules.mobile.experience.mobileExperienceRoutes
import com.modules.analytics.ProfitabilityRepository
import com.modules.analytics.ProfitabilityService
import com.modules.reports.ReportsRepository
import com.modules.reports.ReportsService
import com.modules.reports.reportsRoutes
import com.modules.analytics.profitabilityRoutes
import com.modules.contract.ContractAdditionalItemRepository
import com.modules.contract.ContractRepository
import com.modules.contract.ContractService
import com.modules.contract.contractRoutes
import com.modules.hr.HrRepository
import com.modules.hr.HrService
import com.modules.hr.LocalHrFileStorage
import com.modules.hr.hrRoutes
import com.modules.employee.EmployeeRepository
import com.modules.employee.EmployeeService
import com.modules.employee.branchaccess.EmployeeBranchAccessRepository
import com.modules.employee.branchaccess.EmployeeBranchAccessService
import com.modules.employee.employeeRoutes
import com.modules.employeeavailability.EmployeeAvailabilityExceptionRepository
import com.modules.employeeavailability.EmployeeAvailabilityManagementService
import com.modules.employeeavailability.EmployeeAvailabilityRuleRepository
import com.modules.employeeavailability.EmployeeAvailabilityService
import com.modules.timeoff.TimeOffRepository
import com.modules.timeoff.TimeOffService
import com.modules.timeoff.mobileTimeOffRoutes
import com.modules.timeoff.timeOffRoutes
import com.modules.employeeavailability.employeeAvailabilityRoutes
import com.modules.location.LocationRepository
import com.modules.location.LocationService
import com.modules.notifications.DisabledPushNotificationGateway
import com.modules.notifications.NotificationDeliveryDispatcher
import com.modules.notifications.NotificationRealtimeHub
import com.modules.notifications.NotificationRepository
import com.modules.notifications.NotificationService
import com.modules.notifications.notificationRealtimeRoutes
import com.modules.notifications.notificationRoutes
import com.modules.location.locationRoutes
import com.modules.operations.shiftactivity.ShiftActivityRepository
import com.modules.operations.shiftactivity.ShiftActivityService
import com.modules.operations.shiftactivity.shiftActivityRoutes
import com.modules.mobile.dar.MobileDarService
import com.modules.mobile.dar.mobileDarRoutes
import com.modules.mobile.incidents.MobileIncidentReportService
import com.modules.mobile.incidents.mobileIncidentReportRoutes
import com.modules.mobile.postorders.MobilePostOrderService
import com.modules.mobile.postorders.mobilePostOrderRoutes
import com.modules.mobile.schedule.MobileScheduleService
import com.modules.mobile.schedule.mobileScheduleRoutes
import com.modules.dar.DarRepository
import com.modules.dar.LocalDarFileStorage
import com.modules.dashboard.DashboardOverviewService
import com.modules.dashboard.dashboardOverviewRoutes
import com.modules.dev.DevelopmentClientSeederService
import com.modules.dev.DevelopmentEmployeeSeederService
import com.modules.dev.developmentClientSeederRoutes
import com.modules.dev.developmentEmployeeSeederRoutes
import com.modules.incidents.IncidentReportRepository
import com.modules.incidents.LocalIncidentReportFileStorage
import com.modules.executionevidence.ExecutionEvidenceRepository
import com.modules.executionevidence.LocalExecutionEvidenceFileStorage
import com.modules.operations.coverage.CoverageRepository
import com.modules.operations.coverage.CoverageService
import com.modules.operations.coverage.coverageRoutes
import com.modules.operations.live.LiveOperationsRepository
import com.modules.operations.live.LiveOperationsService
import com.modules.operations.live.liveOperationsRoutes
import com.modules.operations.commandcenter.CommandCenterRepository
import com.modules.operations.commandcenter.CommandCenterService
import com.modules.operations.commandcenter.commandCenterRoutes
import com.modules.tasks.ShiftTaskRepository
import com.modules.tasks.ShiftTaskService
import com.modules.tasks.mobileShiftTaskRoutes
import com.modules.tasks.shiftTaskRoutes
import com.modules.postorders.LocalPostOrderFileStorage
import com.modules.postorders.PostOrderAcknowledgementRepository
import com.modules.postorders.PostOrderRepository
import com.modules.postorders.PostOrderService
import com.modules.postorders.postOrderRoutes
import com.modules.patrols.ClientPatrolRepository
import com.modules.patrols.ClientPatrolService
import com.modules.patrols.ShiftPatrolRepository
import com.modules.patrols.ShiftPatrolService
import com.modules.patrols.MobileShiftPatrolService
import com.modules.patrols.clientPatrolRoutes
import com.modules.patrols.shiftPatrolRoutes
import com.modules.patrols.mobileShiftPatrolRoutes
import com.modules.payroll.holiday.HolidayRepository
import com.modules.payroll.holiday.HolidayService
import com.modules.payroll.holiday.holidayRoutes
import com.modules.payroll.overtime.OvertimeSettingsRepository
import com.modules.payroll.overtime.OvertimeSettingsService
import com.modules.payroll.overtime.UsStateRepository
import com.modules.payroll.overtime.overtimeSettingsRoutes
import com.modules.payroll.timekeeping.TimekeepingRepository
import com.modules.payroll.timekeeping.TimekeepingService
import com.modules.payroll.timekeeping.TimekeepingWorkflowRepository
import com.modules.payroll.timekeeping.TimekeepingWorkflowService
import com.modules.payroll.timekeeping.timekeepingWorkflowRoutes
import com.modules.payroll.timekeeping.timekeepingRoutes
import com.modules.schedule.breaktype.BreakTypeRepository
import com.modules.schedule.breaktype.BreakTypeService
import com.modules.schedule.breaktype.breakTypeRoutes
import com.modules.schedule.realtime.ScheduleRealtimeAuthenticator
import com.modules.schedule.realtime.ScheduleRealtimeHub
import com.modules.schedule.realtime.scheduleRealtimeRoutes
import com.modules.schedule.settings.CompanyScheduleSettingsRepository
import com.modules.schedule.settings.CompanyScheduleSettingsService
import com.modules.schedule.settings.companyScheduleSettingsRoutes
import com.modules.schedule.shift.ShiftBreakRepository
import com.modules.schedule.shift.ShiftRepository
import com.modules.schedule.health.ScheduleHealthRepository
import com.modules.schedule.health.ScheduleHealthService
import com.modules.schedule.health.scheduleHealthRoutes
import com.modules.schedule.shift.ShiftService
import com.modules.schedule.shift.hours_calculation.ShiftHoursCalculationConsoleLogger
import com.modules.schedule.shift.hours_calculation.ShiftHoursCalculationEngine
import com.modules.schedule.shift.hours_calculation.ShiftHoursCalculationRunner
import com.modules.schedule.shift.hours_calculation.ShiftHoursCalculationService
import com.modules.schedule.shift.hours_calculation.ShiftHoursCalculationRepository
import com.modules.schedule.shift.shiftRoutes
import com.modules.schedule.shiftseries.ShiftSeriesRepository
import com.modules.schedule.shiftseries.ShiftSeriesService
import com.modules.schedule.shiftseries.shiftSeriesRoutes
import com.modules.schedule.week.OperationalWeekResolver
import com.modules.schedule.week.ScheduleWeekStateRepository
import com.modules.schedule.week.ScheduleWeekStateService
import com.modules.schedule.week.scheduleWeekRoutes
import com.modules.schedule.week.SchedulingV2Service
import com.modules.schedule.week.PublishedScheduleChangeRepository
import com.modules.schedule.week.schedulingV2Routes
import com.modules.site.SiteRepository
import com.modules.site.SiteService
import com.modules.site.siteRoutes
import com.security.AesGcmFieldEncryptionService
import com.security.Argon2PasswordHasher
import com.security.DefaultSecureTokenGenerator
import com.security.JwtTokenService
import com.security.ClientPortalTokenService
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Application.configureRouting() {

    /*
     * Core repositories.
     */
    val companyRepository =
        CompanyRepository()

    val employeeRepository =
        EmployeeRepository()

    val branchRepository =
        BranchRepository()

    val employeeBranchAccessRepository =
        EmployeeBranchAccessRepository()

    /*
     * Encryption.
     */
    val fieldEncryptionService =
        AesGcmFieldEncryptionService(
            environment.config
                .property(
                    "security.pii.encryptionKey"
                )
                .getString()
        )

    /*
     * Credentials.
     */
    val credentialsRepository =
        CredentialsRepository()

    val passwordHasher =
        Argon2PasswordHasher()

    /*
     * Auth repositories / services.
     */
    val sessionRepository =
        SessionRepository()

    val refreshTokenRepository =
        RefreshTokenRepository()

    val secureTokenGenerator =
        DefaultSecureTokenGenerator()

    val jwtConfig =
        environment.config
            .config(
                "auth.jwt"
            )

    val tokenService =
        JwtTokenService(
            secret =
                jwtConfig
                    .property(
                        "secret"
                    )
                    .getString(),

            issuer =
                jwtConfig
                    .property(
                        "issuer"
                    )
                    .getString(),

            audience =
                jwtConfig
                    .property(
                        "audience"
                    )
                    .getString(),

            accessTokenMinutes =
                jwtConfig
                    .property(
                        "accessTokenMinutes"
                    )
                    .getString()
                    .toLong(),
        )

    val clientPortalTokenService =
        ClientPortalTokenService(
            secret =
                jwtConfig
                    .property(
                        "secret"
                    )
                    .getString(),
            issuer =
                jwtConfig
                    .property(
                        "issuer"
                    )
                    .getString() +
                        "-client-portal",
            audience =
                jwtConfig
                    .property(
                        "audience"
                    )
                    .getString() +
                        "-client-portal",
            accessTokenMinutes =
                720,
        )


    val emailVerificationRepository =
        EmailVerificationRepository()
    val emailVerificationService =
        EmailVerificationService(
            verificationRepository =
                emailVerificationRepository,

            credentialsRepository =
                credentialsRepository,

            secureTokenGenerator =
                secureTokenGenerator,

            employeeRepository =
                employeeRepository,

            passwordHasher =
                passwordHasher,
        )

    /*
     * Authorization.
     */
    val roleRepository =
        RoleRepository()

    val permissionRepository =
        PermissionRepository()

    val authorizationRepository =
        AuthorizationRepository()

    val employeeRoleRepository =
        EmployeeRoleRepository()

    val systemRoleService =
        SystemRoleService(
            employeeRoleRepository =
                employeeRoleRepository,
        )

    /*
     * Branch Scope.
     *
     * Must exist before services that depend
     * on Branch Scope are constructed.
     */
    val branchScopeService =
        BranchScopeService(
            branchRepository =
                branchRepository,

            branchAccessRepository =
                employeeBranchAccessRepository,

            systemRoleService =
                systemRoleService,
        )

    val authorizationService =
        AuthorizationService(
            repository =
                authorizationRepository,

            permissionRepository =
                permissionRepository,

            systemRoleService =
                systemRoleService,
        )

    /*
     * Global Audit Log.
     *
     * The HTTP plugin captures authenticated state-changing requests globally.
     * The query surface remains read-only and permission protected.
     */
    val auditRepository =
        AuditRepository()

    val auditService =
        AuditService(
            repository = auditRepository,
        )

    install(GlobalAuditPlugin) {
        service = auditService
    }

    val roleService =
        RoleService(
            roleRepository =
                roleRepository,

            companyRepository =
                companyRepository,

            authorizationRepository =
                authorizationRepository,

            permissionRepository =
                permissionRepository,
        )


    /*
     * Employee.
     *
     * This must be created after
     * BranchScopeService.
     */
    val employeeService =
        EmployeeService(
            repository =
                employeeRepository,

            companyRepository =
                companyRepository,

            fieldEncryptionService =
                fieldEncryptionService,

            branchAccessRepository =
                employeeBranchAccessRepository,

            branchScopeService =
                branchScopeService,
        )
    val employeeRoleService =
        EmployeeRoleService(
            employeeService =
                employeeService,

            roleRepository =
                roleRepository,

            employeeRoleRepository =
                employeeRoleRepository,
        )
    val companyScheduleSettingsRepository =
        CompanyScheduleSettingsRepository()
    /*
     * Company provisioning.
     */
    val breakTypeRepository =
        BreakTypeRepository()

    val companyProvisioningService =
        CompanyProvisioningService(
            roleRepository =
                roleRepository,

            permissionRepository =
                permissionRepository,

            authorizationRepository =
                authorizationRepository,

            employeeRepository =
                employeeRepository,

            employeeRoleRepository =
                employeeRoleRepository,

            credentialsRepository =
                credentialsRepository,

            passwordHasher =
                passwordHasher,
            branchRepository =
                branchRepository,
            companyScheduleSettingsRepository =
                companyScheduleSettingsRepository,
            breakTypeRepository =
                breakTypeRepository,
        )

    val companyService =
        CompanyService(
            repository =
                companyRepository,

            provisioningService =
                companyProvisioningService,
        )

    /*
     * Auth.
     */
    val authService =
        AuthService(
            companyRepository =
                companyRepository,

            employeeRepository =
                employeeRepository,

            credentialsRepository =
                credentialsRepository,

            passwordHasher =
                passwordHasher,

            sessionRepository =
                sessionRepository,

            refreshTokenRepository =
                refreshTokenRepository,

            secureTokenGenerator =
                secureTokenGenerator,

            tokenService =
                tokenService,

            authorizationService =
                authorizationService,
        )

    /*
     * Company administration.
     */
    val companyAdministratorService =
        CompanyAdministratorService(
            companyRepository =
                companyRepository,

            employeeRepository =
                employeeRepository,

            roleRepository =
                roleRepository,

            employeeRoleRepository =
                employeeRoleRepository,
        )

    /*
     * Branch.
     */
    val branchService =
        BranchService(
            repository =
                branchRepository,

            branchScopeService =
                branchScopeService,
        )

    /*
     * Employee Branch Access.
     */
    val employeeBranchAccessService =
        EmployeeBranchAccessService(
            repository =
                employeeBranchAccessRepository,

            employeeRepository =
                employeeRepository,

            branchRepository =
                branchRepository,

            branchScopeService =
                branchScopeService,
        )
    /*
     * Clients.
     */
    val clientRepository =
        ClientRepository()

    val clientService =
        ClientService(
            repository =
                clientRepository,

            companyRepository =
                companyRepository,

            branchRepository =
                branchRepository,

            branchScopeService =
                branchScopeService,
        )

    /*
     * Locations.
     */
    val locationRepository =
        LocationRepository()

    val locationService =
        LocationService(
            repository =
                locationRepository,

            clientRepository =
                clientRepository,

            branchRepository =
                branchRepository,

            employeeRepository =
                employeeRepository,

            branchScopeService =
                branchScopeService,
        )

    /*
     * Sites.
     */
    val siteRepository =
        SiteRepository()

    val siteService =
        SiteService(
            repository =
                siteRepository,

            locationRepository =
                locationRepository,

            branchScopeService =
                branchScopeService,
        )

    /*
     * Payroll holidays.
     */
    val holidayRepository =
        HolidayRepository()

    val holidayService =
        HolidayService(
            repository =
                holidayRepository,
        )

    /*
     * Additional Items.
     */
    val additionalItemRepository =
        AdditionalItemRepository()

    val additionalItemService =
        AdditionalItemService(
            repository =
                additionalItemRepository,
        )

    /*
     * Contracts.
     */
    val contractRepository =
        ContractRepository()

    val contractAdditionalItemRepository =
        ContractAdditionalItemRepository()

    val contractService =
        ContractService(
            repository =
                contractRepository,

            clientRepository =
                clientRepository,

            holidayRepository =
                holidayRepository,

            additionalItemRepository =
                additionalItemRepository,

            contractAdditionalItemRepository =
                contractAdditionalItemRepository,

            branchScopeService =
                branchScopeService,
            locationRepository = locationRepository
        )

    val usStateRepository =
        UsStateRepository()

    val overtimeSettingsRepository =
        OvertimeSettingsRepository()

    val overtimeSettingsService =
        OvertimeSettingsService(
            stateRepository =
                usStateRepository,

            settingsRepository =
                overtimeSettingsRepository,
        )
    val companyScheduleSettingsService =
        CompanyScheduleSettingsService(
            repository =
                companyScheduleSettingsRepository,

            companyRepository =
                companyRepository,
        )

    val employeeAvailabilityRuleRepository =
        EmployeeAvailabilityRuleRepository()

    val employeeAvailabilityExceptionRepository =
        EmployeeAvailabilityExceptionRepository()

    val employeeAvailabilityManagementService =
        EmployeeAvailabilityManagementService(
            ruleRepository =
                employeeAvailabilityRuleRepository,

            exceptionRepository =
                employeeAvailabilityExceptionRepository,
        )

    val employeeAvailabilityService =
        EmployeeAvailabilityService(
            ruleRepository =
                employeeAvailabilityRuleRepository,

            exceptionRepository =
                employeeAvailabilityExceptionRepository,
        )

    /*
     * Notifications.
     *
     * In-app persistence and WebSocket delivery are active now. Push remains
     * behind a disabled gateway so FCM can be connected later without changing
     * the domain integrations.
     */
    val complianceRepository =
        ComplianceRepository()

    val complianceCredentialFileStorage =
        LocalComplianceCredentialFileStorage(
            environment.config
                .propertyOrNull(
                    "compliance.storage.localDirectory",
                )
                ?.getString()
                ?: "./data/compliance-credentials",
        )

    val complianceService =
        ComplianceService(
            repository = complianceRepository,
            fileStorage =
                complianceCredentialFileStorage,
        )

    val trainingRepository = TrainingRepository()

    val trainingFileStorage =
        LocalTrainingFileStorage(
            environment.config
                .propertyOrNull("training.storage.localDirectory")
                ?.getString()
                ?: "./data/training",
        )

    val trainingService =
        TrainingService(
            repository = trainingRepository,
            fileStorage = trainingFileStorage,
        )

    val hrService = HrService(
        repository = HrRepository(),
        storage = LocalHrFileStorage(environment.config.propertyOrNull("hr.storage.localDirectory")?.getString() ?: "./data/hr")
    )

    val notificationRepository =
        NotificationRepository()

    val notificationRealtimeHub =
        NotificationRealtimeHub()

    val pushNotificationsEnabled =
        environment.config
            .propertyOrNull("notifications.push.enabled")
            ?.getString()
            ?.toBooleanStrictOrNull()
            ?: false

    val notificationDeliveryDispatcher =
        NotificationDeliveryDispatcher(
            realtimeHub = notificationRealtimeHub,
            pushGateway = DisabledPushNotificationGateway(),
            pushEnabled = pushNotificationsEnabled,
        )

    val notificationService =
        NotificationService(
            repository = notificationRepository,
            dispatcher = notificationDeliveryDispatcher,
            realtimeHub = notificationRealtimeHub,
        )

    /*
     * Time Off.
     *
     * Requests are independent from recurring Availability. Conflict discovery
     * reads Schedule but never mutates existing Shifts.
     */
    val timeOffRepository =
        TimeOffRepository()

    val timeOffService =
        TimeOffService(
            repository = timeOffRepository,
            branchScopeService = branchScopeService,
            notificationService = notificationService,
        )

    val breakTypeService =
        BreakTypeService(
            repository =
                breakTypeRepository,
        )

    /*
     * Schedule Week.
     */
    val scheduleWeekStateRepository =
        ScheduleWeekStateRepository()

    val operationalWeekResolver =
        OperationalWeekResolver()
    /*
       * Schedule Shifts.
       */
    val shiftRepository =
        ShiftRepository()

    val eligibilityRepository =
        EligibilityRepository()

    val employeeShiftEligibilityService =
        EmployeeShiftEligibilityService(
            employeeRepository = employeeRepository,
            shiftRepository = shiftRepository,
            availabilityService = employeeAvailabilityService,
            complianceService = complianceService,
            trainingService = trainingService,
            repository = eligibilityRepository,
        )

    val scheduleHealthRepository =
        ScheduleHealthRepository()

    val scheduleHealthService =
        ScheduleHealthService(
            repository =
                scheduleHealthRepository,
            eligibilityService =
                employeeShiftEligibilityService,
        )


    /*
     * Operations -> Shift Activity.
     *
     * This is a read-only operational projection over existing Shift data.
     */
    val shiftActivityRepository =
        ShiftActivityRepository()
    /*
 * Operations -> Live Operations.
 *
 * Read-only real-time operational projection over Schedule,
 * attendance, tasks, patrols and incidents.
 */
    val coverageRepository =
        CoverageRepository()
    val liveOperationsRepository =
        LiveOperationsRepository()

    val liveOperationsService =
        LiveOperationsService(
            repository =
                liveOperationsRepository,
            scheduleSettingsRepository =
                companyScheduleSettingsRepository,
            coverageRepository =   coverageRepository,
        )

    val commandCenterRepository =
        CommandCenterRepository()

    val commandCenterService =
        CommandCenterService(
            repository = commandCenterRepository,
            liveOperationsService = liveOperationsService,
            coverageRepository = coverageRepository,
        )

    /*
     * Operations -> Shift Activity.
     *
     * This is a read-only operational projection over existing Shift data.
     */


    val scheduleWeekStateService =
        ScheduleWeekStateService(
            repository =
                scheduleWeekStateRepository,

            scheduleSettingsRepository =
                companyScheduleSettingsRepository,

            weekResolver =
                operationalWeekResolver,

            shiftRepository =
                shiftRepository,
        )

    /*
     * Post Orders.
     *
     * The service depends on a storage interface. Local storage is used for
     * development; an S3/R2 adapter can replace it later without changing
     * routes or domain logic.
     */
    val postOrderRepository =
        PostOrderRepository()

    val postOrderFileStorage =
        LocalPostOrderFileStorage(
            environment.config
                .property(
                    "postOrders.storage.localDirectory"
                )
                .getString()
        )

    val postOrderService =
        PostOrderService(
            repository =
                postOrderRepository,
            clientRepository =
                clientRepository,
            locationRepository =
                locationRepository,
            fileStorage =
                postOrderFileStorage,
        )

    val shiftBreakRepository =
        ShiftBreakRepository()

    /*
     * Professional Scheduling V2.
     * Must be initialized after ShiftBreakRepository.
     */
    val schedulingV2Service =
        SchedulingV2Service(
            weekStateService = scheduleWeekStateService,
            shiftRepository = shiftRepository,
            shiftBreakRepository = shiftBreakRepository,
            eligibilityService = employeeShiftEligibilityService,
        )

    val shiftHoursCalculationRepository =
        ShiftHoursCalculationRepository()

    val shiftHoursCalculationEngine =
        ShiftHoursCalculationEngine()

    val shiftHoursCalculationService =
        ShiftHoursCalculationService(
            repository = shiftHoursCalculationRepository,
            engine = shiftHoursCalculationEngine,
        )

    val shiftHoursCalculationConsoleLogger =
        ShiftHoursCalculationConsoleLogger()

    val shiftHoursCalculationRunner =
        ShiftHoursCalculationRunner(
            service = shiftHoursCalculationService,
            consoleLogger = shiftHoursCalculationConsoleLogger,
        )

    val publishedScheduleChangeRepository =
        PublishedScheduleChangeRepository()

    val shiftService =
        ShiftService(
            shiftRepository =
                shiftRepository,

            shiftBreakRepository =
                shiftBreakRepository,

            breakTypeRepository =
                breakTypeRepository,

            branchRepository =
                branchRepository,

            clientRepository =
                clientRepository,

            locationRepository =
                locationRepository,

            siteRepository =
                siteRepository,

            employeeRepository =
                employeeRepository,

            weekStateService =
                scheduleWeekStateService,

            shiftHoursCalculationService =
                shiftHoursCalculationService,

            employeeShiftEligibilityService =
                employeeShiftEligibilityService,

            publishedScheduleChangeRepository =
                publishedScheduleChangeRepository,
        )

    /*
     * One realtime hub is shared by admin scheduling routes and mobile
     * attendance actions so both surfaces observe the same Shift changes.
     */
    val scheduleRealtimeHub =
        ScheduleRealtimeHub()

    /*
     * Shared attendance workflow.
     *
     * Mobile and web Schedule use the same service so Clock In / Clock Out
     * rules, server timestamps, audit events and realtime updates cannot drift
     * between surfaces.
     */
    val attendanceRepository =
        AttendanceRepository()

    val attendanceService =
        AttendanceService(
            attendanceRepository = attendanceRepository,
            shiftRepository = shiftRepository,
            shiftBreakRepository = shiftBreakRepository,
            locationRepository = locationRepository,
            employeeRepository = employeeRepository,
            realtimeHub = scheduleRealtimeHub,
            shiftHoursCalculationService =
                shiftHoursCalculationService,
        )

    /*
     * Employee Post Orders.
     *
     * This shares the same Post Order repository/storage used by the admin
     * Client tab, but applies a Shift ownership + active-attendance boundary.
     */
    val postOrderAcknowledgementRepository =
        PostOrderAcknowledgementRepository()

    val mobilePostOrderService =
        MobilePostOrderService(
            shiftRepository =
                shiftRepository,
            postOrderRepository =
                postOrderRepository,
            acknowledgementRepository =
                postOrderAcknowledgementRepository,
            fileStorage =
                postOrderFileStorage,
        )

    /*
     * Daily Activity Report.
     *
     * Evidence uses its own storage namespace, while mobile access remains
     * strictly Shift-owned and attendance-aware.
     */
    val darRepository =
        DarRepository()

    val darFileStorage =
        LocalDarFileStorage(
            environment.config
                .property(
                    "dar.storage.localDirectory"
                )
                .getString()
        )

    val mobileDarService =
        MobileDarService(
            shiftRepository =
                shiftRepository,
            repository =
                darRepository,
            fileStorage =
                darFileStorage,
        )

    /*
     * Incident Reports.
     *
     * Reports share the same Shift ownership boundary as DAR but have a
     * stronger DRAFT -> SUBMITTED immutability lifecycle.
     */
    val incidentReportRepository =
        IncidentReportRepository()

    val incidentReportFileStorage =
        LocalIncidentReportFileStorage(
            environment.config
                .property(
                    "incidentReports.storage.localDirectory"
                )
                .getString()
        )

    val mobileIncidentReportService =
        MobileIncidentReportService(
            shiftRepository =
                shiftRepository,
            repository =
                incidentReportRepository,
            fileStorage =
                incidentReportFileStorage,
        )

    /*
     * Task / Patrol execution evidence.
     *
     * Evidencia de ejecución compartida por Tasks y Patrol checkpoints.
     */
    val executionEvidenceRepository =
        ExecutionEvidenceRepository()

    val executionEvidenceFileStorage =
        LocalExecutionEvidenceFileStorage(
            environment.config
                .property(
                    "executionEvidence.storage.localDirectory"
                )
                .getString()
        )

    /*
     * Operations -> Shift Activity can read DAR/Incident evidence using the
     * same storage adapters, but applies administrative Branch Scope instead
     * of the mobile guard-ownership boundary.
     */
    val shiftActivityService =
        ShiftActivityService(
            repository = shiftActivityRepository,
            branchScopeService = branchScopeService,
            employeeRepository = employeeRepository,
            clientRepository = clientRepository,
            locationRepository = locationRepository,
            siteRepository = siteRepository,
            darFileStorage = darFileStorage,
            incidentReportFileStorage = incidentReportFileStorage,
            executionEvidenceRepository = executionEvidenceRepository,
            executionEvidenceFileStorage = executionEvidenceFileStorage,
        )

    /*
     * Shift Tasks / Checklists.
     *
     * Admin routes assign tasks directly to a Shift. Mobile routes expose the
     * same records to the assigned guard and allow completion only while the
     * Shift is actively clocked in.
     */
    val shiftTaskRepository =
        ShiftTaskRepository()

    val shiftTaskService =
        ShiftTaskService(
            shiftRepository =
                shiftRepository,
            repository =
                shiftTaskRepository,
            evidenceRepository =
                executionEvidenceRepository,
            evidenceFileStorage =
                executionEvidenceFileStorage,
        )

    // Employee self-service schedule API used by GuardCommand Mobile.
    val mobileScheduleService =
        MobileScheduleService(
            shiftRepository = shiftRepository,
            attendanceService = attendanceService,
            shiftBreakRepository = shiftBreakRepository,
            breakTypeRepository = breakTypeRepository,
            clientRepository = clientRepository,
            locationRepository = locationRepository,
            siteRepository = siteRepository,
            realtimeHub = scheduleRealtimeHub,
        )

    val shiftSeriesRepository =
        ShiftSeriesRepository()

    val shiftSeriesService =
        ShiftSeriesService(
            seriesRepository =
                shiftSeriesRepository,

            shiftRepository =
                shiftRepository,

            shiftBreakRepository =
                shiftBreakRepository,

            breakTypeRepository =
                breakTypeRepository,

            branchRepository =
                branchRepository,

            clientRepository =
                clientRepository,

            locationRepository =
                locationRepository,

            siteRepository =
                siteRepository,

            employeeRepository =
                employeeRepository,

            availabilityService =
                employeeAvailabilityService,

            weekStateService =
                scheduleWeekStateService,
            shiftHoursCalculationService = shiftHoursCalculationService
        )

    val scheduleRealtimeAuthenticator =
        ScheduleRealtimeAuthenticator(
            secret =
                jwtConfig
                    .property(
                        "secret",
                    )
                    .getString(),

            issuer =
                jwtConfig
                    .property(
                        "issuer",
                    )
                    .getString(),

            audience =
                jwtConfig
                    .property(
                        "audience",
                    )
                    .getString(),

            sessionRepository =
                sessionRepository,

            employeeRepository =
                employeeRepository,
        )

    /*
     * Client Task Catalog.
     *
     * Reusable task definitions are owned by the Client. They are separate
     * from operational Shift Task snapshots and therefore have their own
     * repository/service lifecycle.
     */
    val clientTaskCatalogRepository =
        ClientTaskCatalogRepository()

    val clientTaskCatalogService =
        ClientTaskCatalogService(
            repository =
                clientTaskCatalogRepository,
            clientRepository =
                clientRepository,
        )

    val clientTaskGroupRepository =
        ClientTaskGroupRepository()

    val clientTaskGroupService =
        ClientTaskGroupService(
            repository =
                clientTaskGroupRepository,
            catalogRepository =
                clientTaskCatalogRepository,
            clientRepository =
                clientRepository,
            locationRepository =
                locationRepository,
            siteRepository =
                siteRepository,
        )

    val shiftTaskGroupAssignmentRepository =
        ShiftTaskGroupAssignmentRepository()

    val shiftTaskGroupAssignmentService =
        ShiftTaskGroupAssignmentService(
            shiftRepository =
                shiftRepository,
            shiftTaskRepository =
                shiftTaskRepository,
            groupRepository =
                clientTaskGroupRepository,
            catalogRepository =
                clientTaskCatalogRepository,
            assignmentRepository =
                shiftTaskGroupAssignmentRepository,
            locationRepository =
                locationRepository,
        )

    /*
     * Client Patrol Templates.
     *
     * Reusable definitions live at the Client level. Shift Patrol snapshots
     * and mobile execution will be wired separately in the next layer.
     */
    val clientPatrolRepository =
        ClientPatrolRepository()

    val clientPatrolService =
        ClientPatrolService(
            repository =
                clientPatrolRepository,
            clientRepository =
                clientRepository,
            locationRepository =
                locationRepository,
            siteRepository =
                siteRepository,
        )

    /*
     * Operational Shift Patrol snapshots.
     *
     * Assignment copies a reusable Client Patrol Template into Shift-owned
     * records. Mobile execution is intentionally added in the next layer.
     */
    val shiftPatrolRepository =
        ShiftPatrolRepository()

    val shiftPatrolService =
        ShiftPatrolService(
            shiftRepository =
                shiftRepository,
            templateRepository =
                clientPatrolRepository,
            repository =
                shiftPatrolRepository,
            locationRepository =
                locationRepository,
        )

    /*
     * Guard-facing Patrol execution reuses the same Shift Patrol repository.
     * Ownership and active Clock In are enforced by the mobile service.
     */
    val mobileShiftPatrolService =
        MobileShiftPatrolService(
            shiftRepository =
                shiftRepository,
            repository =
                shiftPatrolRepository,
            evidenceRepository =
                executionEvidenceRepository,
            evidenceFileStorage =
                executionEvidenceFileStorage,
        )

    /*
 * Operations -> Dispatch / Coverage.
 *
 * Coverage owns the operational workflow around Shifts that require
 * assignment or replacement. The actual Employee assignment remains
 * persisted on ShiftsTable.
 */


    val coverageService =
        CoverageService(
            coverageRepository =
                coverageRepository,

            shiftRepository =
                shiftRepository,

            employeeRepository =
                employeeRepository,

            employeeBranchAccessRepository =
                employeeBranchAccessRepository,

            branchScopeService =
                branchScopeService,
            shiftHoursCalculationService =
                shiftHoursCalculationService,

            employeeShiftEligibilityService =
                employeeShiftEligibilityService,

            )

    val developmentEmployeeSeederService =
        DevelopmentEmployeeSeederService(
            companyRepository =
                companyRepository,

            branchRepository =
                branchRepository,

            employeeService =
                employeeService,

            employeeRepository =
                employeeRepository,

            branchAccessRepository =
                employeeBranchAccessRepository,

            credentialsRepository =
                credentialsRepository,

            passwordHasher =
                passwordHasher,
        )
    val developmentClientSeederService =
        DevelopmentClientSeederService(
            companyRepository =
                companyRepository,

            branchRepository =
                branchRepository,

            employeeRepository =
                employeeRepository,

            clientRepository =
                clientRepository,

            locationRepository =
                locationRepository,

            siteRepository =
                siteRepository,

            contractService =
                contractService,

            clientTaskCatalogService =
                clientTaskCatalogService,

            clientPatrolService =
                clientPatrolService,
        )

    /*
 * Home -> Dashboard Overview.
 *
 * Read-only composition over Live Operations and Coverage.
 */
    val invoiceService =
        InvoiceService()

    val companyBillingLogoFileStorage =
        LocalCompanyBillingLogoFileStorage(
            environment.config
                .property("billing.logo.storage.localDirectory")
                .getString()
        )

    val invoicePdfService =
        InvoicePdfService(
            invoiceService = invoiceService,
            logoFileStorage = companyBillingLogoFileStorage,
        )


    val clientPortalRepository =
        ClientPortalRepository()

    val clientPortalDocumentFileStorage =
        LocalClientPortalDocumentFileStorage(
            environment.config
                .property(
                    "clientPortal.storage.localDirectory",
                )
                .getString(),
        )

    val clientPortalAuthService =
        ClientPortalAuthService(
            repository =
                clientPortalRepository,
            passwordHasher =
                passwordHasher,
            tokenService =
                clientPortalTokenService,
        )

    val clientPortalAdminService =
        ClientPortalAdminService(
            repository =
                clientPortalRepository,
            passwordHasher =
                passwordHasher,
            documentStorage =
                clientPortalDocumentFileStorage,
        )

    val clientPortalService =
        ClientPortalService(
            repository =
                clientPortalRepository,
            authService =
                clientPortalAuthService,
            postOrderFileStorage =
                postOrderFileStorage,
            darFileStorage =
                darFileStorage,
            incidentFileStorage =
                incidentReportFileStorage,
            documentFileStorage =
                clientPortalDocumentFileStorage,
            invoicePdfService =
                invoicePdfService,
        )

    val companyBillingSettingsService =
        CompanyBillingSettingsService(
            logoFileStorage = companyBillingLogoFileStorage,
        )

    val billingFinanceRepository =
        BillingFinanceRepository()

    val billingFinanceService =
        BillingFinanceService(
            repository = billingFinanceRepository,
            invoiceService = invoiceService,
        )

    val billingFinancePdfService =
        BillingFinancePdfService(
            repository = billingFinanceRepository,
            invoiceService = invoiceService,
            logoFileStorage = companyBillingLogoFileStorage,
        )

    val dashboardOverviewService =
        DashboardOverviewService(
            liveOperationsService =
                liveOperationsService,

            coverageService =
                coverageService,
        )

    val timekeepingRepository =
        TimekeepingRepository()

    val timekeepingWorkflowRepository =
        TimekeepingWorkflowRepository()

    val timekeepingService =
        TimekeepingService(
            repository =
                timekeepingRepository,
            shiftHoursCalculationService =
                shiftHoursCalculationService,
            workflowRepository =
                timekeepingWorkflowRepository,
        )

    val timekeepingWorkflowService =
        TimekeepingWorkflowService(
            timekeepingService = timekeepingService,
            workflowRepository = timekeepingWorkflowRepository,
        )
    val payrollRepository =
        PayrollRepository()

    val payrollService =
        PayrollService(
            repository = payrollRepository,
        )

    val payrollRegisterPdfService =
        PayrollRegisterPdfService()

    val mobileExperienceRepository =
        MobileExperienceRepository()

    val reportsRepository = ReportsRepository()
    val reportsService = ReportsService(reportsRepository)

    val profitabilityRepository =
        ProfitabilityRepository()

    val profitabilityService =
        ProfitabilityService(
            repository = profitabilityRepository,
        )

    val selfServiceRepository =
        SelfServiceRepository()

    val selfServiceService =
        SelfServiceService(
            repository = selfServiceRepository,
            shiftRepository = shiftRepository,
            eligibilityService = employeeShiftEligibilityService,
            coverageService = coverageService,
            shiftHoursCalculationService = shiftHoursCalculationService,
            notificationService = notificationService,
        )

    /*
     * Routes.
     */
    routing {

        get("/") {
            call.respondText(
                "Hello, World!"
            )
        }

        get(
            "/json/kotlinx-serialization"
        ) {
            call.respond(
                mapOf(
                    "hello" to "world"
                )
            )
        }

        auditRoutes(
            service = auditService,
            authorizationService = authorizationService,
        )

        payrollCoreRoutes(
            service = payrollService,
            authorizationService = authorizationService,
            pdfService = payrollRegisterPdfService,
        )

        complianceRoutes(
            service = complianceService,
            authorizationService = authorizationService,
        )

        trainingRoutes(
            service = trainingService,
            authorizationService = authorizationService,
        )

        hrRoutes(
            service = hrService,
            auth = authorizationService,
        )

        selfServiceRoutes(
            service = selfServiceService,
            authorizationService = authorizationService,
        )

        mobileExperienceRoutes(
            repository = mobileExperienceRepository,
            complianceService = complianceService,
            availabilityManagementService = employeeAvailabilityManagementService,
        )

        reportsRoutes(
            service = reportsService,
            authorizationService = authorizationService,
            branchScopeService = branchScopeService,
        )

        profitabilityRoutes(
            service = profitabilityService,
            authorizationService = authorizationService,
        )

        companyRoutes(
            companyService,
            authorizationService,
        )

        employeeRoutes(
            service =
                employeeService,

            branchAccessService =
                employeeBranchAccessService,

            authorizationService =
                authorizationService,
        )



        authRoutes(
            authService =
                authService,

            emailVerificationService =
                emailVerificationService,

            isDevelopment = true
        )

        roleRoutes(
            roleService =
                roleService,

            permissionRepository =
                permissionRepository,

            employeeRoleService =
                employeeRoleService,

            authorizationService =
                authorizationService,
        )

        companyAdministratorRoutes(
            service =
                companyAdministratorService,

            authorizationService =
                authorizationService,
        )

        clientRoutes(
            service =
                clientService,

            authorizationService =
                authorizationService,
        )


        clientPortalAdminRoutes(
            adminService =
                clientPortalAdminService,
            authorizationService =
                authorizationService,
        )

        clientPortalRoutes(
            authService =
                clientPortalAuthService,
            service =
                clientPortalService,
        )

        clientTaskCatalogRoutes(
            service =
                clientTaskCatalogService,
            authorizationService =
                authorizationService,
        )

        clientTaskGroupRoutes(
            service =
                clientTaskGroupService,
            authorizationService =
                authorizationService,
        )

        clientPatrolRoutes(
            service =
                clientPatrolService,
            authorizationService =
                authorizationService,
        )

        shiftPatrolRoutes(
            service =
                shiftPatrolService,
            authorizationService =
                authorizationService,
        )

        shiftTaskGroupAssignmentRoutes(
            service =
                shiftTaskGroupAssignmentService,
            authorizationService =
                authorizationService,
        )

        locationRoutes(
            service =
                locationService,

            authorizationService =
                authorizationService,
        )

        postOrderRoutes(
            service =
                postOrderService,
            authorizationService =
                authorizationService,
        )

        siteRoutes(
            service =
                siteService,

            authorizationService =
                authorizationService,
        )

        holidayRoutes(
            service =
                holidayService,

            authorizationService =
                authorizationService,
        )

        additionalItemRoutes(
            service =
                additionalItemService,

            authorizationService =
                authorizationService,
        )

        contractRoutes(
            service =
                contractService,

            authorizationService =
                authorizationService,
        )

        invoiceRoutes(
            service =
                invoiceService,

            pdfService =
                invoicePdfService,

            authorizationService =
                authorizationService,
        )

        billingFinanceRoutes(
            service =
                billingFinanceService,

            pdfService =
                billingFinancePdfService,

            authorizationService =
                authorizationService,
        )

        companyBillingSettingsRoutes(
            service =
                companyBillingSettingsService,

            authorizationService =
                authorizationService,
        )

        branchRoutes(
            service =
                branchService,

            authorizationService =
                authorizationService,
        )

        overtimeSettingsRoutes(
            service =
                overtimeSettingsService,

            authorizationService =
                authorizationService,
        )
        companyScheduleSettingsRoutes(
            service =
                companyScheduleSettingsService,

            authorizationService =
                authorizationService,
        )
        breakTypeRoutes(
            service =
                breakTypeService,

            authorizationService =
                authorizationService,
        )
        employeeAvailabilityRoutes(
            service =
                employeeAvailabilityManagementService,
            availabilityService =
                employeeAvailabilityService,

            authorizationService =
                authorizationService,
        )

        timeOffRoutes(
            service = timeOffService,
            authorizationService = authorizationService,
        )

        mobileTimeOffRoutes(
            service = timeOffService,
        )

        notificationRoutes(
            service = notificationService,
        )

        mobileScheduleRoutes(
            service = mobileScheduleService,
        )

        mobilePostOrderRoutes(
            service =
                mobilePostOrderService,
        )

        mobileDarRoutes(
            service =
                mobileDarService,
        )

        mobileIncidentReportRoutes(
            service =
                mobileIncidentReportService,
        )

        mobileShiftTaskRoutes(
            service =
                shiftTaskService,
        )

        mobileShiftPatrolRoutes(
            service =
                mobileShiftPatrolService,
        )

        shiftTaskRoutes(
            service =
                shiftTaskService,
            authorizationService =
                authorizationService,
        )

        shiftActivityRoutes(
            service = shiftActivityService,
            authorizationService = authorizationService,
        )

        shiftRoutes(
            service =
                shiftService,

            authorizationService =
                authorizationService,

            realtimeHub =
                scheduleRealtimeHub,

            attendanceService =
                attendanceService,
            shiftHoursCalculationRunner = shiftHoursCalculationRunner,
            notificationService = notificationService,
        )

        scheduleHealthRoutes(
            service =
                scheduleHealthService,
            authorizationService =
                authorizationService,
            branchScopeService =
                branchScopeService,
        )

        shiftSeriesRoutes(
            service =
                shiftSeriesService,

            authorizationService =
                authorizationService,

            realtimeHub =
                scheduleRealtimeHub,
        )

        scheduleWeekRoutes(
            service =
                scheduleWeekStateService,

            authorizationService =
                authorizationService,

            realtimeHub =
                scheduleRealtimeHub,
        )

        schedulingV2Routes(
            service = schedulingV2Service,
            authorizationService = authorizationService,
        )

        scheduleRealtimeRoutes(
            hub =
                scheduleRealtimeHub,

            authenticator =
                scheduleRealtimeAuthenticator,

            authorizationService =
                authorizationService,

            branchScopeService =
                branchScopeService,
        )

        notificationRealtimeRoutes(
            hub = notificationRealtimeHub,
            authenticator = scheduleRealtimeAuthenticator,
            repository = notificationRepository,
        )

        liveOperationsRoutes(
            service =
                liveOperationsService,

            authorizationService =
                authorizationService,

            branchScopeService =
                branchScopeService,
        )

        commandCenterRoutes(
            service = commandCenterService,
            authorizationService = authorizationService,
            branchScopeService = branchScopeService,
        )
        coverageRoutes(
            service =
                coverageService,

            authorizationService =
                authorizationService,
            branchScopeService =
                branchScopeService,
            realtimeHub =
                scheduleRealtimeHub,
            notificationService = notificationService,
        )
        developmentEmployeeSeederRoutes(
            service =
                developmentEmployeeSeederService,

            isDevelopment =
                true,
        )
        developmentClientSeederRoutes(
            service =
                developmentClientSeederService,

            isDevelopment =
                true,
        )
        dashboardOverviewRoutes(
            service =
                dashboardOverviewService,

            authorizationService =
                authorizationService,

            branchScopeService =
                branchScopeService,
        )

        timekeepingRoutes(
            service =
                timekeepingService,

            authorizationService =
                authorizationService,

            branchScopeService =
                branchScopeService,
        )

        timekeepingWorkflowRoutes(
            service = timekeepingWorkflowService,
            authorizationService = authorizationService,
            branchScopeService = branchScopeService,
        )
    }
}
