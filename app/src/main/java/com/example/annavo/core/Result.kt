package com.example.annavo.core

sealed class Result<out T> {
    data class Success<out T>(val value: T) : Result<T>()
    data class Failure(val error: DomainError) : Result<Nothing>()

    companion object {
        fun <T> success(value: T): Result<T> = Success(value)
        fun <T> failure(error: DomainError): Result<T> = Failure(error)
    }

    inline fun <R> map(transform: (T) -> R): Result<R> = when (this) {
        is Success -> Success(transform(value))
        is Failure -> Failure(error)
    }

    inline fun <R> flatMap(transform: (T) -> Result<R>): Result<R> = when (this) {
        is Success -> transform(value)
        is Failure -> Failure(error)
    }

    inline fun onSuccess(action: (T) -> Unit): Result<T> = when (this) {
        is Success -> {
            action(value)
            this
        }
        is Failure -> this
    }

    inline fun onFailure(action: (DomainError) -> Unit): Result<T> = when (this) {
        is Success -> this
        is Failure -> {
            action(error)
            this
        }
    }

    inline fun getOrElse(default: () -> @UnsafeVariance T): T = when (this) {
        is Success -> value
        is Failure -> default()
    }

    fun getOrThrow(): T = when (this) {
        is Success -> value
        is Failure -> throw error.toException()
    }
}
