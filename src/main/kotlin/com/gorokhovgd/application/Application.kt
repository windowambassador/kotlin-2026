// Горохов Георгий, 4П1.23
package com.gorokhovgd.application

import com.gorokhovgd.auth.api.authRoutes
import com.gorokhovgd.auth.data.PostgresUserRepository
import com.gorokhovgd.auth.security.AdminBootstrapSettings
import com.gorokhovgd.auth.security.BCryptPasswordHasher
import com.gorokhovgd.auth.security.JwtSettings
import com.gorokhovgd.auth.security.JwtTokenService
import com.gorokhovgd.auth.service.AuthService
import com.gorokhovgd.infrastructure.database.DatabaseConnection
import com.gorokhovgd.infrastructure.database.DatabaseSettings
import com.gorokhovgd.notifications.api.notificationRoutes
import com.gorokhovgd.notifications.service.TaskNotificationHub
import com.gorokhovgd.tasks.api.taskRoutes
import com.gorokhovgd.tasks.data.PostgresTaskRepository
import com.gorokhovgd.tasks.service.TaskService
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import io.ktor.server.application.ApplicationStopping
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.runBlocking

fun Application.module() {
    val tokens = JwtTokenService(JwtSettings.from(environment.config))
    val admin = AdminBootstrapSettings.from(environment.config)
    val connection = DatabaseConnection.open(DatabaseSettings.from(environment.config))
    try {
        initializeDatabaseSchema(connection.database)
        configureSerialization()
        configureErrors()
        configureRequestLogging()
        configureWebSockets()

        val users = PostgresUserRepository(connection.database)
        val authService = AuthService(users, BCryptPasswordHasher())
        if (admin != null) {
            runBlocking { authService.bootstrapAdmin(admin.login, admin.password) }
        }
        val notifications = TaskNotificationHub()
        val taskService = TaskService(PostgresTaskRepository(connection.database), notifications)
        configureAuthentication(tokens, users)

        routing {
            get("/") {
                call.respond(mapOf("name" to "Task API", "checkpoint" to "KT4 WebSocket"))
            }
            authRoutes(authService, tokens, JWT_AUTH)
            taskRoutes(taskService, JWT_AUTH)
            notificationRoutes(notifications, users, JWT_AUTH)
            documentationRoutes()
        }
        monitor.subscribe(ApplicationStopped) { connection.close() }
        monitor.subscribe(ApplicationStopping) { notifications.close() }
    } catch (cause: Exception) {
        connection.close()
        throw cause
    }
}
