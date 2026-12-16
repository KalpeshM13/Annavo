package com.example.annavo.domain.repository

import com.example.annavo.core.Result
import com.example.annavo.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface UserProfileRepository {
    suspend fun getProfile(userId: String): Result<UserProfile>
    suspend fun createProfile(profile: UserProfile): Result<UserProfile>
    suspend fun updateProfile(profile: UserProfile): Result<UserProfile>
    suspend fun deleteProfile(userId: String): Result<Unit>
    fun observeProfile(userId: String): Flow<Result<UserProfile>>
}