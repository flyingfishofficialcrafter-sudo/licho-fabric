# Licho Client

Minecraft Java 1.21.11 · **0.9.9** · [Website](https://www.lichoclient.pl/en) · [Player guide and tests](docs/guide.md)

This repository contains the **in-game client**, resources, build scripts and regression tests. The desktop launcher is developed separately. Building this project produces the client JAR. The downloadable packages also contain the launcher and third-party components.

## 0.9.9 launcher downloads on hold

Do not run the 0.9.9 launcher or its packages while we investigate the reports below. Keep security software enabled. The in-game source here does not include the desktop executable. The reports apply to the specific files linked below.

| File | VirusTotal detections, 1 Jan 2027 |
| --- | ---: |
| Licho.exe | [5/70](https://www.virustotal.com/gui/file/e8600c0c0db8cbc33a8c310f3dcdb281eb99345764de3501cf369a6ac0440a71/detection) |
| Licho-Windows-0.9.9.zip | [1/55](https://www.virustotal.com/gui/file/e7ddf113eb495d97b34590efd8619ceef756d5bdbee44c64355f925e81724320/detection) |
| Licho-Linux-0.9.9.zip | [1/56](https://www.virustotal.com/gui/file/0adeeaed108405e93b0bf3896c94897857d5df314952da67e2035fe9dc5856c5/detection) |
| Licho-macOS-0.9.9.zip | [1/54](https://www.virustotal.com/gui/file/afa531d40a35e5db3d77cc6b7c9e4be5415959eab23471253aceb2bc71b07a64/detection) |

Microsoft on VirusTotal reported Trojan:Win32/Wacatac.B!ml for Licho.exe. A local scan with Microsoft Defender definitions 1.469.53.0 reported no threats in these files or pakiet/licho.jar. Scanner results can change. The cause of the detections is unconfirmed.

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
