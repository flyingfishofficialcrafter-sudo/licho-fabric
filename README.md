# Licho Client

Minecraft Java 1.21.11 · **0.9.10** · [Website](https://www.lichoclient.pl/en) · [Player guide and tests](docs/guide.md) · [Changelog](CHANGELOG.md)

This repository contains the **in-game client**, resources, build scripts and regression tests. The desktop launcher is developed separately. Building this project produces the client JAR. The downloadable packages also contain the launcher and third-party components.

## Downloads

[Download Licho for your system](https://www.lichoclient.pl/en#systemy). The Windows installer includes the launcher, game client and performance add-ons. Linux and macOS use ZIP packages that fetch the .NET runtime from Microsoft on first start. See [SHA-256 checksums](https://www.lichoclient.pl/SHA256SUMS.txt) and [notes on antivirus reports](SECURITY.md#launcher-reports).

See [Security and data](SECURITY.md) for what to review. Never post account files, login codes or tokens in public issues.

## In the game

Press **Right Shift** for quick access to Anime, Trails, Licho Tune and the HUD. Choose an animation from one of four groups or use the left and right arrow keys. Press **T** to drag HUD widgets and scroll to resize them.

## What it does

- **Kill effects:** 32 finishers with light, smoke and debris, drawn by our own renderer.
- **Arena:** local training with four modes, three maps, records and history.
- **Weapons and items:** own models and looks for swords, shields, totems, apples and crystals, in hand, in the inventory and on the ground.
- **HUD:** draggable widgets, scoreboard and TAB with size, color and opacity settings.
- **Performance:** own culling and crowd handling next to Sodium, Lithium, FerriteCore, ModernFix and others.
- **Licho Tune:** a local assistant that reads your hardware and last benchmark and suggests settings. It does not send anything.

Licho shows only what the game already shows you. It has no reach, aim, x-ray or movement changes.

| | |
|---|---|
| Minecraft | Java Edition 1.21.11 |
| Loader | Fabric Loader 0.19.3, Fabric API 0.141.6 |
| Java | 21 |
| Renderer | OpenGL, Sodium 0.8.12 |

## Report a problem

Use the [issue templates](https://github.com/flyingfishofficialcrafter-sudo/licho-fabric/issues/new/choose). In the launcher, Studio → Help → Report a bug prepares a report without account data.

## Build the in-game client

Use JDK 21. Run `./gradlew build` on macOS or Linux, or `.\gradlew.bat build` on Windows. The output is in `build/libs`. Gradle resolves Sodium 0.8.12 for Minecraft 1.21.11. See [the guide](docs/guide.md) for runtime dependencies and tests.

## Po polsku

To kod części Licho działającej w grze. Launcher rozwijamy osobno. [Pobierz Licho dla swojego systemu](https://www.lichoclient.pl/#systemy). Instalator Windows zawiera launcher, klienta i dodatki przyspieszające grę. Na Linuksie i macOS rozpakuj pobrany ZIP. Sprawdź [sumy SHA-256](https://www.lichoclient.pl/SHA256SUMS.txt) i [uwagi o alarmach antywirusów](SECURITY.md#launcher-reports).

Licho is an unofficial project. Mojang and Microsoft do not sponsor or endorse it.

## License

[GPL-3.0-only](LICENSE) with [additional terms](ADDITIONAL-TERMS.txt). Keep credit, mark modifications and provide corresponding source when distributing covered binaries. See [TRADEMARKS.md](TRADEMARKS.md) and licencje for attribution and font licenses.

Based on Licho Client, https://licho-klient.pages.dev
