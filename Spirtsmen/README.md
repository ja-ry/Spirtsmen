# Spirtsmen — Android MVP

Тёмное Android-приложение на Kotlin + Jetpack Compose. Дневник, календарь и синхронизация через Firebase Authentication (анонимный вход) и Cloud Firestore.

## Настройка Firebase (обязательно перед сборкой)
1. Создай проект в https://console.firebase.google.com/
2. Добавь Android-приложение с package name `com.spirtsmen.app`.
3. Скачай `google-services.json` и положи его в папку `app/`.
4. В Firebase Authentication включи **Anonymous** sign-in.
5. Создай Firestore Database.
6. В Firestore Rules опубликуй:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId}/days/{dayId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```

Анонимный UID привязан к установке приложения. Если очистить данные приложения или переустановить его, пользователь может получить новый UID. Для стабильной синхронизации между устройствами следующим этапом нужно добавить вход по email/Google и привязку профиля.

## Сборка APK через GitHub с телефона
1. Создай новый пустой репозиторий на GitHub.
2. Загрузи содержимое этого проекта в репозиторий.
3. Добавь `app/google-services.json` из Firebase.
4. Открой вкладку **Actions**. Workflow `Build Android APK` соберёт APK.
5. Открой завершившийся запуск → **Artifacts** → `Spirtsmen-debug-apk`. Скачай ZIP, распакуй и установи APK.

Для установки Android может попросить разрешить установку приложений из браузера/файлового менеджера.

## Цели в MVP
Калории 2750–2950 ккал; белки 135–155 г; жиры 75–85 г; углеводы 385–405 г.
