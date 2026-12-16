package com.example.annavo.domain.usecase.userprofile

import com.example.annavo.core.Result
import com.example.annavo.domain.repository.UserProfileRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GetUserProfileUseCase @Inject constructor(
    private val userProfileRepository: UserProfileRepository
) {
    suspend operator fun invoke(request: Request): Result<com.example.annavo.domain.model.UserProfile> {
        return userProfileRepository.getProfile(request.userId)
    }

    data class Request(
        val userId: String
    )
}