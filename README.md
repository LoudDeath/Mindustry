# Mindustry Solo

Mindustry Solo — форк стратегии [Mindustry](https://github.com/Anuken/Mindustry), созданной Anuken и участниками проекта. В кампании добавлена планета Solo с тремя секторами, отдельными исследованиями и боем с передвижным заводом Форжем. Кампания Solo доступна при первом запуске на «Истребляющей» сложности. Финал Серпуло или Эркира открывает выбор сложности. В главном меню есть карточка Cataclysm: Dark Days Ahead — Survivor Edition со слайд-шоу и ссылкой на VK Play.

Исходный код Mindustry и изменения форка распространяются по GNU GPL версии 3. См. [LICENSE](LICENSE), [уведомление об изменениях](NOTICE.md) и [лицензии и исходники зависимостей](THIRD_PARTY.md).

## Сборка для компьютера

Установите JDK 17 и Git. Откройте терминал в корне проекта. При первом запуске Gradle загружает зависимости из репозиториев, указанных в `build.gradle`. Параметр `-PnoLocalArc` закрепляет использование версии Arc из `gradle.properties`, даже если рядом есть другая копия Arc.

```powershell
.\gradlew.bat :desktop:dist -PnoLocalArc
java -jar desktop/build/libs/Mindustry.jar
```

В Linux и macOS используйте `./gradlew` вместо `.\gradlew.bat`. Если файл получен без разрешения на запуск, выполните `chmod +x gradlew`. Gradle генерирует Java-код и атлас спрайтов при сборке из чистой копии. Исходные изображения находятся в `core/assets-raw`.

Проверки кампании на Windows:

```powershell
.\gradlew.bat :tests:test --tests SoloCampaignTests -PnoLocalArc
```

## Карты Solo

Карты в `core/assets/maps/solo/` можно импортировать в редактор карт Mindustry. В [tools/solo/AuthorSoloMaps.java](tools/solo/AuthorSoloMaps.java) сохранён генератор исходных заготовок. Генератор запускается из корня проекта через Gradle. Он пишет заготовки в `build/solo-map-author/maps/`, отдельно от игровых карт.

```powershell
.\gradlew.bat :tools:authorSoloMaps -PnoLocalArc
```

## Сборка с интеграцией VK Play

```powershell
.\gradlew.bat :desktop:dist -PnoLocalArc -PversionModifier=vkplay
```

Для работы достижений требуется Windows x64, библиотека `steam_api64.dll` из [официальной документации VK Play](https://documentation.vkplay.ru/p2p_vkp/p2p_steam_vkp) и файл `steam_appid.txt` с ID эмуляции Steam из кабинета вашего проекта. Игра ищет оба файла в рабочей папке запуска. DLL и настройки конкретного проекта предоставляются отдельно. Режим `vkplay` запускается и без них.

Для распространения бинарной сборки укажите получателям, где скачать исходники соответствующего коммита и использованных версий зависимостей. Зафиксируйте этот коммит тегом при выпуске. Подробности для остальных платформ есть в [оригинальном README](README-UPSTREAM.md).
