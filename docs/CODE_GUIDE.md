# Навигация по коду

## Задания и результат ответа

LockViewModel проверяет ответ, пишет статистику, выдаёт награду и меняет задание.
answerCorrect хранит результат отдельно от feedback: случайные фразы не должны
влиять на цвет, радость или покачивание головы. AnswerEncouragement подбирает
похвалу и поддержку без повтора предыдущей фразы в каждой группе.

## Звёзды и покупки

WardrobeStore — один DataStore kitten_wardrobe для наград, покупок, питомцев,
кличек, цветов и вещей. reward принимает UUID попытки, сохраняет остаток 0–4
и выдаёт звезду на пятом верном ответе. Все списания идут через DataStore.edit.
WardrobeState содержит чистые операции, покрытые WardrobeStateTest.

WallpaperCatalog.kt задаёт цены фонов, WardrobeStore — приобретённые права,
AppWallpapers.kt — ресурсы и миниатюры. MainViewModel проверяет владение перед
сохранением выбранного фона. Окно WallpapersScreen может показывать ещё не купленную
картинку, но просмотр не выдаёт права на неё. Подробности — в REWARDS.md и WALLPAPERS.md.

## Питомцы и одежда

art-manifest.json — исходные мерки; generate_pet_art_geometry.py создаёт
PetArtGeometry.kt. AnimalOutfits привязывает аксессуары к конкретному питомцу.
PetComposite объединяет мех и одежду; PetSkeleton и SkinnedPetMesh деформируют
их вместе. Поворот головы используется и для шапочек/очков, чтобы они не отставали.
Методика и предпросмотры описаны в CLOTHING_FIT.md.

## Озвучка и первый запуск

AnswerSpeech использует установленный русский TextToSpeech. Речь останавливается
при паузе Activity и выключении звуков, освобождается вместе с ViewModel.
InstallationWelcomeStore хранится в noBackupFilesDir: восстановление Android-бэкапа
не должно пропускать приветствие после новой установки. Текст — в OnboardingScreen.

## Проверки

Сборки и тесты запускать через навык gradle-run и штатный Gradle launcher проекта.
Основные наборы: WardrobeStateTest, AnswerEncouragementTest, PetArtContractTest,
PetSkeletonTest, FittedClothingTest, LearnLockRepositoryTest и тесты task-engine.
DatabaseMigrationTest требует телефона/эмулятора; JVM-тесты не заменяют проверку
реальной блокировки, системных разрешений, звучания TTS и поведения Samsung.
