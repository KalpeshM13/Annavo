package com.example.annavo.di

import com.example.annavo.data.repository.FirebaseAuthRepositoryImpl
import com.example.annavo.data.repository.KitchenRepositoryImpl
import com.example.annavo.data.repository.RecipeRepositoryImpl
import com.example.annavo.data.repository.UserProfileRepositoryImpl
import com.example.annavo.domain.repository.AuthRepository
import com.example.annavo.domain.repository.KitchenRepository
import com.example.annavo.domain.repository.RecipeRepository
import com.example.annavo.domain.repository.UserProfileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: FirebaseAuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindRecipeRepository(impl: RecipeRepositoryImpl): RecipeRepository

    @Binds
    @Singleton
    abstract fun bindKitchenRepository(impl: KitchenRepositoryImpl): KitchenRepository

    @Binds
    @Singleton
    abstract fun bindUserProfileRepository(impl: UserProfileRepositoryImpl): UserProfileRepository
}