package com.learnlock.app.data

import android.content.Context
import com.learnlock.app.BuildConfig
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import com.learnlock.taskengine.TaskCategory

private val Context.wardrobeDataStore by preferencesDataStore("kitten_wardrobe")

enum class AccessorySlot(val label: String) { HAT("Шапочки"), GLASSES("Очки"), NECK("Украшения"), BODY("Одежда") }
enum class OutfitStyle { UNIVERSAL, BOY, GIRL }

data class SlimePet(val id: String, val name: String, val price: Int)
val slimePets = listOf(
    SlimePet("cat", "Кошечка", 0),
    SlimePet("dog", "Собачка", 15),
    SlimePet("mouse", "Мышка", 12),
    SlimePet("capybara", "Капибара", 20),
    SlimePet("rabbit", "Зайчик", 18),
    SlimePet("fox", "Лисёнок", 25),
    SlimePet("panda", "Панда", 30)
)

/** Цвета бесплатны; original возвращает природную палитру конкретного животного. */
data class SlimePetColor(val id: String, val label: String, val top: Long, val bottom: Long)
val slimePetColors = listOf(
    SlimePetColor("original", "Родной", 0xFFB8C8D0, 0xFF849DA9),
    SlimePetColor("gray", "Серый", 0xFFB6BBC4, 0xFF81858E),
    SlimePetColor("ginger", "Рыжий", 0xFFF4C08B, 0xFFCC793E),
    SlimePetColor("brown", "Коричневый", 0xFFC7A186, 0xFF8E634A),
    SlimePetColor("cream", "Кремовый", 0xFFF8ECD4, 0xFFD9BB88),
    SlimePetColor("mint", "Мятный", 0xFFB4F4D3, 0xFF36BDA5),
    SlimePetColor("blue", "Синий", 0xFFC4E8FF, 0xFF6BA8E1),
    SlimePetColor("pink", "Розовый", 0xFFFFD9E9, 0xFFE984AF),
    SlimePetColor("lilac", "Сиреневый", 0xFFE4D7FF, 0xFFA58ADA),
    SlimePetColor("peach", "Персиковый", 0xFFFFDEC0, 0xFFEB9E74),
    SlimePetColor("gold", "Золотистый", 0xFFFFEDAF, 0xFFE2B853),
    SlimePetColor("white", "Жемчужный", 0xFFF8FAFF, 0xFFBACAD9)
)

data class KittenAccessory(
    val id: String, val name: String, val price: Int, val slot: AccessorySlot,
    val style: OutfitStyle = OutfitStyle.UNIVERSAL
)

val kittenAccessories = listOf(
    KittenAccessory("party_hat", "Колпачок", 5, AccessorySlot.HAT),
    KittenAccessory("crown", "Корона", 15, AccessorySlot.HAT),
    KittenAccessory("round_glasses", "Круглые очки", 5, AccessorySlot.GLASSES),
    KittenAccessory("star_glasses", "Звёздные очки", 12, AccessorySlot.GLASSES),
    KittenAccessory("bow", "Розовый бантик", 5, AccessorySlot.NECK, OutfitStyle.GIRL),
    KittenAccessory("black_bow", "Чёрная бабочка", 5, AccessorySlot.NECK, OutfitStyle.BOY),
    KittenAccessory("star_pendant", "Кулон-звезда", 10, AccessorySlot.NECK),
    KittenAccessory("cap", "Кепка", 8, AccessorySlot.HAT, OutfitStyle.BOY),
    KittenAccessory("beanie", "Шапка с помпоном", 10, AccessorySlot.HAT),
    KittenAccessory("flower_crown", "Цветочный венок", 12, AccessorySlot.HAT, OutfitStyle.GIRL),
    KittenAccessory("hair_bow", "Бант на ушке", 8, AccessorySlot.HAT, OutfitStyle.GIRL),
    KittenAccessory("space_helmet", "Шлем космонавта", 25, AccessorySlot.HAT),
    KittenAccessory("wizard_hat", "Шляпа волшебника", 20, AccessorySlot.HAT),
    KittenAccessory("sunglasses", "Солнечные очки", 8, AccessorySlot.GLASSES),
    KittenAccessory("heart_glasses", "Очки-сердечки", 12, AccessorySlot.GLASSES, OutfitStyle.GIRL),
    KittenAccessory("goggles", "Очки пилота", 15, AccessorySlot.GLASSES, OutfitStyle.BOY),
    KittenAccessory("scarf", "Полосатый шарф", 10, AccessorySlot.NECK),
    KittenAccessory("tie", "Галстук", 8, AccessorySlot.NECK, OutfitStyle.BOY),
    KittenAccessory("medal", "Медаль чемпиона", 15, AccessorySlot.NECK),
    KittenAccessory("blue_shirt", "Синяя футболка", 8, AccessorySlot.BODY, OutfitStyle.BOY),
    KittenAccessory("pink_shirt", "Розовая футболка", 8, AccessorySlot.BODY, OutfitStyle.GIRL),
    KittenAccessory("blue_hoodie", "Синяя толстовка", 15, AccessorySlot.BODY, OutfitStyle.BOY),
    KittenAccessory("pink_hoodie", "Розовая толстовка", 15, AccessorySlot.BODY, OutfitStyle.GIRL),
    KittenAccessory("dress", "Платье со звёздочкой", 18, AccessorySlot.BODY, OutfitStyle.GIRL),
    KittenAccessory("overalls", "Джинсовый комбинезон", 15, AccessorySlot.BODY),
    KittenAccessory("jacket", "Куртка путешественника", 18, AccessorySlot.BODY)
)

data class WardrobeState(
    val stars: Int = 0,
    val correctTowardsStar: Int = 0,
    val ownedWallpapers: Set<String> = setOf("plain"),
    val owned: Set<String> = emptySet(),
    val equipped: Map<AccessorySlot, String> = emptyMap(),
    val lastRewardedTask: String = "",
    val ownedPets: Set<String> = setOf("cat"),
    val selectedPet: String = "cat",
    val petColors: Map<String, String> = emptyMap(),
    val petNames: Map<String, String> = emptyMap(),
    val petExperience: Map<String, Int> = emptyMap(),
    val totalCorrect: Int = 0,
    val correctWithoutHints: Int = 0,
    val correctBySubject: Map<TaskCategory, Int> = emptyMap(),
    val currentCorrectStreak: Int = 0,
    val bestCorrectStreak: Int = 0,
    val unlockedAchievements: Set<String> = emptySet(),
    val developmentInitialized: Boolean = false,
    val pendingCelebrations: List<String> = emptyList()
) {
    /** Покупка и надевание происходят вместе; повторная покупка не списывает звёзды. */
    fun acquire(item: KittenAccessory, freeAccess: Boolean = false): WardrobeState {
        if (freeAccess) return copy(equipped = equipped + (item.slot to item.id))
        if (item.id !in owned && stars < item.price) return this
        return copy(
            stars = stars - if (item.id in owned) 0 else item.price,
            owned = owned + item.id,
            equipped = equipped + (item.slot to item.id)
        ).withAchievements().queueNewAchievements(this)
    }

    /** Питомец покупается один раз. Вся ранее купленная одежда остаётся доступной. */
    fun acquirePet(pet: SlimePet, freeAccess: Boolean = false): WardrobeState {
        if (freeAccess) return copy(selectedPet = pet.id)
        if (pet.id !in ownedPets && stars < pet.price) return this
        return copy(
            stars = stars - if (pet.id in ownedPets) 0 else pet.price,
            ownedPets = ownedPets + pet.id,
            selectedPet = pet.id
        ).withAchievements().queueNewAchievements(this)
    }

    /** Меняется только цвет купленного питомца; звёзды и одежда не затрагиваются. */
    fun recolor(petId: String, colorId: String, freeAccess: Boolean = false): WardrobeState {
        if ((!freeAccess && petId !in ownedPets) || slimePets.none { it.id == petId } || slimePetColors.none { it.id == colorId }) return this
        return copy(petColors = if (colorId == "original") petColors - petId else petColors + (petId to colorId))
    }

    fun petName(petId: String): String = petNames[petId]
        ?: slimePets.find { it.id == petId }?.name ?: "Питомец"

    /** Клички независимы: смена животного, одежды или цвета их не сбрасывает. */
    fun rename(petId: String, raw: String, freeAccess: Boolean = false): WardrobeState {
        if ((!freeAccess && petId !in ownedPets) || slimePets.none { it.id == petId }) return this
        val name = PetNames.clean(raw).trim()
        if (!PetNames.valid(name)) return this
        return copy(petNames = if (name.isEmpty()) petNames - petId else petNames + (petId to name))
    }

    /** Фон покупается один раз; покупка не меняет прогресс следующей звезды. */
    fun acquireWallpaper(offer: WallpaperOffer, freeAccess: Boolean = false): WardrobeState {
        // Тестовая примерка не списывает баланс и не выдаёт постоянное владение.
        if (freeAccess) return this
        if (offer.id in ownedWallpapers) return this
        if (stars < offer.price) return this
        return copy(stars = stars - offer.price, ownedWallpapers = ownedWallpapers + offer.id).withAchievements().queueNewAchievements(this)
    }

    fun recordIncorrect(): WardrobeState = copy(currentCorrectStreak = 0)

    fun acknowledgeCelebration(id: String): WardrobeState =
        if (pendingCelebrations.firstOrNull() == id) copy(pendingCelebrations = pendingCelebrations.drop(1)) else this

    fun initializeDevelopment(baseline: DevelopmentBaseline): WardrobeState =
        if (developmentInitialized) this else copy(
            developmentInitialized = true,
            totalCorrect = maxOf(totalCorrect, baseline.totalCorrect),
            correctWithoutHints = maxOf(correctWithoutHints, baseline.withoutHints),
            correctBySubject = TaskCategory.entries.associateWith {
                maxOf(correctBySubject[it] ?: 0, baseline.correctBySubject[it] ?: 0)
            },
            currentCorrectStreak = baseline.currentStreak,
            bestCorrectStreak = maxOf(bestCorrectStreak, baseline.bestStreak)
        ).withAchievements()

    /** Пять верных ответов суммарно, а не подряд: ошибки этот счётчик не затрагивают. */
    fun reward(taskId: String, category: TaskCategory? = null, usedHint: Boolean = false): WardrobeState {
        if (taskId.isBlank() || taskId == lastRewardedTask) return this
        // Остаток переносится между занятиями; повторная доставка последнего UUID ничего не начисляет.
        val progress = correctTowardsStar.coerceIn(0, CORRECT_ANSWERS_PER_STAR - 1) + 1
        val gained = if (progress == CORRECT_ANSWERS_PER_STAR) 1 else 0
        return copy(
            stars = (stars.toLong() + gained).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            correctTowardsStar = progress % CORRECT_ANSWERS_PER_STAR,
            lastRewardedTask = taskId,
            petExperience = petExperience + (selectedPet to (petExperience[selectedPet] ?: 0).incrementSafely()),
            totalCorrect = totalCorrect.incrementSafely(),
            correctWithoutHints = if (usedHint) correctWithoutHints else correctWithoutHints.incrementSafely(),
            correctBySubject = if (category == null) correctBySubject else correctBySubject +
                (category to (correctBySubject[category] ?: 0).incrementSafely()),
            currentCorrectStreak = currentCorrectStreak.incrementSafely(),
            bestCorrectStreak = maxOf(bestCorrectStreak, currentCorrectStreak.incrementSafely())
        ).withAchievements().queueNewAchievements(this)
    }

}

/** Атомарное локальное хранение звёзд, покупок и надетых аксессуаров. */
class WardrobeStore(context: Context) {
    // Тестовый доступ не выдаёт покупки навсегда и не расходует заработанные звёзды.
    private val freeAccess = BuildConfig.WARDROBE_FREE_TESTING
    private val store = context.applicationContext.wardrobeDataStore
    private val starsKey = intPreferencesKey("stars")
    private val progressKey = intPreferencesKey("correct_towards_star")
    private val wallpapersKey = stringSetPreferencesKey("owned_wallpapers")
    private val wallpapersInitializedKey = booleanPreferencesKey("wallpaper_purchases_initialized")
    private val ownedKey = stringSetPreferencesKey("owned")
    private val petsKey = stringSetPreferencesKey("owned_pets")
    private val selectedPetKey = stringPreferencesKey("selected_pet")
    private val rewardKey = stringPreferencesKey("last_rewarded_task")
    private val developmentKey = booleanPreferencesKey("development_initialized")
    private val totalCorrectKey = intPreferencesKey("development_total_correct")
    private val independentKey = intPreferencesKey("development_without_hints")
    private val streakKey = intPreferencesKey("development_current_streak")
    private val bestStreakKey = intPreferencesKey("development_best_streak")
    private val achievementsKey = stringSetPreferencesKey("unlocked_achievements")
    private val celebrationsKey = stringPreferencesKey("pending_celebrations")
    private fun xpKey(petId: String) = intPreferencesKey("pet_xp_$petId")
    private fun subjectKey(category: TaskCategory) = intPreferencesKey("subject_correct_${category.name}")
    private fun nameKey(petId: String) = stringPreferencesKey("pet_name_$petId")
    private fun colorKey(petId: String) = stringPreferencesKey("pet_color_$petId")
    private fun slotKey(slot: AccessorySlot) = stringPreferencesKey("equipped_${slot.name}")

    private fun read(prefs: androidx.datastore.preferences.core.Preferences) = WardrobeState(
        stars = (prefs[starsKey] ?: 0).coerceAtLeast(0),
        correctTowardsStar = (prefs[progressKey] ?: 0).coerceIn(0, CORRECT_ANSWERS_PER_STAR - 1),
        ownedWallpapers = prefs[wallpapersKey].orEmpty() + "plain",
        owned = prefs[ownedKey].orEmpty(),
        equipped = AccessorySlot.entries.mapNotNull { slot ->
            prefs[slotKey(slot)]?.takeIf { id -> kittenAccessories.any { it.id == id } && (freeAccess || id in prefs[ownedKey].orEmpty()) }?.let { slot to it }
        }.toMap(),
        lastRewardedTask = prefs[rewardKey].orEmpty(),
        ownedPets = prefs[petsKey].orEmpty() + "cat",
        petColors = slimePets.mapNotNull { pet ->
            prefs[colorKey(pet.id)]?.takeIf { color -> slimePetColors.any { it.id == color && it.id != "original" } }
                ?.let { pet.id to it }
        }.toMap(),
        petNames = slimePets.mapNotNull { pet ->
            prefs[nameKey(pet.id)]?.let { PetNames.clean(it).trim() }
                ?.takeIf { it.isNotEmpty() && PetNames.valid(it) }?.let { pet.id to it }
        }.toMap(),
        petExperience = slimePets.associate { it.id to (prefs[xpKey(it.id)] ?: 0).coerceAtLeast(0) },
        totalCorrect = (prefs[totalCorrectKey] ?: 0).coerceAtLeast(0),
        correctWithoutHints = (prefs[independentKey] ?: 0).coerceAtLeast(0),
        currentCorrectStreak = (prefs[streakKey] ?: 0).coerceAtLeast(0),
        bestCorrectStreak = (prefs[bestStreakKey] ?: 0).coerceAtLeast(0),
        correctBySubject = TaskCategory.entries.associateWith { (prefs[subjectKey(it)] ?: 0).coerceAtLeast(0) },
        unlockedAchievements = prefs[achievementsKey].orEmpty(),
        pendingCelebrations = visibleCelebrations(prefs[celebrationsKey].orEmpty().split('|')),
        developmentInitialized = prefs[developmentKey] ?: false,
        selectedPet = prefs[selectedPetKey]?.takeIf { id ->
            (freeAccess || id == "cat" || id in prefs[petsKey].orEmpty()) && slimePets.any { it.id == id }
        } ?: "cat"
    ).withAchievements()

    val state = store.data.map { read(it) }

    private suspend fun update(transform: (WardrobeState) -> WardrobeState) {
        store.edit { prefs ->
            // Покупки и награды читают один актуальный снимок, поэтому параллельные операции не теряют баланс.
            val next = transform(read(prefs)).withAchievements()
            prefs[starsKey] = next.stars
            // Старый баланс остаётся прежним: отсутствующий новый счётчик начинается с нуля.
            prefs[progressKey] = next.correctTowardsStar
            prefs[wallpapersKey] = next.ownedWallpapers
            prefs[ownedKey] = next.owned
            prefs[rewardKey] = next.lastRewardedTask
            prefs[petsKey] = next.ownedPets
            prefs[selectedPetKey] = next.selectedPet
            prefs[developmentKey] = next.developmentInitialized
            prefs[totalCorrectKey] = next.totalCorrect
            prefs[independentKey] = next.correctWithoutHints
            prefs[streakKey] = next.currentCorrectStreak
            prefs[bestStreakKey] = next.bestCorrectStreak
            prefs[achievementsKey] = next.unlockedAchievements
            prefs[celebrationsKey] = next.pendingCelebrations.joinToString("|")
            TaskCategory.entries.forEach { prefs[subjectKey(it)] = next.correctBySubject[it] ?: 0 }
            slimePets.forEach { pet ->
                prefs[xpKey(pet.id)] = next.petExperience[pet.id] ?: 0
                val name = next.petNames[pet.id]
                if (name == null) prefs.remove(nameKey(pet.id)) else prefs[nameKey(pet.id)] = name
                val color = next.petColors[pet.id]
                if (color == null) prefs.remove(colorKey(pet.id)) else prefs[colorKey(pet.id)] = color
            }
            AccessorySlot.entries.forEach { slot ->
                val item = next.equipped[slot]
                if (item == null) prefs.remove(slotKey(slot)) else prefs[slotKey(slot)] = item
            }
        }
    }

    /** При обновлении оставляем активный фон, не открывая весь ранее бесплатный каталог. */
    suspend fun initializeWallpaperPurchases(currentId: String) {
        store.edit { prefs ->
            if (prefs[wallpapersInitializedKey] == true) return@edit
            val retained = currentId.takeIf { id -> wallpaperOffers.any { it.id == id } }
            prefs[wallpapersKey] = prefs[wallpapersKey].orEmpty() + "plain" + listOfNotNull(retained)
            prefs[wallpapersInitializedKey] = true
        }
    }

    suspend fun acquireWallpaper(id: String): Boolean {
        val offer = wallpaperOffers.find { it.id == id } ?: return false
        var acquired = false
        update { current ->
            current.acquireWallpaper(offer, freeAccess).also { acquired = freeAccess || id in it.ownedWallpapers }
        }
        return acquired
    }

    suspend fun initializeDevelopment(baseline: suspend () -> DevelopmentBaseline) {
        if (state.first().developmentInitialized) return
        val history = baseline()
        update { it.initializeDevelopment(history) }
    }

    suspend fun reward(taskId: String, category: TaskCategory? = null, usedHint: Boolean = false) =
        update { it.reward(taskId, category, usedHint) }

    suspend fun recordIncorrect() = update { it.recordIncorrect() }

    suspend fun acknowledgeCelebration(id: String) = update { it.acknowledgeCelebration(id) }

    suspend fun acquire(id: String) {
        val item = kittenAccessories.find { it.id == id } ?: return
        update { it.acquire(item, freeAccess) }
    }

    suspend fun acquirePet(id: String) {
        val pet = slimePets.find { it.id == id } ?: return
        update { it.acquirePet(pet, freeAccess) }
    }

    suspend fun rename(petId: String, name: String) = update { it.rename(petId, name, freeAccess) }

    suspend fun recolor(petId: String, colorId: String) = update { it.recolor(petId, colorId, freeAccess) }

    suspend fun remove(slot: AccessorySlot) = update { it.copy(equipped = it.equipped - slot) }
}
