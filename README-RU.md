# STAR Android — версия 0.3

Android-мессенджер STAR на Kotlin, Jetpack Compose и Firebase.

## Реализовано в исходниках
- Вход по номеру телефона через Firebase Phone Authentication (SMS).
- Сохранение профиля пользователя в Firestore.
- Список личных чатов и создание диалога по номеру телефона.
- Отправка и получение сообщений в реальном времени.
- Фиолетовый интерфейс STAR.

## Настройка Firebase — обязательна для запуска
1. Firebase Console → проект STAR → Authentication → Sign-in method → Phone включён.
2. Firestore Database создана.
3. Android-приложение Firebase зарегистрировано с package name `com.star.messenger`.
4. Файл `google-services.json` нужно положить в `app/google-services.json`.
5. В Firestore → Rules опубликуй правила из `firestore.rules`.
6. Добавь SHA-1 и SHA-256 сертификата сборки в Firebase, если Firebase этого требует для Phone Auth.

## Получение APK с телефона
GitHub Actions запускает сборку автоматически после изменений в main. Открой вкладку Actions → Build STAR APK → последний запуск → Artifacts → STAR-debug-apk.

Важно: без настоящего `app/google-services.json` APK может собраться, но Firebase не инициализируется, поэтому SMS-вход и чаты не будут работать. Не размещай Firebase-файл в публичном репозитории; лучше хранить его в GitHub Actions Secrets и создавать файл во время сборки.

## Структура Firestore
- `users/{uid}`: `phoneNumber`, `createdAt`
- `chats/{uid1_uid2}`: `members`, `phones`, `lastMessage`, `updatedAt`
- `chats/{chatId}/messages/{messageId}`: `senderId`, `text`, `createdAt`
