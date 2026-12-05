# STAR Android — версия 0.2

В этой версии подготовлены экран диалогов, создание чата по номеру телефона и отправка/получение сообщений через Cloud Firestore.

## Важно
Это исходники, не собранный APK. Для сборки нужен Android build environment. В этом архиве намеренно нет `google-services.json`: скопируй свой Firebase-файл в `app/google-services.json`.

## Firebase
1. Открой Firebase Console → проект `star-4b351`.
2. Authentication → Sign-in method → Phone: включи провайдера.
3. Firestore Database: создай базу.
4. В Firebase Project settings → Your apps → Android app `com.star.messenger` скачай `google-services.json` и положи в папку `app/`.
5. В Firestore → Rules вставь содержимое `firestore.rules` и опубликуй.
6. В Authentication → Settings → Authorized domains проверь настройки, если Firebase их запрашивает.

## Как работают чаты
- Пользователь должен сначала войти в STAR по своему номеру.
- При первом входе приложение должно создать документ `users/{uid}` с полем `phoneNumber` (E.164, например +7...).
- Чтобы начать чат, введи номер второго пользователя в международном формате.
- Второй пользователь тоже должен хотя бы раз войти в STAR.
- Сообщения хранятся в `chats/{chatId}/messages`.

## Обязательная доработка перед тестированием
В текущем исходнике экран авторизации оставлен как точка подключения. Для реальной отправки SMS нужно подключить `PhoneAuthProvider.verifyPhoneNumber(...)` с Activity и обработчиками `onVerificationCompleted`, `onVerificationFailed`, `onCodeSent`, а после успешного входа записывать/обновлять:
`users/{uid} = { phoneNumber: user.phoneNumber, createdAt: ... }`.
Также нужно установить `currentActivity` из `MainActivity` или передать Activity в composable. Не тестируй правила на открытой базе.

## Схема Firestore
- `users/{uid}`: `phoneNumber`, `createdAt`
- `chats/{uid1_uid2}`: `members`, `phones`, `lastMessage`, `updatedAt`
- `chats/{chatId}/messages/{messageId}`: `senderId`, `text`, `createdAt`

## Сборка
Открой проект в Android Studio или совместимой облачной Android-среде, синхронизируй Gradle и собери APK. На одном только телефоне это может потребовать облачного сервиса сборки.
