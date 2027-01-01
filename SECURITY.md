# Security and data

The public source covers the in-game client. A review of this repository cannot certify the desktop launcher or the other files in a release ZIP.

## Where to look

- [Account sign-in](src/main/java/pl/licho/konto/Microsoft.java) exchanges authorization codes with Microsoft and uses Xbox and Minecraft services. [Windows credential storage](src/main/java/pl/licho/konto/Skrytka.java) uses the Windows data protection API.
- [Lobby](src/main/java/pl/licho/siec/Lobby.java) loads connection information for Party. Joining other players involves network traffic.
- [Studio](src/main/java/pl/licho/ust/Studio.java) reads local launcher preferences. Replays and screenshots may contain other players’ names or chat. Review recordings before sharing.
- [Gradle dependencies](build.gradle) and [bundled components](docs/guide.md) describe separate software with its own releases.

## Contact

[Contact the team](https://www.lichoclient.pl/en#kontakt) with your Licho version, operating system and a short description. Keep account details private.

## Launcher reports

The Windows installer and the launcher it installs are different files. Both are named `Licho.exe`. [Release hashes](https://www.lichoclient.pl/SHA256SUMS.txt) identify the files.

On 1 January 2027, a local Defender scan found no threats in the 0.9.9 installer. Microsoft Security Intelligence showed **No malware detected** for the cloud and client scans of the bundled launcher. The analyst's decision on that launcher was pending at the time of the check.

```text
SHA-256  6ff83398d76c464b9c5ad6d5f024fb0cb26f1fe1b9756564c697e0b1fdcffd13  Licho.exe
SHA-256  e8600c0c0db8cbc33a8c310f3dcdb281eb99345764de3501cf369a6ac0440a71  installed/Licho.exe
```

Earlier scans of the 0.9.8 and 0.9.9 launchers and ZIP packages produced conflicting results. If a security tool blocks a file, keep protection enabled and contact us.
