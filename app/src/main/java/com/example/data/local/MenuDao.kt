package com.example.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class MenuWithDishes(
    @Embedded val menu: MenuEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "menuId"
    )
    val dishes: List<DishItemEntity>
)

@Dao
interface MenuDao {
    @Transaction
    @Query("SELECT * FROM scanned_menus ORDER BY scannedAt DESC")
    fun observeAllMenusWithDishes(): Flow<List<MenuWithDishes>>

    @Query("SELECT * FROM scanned_menus ORDER BY scannedAt DESC")
    fun observeAllMenus(): Flow<List<MenuEntity>>

    @Query("SELECT * FROM dish_items WHERE menuId = :menuId")
    fun observeDishesForMenu(menuId: String): Flow<List<DishItemEntity>>

    @Query("SELECT * FROM dish_items WHERE menuId = :menuId")
    suspend fun getDishesForMenuOnce(menuId: String): List<DishItemEntity>

    @Query("SELECT * FROM dish_items WHERE isFavorite = 1")
    fun observeFavoriteDishes(): Flow<List<DishItemEntity>>

    @Query("SELECT * FROM scanned_menus WHERE id = :menuId LIMIT 1")
    suspend fun getMenuById(menuId: String): MenuEntity?

    @Query("SELECT * FROM scanned_menus WHERE contentHash = :hash AND engineUsed != 'OFFLINE_CULTURAL_FALLBACK' ORDER BY scannedAt DESC LIMIT 1")
    suspend fun findCachedMenuByHash(hash: String): MenuEntity?

    @Query("SELECT * FROM scanned_menus WHERE contentHash = :hash ORDER BY scannedAt DESC LIMIT 1")
    suspend fun findAnySavedMenuByHash(hash: String): MenuEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenu(menu: MenuEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDishes(dishes: List<DishItemEntity>)

    @Transaction
    suspend fun saveFullMenu(menu: MenuEntity, dishes: List<DishItemEntity>) {
        insertMenu(menu)
        insertDishes(dishes)
    }

    @Query("UPDATE dish_items SET isFavorite = :isFavorite WHERE id = :dishId")
    suspend fun updateDishFavorite(dishId: String, isFavorite: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateSingleDish(dish: DishItemEntity)

    @Query("UPDATE scanned_menus SET translatedContent = :translatedContent WHERE id = :menuId")
    suspend fun updateMenuTranslatedContent(menuId: String, translatedContent: String)

    @Query("DELETE FROM scanned_menus WHERE id = :menuId")
    suspend fun deleteMenu(menuId: String)

    // Semantic dish translation cache queries
    @Query("SELECT * FROM cached_dish_knowledge ORDER BY cachedAt DESC")
    fun observeAllCachedDishes(): Flow<List<CachedDishKnowledgeEntity>>

    @Query("SELECT * FROM cached_dish_knowledge WHERE normalizedKey = :key LIMIT 1")
    suspend fun getCachedDish(key: String): CachedDishKnowledgeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedDishes(entries: List<CachedDishKnowledgeEntity>)

    @Query("DELETE FROM cached_dish_knowledge WHERE normalizedKey = :key")
    suspend fun deleteCachedDish(key: String)

    @Query("SELECT COUNT(*) FROM cached_dish_knowledge")
    fun observeCachedDishCount(): Flow<Int>
}
