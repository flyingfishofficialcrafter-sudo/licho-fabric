# Security and data

The public source covers the in-game client. A review of this repository cannot certify the desktop launcher or the other files in a release ZIP.

## Where to look

- [Account sign-in](src/main/java/pl/licho/konto/Microsoft.java) exchanges authorization codes with Microsoft and uses Xbox and Minecraft services. [Windows credential storage](src/main/java/pl/licho/konto/Skrytka.java) uses the Windows data protection API.
- [Lobby](src/main/java/pl/licho/siec/Lobby.java) loads connection information for Party. It accepts only a TLS connection to a server whose key matches the published fingerprint.
- [Studio](src/main/java/pl/licho/ust/Studio.java) reads local launcher preferences. Replays and screenshots may contain other players’ names or chat. Review recordings before sharing.
- [Gradle dependencies](build.gradle) and [bundled components](docs/guide.md) describe separate software with its own releases.

## Contact

[Contact the team](https://www.lichoclient.pl/en#kontakt) with your Licho version, operating system and a short description. Keep account details private.

## Launcher reports

The Windows installer and the launcher it installs are different files. Both are named `Licho.exe`. [Release hashes](https://www.lichoclient.pl/SHA256SUMS.txt) identify the files.

Every release has new files and new hashes, so a scan of an older version says nothing about this one. Licho is not code-signed yet, and some scanners flag unsigned launchers that download game files. If yours does, leave the file in quarantine and tell us the product, the detection name and the SHA-256.
