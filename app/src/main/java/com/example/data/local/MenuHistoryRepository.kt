package com.example.data.local

import com.example.model.AnalysisEngine
import com.example.model.CachedTranslation
import com.example.model.DishItem
import com.example.model.ScannedMenu
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private const val LIST_SEPARATOR = "||"

class MenuHistoryRepository(private val dao: MenuDao) {

    val savedMenus: Flow<List<ScannedMenu>> = dao.observeAllMenusWithDishes().map { list ->
        list.map { item ->
            item.menu.toDomain(item.dishes.map { it.toDomain() })
        }
    }

    val favoriteDishes: Flow<List<Pair<DishItem, String>>> = combine(
        dao.observeFavoriteDishes(),
        dao.observeAllMenus()
    ) { favorites, menus ->
        val langByMenuId = menus.associate { it.id to it.languageCode }
        favorites.map { dish ->
            dish.toDomain() to (langByMenuId[dish.menuId] ?: "en-US")
        }
    }

    val cachedDishCount: Flow<Int> = dao.observeCachedDishCount()

    val cachedTranslations: Flow<List<CachedTranslation>> = dao.observeAllCachedDishes().map { rows ->
        rows.map { it.toDomain() }
    }

    suspend fun getMenuById(menuId: String): ScannedMenu? {
        val entity = dao.getMenuById(menuId) ?: return null
        val dishes = dao.getDishesForMenuOnce(menuId).map { it.toDomain() }
        return entity.toDomain(dishes)
    }

    suspend fun findCachedMenuByHash(hash: String, includeOfflineFallback: Boolean = false): ScannedMenu? {
        if (hash.isBlank()) return null
        val entity = dao.findCachedMenuByHash(hash)
            ?: (if (includeOfflineFallback) dao.findAnySavedMenuByHash(hash) else null)
            ?: return null
        val dishes = dao.getDishesForMenuOnce(entity.id).map { it.toDomain() }
        return entity.toDomain(dishes).copy(
            engineUsed = AnalysisEngine.LOCAL_SEMANTIC_CACHE,
            fallbackReason = "Loaded instantly from local Room menu history (offline-ready · 0 AI quota used)."
        )
    }

    suspend fun lookupCachedDish(localName: String, languageCode: String): CachedDishKnowledgeEntity? {
        val key = buildSemanticKey(localName, languageCode)
        return dao.getCachedDish(key)
    }

    /**
     * Enriches any unhydrated offline-catalog dish lines using translations already stored
     * in Room's cached_dish_knowledge table from prior scans.
     */
    suspend fun enrichOfflineMenuFromCache(menu: ScannedMenu): ScannedMenu {
        var enrichedCount = 0
        val upgradedDishes = menu.dishes.map { dish ->
            if (dish.isDeepHydrated) return@map dish
            val cached = lookupCachedDish(dish.localName, menu.languageCode) ?: return@map dish
            enrichedCount++
            dish.copy(
                englishName = cached.englishName,
                pronunciation = cached.pronunciation,
                category = cached.category,
                culturalExplanation = cached.culturalExplanation,
                referenceVisualDescription = cached.referenceVisualDescription,
                hiddenIngredients = cached.hiddenIngredientsJoined.split(LIST_SEPARATOR).filter { it.isNotBlank() },
                allergenTags = cached.allergenTagsJoined.split(LIST_SEPARATOR).filter { it.isNotBlank() },
                spiceLevel = cached.spiceLevel,
                orderPhraseLocal = cached.orderPhraseLocal,
                orderPhrasePhonetic = cached.orderPhrasePhonetic,
                isDeepHydrated = true
            )
        }
        return if (enrichedCount > 0) {
            menu.copy(
                dishes = upgradedDishes,
                fallbackReason = (menu.fallbackReason ?: "Offline mode active.") +
                    " Restored $enrichedCount past dish translation(s) from local Room cache."
            )
        } else {
            menu
        }
    }

    suspend fun saveMenuAndCacheDishes(menu: ScannedMenu) {
        val resolved = menu.withResolvedMetadata()
        val menuEntity = MenuEntity(
            id = resolved.id,
            restaurantTitle = resolved.restaurantTitle,
            detectedLanguage = resolved.detectedLanguage,
            languageCode = resolved.languageCode,
            cuisineType = resolved.cuisineType,
            diningEtiquetteTip = resolved.diningEtiquetteTip,
            engineUsed = resolved.engineUsed.name,
            fallbackReason = resolved.fallbackReason,
            scannedAt = resolved.scannedAt,
            sourceImageUri = resolved.sourceImageUri,
            sampleDrawableName = resolved.sampleDrawableName,
            contentHash = resolved.contentHash,
            rawOcrText = resolved.rawOcrText,
            translatedContent = resolved.translatedContent
        )
        val dishEntities = resolved.dishes.map { it.toEntity() }
        dao.saveFullMenu(menuEntity, dishEntities)

        val cacheEntries = menu.dishes.filter { it.isDeepHydrated }.map { dish ->
            CachedDishKnowledgeEntity(
                normalizedKey = buildSemanticKey(dish.localName, menu.languageCode),
                languageCode = menu.languageCode,
                localName = dish.localName,
                englishName = dish.englishName,
                pronunciation = dish.pronunciation,
                category = dish.category,
                culturalExplanation = dish.culturalExplanation,
                referenceVisualDescription = dish.referenceVisualDescription,
                hiddenIngredientsJoined = dish.hiddenIngredients.joinToString(LIST_SEPARATOR),
                allergenTagsJoined = dish.allergenTags.joinToString(LIST_SEPARATOR),
                spiceLevel = dish.spiceLevel,
                orderPhraseLocal = dish.orderPhraseLocal,
                orderPhrasePhonetic = dish.orderPhrasePhonetic,
                cachedAt = System.currentTimeMillis()
            )
        }
        if (cacheEntries.isNotEmpty()) {
            dao.upsertCachedDishes(cacheEntries)
        }
    }

    suspend fun updateHydratedDish(dish: DishItem, languageCode: String) {
        dao.updateSingleDish(dish.toEntity())
        dao.upsertCachedDishes(
            listOf(
                CachedDishKnowledgeEntity(
                    normalizedKey = buildSemanticKey(dish.localName, languageCode),
                    languageCode = languageCode,
                    localName = dish.localName,
                    englishName = dish.englishName,
                    pronunciation = dish.pronunciation,
                    category = dish.category,
                    culturalExplanation = dish.culturalExplanation,
                    referenceVisualDescription = dish.referenceVisualDescription,
                    hiddenIngredientsJoined = dish.hiddenIngredients.joinToString(LIST_SEPARATOR),
                    allergenTagsJoined = dish.allergenTags.joinToString(LIST_SEPARATOR),
                    spiceLevel = dish.spiceLevel,
                    orderPhraseLocal = dish.orderPhraseLocal,
                    orderPhrasePhonetic = dish.orderPhrasePhonetic,
                    cachedAt = System.currentTimeMillis()
                )
            )
        )
    }

    suspend fun updateMenuTranslatedContent(menuId: String, translatedContent: String) {
        dao.updateMenuTranslatedContent(menuId, translatedContent)
    }

    suspend fun toggleFavorite(dishId: String, isFavorite: Boolean) {
        dao.updateDishFavorite(dishId, isFavorite)
    }

    suspend fun deleteMenu(menuId: String) {
        dao.deleteMenu(menuId)
    }

    suspend fun deleteCachedTranslation(normalizedKey: String) {
        dao.deleteCachedDish(normalizedKey)
    }

    companion object {
        fun buildSemanticKey(localName: String, languageCode: String): String {
            val lang = languageCode.substringBefore("-").lowercase().trim()
            val normalized = localName.lowercase()
                .replace(Regex("[\\s\\p{Punct}]+"), "")
                .trim()
            return "$lang:$normalized"
        }
    }
}

private fun MenuEntity.toDomain(dishes: List<DishItem>): ScannedMenu = ScannedMenu(
    id = id,
    restaurantTitle = restaurantTitle,
    detectedLanguage = detectedLanguage,
    languageCode = languageCode,
    cuisineType = cuisineType,
    diningEtiquetteTip = diningEtiquetteTip,
    engineUsed = runCatching { AnalysisEngine.valueOf(engineUsed) }
        .getOrDefault(AnalysisEngine.OFFLINE_CULTURAL_FALLBACK),
    fallbackReason = fallbackReason,
    dishes = dishes,
    scannedAt = scannedAt,
    sourceImageUri = sourceImageUri,
    sampleDrawableName = sampleDrawableName,
    contentHash = contentHash,
    rawOcrText = rawOcrText.ifBlank { ScannedMenu.buildOcrFallback(dishes) },
    translatedContent = translatedContent.ifBlank { ScannedMenu.buildTranslatedSummary(dishes) }
)

private fun DishItemEntity.toDomain(): DishItem = DishItem(
    id = id,
    menuId = menuId,
    localName = localName,
    englishName = englishName,
    pronunciation = pronunciation,
    category = category,
    price = price,
    culturalExplanation = culturalExplanation,
    referenceVisualDescription = referenceVisualDescription,
    hiddenIngredients = hiddenIngredientsJoined.split(LIST_SEPARATOR).filter { it.isNotBlank() },
    allergenTags = allergenTagsJoined.split(LIST_SEPARATOR).filter { it.isNotBlank() },
    spiceLevel = spiceLevel,
    orderPhraseLocal = orderPhraseLocal,
    orderPhrasePhonetic = orderPhrasePhonetic,
    isFavorite = isFavorite,
    isDeepHydrated = isDeepHydrated
)

private fun DishItem.toEntity(): DishItemEntity = DishItemEntity(
    id = id,
    menuId = menuId,
    localName = localName,
    englishName = englishName,
    pronunciation = pronunciation,
    category = category,
    price = price,
    culturalExplanation = culturalExplanation,
    referenceVisualDescription = referenceVisualDescription,
    hiddenIngredientsJoined = hiddenIngredients.joinToString(LIST_SEPARATOR),
    allergenTagsJoined = allergenTags.joinToString(LIST_SEPARATOR),
    spiceLevel = spiceLevel,
    orderPhraseLocal = orderPhraseLocal,
    orderPhrasePhonetic = orderPhrasePhonetic,
    isFavorite = isFavorite,
    isDeepHydrated = isDeepHydrated
)

private fun CachedDishKnowledgeEntity.toDomain(): CachedTranslation = CachedTranslation(
    normalizedKey = normalizedKey,
    languageCode = languageCode,
    localName = localName,
    englishName = englishName,
    pronunciation = pronunciation,
    category = category,
    culturalExplanation = culturalExplanation,
    referenceVisualDescription = referenceVisualDescription,
    hiddenIngredients = hiddenIngredientsJoined.split(LIST_SEPARATOR).filter { it.isNotBlank() },
    allergenTags = allergenTagsJoined.split(LIST_SEPARATOR).filter { it.isNotBlank() },
    spiceLevel = spiceLevel,
    orderPhraseLocal = orderPhraseLocal,
    orderPhrasePhonetic = orderPhrasePhonetic,
    cachedAt = cachedAt
)
