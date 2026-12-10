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
