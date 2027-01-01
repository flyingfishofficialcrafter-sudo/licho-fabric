# Security and data

The public source covers the in-game client. A review of this repository cannot certify the desktop launcher or the other files in a release ZIP.

## Where to look

- [Account sign-in](src/main/java/pl/licho/konto/Microsoft.java) exchanges authorization codes with Microsoft and uses Xbox and Minecraft services. [Windows credential storage](src/main/java/pl/licho/konto/Skrytka.java) uses the Windows data protection API.
- [Lobby](src/main/java/pl/licho/siec/Lobby.java) loads connection information for Party. It accepts only a TLS connection to a server whose key matches the published fingerprint.
- [Player counter](src/main/java/pl/licho/siec/Licznik.java) sends a random number and the Licho version while you play. The nickname is added only if the player agreed to it in the launcher. The [privacy page](https://www.lichoclient.pl/prywatnosc#en) explains what is stored and for how long.
- [Studio](src/main/java/pl/licho/ust/Studio.java) reads local launcher preferences. Replays and screenshots may contain other players’ names or chat. Review recordings before sharing.
- [Gradle dependencies](build.gradle) and [bundled components](docs/guide.md) describe separate software with its own releases.

## Contact

[Contact the team](https://www.lichoclient.pl/en#kontakt) with your Licho version, operating system and a short description. Keep account details private.

## Launcher reports

Microsoft’s team checked the first Licho 0.9.10 installer and the verdict was clean. Its SHA-256 starts with `77c116f0f288ca6e`. The installer was rebuilt on 1 January 2027 with new arena bots and the player counter, so the current file has a different hash.

The Windows installer and the launcher it installs are different files. Both are named `Licho.exe`. [Release hashes](https://www.lichoclient.pl/SHA256SUMS.txt) identify the files.

Licho is not code-signed yet, so another scanner may still flag it. If yours does, leave the file in quarantine and tell us the product, the detection name and the SHA-256.
