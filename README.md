# Licho Client

Minecraft Java 1.21.11 · **0.9.9** · [Website](https://www.lichoclient.pl/en) · [Player guide and tests](docs/guide.md)

This repository contains the **in-game client**, resources, build scripts and regression tests. The desktop launcher is developed separately. Building this project produces the client JAR. The downloadable packages also contain the launcher and third-party components.

## Launcher availability

Launcher downloads for 0.9.8 and 0.9.9 are paused while we investigate security alerts. Do not run these packages. See [specific files and reports](SECURITY.md#launcher-reports). The shield and dropped-item changes on this branch are newer than both packages.

See [Security and data](SECURITY.md) for what to review. Never post account files, login codes or tokens in public issues.

## In the game

Press **Right Shift** for quick access to Anime, Trails, Licho Tune and the HUD. Choose an animation from one of four groups or use the left and right arrow keys. Press **T** to drag HUD widgets and scroll to resize them.

## Build the in-game client

Use JDK 21. Run `./gradlew build` on macOS or Linux, or `.\gradlew.bat build` on Windows. The output is in `build/libs`. Gradle resolves Sodium 0.8.12 for Minecraft 1.21.11. See [the guide](docs/guide.md) for runtime dependencies and tests.

## Po polsku

To kod części Licho działającej w grze. Launcher jest rozwijany osobno. [Pobierz paczkę](https://www.lichoclient.pl/#systemy) i porównaj SHA-256 z sumą dla tej samej wersji i systemu. Jeśli antywirus zgłasza zagrożenie, przerwij instalację i pozostaw ochronę włączoną.

Licho is an unofficial project. Mojang and Microsoft do not sponsor or endorse it.

## License

[GPL-3.0-only](LICENSE) with [additional terms](ADDITIONAL-TERMS.txt). Keep credit, mark modifications and provide corresponding source when distributing covered binaries. See [TRADEMARKS.md](TRADEMARKS.md) and licencje for attribution and font licenses.

Based on Licho Client, https://licho-klient.pages.dev
