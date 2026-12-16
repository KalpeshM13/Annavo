package com.example.annavo.core

import java.io.IOException

sealed interface DomainError {
    data object NetworkUnavailable : DomainError
    data class QuotaExceeded(val resource: String) : DomainError
    data class ValidationFailed(val message: String) : DomainError
    data class AITimeout(val operation: String) : DomainError
    data class AIParseError(val rawResponse: String) : DomainError
    data class NoValidRecipe(val reason: String) : DomainError
    data object NotAuthenticated : DomainError
    data class NotFound(val entity: String, val id: String) : DomainError
    data class AlreadyExists(val entity: String, val id: String) : DomainError
    data object StorageUnavailable : DomainError
    data class CorruptedData(val details: String) : DomainError
    data class Unknown(val message: String, val cause: Throwable?) : DomainError

    fun toException(): Exception = when (this) {
        is NetworkUnavailable -> IOException("Network unavailable")
        is QuotaExceeded -> IOException("Quota exceeded: $resource")
        is ValidationFailed -> IllegalArgumentException(message)
        is AITimeout -> IOException("AI timeout during $operation")
        is AIParseError -> IOException("Failed to parse AI response")
        is NoValidRecipe -> IllegalStateException("No valid recipe: $reason")
        is NotAuthenticated -> SecurityException("User not authenticated")
        is NotFound -> NoSuchElementException("$entity not found: $id")
        is AlreadyExists -> IllegalStateException("$entity already exists: $id")
        is StorageUnavailable -> IOException("Storage unavailable")
        is CorruptedData -> IOException("Corrupted data: $details")
        is Unknown -> RuntimeException(message, cause ?: RuntimeException("Unknown error"))
    }
}