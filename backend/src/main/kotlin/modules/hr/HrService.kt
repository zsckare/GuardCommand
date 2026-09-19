package com.modules.hr

import com.common.ValidationException
import java.time.LocalDate
import java.util.UUID

class HrService(private val repository: HrRepository, private val storage: HrFileStorage) {
    suspend fun contacts(c: UUID, e: UUID) = repository.contacts(c, e);
    suspend fun addContact(c: UUID, e: UUID, a: UUID, r: SaveEmergencyContactRequest): String {
        if (r.name.isBlank() || r.phone.isBlank()) throw ValidationException(message = "Name and phone are required."); return repository.addContact(
            c,
            e,
            a,
            r
        )
    };
    suspend fun deleteContact(c: UUID, id: UUID) = repository.deleteContact(c, id)
    suspend fun documents(c: UUID, e: UUID) = repository.documents(c, e);
    suspend fun uploadDocument(
        c: UUID,
        e: UUID,
        a: UUID,
        category: String,
        title: String,
        description: String?,
        issued: String?,
        signed: String?,
        expires: String?,
        fileName: String,
        contentType: String?,
        bytes: ByteArray
    ): String {
        if (bytes.isEmpty()) throw ValidationException(message = "Document is empty.");
        val key = "$c/$e/${UUID.randomUUID()}"; storage.save(key, bytes); return try {
            repository.addDocument(
                c,
                e,
                a,
                category.uppercase(),
                title,
                description,
                issued?.let(LocalDate::parse),
                signed?.let(LocalDate::parse),
                expires?.let(LocalDate::parse),
                key,
                fileName,
                contentType
            ).toString()
        } catch (x: Exception) {
            storage.delete(key); throw x
        }
    }

    suspend fun download(c: UUID, id: UUID): HrFileDownload {
        val x = repository.documentFile(c, id)
            ?: throw ValidationException(message = "Document not found."); return HrFileDownload(
            x.second,
            x.third,
            storage.read(x.first)
        )
    };
    suspend fun archive(c: UUID, id: UUID) = repository.archiveDocument(c, id)
    suspend fun history(c: UUID, e: UUID) = repository.history(c, e);
    suspend fun addHistory(c: UUID, e: UUID, a: UUID, r: CreateEmploymentHistoryRequest) =
        repository.addHistory(c, e, a, r)

    suspend fun notes(c: UUID, e: UUID) = repository.notes(c, e);
    suspend fun addNote(c: UUID, e: UUID, a: UUID, r: CreateHrNoteRequest): String {
        if (r.note.isBlank()) throw ValidationException(message = "Note is required."); return repository.addNote(
            c,
            e,
            a,
            r
        )
    }

    suspend fun actions(c: UUID, e: UUID) = repository.actions(c, e);
    suspend fun addAction(c: UUID, e: UUID, a: UUID, r: CreateCorrectiveActionRequest) =
        repository.addAction(c, e, a, r);

    suspend fun updateAction(c: UUID, id: UUID, r: UpdateCorrectiveActionRequest) = repository.updateAction(c, id, r)
    suspend fun dashboard(c: UUID) = repository.dashboard(c);
    suspend fun timeline(c: UUID, e: UUID) = repository.timeline(c, e)
}
