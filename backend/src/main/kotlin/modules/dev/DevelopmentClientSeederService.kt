package com.modules.dev

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.branch.BranchRepository
import com.modules.client.ClientRepository
import com.modules.clienttasks.ClientTaskCatalogService
import com.modules.clienttasks.CreateClientTaskCatalogRequest
import com.modules.company.CompanyRepository
import com.modules.contract.ContractService
import com.modules.contract.CreateContractRequest
import com.modules.employee.EmployeeRepository
import com.modules.location.LocationRepository
import com.modules.patrols.ClientPatrolCheckpointRequest
import com.modules.patrols.ClientPatrolService
import com.modules.patrols.ClientPatrolTemplateAssignmentRequest
import com.modules.patrols.CreateClientPatrolTemplateRequest
import com.modules.site.SiteRepository
import net.datafaker.Faker
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

/**
 * Development-only generator for a complete Client operational dataset.
 *
 * One request creates:
 * - Clients assigned to random Company Branches;
 * - one ACTIVE Contract per Client;
 * - 1..3 Locations per Client;
 * - 0..3 Sites per Location;
 * - reusable Client Task Catalog items;
 * - reusable Client Patrol Templates assigned to generated Locations/Sites.
 *
 * This service must never be exposed outside development environments.
 */
class DevelopmentClientSeederService(
    private val companyRepository: CompanyRepository,
    private val branchRepository: BranchRepository,
    private val employeeRepository: EmployeeRepository,
    private val clientRepository: ClientRepository,
    private val locationRepository: LocationRepository,
    private val siteRepository: SiteRepository,
    private val contractService: ContractService,
    private val clientTaskCatalogService: ClientTaskCatalogService,
    private val clientPatrolService: ClientPatrolService,
) {

    private val faker =
        Faker(
            Locale.US,
        )

    suspend fun seed(
        companyId: UUID,
    ): DevelopmentClientSeedResponse {

        companyRepository
            .findById(
                companyId,
            )
            ?: throw NotFoundException(
                code =
                    "COMPANY_NOT_FOUND",
                message =
                    "The requested company does not exist.",
            )

        val branches =
            branchRepository
                .findAllByCompany(
                    companyId,
                )

        if (branches.isEmpty()) {
            throw ValidationException(
                message =
                    "The company must have at least one branch before test clients can be generated.",
                details =
                    mapOf(
                        "branches" to
                                "required",
                    ),
            )
        }

        /*
         * Task Catalog and Patrol Template records require an Employee actor
         * for createdBy/updatedBy audit fields.
         */
        val actor =
            employeeRepository
                .findAllByCompany(
                    companyId,
                )
                .firstOrNull()
                ?: throw ValidationException(
                    message =
                        "The company must have at least one employee before test clients can be generated.",
                    details =
                        mapOf(
                            "employees" to
                                    "required",
                        ),
                )

        var totalContracts =
            0

        var totalLocations =
            0

        var totalSites =
            0

        var totalTasks =
            0

        var totalPatrolTemplates =
            0

        val seededClients =
            buildList {

                repeat(CLIENT_COUNT) { clientIndex ->

                    val branch =
                        branches.random()

                    val suffix =
                        uniqueSuffix()

                    val clientName =
                        faker
                            .company()
                            .name()
                            .trim()

                    val clientCode =
                        "TEST-${suffix.uppercase()}"

                    val contactFirstName =
                        faker
                            .name()
                            .firstName()
                            .trim()

                    val contactLastName =
                        faker
                            .name()
                            .lastName()
                            .trim()

                    val contactName =
                        "$contactFirstName $contactLastName"

                    val contactEmail =
                        buildTestEmail(
                            firstName =
                                contactFirstName,
                            lastName =
                                contactLastName,
                            suffix =
                                suffix,
                        )

                    val billingEmail =
                        "billing.$suffix@example.test"

                    val client =
                        clientRepository
                            .create(
                                companyId =
                                    companyId,
                                branchId =
                                    branch.id,
                                code =
                                    clientCode,
                                name =
                                    clientName,
                                contactName =
                                    contactName,
                                contactEmail =
                                    contactEmail,
                                contactPhone =
                                    faker
                                        .phoneNumber()
                                        .phoneNumber()
                                        .trim(),
                                billingEmail =
                                    billingEmail,
                                address =
                                    faker
                                        .address()
                                        .streetAddress()
                                        .trim(),
                                aptSuite =
                                    null,
                            )

                    /*
                     * Every generated Client receives one base Contract.
                     *
                     * ContractService creates the initial version as DRAFT.
                     * We activate it immediately so the generated Client is
                     * ready for Schedule/Billing tests without extra setup.
                     */
                    val contract =
                        contractService
                            .create(
                                companyId =
                                    companyId,
                                employeeId =
                                    actor.id,
                                request =
                                    CreateContractRequest(
                                        clientId =
                                            client.id
                                                .toString(),
                                        contractNumber =
                                            buildContractNumber(
                                                clientIndex =
                                                    clientIndex,
                                                suffix =
                                                    suffix,
                                            ),
                                        name =
                                            "$clientName Security Services"
                                                .take(200),
                                        invoiceGenerationFrequency =
                                            CONTRACT_INVOICE_FREQUENCY,
                                        invoiceGenerationMode =
                                            CONTRACT_INVOICE_MODE,
                                        allowEarlyCheckIn =
                                            true,
                                        overtimeMultiplier =
                                            CONTRACT_OVERTIME_MULTIPLIER,
                                        doubleTimeMultiplier =
                                            CONTRACT_DOUBLE_TIME_MULTIPLIER,
                                        effectiveDate =
                                            CONTRACT_EFFECTIVE_DATE,
                                        holidays =
                                            emptyList(),
                                    ),
                            )

                    val initialDraftVersion =
                        contract
                            .draftVersion
                            ?: throw IllegalStateException(
                                "The generated Contract did not create an initial DRAFT version.",
                            )

                    contractService
                        .activateVersion(
                            companyId =
                                companyId,
                            employeeId =
                                actor.id,
                            versionId =
                                UUID.fromString(
                                    initialDraftVersion.id,
                                ),
                        )

                    totalContracts++

                    val locationCount =
                        Random.nextInt(
                            MIN_LOCATIONS_PER_CLIENT,
                            MAX_LOCATIONS_PER_CLIENT + 1,
                        )

                    val generatedLocations =
                        buildList {

                            repeat(locationCount) { locationIndex ->

                                val payRate =
                                    randomMoney(
                                        18.0,
                                        28.0,
                                    )

                                val billRate =
                                    randomMoney(
                                        payRate.toDouble() + 8.0,
                                        payRate.toDouble() + 22.0,
                                    )

                                val location =
                                    locationRepository
                                        .create(
                                            companyId =
                                                companyId,
                                            clientId =
                                                client.id,
                                            branchId =
                                                branch.id,
                                            name =
                                                buildLocationName(
                                                    clientName =
                                                        clientName,
                                                    index =
                                                        locationIndex,
                                                ),
                                            addressLine1 =
                                                faker
                                                    .address()
                                                    .streetAddress()
                                                    .trim(),
                                            addressLine2 =
                                                null,
                                            city =
                                                faker
                                                    .address()
                                                    .city()
                                                    .trim(),
                                            state =
                                                faker
                                                    .address()
                                                    .stateAbbr()
                                                    .trim(),
                                            postalCode =
                                                faker
                                                    .address()
                                                    .zipCode()
                                                    .trim(),
                                            country =
                                                "US",
                                            timezone =
                                                DEFAULT_TIMEZONE,
                                            payRate =
                                                payRate,
                                            billRate =
                                                billRate,
                                            supervisorEmployeeId =
                                                null,
                                            geofenceActive =
                                                false,
                                            geofenceRadius =
                                                null,
                                            purchaseOrderNumber = null,
                                            salesTaxRate = BigDecimal.ZERO,
                                        )

                                totalLocations++

                                val siteCount =
                                    Random.nextInt(
                                        MIN_SITES_PER_LOCATION,
                                        MAX_SITES_PER_LOCATION + 1,
                                    )

                                val sites =
                                    buildList {

                                        repeat(siteCount) { siteIndex ->

                                            val site =
                                                siteRepository
                                                    .create(
                                                        companyId =
                                                            companyId,
                                                        locationId =
                                                            location.id,
                                                        name =
                                                            buildSiteName(
                                                                index =
                                                                    siteIndex,
                                                            ),
                                                        payRate =
                                                            payRate,
                                                        billRate =
                                                            billRate,
                                                        geofenceActive =
                                                            false,
                                                        geofenceRadius =
                                                            null,
                                                    )

                                            add(
                                                site,
                                            )

                                            totalSites++
                                        }
                                    }

                                add(
                                    SeededLocation(
                                        id =
                                            location.id,
                                        name =
                                            location.name,
                                        sites =
                                            sites.map {
                                                SeededSite(
                                                    id =
                                                        it.id,
                                                    name =
                                                        it.name,
                                                )
                                            },
                                    )
                                )
                            }
                        }

                    val taskCount =
                        Random.nextInt(
                            MIN_TASKS_PER_CLIENT,
                            MAX_TASKS_PER_CLIENT + 1,
                        )

                    repeat(taskCount) { taskIndex ->

                        val taskDefinition =
                            TASK_DEFINITIONS[
                                taskIndex %
                                        TASK_DEFINITIONS.size
                            ]

                        clientTaskCatalogService
                            .create(
                                companyId =
                                    companyId,
                                clientId =
                                    client.id,
                                employeeId =
                                    actor.id,
                                request =
                                    CreateClientTaskCatalogRequest(
                                        name =
                                            "${taskDefinition.name} ${taskIndex + 1}",
                                        instructions =
                                            taskDefinition.instructions,
                                    ),
                            )

                        totalTasks++
                    }

                    val patrolCount =
                        Random.nextInt(
                            MIN_PATROLS_PER_CLIENT,
                            MAX_PATROLS_PER_CLIENT + 1,
                        )

                    repeat(patrolCount) { patrolIndex ->

                        val patrolDefinition =
                            PATROL_DEFINITIONS[
                                patrolIndex %
                                        PATROL_DEFINITIONS.size
                            ]

                        val targetLocation =
                            generatedLocations.random()

                        /*
                         * When the selected Location has Sites, sometimes bind
                         * the Patrol specifically to one Site. Otherwise the
                         * assignment remains Location-wide.
                         */
                        val targetSite =
                            if (
                                targetLocation.sites.isNotEmpty() &&
                                Random.nextBoolean()
                            ) {
                                targetLocation.sites.random()
                            } else {
                                null
                            }

                        clientPatrolService
                            .create(
                                companyId =
                                    companyId,
                                clientId =
                                    client.id,
                                employeeId =
                                    actor.id,
                                request =
                                    CreateClientPatrolTemplateRequest(
                                        name =
                                            "${patrolDefinition.name} ${patrolIndex + 1}",
                                        description =
                                            patrolDefinition.description,
                                        checkpoints =
                                            patrolDefinition
                                                .checkpoints
                                                .mapIndexed {
                                                        checkpointIndex,
                                                        checkpoint ->

                                                    ClientPatrolCheckpointRequest(
                                                        name =
                                                            checkpoint.name,
                                                        instructions =
                                                            checkpoint.instructions,
                                                        sortOrder =
                                                            checkpointIndex,
                                                        required =
                                                            true,
                                                    )
                                                },
                                        assignments =
                                            listOf(
                                                ClientPatrolTemplateAssignmentRequest(
                                                    locationId =
                                                        targetLocation
                                                            .id
                                                            .toString(),
                                                    siteId =
                                                        targetSite
                                                            ?.id
                                                            ?.toString(),
                                                )
                                            ),
                                    ),
                            )

                        totalPatrolTemplates++
                    }

                    add(
                        DevelopmentSeededClientResponse(
                            id =
                                client.id.toString(),
                            code =
                                client.code,
                            name =
                                client.name,
                            branchId =
                                branch.id.toString(),
                            contractId =
                                contract.id,
                            locations =
                                generatedLocations.map {
                                    DevelopmentSeededLocationResponse(
                                        id =
                                            it.id.toString(),
                                        name =
                                            it.name,
                                        siteIds =
                                            it.sites.map { site ->
                                                site.id.toString()
                                            },
                                    )
                                },
                            taskCount =
                                taskCount,
                            patrolTemplateCount =
                                patrolCount,
                        )
                    )
                }
            }

        return DevelopmentClientSeedResponse(
            companyId =
                companyId.toString(),
            createdByEmployeeId =
                actor.id.toString(),
            createdClients =
                seededClients.size,
            createdContracts =
                totalContracts,
            createdLocations =
                totalLocations,
            createdSites =
                totalSites,
            createdTasks =
                totalTasks,
            createdPatrolTemplates =
                totalPatrolTemplates,
            clients =
                seededClients,
        )
    }

    private fun uniqueSuffix(): String =
        UUID.randomUUID()
            .toString()
            .replace(
                "-",
                "",
            )
            .take(8)
            .lowercase()

    private fun buildTestEmail(
        firstName: String,
        lastName: String,
        suffix: String,
    ): String {

        val localPart =
            "$firstName.$lastName"
                .lowercase()
                .replace(
                    NON_EMAIL_CHARACTER_REGEX,
                    "",
                )
                .trim('.')
                .take(45)
                .ifBlank {
                    "contact"
                }

        return "$localPart.$suffix@example.test"
    }

    private fun buildContractNumber(
        clientIndex: Int,
        suffix: String,
    ): String =
        "TEST-CONTRACT-${clientIndex + 1}-${suffix.uppercase()}"

    private fun buildLocationName(
        clientName: String,
        index: Int,
    ): String {

        val label =
            LOCATION_NAMES[
                index %
                        LOCATION_NAMES.size
            ]

        return "$clientName - $label"
            .take(200)
    }

    private fun buildSiteName(
        index: Int,
    ): String =
        SITE_NAMES[
            index %
                    SITE_NAMES.size
        ]

    private fun randomMoney(
        min: Double,
        max: Double,
    ): BigDecimal =
        BigDecimal
            .valueOf(
                Random.nextDouble(
                    min,
                    max,
                )
            )
            .setScale(
                2,
                RoundingMode.HALF_UP,
            )

    private data class SeededLocation(
        val id: UUID,
        val name: String,
        val sites: List<SeededSite>,
    )

    private data class SeededSite(
        val id: UUID,
        val name: String,
    )

    private data class TaskDefinition(
        val name: String,
        val instructions: String,
    )

    private data class PatrolDefinition(
        val name: String,
        val description: String,
        val checkpoints: List<CheckpointDefinition>,
    )

    private data class CheckpointDefinition(
        val name: String,
        val instructions: String,
    )

    companion object {

        const val CLIENT_COUNT =
            10

        private const val MIN_LOCATIONS_PER_CLIENT =
            1

        private const val MAX_LOCATIONS_PER_CLIENT =
            3

        private const val MIN_SITES_PER_LOCATION =
            0

        private const val MAX_SITES_PER_LOCATION =
            3

        private const val MIN_TASKS_PER_CLIENT =
            5

        private const val MAX_TASKS_PER_CLIENT =
            10

        private const val MIN_PATROLS_PER_CLIENT =
            2

        private const val MAX_PATROLS_PER_CLIENT =
            4

        private const val DEFAULT_TIMEZONE =
            "America/Chicago"

        /*
         * Contract values intentionally stay deterministic so tests that rely
         * on billing behavior are easier to understand and reproduce.
         */
        private const val CONTRACT_INVOICE_FREQUENCY =
            "WEEKLY"

        private const val CONTRACT_INVOICE_MODE =
            "COMBINED_BY_CLIENT"

        private const val CONTRACT_OVERTIME_MULTIPLIER =
            "1.50"

        private const val CONTRACT_DOUBLE_TIME_MULTIPLIER =
            "2.00"

        private val CONTRACT_EFFECTIVE_DATE =
            LocalDate
                .of(
                    2026,
                    1,
                    1,
                )
                .toString()

        private val NON_EMAIL_CHARACTER_REGEX =
            Regex(
                "[^a-z0-9.]",
            )

        private val LOCATION_NAMES =
            listOf(
                "Main Facility",
                "Distribution Center",
                "Corporate Office",
            )

        private val SITE_NAMES =
            listOf(
                "Main Building",
                "Parking Area",
                "Warehouse",
            )

        private val TASK_DEFINITIONS =
            listOf(
                TaskDefinition(
                    name =
                        "Inspect main entrance",
                    instructions =
                        "Inspect the main entrance and verify that access points are secure.",
                ),
                TaskDefinition(
                    name =
                        "Review visitor log",
                    instructions =
                        "Review the visitor log and confirm entries are complete and current.",
                ),
                TaskDefinition(
                    name =
                        "Check emergency exits",
                    instructions =
                        "Verify emergency exits are accessible, unobstructed and secure.",
                ),
                TaskDefinition(
                    name =
                        "Inspect parking area",
                    instructions =
                        "Walk the parking area and report suspicious activity or safety issues.",
                ),
                TaskDefinition(
                    name =
                        "Verify restricted areas",
                    instructions =
                        "Confirm restricted areas remain secured and access controls are functioning.",
                ),
                TaskDefinition(
                    name =
                        "Check fire equipment",
                    instructions =
                        "Visually verify fire extinguishers and emergency equipment are present and accessible.",
                ),
                TaskDefinition(
                    name =
                        "Review loading area",
                    instructions =
                        "Inspect the loading area and verify doors and gates are secured.",
                ),
                TaskDefinition(
                    name =
                        "Document shift conditions",
                    instructions =
                        "Record notable conditions, hazards or operational issues observed during the shift.",
                ),
                TaskDefinition(
                    name =
                        "Verify exterior lighting",
                    instructions =
                        "Inspect exterior lighting and report fixtures that are not operating.",
                ),
                TaskDefinition(
                    name =
                        "Inspect perimeter",
                    instructions =
                        "Inspect the property perimeter for damage, unauthorized access or suspicious activity.",
                ),
            )

        private val PATROL_DEFINITIONS =
            listOf(
                PatrolDefinition(
                    name =
                        "Exterior Patrol",
                    description =
                        "Routine exterior security patrol covering access points and perimeter areas.",
                    checkpoints =
                        listOf(
                            CheckpointDefinition(
                                name =
                                    "Main Entrance",
                                instructions =
                                    "Verify doors, locks and the immediate entrance area.",
                            ),
                            CheckpointDefinition(
                                name =
                                    "Parking Area",
                                instructions =
                                    "Inspect parked vehicles, lighting and pedestrian areas.",
                            ),
                            CheckpointDefinition(
                                name =
                                    "Rear Access",
                                instructions =
                                    "Inspect rear doors, gates and service access points.",
                            ),
                            CheckpointDefinition(
                                name =
                                    "Property Perimeter",
                                instructions =
                                    "Walk the perimeter and report unusual activity or damage.",
                            ),
                        ),
                ),
                PatrolDefinition(
                    name =
                        "Interior Patrol",
                    description =
                        "Routine interior patrol of common, restricted and emergency areas.",
                    checkpoints =
                        listOf(
                            CheckpointDefinition(
                                name =
                                    "Lobby",
                                instructions =
                                    "Inspect lobby access and common areas.",
                            ),
                            CheckpointDefinition(
                                name =
                                    "Emergency Exit",
                                instructions =
                                    "Verify the exit is unobstructed and secure.",
                            ),
                            CheckpointDefinition(
                                name =
                                    "Restricted Area",
                                instructions =
                                    "Verify restricted access controls and doors.",
                            ),
                        ),
                ),
                PatrolDefinition(
                    name =
                        "Closing Patrol",
                    description =
                        "End-of-day patrol focused on securing the property.",
                    checkpoints =
                        listOf(
                            CheckpointDefinition(
                                name =
                                    "Front Doors",
                                instructions =
                                    "Confirm front doors are secured.",
                            ),
                            CheckpointDefinition(
                                name =
                                    "Service Doors",
                                instructions =
                                    "Confirm service and loading doors are secured.",
                            ),
                            CheckpointDefinition(
                                name =
                                    "Parking Area",
                                instructions =
                                    "Complete a final visual inspection of the parking area.",
                            ),
                            CheckpointDefinition(
                                name =
                                    "Alarm Area",
                                instructions =
                                    "Verify the alarm area is clear and ready for closing procedures.",
                            ),
                        ),
                ),
                PatrolDefinition(
                    name =
                        "Safety Patrol",
                    description =
                        "General safety-focused inspection of operational areas.",
                    checkpoints =
                        listOf(
                            CheckpointDefinition(
                                name =
                                    "Emergency Equipment",
                                instructions =
                                    "Confirm emergency equipment is present and accessible.",
                            ),
                            CheckpointDefinition(
                                name =
                                    "Hallways",
                                instructions =
                                    "Check for obstructions, spills or safety hazards.",
                            ),
                            CheckpointDefinition(
                                name =
                                    "Exterior Lighting",
                                instructions =
                                    "Verify exterior lighting is operating normally.",
                            ),
                        ),
                ),
            )
    }
}
