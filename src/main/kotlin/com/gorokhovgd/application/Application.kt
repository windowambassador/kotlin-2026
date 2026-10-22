// Горохов Георгий, 4П1.23
package com.gorokhovgd.application

import com.gorokhovgd.auth.api.authRoutes
import com.gorokhovgd.auth.data.PostgresUserRepository
import com.gorokhovgd.auth.data.UsersTable
import com.gorokhovgd.auth.security.BCryptPasswordHasher
import com.gorokhovgd.auth.security.JwtSettings
import com.gorokhovgd.auth.security.JwtTokenService
import com.gorokhovgd.auth.service.AuthService
import com.gorokhovgd.infrastructure.database.DatabaseConnection
import com.gorokhovgd.infrastructure.database.DatabaseSettings
import com.gorokhovgd.tasks.api.taskRoutes
import com.gorokhovgd.tasks.data.PostgresTaskRepository
import com.gorokhovgd.tasks.data.TasksTable
import com.gorokhovgd.tasks.service.TaskService
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

fun Application.module() {
    val tokens = JwtTokenService(JwtSettings.from(environment.config))
    val connection = DatabaseConnection.open(DatabaseSettings.from(environment.config))
    try {
        transaction(connection.database) { SchemaUtils.create(TasksTable, UsersTable) }
        configureSerialization()
        configureErrors()
        configureRequestLogging()

        val users = PostgresUserRepository(connection.database)
        val authService = AuthService(users, BCryptPasswordHasher())
        val taskService = TaskService(PostgresTaskRepository(connection.database))
        configureAuthentication(tokens, users)

        routing {
            get("/") {
                call.respond(mapOf("name" to "Task API", "checkpoint" to "KT3"))
            }
            authRoutes(authService, tokens)
            taskRoutes(taskService, JWT_AUTH)
            documentationRoutes()
        }
        monitor.subscribe(ApplicationStopped) { connection.close() }
    } catch (cause: Exception) {
        connection.close()
        throw cause
    }
}
