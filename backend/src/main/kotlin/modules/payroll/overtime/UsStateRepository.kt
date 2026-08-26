package com.modules.payroll.overtime

import com.database.dbQuery
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.util.UUID

class UsStateRepository {

    suspend fun findAll():
            List<UsState> =
        dbQuery {
            UsStatesTable
                .selectAll()
                .orderBy(
                    UsStatesTable.name to
                            SortOrder.ASC,
                )
                .map {
                    it.toUsState()
                }
        }

    suspend fun findById(
        id: UUID,
    ): UsState? =
        dbQuery {
            UsStatesTable
                .selectAll()
                .where {
                    UsStatesTable.id eq id
                }
                .singleOrNull()
                ?.toUsState()
        }

    suspend fun findByCode(
        code: String,
    ): UsState? =
        dbQuery {
            UsStatesTable
                .selectAll()
                .where {
                    UsStatesTable.code eq
                            code
                                .trim()
                                .uppercase()
                }
                .singleOrNull()
                ?.toUsState()
        }

    private fun ResultRow.toUsState() =
        UsState(
            id =
                this[UsStatesTable.id],

            code =
                this[UsStatesTable.code],

            name =
                this[UsStatesTable.name],
        )
}