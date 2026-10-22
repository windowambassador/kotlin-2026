package com.gorokhovgd.auth.security

import com.gorokhovgd.auth.domain.UserRole

/** Built from the database for each authenticated request, not from client-supplied role claims. */
data class AuthenticatedUser(val id: Long, val login: String, val role: UserRole)
