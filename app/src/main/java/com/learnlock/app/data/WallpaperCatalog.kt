package com.learnlock.app.data

/** Условные игровые цены по узнаваемости персонажей; это не внешний рейтинг. */
data class WallpaperOffer(val id: String, val title: String, val price: Int)

val wallpaperOffers = listOf(
    WallpaperOffer("plain", "Обычный", 0),
    WallpaperOffer("stitch", "Стич", 50),
    WallpaperOffer("minions", "Миньоны", 50),
    WallpaperOffer("zootopia", "Зверополис", 40),
    WallpaperOffer("minions_friends", "Миньоны и друзья", 35),
    WallpaperOffer("lion_cubs", "Симба и Нала", 35),
    WallpaperOffer("princesses", "Принцессы", 40),
    WallpaperOffer("pink_butterflies", "Розовые бабочки", 20),
    WallpaperOffer("tom_jerry", "Том и Джерри", 40),
    WallpaperOffer("tom_jerry_pattern", "Том и Джерри 2", 30),
    WallpaperOffer("cars", "Тачки", 45),
    WallpaperOffer("naruto", "Наруто", 50),
    WallpaperOffer("naruto_collage", "Наруто — коллаж", 40),
    WallpaperOffer("smurfs", "Смурфики", 25),
    WallpaperOffer("paw_patrol", "Щенячий патруль", 45)
)

const val CORRECT_ANSWERS_PER_STAR = 5
