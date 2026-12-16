package com.example.annavo.data.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(entity: RecipeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllRecipes(entities: List<RecipeEntity>)

    @Query("SELECT * FROM recipes WHERE id = :id")
    fun getRecipe(id: String): Flow<RecipeEntity?>

    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun getRecipeSync(id: String): RecipeEntity?

    @Query("SELECT * FROM recipes ORDER BY createdAt DESC LIMIT :limit OFFSET :offset")
    fun getRecipes(limit: Int, offset: Int): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE isSaved = 1 ORDER BY updatedAt DESC")
    fun getSavedRecipes(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE isGenerated = 1 ORDER BY createdAt DESC LIMIT :limit")
    fun getGeneratedRecipes(limit: Int): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE isDailyPick = 1 ORDER BY createdAt DESC LIMIT 20")
    suspend fun getDailyRecipesSync(): List<RecipeEntity>

    @Query("SELECT * FROM recipes WHERE source = :source ORDER BY createdAt DESC LIMIT :limit")
    fun getRecipesBySource(source: String, limit: Int): Flow<List<RecipeEntity>>

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteRecipe(id: String)

    @Query("DELETE FROM recipes WHERE isSaved = 0 AND isGenerated = 0")
    suspend fun clearUnsavedRecipes()

    @Query("UPDATE recipes SET isSaved = :isSaved WHERE id = :id")
    suspend fun setRecipeSaved(id: String, isSaved: Boolean)

    @Query("UPDATE recipes SET isGenerated = :isGenerated WHERE id = :id")
    suspend fun setRecipeGenerated(id: String, isGenerated: Boolean)
}