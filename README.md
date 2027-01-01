# Licho Client

Minecraft Java 1.21.11 · **0.9.9** · [Website](https://www.lichoclient.pl/en) · [Player guide and tests](docs/guide.md)

This repository contains the **in-game client**, resources, build scripts and regression tests. The desktop launcher is developed separately. Building this project produces the client JAR. The downloadable packages also contain the launcher and third-party components.

## Downloads

For a first installation, download the [full 0.9.9 package for your system](https://www.lichoclient.pl/en#systemy). On Windows, keep `Licho.exe`, the WebView2 libraries and the `pakiet` folder together. [Check the release hashes](https://www.lichoclient.pl/SHA256SUMS.txt) and review the [scan results](SECURITY.md#launcher-reports) before installing.

The shield and dropped-item changes on this branch are newer than the 0.9.9 packages.

See [Security and data](SECURITY.md) for what to review. Never post account files, login codes or tokens in public issues.

## In the game

Press **Right Shift** for quick access to Anime, Trails, Licho Tune and the HUD. Choose an animation from one of four groups or use the left and right arrow keys. Press **T** to drag HUD widgets and scroll to resize them.

## Build the in-game client

Use JDK 21. Run `./gradlew build` on macOS or Linux, or `.\gradlew.bat build` on Windows. The output is in `build/libs`. Gradle resolves Sodium 0.8.12 for Minecraft 1.21.11. See [the guide](docs/guide.md) for runtime dependencies and tests.

## Po polsku

To kod części Licho działającej w grze. Launcher rozwijamy osobno. Do pierwszej instalacji [pobierz pełną paczkę](https://www.lichoclient.pl/#systemy). W Windows trzymaj `Licho.exe`, biblioteki WebView2 i folder `pakiet` w jednym katalogu. Sprawdź [sumy SHA-256](https://www.lichoclient.pl/SHA256SUMS.txt) i [wyniki skanów](SECURITY.md#launcher-reports). Jeśli antywirus zgłasza zagrożenie, przerwij instalację i pozostaw ochronę włączoną.

Licho is an unofficial project. Mojang and Microsoft do not sponsor or endorse it.

## License

[GPL-3.0-only](LICENSE) with [additional terms](ADDITIONAL-TERMS.txt). Keep credit, mark modifications and provide corresponding source when distributing covered binaries. See [TRADEMARKS.md](TRADEMARKS.md) and licencje for attribution and font licenses.

Based on Licho Client, https://licho-klient.pages.dev
