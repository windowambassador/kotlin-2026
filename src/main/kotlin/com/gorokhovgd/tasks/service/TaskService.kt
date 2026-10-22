package com.gorokhovgd.tasks.service

import com.gorokhovgd.common.domain.ValidationException
import com.gorokhovgd.tasks.domain.Task
import com.gorokhovgd.tasks.domain.TaskChange
import com.gorokhovgd.tasks.domain.TaskChangePublisher
import com.gorokhovgd.tasks.domain.TaskChangeType
import com.gorokhovgd.tasks.domain.TaskNotFoundException
import com.gorokhovgd.tasks.domain.TaskRepository
import com.gorokhovgd.tasks.domain.TaskStatus

class TaskService(private val repository: TaskRepository, private val changes: TaskChangePublisher) {
    suspend fun list(status: TaskStatus?, query: String?): List<Task> {
        val normalizedQuery = query?.trim()?.takeIf { it.isNotEmpty() }
        if (normalizedQuery != null && normalizedQuery.length > MAX_TITLE_LENGTH) {
            throw ValidationException("q must be at most $MAX_TITLE_LENGTH characters")
        }
        return repository.findAll(status, normalizedQuery)
    }

    suspend fun get(id: Long): Task = repository.findById(id) ?: throw TaskNotFoundException(id)

    suspend fun create(title: String, description: String, status: TaskStatus): Task {
        val normalizedTitle = title.trim()
        val normalizedDescription = description.trim()
        validateFields(normalizedTitle, normalizedDescription)
        val task = repository.create(normalizedTitle, normalizedDescription, status)
        changes.publish(TaskChange(TaskChangeType.CREATED, task.id))
        return task
    }

    suspend fun update(id: Long, title: String, description: String, status: TaskStatus): Task {
        val normalizedTitle = title.trim()
        val normalizedDescription = description.trim()
        validateFields(normalizedTitle, normalizedDescription)
        val task = repository.update(id, normalizedTitle, normalizedDescription, status)
            ?: throw TaskNotFoundException(id)
        changes.publish(TaskChange(TaskChangeType.UPDATED, task.id))
        return task
    }

    suspend fun delete(id: Long) {
        if (!repository.delete(id)) throw TaskNotFoundException(id)
        changes.publish(TaskChange(TaskChangeType.DELETED, id))
    }

    private fun validateFields(title: String, description: String) {
        if (title.isEmpty() || title.length > MAX_TITLE_LENGTH) {
            throw ValidationException("title must contain 1 to $MAX_TITLE_LENGTH characters")
        }
        if (description.length > MAX_DESCRIPTION_LENGTH) {
            throw ValidationException("description must be at most $MAX_DESCRIPTION_LENGTH characters")
        }
    }

    private companion object {
        const val MAX_TITLE_LENGTH = 200
        const val MAX_DESCRIPTION_LENGTH = 2_000
    }
}
