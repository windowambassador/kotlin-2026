package com.gorokhovgd.auth.api

import com.gorokhovgd.auth.domain.ForbiddenException
import com.gorokhovgd.auth.domain.UserRole
import com.gorokhovgd.auth.security.AuthenticatedUser
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.principal

fun ApplicationCall.authenticatedUser(): AuthenticatedUser =
    checkNotNull(principal<AuthenticatedUser>()) { "This route must be inside authenticate" }

fun ApplicationCall.requireAdmin() {
    if (authenticatedUser().role != UserRole.ADMIN) throw ForbiddenException()
}
