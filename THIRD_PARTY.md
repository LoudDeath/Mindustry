# Сторонние компоненты

Лицензия проекта находится в [LICENSE](LICENSE). Зависимости сохраняют собственные условия. Копии основных уведомлений для настольной сборки находятся в [third-party-notices](third-party-notices), остальные уведомления и файлы сборки находятся в исходниках компонентов.

| Компонент | Версия и исходники |
| --- | --- |
| Arc | [`7445105cd2`](https://github.com/Anuken/Arc/tree/7445105cd2) |
| Rhino | [`32395f942976a6d1d21ec9877664554cd5762306`](https://github.com/Anuken/rhino/tree/32395f942976a6d1d21ec9877664554cd5762306) |
| steamworks4j | [`185e76cfe630a6f0e1dd7b9bf57be41f6064a1f2`](https://github.com/Anuken/steamworks4j/tree/185e76cfe630a6f0e1dd7b9bf57be41f6064a1f2) |
| JNA для варианта VK Play | [`5.17.0`](https://github.com/java-native-access/jna/tree/5.17.0). Применяется Apache License 2.0 из вариантов двойного лицензирования JNA. Исходники JNI и libffi находятся в дереве JNA. |
| lz4-java | [`1.12.0`](https://github.com/yawkat/lz4-java/tree/v1.12.0) и [`1.8.0`](https://github.com/lz4/lz4-java/tree/1.8.0), откуда взята часть нативного кода. Ревизии LZ4 указаны в их исходниках. |
| Нативные зависимости Arc | [SDL 2.32.8](https://github.com/libsdl-org/SDL/tree/release-2.32.8), [GLEW 2.2.0](https://github.com/nigels-com/glew/tree/glew-2.2.0), [FreeType 2.14.3](https://gitlab.freedesktop.org/freetype/freetype/-/tree/VER-2-14-3), [SoLoud 2026.09.04](https://github.com/jarikomppa/soloud), [stb_image `013ac3be`](https://github.com/nothings/stb/blob/013ac3beddff3dbffafd5177e7972067cd2b5083/stb_image.h). Версии и команды сборки зафиксированы в исходниках Arc. |

Этот репозиторий содержит код интеграции VK Play. Библиотека эмуляции VK Play распространяется по условиям площадки и получается из её [официальной документации](https://documentation.vkplay.ru/p2p_vkp/p2p_steam_vkp).

## Шрифты из оригинального проекта

Файлы в `core/assets/fonts/` сохранены в виде, полученном из Mindustry. Сведения об авторах и лицензиях ниже основаны на метаданных шрифтов и конфигурации их сборки.

- `font_jp.woff` — Noto Sans JP Medium. © Adobe, 2014–2021. Зарезервированное имя «Source». [SIL OFL 1.1](third-party-notices/fonts/OFL-1.1.txt).
- `monospace.woff` — Fira Code Medium. © Fira Code Project Authors, 2014–2021. [SIL OFL 1.1](third-party-notices/fonts/OFL-1.1.txt) · [Исходники Fira Code](https://github.com/tonsky/FiraCode).
- `logic.ttf` — ProggyCleanTT, Tristan Grimmer. [MIT](third-party-notices/fonts/ProggyClean-MIT.txt) · [Исходники Proggy Fonts](https://github.com/bluescan/proggyfonts).
- `tech.ttf` — Darktech LDR, © Michał «Neoqueto» Nowak, 2012. [Страница автора](https://fontstruct.com/fontstructions/show/715809) · [CC BY-SA 3.0](third-party-notices/fonts/CC-BY-SA-3.0.txt).
- `icon.ttf` и `font.woff` — в метаданных указан Fontello. Конфигурация [fontgen/config.json](core/assets-raw/fontgen/config.json) перечисляет наборы иконок, в том числе Font Awesome и Typicons. Каждый набор сохраняет условия своего автора. [Fontello](https://github.com/fontello/fontello) · [Лицензия Font Awesome](https://fontawesome.com/v4/license/).

## Изображения карточки Survivor Edition

Слайды 1, 2 и 4 используют обложку и два скриншота из комплекта Cataclysm: Dark Days Ahead — Survivor Edition для VK Play. Слайды 3 и 5 — иллюстрации, созданные по визуальным референсам обложки.
