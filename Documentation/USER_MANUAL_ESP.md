# GuardCommand --- Manual de Uso

**Versión del manual:** 1.0\
**Fecha:** 20 de septiembre de 2026\
**Alcance:** Aplicación web administrativa y Client Portal.

> Este manual está basado en la estructura y funcionalidades presentes
> en los snapshots actuales de Backend y Web. Las opciones visibles
> dependen de los permisos asignados al usuario.

------------------------------------------------------------------------

## 1. Introducción

GuardCommand es una plataforma para administrar operaciones de
seguridad: empleados, clientes, ubicaciones, programación de turnos,
cobertura, asistencia, nómina, facturación, cumplimiento, capacitación,
reportes y acceso para clientes.

El flujo general del sistema es:

**Configuración → Empleados y Clientes → Schedule → Operations → Time &
Attendance → Payroll / Billing → Reports**

### 1.1 Acceso

1.  Abra GuardCommand.
2.  Ingrese sus credenciales en **Login**.
3.  Después de autenticarse, el sistema muestra únicamente las opciones
    permitidas para su usuario.
4.  Para cerrar sesión, use **Log out** en la parte inferior del menú
    lateral.

### 1.2 Permisos

GuardCommand utiliza permisos para controlar tanto la navegación como
las operaciones disponibles. Por esta razón, dos usuarios pueden ver
diferentes módulos, botones o acciones.

Si una opción descrita en este manual no aparece, verifique primero los
permisos del rol asignado.

------------------------------------------------------------------------

# 2. Navegación principal

El menú lateral puede contener:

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

Los grupos como Operations, Payroll, Billing, HR, Reports y Company
Settings pueden expandirse o contraerse.

------------------------------------------------------------------------

# 3. Overview

**Overview** es la página inicial después de iniciar sesión.

Utilícela como punto de entrada general a GuardCommand. Para operaciones
del día a día, el módulo más importante es normalmente **Operations →
Command Center**.

------------------------------------------------------------------------

# 4. Companies

> Disponible principalmente para usuarios con permisos de plataforma.

Desde **Companies** se puede consultar la lista de compañías disponibles
y, según permisos:

1.  Crear una compañía.
2.  Abrir el detalle de una compañía.
3.  Consultar su información y configuración disponible.

En una instalación normal de un solo tenant, la mayoría de los usuarios
operativos no necesita trabajar directamente con este módulo.

------------------------------------------------------------------------

# 5. Employees

## 5.1 Lista de empleados

Abra **Employees** para consultar los empleados de la compañía.

Desde este módulo, según permisos, puede:

-   Consultar empleados.
-   Crear un empleado.
-   Abrir su detalle.
-   Editar su información.

## 5.2 Crear un empleado

1.  Abra **Employees**.
2.  Seleccione la acción para crear un empleado.
3.  Capture la información requerida.
4.  Guarde el registro.
5.  Abra el detalle del empleado para completar información adicional
    cuando corresponda.

## 5.3 Employee Detail

El detalle del empleado funciona como punto central para información
relacionada con el trabajador.

Desde aquí se integran funciones de HR y accesos a información
relacionada como credenciales, capacitación y compensación, dependiendo
de los permisos del usuario.

------------------------------------------------------------------------

# 6. HR --- Employee Management

Abra **HR → HR Dashboard** para consultar el estado general de recursos
humanos.

El módulo profesional de HR incluye información relacionada con:

-   Información laboral.
-   Contactos de emergencia.
-   Documentos.
-   Historial de empleo.
-   Notas internas.
-   Acciones correctivas.
-   Timeline del empleado.

## 6.1 Emergency Contacts

Utilice esta sección para registrar contactos de emergencia del
empleado.

## 6.2 HR Documents

Permite administrar documentación del empleado. Las categorías
disponibles incluyen:

-   Employment Contract
-   Identification
-   Signed Policy
-   Tax/Payroll
-   Certification
-   Other

## 6.3 Employment History

El historial laboral permite registrar eventos como:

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

Permite documentar acciones como:

-   Verbal Warning
-   Written Warning
-   Final Warning
-   Suspension
-   Other

Los registros pueden contener fechas, descripción, expectativas o plan,
estado, acknowledgement y documentación relacionada.

## 6.5 Timeline

La línea de tiempo presenta una vista consolidada de eventos relevantes
del empleado. Debe utilizarse como referencia histórica; los registros
fuente continúan perteneciendo a sus módulos correspondientes.

------------------------------------------------------------------------

# 7. Time Off

Abra **Time Off** para consultar y administrar la información de tiempo
libre disponible para los empleados, de acuerdo con sus permisos.

La disponibilidad y el tiempo libre pueden afectar la elegibilidad de un
empleado para determinados turnos.

------------------------------------------------------------------------

# 8. Clients

## 8.1 Lista de clientes

Abra **Clients** para consultar los clientes registrados.

Según permisos puede:

-   Crear clientes.
-   Abrir el detalle.
-   Editar información.
-   Acceder a ubicaciones y configuración relacionada.

## 8.2 Locations y Sites

Los turnos se relacionan con clientes y ubicaciones. Una ubicación puede
contener Sites cuando la operación necesita un nivel adicional de
organización.

Antes de programar turnos, asegúrese de que la estructura
correspondiente de Client → Location → Site esté correctamente
configurada.

## 8.3 Contracts

Los contratos permiten mantener la configuración contractual relacionada
con un cliente. GuardCommand utiliza versiones de contrato para
conservar el historial de cambios.

------------------------------------------------------------------------

# 9. Operations --- Command Center

Abra **Operations → Command Center**.

Command Center reúne información operacional que requiere atención y
funciona como una vista central para supervisores.

Puede resumir información como:

-   Personal On Duty.
-   Excepciones de Live Operations.
-   Problemas de Coverage.
-   Solicitudes pendientes de Open Shifts.
-   Shift Swaps pendientes.
-   Riesgos de compliance.
-   Incidentes recientes.
-   Actividad operacional reciente.

Las tarjetas y elementos del Command Center sirven como accesos hacia el
módulo responsable de resolver cada situación.

------------------------------------------------------------------------

# 10. Operations --- Live Operations

Abra **Operations → Live Operations** para consultar la ejecución de los
turnos.

Utilice esta pantalla para comparar la operación programada con la
actividad real y detectar situaciones que necesitan revisión.

Para investigar un turno con mayor detalle, utilice también **Shift
Activity** y **Time & Attendance**.

------------------------------------------------------------------------

# 11. Operations --- Dispatch / Coverage

Abra **Operations → Dispatch / Coverage**.

Coverage se utiliza para gestionar turnos que necesitan asignación o
reemplazo.

## 11.1 Suggested Officers

Al buscar un reemplazo, GuardCommand evalúa candidatos utilizando las
reglas centrales de elegibilidad.

Entre los factores considerados se encuentran:

-   Empleado activo.
-   Acceso a la branch.
-   Disponibilidad.
-   Conflictos de horario.
-   Credenciales requeridas.
-   Training requerido.
-   Horas semanales proyectadas.
-   Riesgo de overtime proyectado.

Los candidatos elegibles se presentan primero. El overtime proyectado
funciona como advertencia y no necesariamente como bloqueo.

> La lista es una ayuda para el supervisor. GuardCommand no sustituye la
> decisión operacional del usuario.

## 11.2 Asignar un reemplazo

1.  Abra el caso de Coverage.
2.  Revise los candidatos sugeridos.
3.  Revise las razones de elegibilidad o advertencias.
4.  Seleccione el empleado.
5.  Confirme la asignación.

GuardCommand vuelve a validar la elegibilidad al realizar la asignación.

------------------------------------------------------------------------

# 12. Operations --- Open Shift Requests

Abra **Operations → Open Shift Requests**.

Un Open Shift es un turno publicado que no tiene empleado asignado y que
puede ser solicitado por empleados mediante Self-Service.

La pantalla administrativa permite revisar solicitudes y, según
permisos:

-   Consultar quién solicitó el turno.
-   Revisar la elegibilidad actual.
-   Revisar horas semanales proyectadas.
-   Aprobar y asignar.
-   Rechazar la solicitud.
-   Agregar una nota de decisión.

Antes de aprobar, revise cualquier razón de elegibilidad mostrada por el
sistema.

------------------------------------------------------------------------

# 13. Operations --- Shift Swaps

Abra **Operations → Shift Swaps**.

El flujo general es:

1.  Un empleado solicita intercambiar un turno propio.
2.  Otro empleado elegible acepta la propuesta.
3.  El supervisor revisa la solicitud.
4.  El supervisor aprueba o rechaza.
5.  Al aprobar, GuardCommand reasigna el turno y actualiza los cálculos
    relacionados.

La elegibilidad del empleado sustituto se valida antes de completar el
cambio.

------------------------------------------------------------------------

# 14. Operations --- Shift Activity

Abra **Operations → Shift Activity** para consultar actividad
relacionada con turnos.

Seleccione un registro para abrir **Shift Activity Detail** cuando
necesite investigar el historial de un turno con mayor profundidad.

------------------------------------------------------------------------

# 15. Schedule

Abra **Operations → Schedule**.

Schedule es el módulo principal para construir y publicar la
programación de trabajo.

## 15.1 Seleccionar periodo

Seleccione la branch y la semana que desea administrar. La programación
se presenta dentro del rango seleccionado.

## 15.2 Crear un Shift

1.  Abra la semana correspondiente.
2.  Inicie la creación de un Shift.
3.  Seleccione Client.
4.  Seleccione Location.
5.  Seleccione Site cuando corresponda.
6.  Seleccione Employee o deje el turno sin asignar cuando el flujo lo
    requiera.
7.  Capture fecha/hora inicial y final.
8.  Configure opciones de billing disponibles.
9.  Agregue notas si son necesarias.
10. Configure breaks.
11. Guarde el turno.

GuardCommand valida la elegibilidad cuando se asigna un empleado.

## 15.3 Editar un Shift

Abra el turno y utilice la acción de edición.

Puede modificar información como:

-   Employee.
-   Client / Location / Site.
-   Inicio y fin.
-   Opciones de billing.
-   Notes.
-   Breaks.

Los cambios que afecten payroll o billing disparan las actualizaciones
correspondientes del sistema.

## 15.4 Schedule Conflicts

GuardCommand puede detectar conflictos de horario para evitar
asignaciones incompatibles.

Además de conflictos, la elegibilidad considera disponibilidad,
credenciales y training.

## 15.5 Shift Series

Utilice Shift Series para manejar recurrencia de turnos. GuardCommand
mantiene esta función separada de **Copy Week**: Shift Series representa
recurrencia; Copy Week duplica una programación semanal existente.

------------------------------------------------------------------------

# 16. Schedule Health

Schedule incluye herramientas para revisar la salud de la programación.

Utilice Schedule Health para detectar situaciones que requieren atención
antes de considerar una semana lista para operar.

------------------------------------------------------------------------

# 17. Professional Scheduling V2

## 17.1 Publish Preflight

Antes de publicar una semana, GuardCommand ejecuta un **Preflight**.

El Preflight puede detectar:

-   Shifts sin empleado.
-   Empleados no elegibles.
-   Conflictos.
-   Credenciales requeridas.
-   Training requerido.
-   Overtime proyectado.

Los resultados se clasifican principalmente como:

-   **BLOCKING** --- debe resolverse antes de publicar.
-   **WARNING** --- requiere atención, pero no necesariamente impide la
    publicación.

Projected Overtime se maneja como warning.

## 17.2 Publicar una semana

1.  Abra la semana.
2.  Ejecute/revise el Preflight.
3.  Resuelva los blockers.
4.  Revise los warnings.
5.  Confirme **Publish**.

Los shifts correspondientes pasan al estado publicado.

## 17.3 Cambios después de publicar

Una programación publicada tiene controles adicionales.

Cuando edite un Shift que ya está **PUBLISHED**, GuardCommand requiere
una razón del cambio.

1.  Abra el Shift publicado.
2.  Realice el cambio.
3.  Capture un motivo significativo.
4.  Confirme.

El sistema conserva auditoría del cambio, incluyendo el estado anterior
y nuevo.

## 17.4 Copy Week

Copy Week permite usar una semana existente como base para otra.

1.  Abra Scheduling V2.
2.  Seleccione la semana fuente.
3.  Seleccione la fecha correspondiente a la semana destino.
4.  Ejecute **Copy Week**.
5.  Revise el resultado y las advertencias.

Los turnos copiados se crean como **DRAFT**.

Para empleados previamente asignados, GuardCommand vuelve a evaluar
elegibilidad en las nuevas fechas:

-   Si el empleado continúa siendo elegible, la asignación puede
    conservarse.
-   Si existe un blocker, el turno se copia sin asignación y se genera
    una advertencia.

Los breaks también se trasladan a las fechas correspondientes.

> Copy Week no sustituye Shift Series. Utilice Shift Series para
> recurrencia y Copy Week para reutilizar una programación semanal.

------------------------------------------------------------------------

# 18. Schedule Settings

Abra **Company Settings → Schedule Settings**.

Utilice esta sección para administrar configuración relacionada con
Schedule disponible para la compañía.

Los cambios de configuración deben realizarse con cuidado porque pueden
afectar la forma en que se construyen o procesan turnos.

------------------------------------------------------------------------

# 19. Payroll --- Holidays

Abra **Payroll → Holidays**.

Desde aquí puede consultar y, según permisos:

-   Crear holidays.
-   Editarlos.
-   Mantener la configuración utilizada por los cálculos
    correspondientes.

------------------------------------------------------------------------

# 20. Payroll --- Overtime Settings

Abra **Payroll → Overtime Settings**.

Esta sección administra reglas/configuración de overtime disponibles
para la compañía.

Los cambios deben revisarse cuidadosamente porque pueden afectar futuras
clasificaciones de horas.

------------------------------------------------------------------------

# 21. Time & Attendance

Abra **Payroll → Time & Attendance**.

Este módulo permite revisar la calidad de los datos de asistencia antes
de payroll.

El dashboard incluye métricas como:

-   Total Shifts.
-   Missing Punches.
-   Pending Review.
-   Approved.
-   Adjusted.
-   Blocking Exceptions.
-   Active Period Locks.

## 21.1 Regla de punches

GuardCommand preserva los Clock In y Clock Out originales.

Las correcciones administrativas no modifican los punches originales; se
aplican sobre las capas correspondientes para conservar el historial.

## 21.2 Missing Punches

Un turno sin Clock In puede ser revisado como un turno no trabajado.

Un turno que tiene Clock In pero no tiene Clock Out representa una
excepción bloqueante que debe resolverse antes de completar determinados
procesos de payroll.

## 21.3 Review Workflow

Los timesheets pueden pasar por estados de revisión como:

-   PENDING
-   APPROVED
-   REOPENED

Para reabrir un registro aprobado se requiere una razón.

------------------------------------------------------------------------

# 22. Timesheets

Abra **Payroll → Timesheets**.

La pantalla permite revisar información como:

-   Scheduled vs Actual.
-   Payroll Time.
-   Exceptions.
-   Adjustments.
-   Approval status.

Utilice los filtros disponibles para encontrar empleados, branches o
periodos específicos.

## 22.1 Ajustes

Cuando se realiza una corrección, GuardCommand mantiene el punch
original y registra el ajuste correspondiente.

## 22.2 Period Locking

Un periodo puede bloquearse cuando los timesheets relevantes están
aprobados y no existen excepciones bloqueantes de Payroll.

Después del bloqueo, no deben realizarse correcciones silenciosas sobre
el tiempo de payroll.

------------------------------------------------------------------------

# 23. Pay Periods

Abra **Payroll → Pay Periods**.

Los Pay Periods definen los rangos utilizados para organizar el
procesamiento de payroll.

Revise el periodo correcto antes de generar o finalizar un Payroll Run.

------------------------------------------------------------------------

# 24. Payroll Runs

Abra **Payroll → Payroll Runs**.

El flujo profesional de Payroll es:

**DRAFT → REVIEW → FINALIZED**

No se debe finalizar directamente desde DRAFT.

## 24.1 Crear y revisar un Run

1.  Seleccione el Pay Period.
2.  Cree o abra el Payroll Run.
3.  Revise el resumen.
4.  Abra Validation.
5.  Resuelva blockers.
6.  Revise warnings.
7.  Revise earnings y adjustments.
8.  Pase el Run a REVIEW.
9.  Finalice cuando esté listo.

## 24.2 Clasificación de horas

Payroll consume las horas ya clasificadas por el cálculo de horas del
sistema. No vuelve a reclasificar REG/OT/DBL durante la ejecución del
Payroll Run.

Las categorías pueden incluir:

-   Regular.
-   Overtime.
-   Double Time.
-   Holiday.

## 24.3 Validation Center

Antes de finalizar, revise las excepciones.

Ejemplos importantes:

-   Shift programado sin Clock In: puede representar que el empleado no
    trabajó; no debe bloquear automáticamente payroll y puede
    contabilizar 0 horas.
-   Clock In sin Clock Out: excepción bloqueante.

## 24.4 Finalize

Finalize:

1.  Ejecuta nuevamente las validaciones.
2.  Conserva snapshots necesarios.
3.  Marca las fuentes correspondientes como procesadas.
4.  Cierra el periodo según el workflow de Payroll.

## 24.5 Void

Un Payroll Run finalizado puede requerir Void según permisos y reglas
del sistema.

Void requiere una razón significativa. La acción queda registrada en la
auditoría del Run.

## 24.6 Payroll History

El historial permite consultar payroll previo de un empleado cuando se
necesita investigar pagos o periodos anteriores.

------------------------------------------------------------------------

# 25. Billing --- Invoices

Abra **Billing → Invoices**.

Desde aquí puede consultar invoices y abrir su detalle.

El detalle de Invoice reúne información financiera relacionada con la
factura, incluyendo líneas y estado disponible.

------------------------------------------------------------------------

# 26. Generate Invoices

Abra **Billing → Generate Invoices**.

Utilice esta función para generar invoices a partir de la información
operativa/billable disponible.

Antes de finalizar resultados, revise cuidadosamente el periodo,
clientes, ubicaciones y datos incluidos en la generación.

------------------------------------------------------------------------

# 27. Accounts Receivable

Abra **Billing → Accounts Receivable**.

Esta sección permite dar seguimiento a saldos y cobranza.

Puede incluir:

-   Invoices finalizados.
-   Payments.
-   Credit Memos.
-   Balances.
-   Aging.
-   Collection activities.

La pantalla permite exportar información de Accounts Receivable a CSV
cuando la función está disponible.

------------------------------------------------------------------------

# 28. Collections

Dentro de una Invoice finalizada se pueden registrar actividades de
cobranza.

Los tipos soportados incluyen:

-   NOTE
-   EMAIL
-   PHONE_CALL
-   PAYMENT_PROMISE
-   DISPUTE
-   OTHER

Una actividad puede incluir:

-   Nota.
-   Promised payment date.
-   Next follow-up.
-   Usuario que registró la actividad.
-   Fecha/hora.

------------------------------------------------------------------------

# 29. Billing Settings

Abra **Billing → Billing Settings** para administrar configuración
financiera disponible para la compañía.

Cambios en esta sección pueden afectar futuros procesos de facturación.

------------------------------------------------------------------------

# 30. Compliance

Abra **Compliance** para consultar el estado de credenciales.

El módulo incluye:

-   Compliance Dashboard.
-   Employee Credentials.
-   Credential Types.
-   Compliance Requirements.

## 30.1 Credential Types

Abra **Company Settings → Credential Types** para definir los tipos de
credencial administrados por GuardCommand.

## 30.2 Employee Credentials

Permite registrar y consultar credenciales de empleados, incluyendo
información de vigencia y documentación cuando corresponda.

## 30.3 Compliance Requirements

Abra **Company Settings → Compliance Requirements** para configurar
credenciales requeridas para la operación.

Las credenciales requeridas forman parte de la evaluación de
elegibilidad de Schedule.

Una credencial faltante, inválida o expirada puede impedir la asignación
de un empleado a un turno que la requiera.

------------------------------------------------------------------------

# 31. Training

Abra **HR → Training**.

El módulo administra:

-   Training Dashboard.
-   Training Courses.
-   Employee Training.
-   Training Requirements.

## 31.1 Courses

Los cursos pueden incluir reglas de validez y renovación.

## 31.2 Employee Training

Las asignaciones pueden utilizar estados como:

-   ASSIGNED
-   IN_PROGRESS
-   COMPLETED
-   WAIVED

El sistema también puede determinar estados efectivos como OVERDUE o
EXPIRED.

## 31.3 Training Requirements

Los requisitos pueden configurarse para locations como REQUIRED u
OPTIONAL.

El training REQUIRED forma parte de la elegibilidad de Schedule.

------------------------------------------------------------------------

# 32. Reports

El grupo **Reports** contiene cuatro áreas principales.

## 32.1 Operations

**Reports → Operations**

Permite consultar información operacional relacionada con shifts,
coverage, incidents y patrol activity disponible.

## 32.2 Labor & Payroll

**Reports → Labor & Payroll**

Incluye información relacionada con horas de labor y categorías como
REG/OT/DBL/HOL.

## 32.3 Billing & Financial

**Reports → Billing & Financial**

Incluye información financiera relacionada con invoices y revenue.

## 32.4 Compliance & HR

**Reports → Compliance & HR**

Permite consultar información agregada de compliance y training.

Los reportes utilizan filtros de fecha y respetan los permisos
correspondientes.

------------------------------------------------------------------------

# 33. Profitability

Abra **Profitability** cuando su rol tenga acceso.

Esta vista relaciona revenue de invoices finalizados con labor cost
proveniente de payroll.

Puede mostrar métricas como:

-   Revenue.
-   Labor Cost.
-   Regular Cost.
-   Overtime Cost.
-   Double-Time Cost.
-   Gross Profit.
-   Gross Margin.
-   Billed Hours.
-   Paid Hours.

Utilice los filtros disponibles para analizar el periodo requerido.

------------------------------------------------------------------------

# 34. Notifications

GuardCommand incluye una pantalla de **Notifications**.

Las notificaciones pueden informar al usuario sobre eventos relevantes
generados por distintos workflows del sistema.

Revise esta sección regularmente si su operación utiliza notificaciones
internas.

------------------------------------------------------------------------

# 35. Company Settings

## 35.1 Audit Log

Abra **Company Settings → Audit Log**.

El Audit Log permite consultar actividad registrada por el sistema para
investigación y trazabilidad.

## 35.2 Branches

Abra **Company Settings → Branches**.

Las branches ayudan a separar el alcance operacional. Diferentes módulos
aplican branch scope para controlar qué información puede consultar o
administrar un usuario.

## 35.3 Additional Items

Abra **Company Settings → Additional Items** para consultar y mantener
los elementos adicionales configurables disponibles en el sistema.

## 35.4 Roles

Abra **Company Settings → Roles**.

Desde Roles se administran roles y permisos.

Al modificar permisos, considere que estos determinan:

-   Qué opciones aparecen en navegación.
-   Qué páginas puede abrir el usuario.
-   Qué operaciones puede ejecutar.

------------------------------------------------------------------------

# 36. Client Portal

GuardCommand dispone de un portal separado para clientes.

El acceso utiliza una identidad y sesión independientes de los usuarios
internos.

Las secciones disponibles pueden incluir:

-   Dashboard.
-   Schedule.
-   Live Operations.
-   DAR.
-   Incidents.
-   Patrols.
-   Post Orders.
-   Invoices.
-   Documents.

Cada usuario del portal está limitado a su compañía/cliente y a las
funciones que tenga habilitadas.

## 36.1 Schedule

El cliente puede consultar la programación permitida. La información del
officer se presenta de forma limitada según las reglas del portal.

## 36.2 Live Operations

Permite consultar información operacional disponible para el cliente.

## 36.3 DAR

Permite consultar Daily Activity Reports disponibles para el cliente.

## 36.4 Incidents

El portal muestra los incidentes permitidos para el cliente conforme al
estado definido por el sistema.

## 36.5 Patrols

Permite consultar información de patrols y detalles de checkpoints
disponibles.

## 36.6 Post Orders

Permite consultar Post Orders activos/vigentes disponibles para el
cliente.

## 36.7 Invoices

El cliente puede consultar invoices finalizados y su información
financiera disponible.

## 36.8 Documents

Permite acceder a documentos compartidos con el cliente.

------------------------------------------------------------------------

# 37. Flujos recomendados

## 37.1 Schedule → Operations

1.  Configure empleados, clientes y locations.
2.  Cree los shifts.
3.  Revise Schedule Health.
4.  Ejecute Publish Preflight.
5.  Resuelva blockers.
6.  Revise warnings.
7.  Publique.
8.  Supervise ejecución desde Command Center / Live Operations.
9.  Utilice Coverage para excepciones de personal.

## 37.2 Shift → Time & Attendance → Payroll

1.  Shift publicado.
2.  Employee realiza Clock In/Clock Out.
3.  Time & Attendance registra/revisa la ejecución.
4.  Supervisor resuelve excepciones.
5.  Timesheets se aprueban.
6.  Periodo se bloquea cuando corresponde.
7.  Payroll Run consume las horas persistidas.
8.  Validation Center verifica readiness.
9.  Run pasa a REVIEW.
10. Run se FINALIZA.

## 37.3 Shift → Billing → Invoice

1.  El Shift contiene la configuración billable correspondiente.
2.  Se procesa la información de billing.
3.  Generate Invoices crea la facturación correspondiente.
4.  El usuario revisa la Invoice.
5.  La Invoice finalizada entra en el flujo financiero/Accounts
    Receivable.

## 37.4 Uncovered Shift → Coverage

1.  Un Shift queda sin empleado o necesita reemplazo.
2.  Coverage identifica el caso.
3.  GuardCommand presenta candidatos.
4.  Supervisor revisa elegibilidad y overtime proyectado.
5.  Supervisor selecciona un empleado.
6.  GuardCommand vuelve a validar.
7.  Se realiza la asignación.

## 37.5 Credential / Training → Scheduling Eligibility

1.  Configure Credential Types / Training Courses.
2.  Configure Requirements.
3.  Registre credenciales y training del empleado.
4.  Al asignar un Shift, GuardCommand evalúa requisitos.
5.  Un requisito bloqueante impide la asignación hasta resolverse.

------------------------------------------------------------------------

# 38. Buenas prácticas

-   No comparta cuentas entre usuarios.
-   Utilice Roles y Permissions siguiendo el principio de mínimo acceso
    necesario.
-   Revise Preflight antes de publicar una semana.
-   No ignore warnings sin revisar su causa.
-   Utilice una razón descriptiva al modificar un Shift publicado.
-   Resuelva punches incompletos antes de Payroll.
-   Revise Payroll Validation antes de finalizar.
-   No utilice Void sin documentar claramente la razón.
-   Mantenga Credential y Training Requirements actualizados.
-   Revise Accounts Receivable y Collection Activities regularmente.
-   Utilice Audit Log cuando necesite investigar cambios
    administrativos.

------------------------------------------------------------------------

# 39. Solución de problemas

## No veo una opción del menú

La causa más probable es que su usuario no tenga el permiso requerido.
Solicite a un administrador que revise su Role.

## No puedo asignar un empleado a un Shift

Revise las razones de elegibilidad. Puede existir:

-   Conflicto de horario.
-   Falta de disponibilidad.
-   Credential requerida.
-   Training requerido.
-   Restricción relacionada con el empleado.

## El Preflight no permite publicar

Revise los elementos marcados como BLOCKING. Los warnings deben
revisarse, pero no todos bloquean la publicación.

## No puedo modificar un Shift publicado

Los cambios a un Shift PUBLISHED requieren una razón y están sujetos a
las validaciones del backend.

## Payroll muestra una excepción por punches

Revise Time & Attendance. Un Clock In sin Clock Out es una condición que
requiere resolución antes de continuar con el procesamiento
correspondiente.

## No puedo modificar tiempo de Payroll

Verifique si el periodo está bloqueado o ya fue procesado. GuardCommand
protege los periodos para evitar modificaciones silenciosas después del
procesamiento.

## Un cliente no ve información en Client Portal

Verifique:

1.  Que el usuario pertenezca al cliente correcto.
2.  Que la función correspondiente esté habilitada.
3.  Que el registro tenga un estado visible para el portal.

------------------------------------------------------------------------

# 40. Convención para futuras capturas

Las imágenes del manual pueden organizarse de la siguiente manera:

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

Ejemplo de referencia:

``` markdown
![Schedule - Publish Preflight](images/schedule/publish-preflight.png)
```

------------------------------------------------------------------------

# 41. Alcance pendiente

Este documento cubre la aplicación web administrativa y Client Portal
presentes en los snapshots revisados.

La aplicación móvil de empleados debe documentarse en una siguiente
sección/versión utilizando el snapshot actual de Flutter para asegurar
que nombres de pantallas, acciones y flujos coincidan exactamente con la
aplicación.
