package com.example.annavo.domain.usecase.userprofile

import com.example.annavo.core.Result
import com.example.annavo.domain.model.UserProfile
import com.example.annavo.domain.repository.UserProfileRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SaveUserProfileUseCase @Inject constructor(
    private val userProfileRepository: UserProfileRepository
) {
    suspend operator fun invoke(request: Request): Result<UserProfile> {
        return userProfileRepository.updateProfile(request.profile)
    }

    data class Request(
        val profile: UserProfile
    )
}