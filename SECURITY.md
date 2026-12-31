# Security and data

The public source covers the in-game client. A review of this repository cannot certify the desktop launcher or the other files in a release ZIP.

## Where to look

- [Account sign-in](src/main/java/pl/licho/konto/Microsoft.java) exchanges authorization codes with Microsoft and uses Xbox and Minecraft services. [Windows credential storage](src/main/java/pl/licho/konto/Skrytka.java) uses the Windows data protection API.
- [Lobby](src/main/java/pl/licho/siec/Lobby.java) loads connection information for Party. Joining other players involves network traffic.
- [Studio](src/main/java/pl/licho/ust/Studio.java) reads local launcher preferences. Replays and screenshots may contain other players’ names or chat. Review recordings before sharing.
- [Gradle dependencies](build.gradle) and [bundled components](docs/guide.md) describe separate software with its own releases.

## Reporting a problem

If a scanner reports a detection, stop before running the affected file. Note the exact filename, version, SHA-256, scanner name, detection label and date. Contact the team through the [official contact section](https://www.lichoclient.pl/en#kontakt). Remove account details and private paths. Do not send passwords, account tokens, session files or unredacted logs.
