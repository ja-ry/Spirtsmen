# Spirtsmen

Android-приложение для дневника питания. Сборка выполняется GitHub Actions.

## Автоматическая сборка APK

- Загрузи содержимое этой папки в корень GitHub-репозитория.
- В `app/google-services.json` должен находиться конфиг Android-приложения Firebase с package name `com.spirtsmen.app`.
- После push в ветку `main` или `master` сборка запустится автоматически. Её также можно запустить вручную через **Actions → Build Android APK → Run workflow**.
- После успешной сборки открой запуск workflow, прокрути до **Artifacts** и скачай `Spirtsmen-APK`.

## Иконка

Иконка уже подключена через Android manifest. Исходная графика хранится в `app/src/main/res/drawable/ic_launcher_foreground.png`, а адаптивные иконки — в `mipmap-anydpi-v26`.
