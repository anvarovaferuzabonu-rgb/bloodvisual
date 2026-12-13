# Blood Visual (Fabric, Minecraft 1.21.4)

Client-side visual mod. Right Shift opens the menu.
LMB on a module = on/off, RMB = its settings (panel on the right).

Visuals : Ambience, China Hat, Swing Animation, Hit Particles, Jump Circles
HUD     : Watermark, Target HUD
Utilities: Full Bright, Custom FOV, No Bad Effects

## Build
    gradle wrapper --gradle-version 8.12     # once, if there is no ./gradlew yet
    ./gradlew build                          # Windows: gradlew.bat build
Result: build/libs/bloodvisual-1.0.0.jar  (NOT the -sources jar)
Requirements: JDK 21, Fabric Loader >= 0.16.10, Fabric API for 1.21.4.
Dev run: ./gradlew runClient

## Build without installing anything (GitHub Actions)
1. Create a new GitHub repository and upload the contents of this folder (including the .github folder).
2. Open the "Actions" tab -> "Build Blood Visual" -> wait for the green check.
3. Open the finished run -> Artifacts -> download BloodVisual-jar (zip with the .jar inside).
4. Put the .jar into .minecraft/mods together with Fabric API (1.21.4).

## Alternative: GitLab CI (gitlab.com)
Upload the project to a new GitLab project -> Build -> Pipelines -> open the finished job -> Download artifacts.

## Alternative: online terminal (GitHub Codespaces / Gitpod)
    sdk install gradle 8.12 || true    # or use the preinstalled gradle
    gradle build                       # jar appears in build/libs/bloodvisual-1.0.0.jar

## v1.1 (команды и интерфейс)
- Чат: `.gps add [x] [y] z [имя]`, `.gps delete <имя|номер|all>`, `.gps list`, `.friend add|remove|list|clear <ник>`,
  `.cfg list|save|load|export|import`, `.help`. Слово «көрді» в чате ставит метку (настраивается в модуле GPS).
- Открой чат (T) — HUD-элементы можно перетаскивать мышью, ПКМ по элементу — вернуть на место.
- Right Shift → «О моде»: диагностика хуков (✓ — сработал).

## Gemini в игре
Right Shift → иконка-искра в левой панели. Нужен бесплатный API-ключ (aistudio.google.com → Get API key).
Вопрос можно задать и командой в чате: `.ai твой вопрос`. Ключ хранится только в config/bloodvisual/gemini.json.

## v1.3
- HUD в открытом чате: перетаскивание, ПКМ по элементу — окно размера (0.5x–2x).
- Новые HUD: Armor Notify, Effects HUD, Friend List.
- Elytra Swap и Click Pearl: назначь клавишу в панели настроек (ПКМ по карточке -> «Бинд»). Бинд есть у любой функции.
- Alt Manager (главное меню): офлайн-ники.
