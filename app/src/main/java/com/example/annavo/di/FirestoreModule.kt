package com.example.annavo.di

import com.example.annavo.data.remote.firestore.FirestoreKitchenDataSource
import com.example.annavo.data.remote.firestore.FirestoreRecipeDataSource
import com.example.annavo.data.remote.firestore.FirestoreUserProfileDataSource
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirestoreModule {

    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore {
        return FirebaseFirestore.getInstance()
    }

    @Provides
    @Singleton
    fun provideFirestoreRecipeDataSource(firestore: FirebaseFirestore): FirestoreRecipeDataSource {
        return FirestoreRecipeDataSource(firestore)
    }

    @Provides
    @Singleton
    fun provideFirestoreKitchenDataSource(firestore: FirebaseFirestore): FirestoreKitchenDataSource {
        return FirestoreKitchenDataSource(firestore)
    }

    @Provides
    @Singleton
    fun provideFirestoreUserProfileDataSource(firestore: FirebaseFirestore): FirestoreUserProfileDataSource {
        return FirestoreUserProfileDataSource(firestore)
    }
}