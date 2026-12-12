package com.learnlock.app.data

import org.junit.Assert.*
import org.junit.Test

class WardrobeStateTest {
    private val hat = kittenAccessories.first { it.id == "party_hat" }
    private val crown = kittenAccessories.first { it.id == "crown" }
    private val glasses = kittenAccessories.first { it.id == "round_glasses" }

    @Test fun everyFiveCorrectAnswersGiveOneStarAndCarryProgress() {
        var state = WardrobeState()
        for (i in 1..13) {
            state = state.reward("answer-$i")
            assertEquals(i / 5, state.stars)
            assertEquals(i % 5, state.correctTowardsStar)
        }
    }

    @Test fun repeatedRewardEventDoesNotAdvanceProgressOrGiveExtraStar() {
        var state = WardrobeState()
        repeat(4) { state = state.reward("answer-$it") }
        assertEquals(4, state.correctTowardsStar)
        assertEquals(state, state.reward("answer-3"))
        val earned = state.reward("answer-4")
        assertEquals(1, earned.stars)
        assertEquals(0, earned.correctTowardsStar)
        assertEquals(earned, earned.reward("answer-4"))
        assertEquals(earned, earned.reward(""))
    }

    @Test fun progressSurvivesPurchasesAndExistingBalanceIsRetained() {
        val state = WardrobeState(stars = 50, correctTowardsStar = 4).acquire(hat)
        assertEquals(4, state.correctTowardsStar)
        assertEquals(50 - hat.price + 1, state.reward("next").stars)
        assertEquals(0, state.reward("next").correctTowardsStar)
    }

    @Test fun wallpaperPurchaseChargesOnceAndRetainsProgressAndOtherPurchases() {
        val offer = wallpaperOffers.first { it.id == "stitch" }
        val state = WardrobeState(stars = offer.price + 7, correctTowardsStar = 3,
            owned = setOf(hat.id), ownedPets = setOf("cat", "dog"))
        val bought = state.acquireWallpaper(offer)
        assertEquals(7, bought.stars)
        assertTrue(offer.id in bought.ownedWallpapers)
        assertEquals(3, bought.correctTowardsStar)
        assertEquals(state.owned, bought.owned)
        assertEquals(state.ownedPets, bought.ownedPets)
        assertEquals(bought, bought.acquireWallpaper(offer))
        assertEquals(state.copy(stars = 1), state.copy(stars = 1).acquireWallpaper(offer))
    }

    @Test fun ordinaryWallpaperIsFreeAndImagePricesAreWithinRequestedRange() {
        val plain = wallpaperOffers.first { it.id == "plain" }
        assertEquals(0, plain.price)
        assertEquals(WardrobeState(), WardrobeState().acquireWallpaper(plain))
        assertEquals(wallpaperOffers.size, wallpaperOffers.map { it.id }.toSet().size)
        assertTrue(wallpaperOffers.filter { it.id != "plain" }.all { it.price in 20..50 })
        for (offer in wallpaperOffers) {
            assertEquals(offer.id, com.learnlock.app.ui.components.availableWallpaperId(offer.id))
        }
    }

    @Test fun freeWallpaperTestingKeepsBalanceProgressAndPermanentOwnership() {
        for (balance in listOf(0, 100)) {
            val state = WardrobeState(stars = balance, correctTowardsStar = 4,
                ownedWallpapers = setOf("plain", "stitch"))
            wallpaperOffers.forEach { offer ->
                assertEquals(state, state.acquireWallpaper(offer, freeAccess = true))
            }
        }
    }

    @Test fun insufficientStarsDoNotChangeBalanceOrOwnership() {
        val state = WardrobeState(stars = hat.price - 1)
        assertEquals(state, state.acquire(hat))
    }

    @Test fun purchaseChargesPriceAndEquipsItem() {
        val state = WardrobeState(stars = 20).acquire(hat)
        assertEquals(20 - hat.price, state.stars)
        assertTrue(hat.id in state.owned)
        assertEquals(hat.id, state.equipped[AccessorySlot.HAT])
    }

    @Test fun ownedItemCanBeEquippedWithoutPayingAgain() {
        val state = WardrobeState(stars = 5).acquire(hat)
        assertEquals(0, state.stars)
        assertEquals(state, state.acquire(hat))
        val unequipped = state.copy(equipped = emptyMap())
        assertEquals(state, unequipped.acquire(hat))
    }

    @Test fun replacingHatKeepsOldPurchaseAndOtherSlots() {
        val state = WardrobeState(stars = 40).acquire(hat).acquire(glasses).acquire(crown)
        assertEquals(crown.id, state.equipped[AccessorySlot.HAT])
        assertEquals(glasses.id, state.equipped[AccessorySlot.GLASSES])
        assertTrue(state.owned.containsAll(listOf(hat.id, crown.id, glasses.id)))
        assertEquals(40 - hat.price - glasses.price - crown.price, state.stars)
    }

    @Test fun starBalanceCannotOverflow() {
        assertEquals(Int.MAX_VALUE, WardrobeState(stars = Int.MAX_VALUE, correctTowardsStar = 4).reward("answer").stars)
    }
    @Test fun kittenIsFreeAndAvailableForExistingProfiles() {
        val state = WardrobeState()
        assertEquals(setOf("cat"), state.ownedPets)
        assertEquals("cat", state.selectedPet)
        assertEquals(0, slimePets.first { it.id == "cat" }.price)
    }

    @Test fun petPurchaseChargesOnceAndSelectsThePet() {
        val pet = slimePets.first { it.id == "dog" }
        val purchased = WardrobeState(stars = 20).acquirePet(pet)
        assertEquals(5, purchased.stars)
        assertEquals("dog", purchased.selectedPet)
        assertTrue(purchased.ownedPets.containsAll(listOf("cat", "dog")))
        assertEquals(purchased, purchased.acquirePet(pet))
    }

    @Test fun cannotBuyPetWhenBalanceIsTooLow() {
        val pet = slimePets.first { it.id == "capybara" }
        val state = WardrobeState(stars = pet.price - 1)
        assertEquals(state, state.acquirePet(pet))
    }

    @Test fun choosingOwnedPetDoesNotChargeAgainOrLoseClothes() {
        val dog = slimePets.first { it.id == "dog" }
        val cat = slimePets.first { it.id == "cat" }
        val state = WardrobeState(stars = 40).acquire(hat).acquirePet(dog)
        val switched = state.acquirePet(cat).acquirePet(dog)
        assertEquals(state, switched)
        assertTrue(hat.id in switched.owned)
        assertEquals(hat.id, switched.equipped[AccessorySlot.HAT])
    }

    @Test fun newClothingSlotDoesNotReplaceHatOrGlasses() {
        val dress = kittenAccessories.first { it.id == "dress" }
        val state = WardrobeState(stars = 50).acquire(hat).acquire(glasses).acquire(dress)
        assertEquals(hat.id, state.equipped[AccessorySlot.HAT])
        assertEquals(glasses.id, state.equipped[AccessorySlot.GLASSES])
        assertEquals(dress.id, state.equipped[AccessorySlot.BODY])
    }

    @Test fun catalogHasUniqueIdsAndBothClothingCollections() {
        assertEquals(kittenAccessories.size, kittenAccessories.map { it.id }.toSet().size)
        assertEquals(slimePets.size, slimePets.map { it.id }.toSet().size)
        assertTrue(slimePets.size >= 7)
        assertTrue(kittenAccessories.size >= 25)
        assertTrue(kittenAccessories.any { it.slot == AccessorySlot.BODY && it.style == OutfitStyle.BOY })
        assertTrue(kittenAccessories.any { it.slot == AccessorySlot.BODY && it.style == OutfitStyle.GIRL })
        assertTrue(kittenAccessories.all { it.price > 0 })
    }

    @Test fun colorsAreFreeAndPersistSeparatelyForEachPet() {
        val dog = slimePets.first { it.id == "dog" }
        val state = WardrobeState(stars = 40).acquire(hat).acquirePet(dog)
        val colored = state.recolor("cat", "pink").recolor("dog", "blue")
        assertEquals(mapOf("cat" to "pink", "dog" to "blue"), colored.petColors)
        assertEquals(state.stars, colored.stars)
        assertEquals(state.equipped, colored.equipped)
        assertEquals(colored.petColors, colored.acquirePet(slimePets.first { it.id == "cat" }).petColors)
    }

    @Test fun originalColorResetsOnlyOnePet() {
        val state = WardrobeState(ownedPets = setOf("cat", "dog"))
            .recolor("cat", "pink").recolor("dog", "blue")
        assertEquals(mapOf("dog" to "blue"), state.recolor("cat", "original").petColors)
    }

    @Test fun colorsRejectUnknownOrUnownedPetsAndUnknownColors() {
        val state = WardrobeState(stars = 20)
        assertEquals(state, state.recolor("dog", "blue"))
        assertEquals(state, state.recolor("unknown", "blue"))
        assertEquals(state, state.recolor("cat", "unknown"))
    }

    @Test fun eachPetHasIndependentNameAndKeepsItsColorsAndClothes() {
        val dog = slimePets.first { it.id == "dog" }
        val state = WardrobeState(stars = 40).acquire(hat).acquirePet(dog).recolor("dog", "blue")
        val named = state.rename("cat", "пушок").rename("dog", "бобик")
        assertEquals("Пушок", named.petName("cat"))
        assertEquals("Бобик", named.petName("dog"))
        assertEquals(state.stars, named.stars)
        assertEquals(state.equipped, named.equipped)
        assertEquals(state.petColors, named.petColors)
        assertEquals(named.petNames, named.acquirePet(slimePets.first { it.id == "cat" }).petNames)
    }

    @Test fun emptyNameRestoresDefaultOnlyForThisPet() {
        val state = WardrobeState(ownedPets = setOf("cat", "dog"))
            .rename("cat", "Пушок").rename("dog", "Бобик")
        val reset = state.rename("cat", "   ")
        assertEquals("Кошечка", reset.petName("cat"))
        assertEquals("Бобик", reset.petName("dog"))
    }

    @Test fun cannotRenameUnownedOrUnknownPetOrSaveSingleLetter() {
        val state = WardrobeState().rename("cat", "Мурка")
        assertEquals(state, state.rename("cat", "А"))
        assertEquals(state, state.rename("dog", "Бобик"))
        assertEquals(state, state.rename("unknown", "Кличка"))
    }

    @Test fun petNamesFilterProfanityAndPunctuationAndCapitalize() {
        assertEquals("Пушок", WardrobeState().rename("cat", "  пушок123! ").petName("cat"))
        assertEquals("Кошечка", WardrobeState().rename("cat", "хуй").petName("cat"))
        assertEquals("Кошечка", WardrobeState().rename("cat", "с у к а").petName("cat"))
        assertEquals("Мур ка", WardrobeState().rename("cat", "мур   ка").petName("cat"))
    }

    @Test fun petNameLengthIsLimitedAndOldProfilesUseAnimalName() {
        assertEquals(24, WardrobeState().rename("cat", "а".repeat(40)).petName("cat").length)
        assertEquals("Кошечка", WardrobeState().petName("cat"))
        assertEquals("Собачка", WardrobeState().petName("dog"))
    }

    @Test fun testingAccessSelectsEveryPetAndOutfitWithoutSpendingOrGrantingPurchases() {
        var state = WardrobeState(stars = 3)
        for (pet in slimePets) {
            state = state.acquirePet(pet, freeAccess = true)
            assertEquals(pet.id, state.selectedPet)
        }
        for (item in kittenAccessories) {
            state = state.acquire(item, freeAccess = true)
            assertEquals(item.id, state.equipped[item.slot])
        }
        assertEquals(3, state.stars)
        assertTrue(state.owned.isEmpty())
        assertEquals(setOf("cat"), state.ownedPets)
    }

    @Test fun testingAccessAllowsNamingAndColoringUnpurchasedPets() {
        val state = WardrobeState().acquirePet(slimePets.first { it.id == "dog" }, true)
            .rename("dog", "бобик", true).recolor("dog", "gray", true)
        assertEquals("Бобик", state.petName("dog"))
        assertEquals("gray", state.petColors["dog"])
        assertEquals(0, state.stars)
        assertEquals(setOf("cat"), state.ownedPets)
        assertEquals(state, state.rename("unknown", "Бобик", true))
    }

}
