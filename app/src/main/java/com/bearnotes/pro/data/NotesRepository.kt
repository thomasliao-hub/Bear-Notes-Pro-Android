package com.bearnotes.pro.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class NotesRepository(private val dao: NoteDao) {
    fun activeNotes(): Flow<List<Note>> = dao.observeActive()
    suspend fun get(id: String) = dao.getById(id)
    suspend fun create(): String {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        dao.upsert(Note(id, "新建笔记", "", "{\"version\":1,\"blocks\":[{\"type\":\"paragraph\",\"text\":\"\"}]}", createdAt = now, updatedAt = now))
        return id
    }
    suspend fun save(note: Note, title: String, body: String) {
        val now = System.currentTimeMillis()
        dao.upsert(note.copy(title = title.ifBlank { "无标题" }, preview = body.take(120), markdownCache = body,
            documentJson = "{\"version\":1,\"format\":\"markdown-backed-blocks\",\"markdown\":" + body.jsonQuoted() + "}",
            updatedAt = now, revision = note.revision + 1))
    }
    suspend fun trash(id: String) = dao.moveToTrash(id, System.currentTimeMillis())
}

private fun String.jsonQuoted(): String =
    "\"" + replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t") + "\""
