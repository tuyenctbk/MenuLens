package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity storing a captured menu's image URI, OCR-extracted text,
 * AI-generated translations, and cultural notes for full offline access.
 */
@Entity(
    tableName = "scanned_menus",
    indices = [Index(value = ["contentHash"])]
)
data class MenuEntity(
    @PrimaryKey val id: String,
    val restaurantTitle: String,
    val detectedLanguage: String,
    val languageCode: String,
    val cuisineType: String,
    val diningEtiquetteTip: String,
    val engineUsed: String,
    val fallbackReason: String?,
    val scannedAt: Long,
    val sourceImageUri: String?,
    val sampleDrawableName: String?,
    val contentHash: String,
    @ColumnInfo(defaultValue = "") val rawOcrText: String = "",
    @ColumnInfo(defaultValue = "") val translatedContent: String = ""
)

@Entity(
    tableName = "dish_items",
    foreignKeys = [
        ForeignKey(
            entity = MenuEntity::class,
            parentColumns = ["id"],
            childColumns = ["menuId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["menuId"])]
)
data class DishItemEntity(
    @PrimaryKey val id: String,
    val menuId: String,
    val localName: String,
    val englishName: String,
    val pronunciation: String,
    val category: String,
    val price: String,
    val culturalExplanation: String,
    val referenceVisualDescription: String,
    val hiddenIngredientsJoined: String,
    val allergenTagsJoined: String,
    val spiceLevel: Int,
    val orderPhraseLocal: String,
    val orderPhrasePhonetic: String,
    val isFavorite: Boolean,
    val isDeepHydrated: Boolean
)

/**
 * Semantic dish-level cache keyed by normalized local dish name + language.
 * Prevents redundant Gemini AI API calls when travelers encounter familiar dishes.
 */
@Entity(tableName = "cached_dish_knowledge")
data class CachedDishKnowledgeEntity(
    @PrimaryKey val normalizedKey: String,
    val languageCode: String,
    val localName: String,
    val englishName: String,
    val pronunciation: String,
    val category: String,
    val culturalExplanation: String,
    val referenceVisualDescription: String,
    val hiddenIngredientsJoined: String,
    val allergenTagsJoined: String,
    val spiceLevel: Int,
    val orderPhraseLocal: String,
    val orderPhrasePhonetic: String,
    val cachedAt: Long
)
