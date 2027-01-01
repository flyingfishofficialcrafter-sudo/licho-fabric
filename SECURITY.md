# Security and data

The public source covers the in-game client. A review of this repository cannot certify the desktop launcher or the other files in a release ZIP.

## Where to look

- [Account sign-in](src/main/java/pl/licho/konto/Microsoft.java) exchanges authorization codes with Microsoft and uses Xbox and Minecraft services. [Windows credential storage](src/main/java/pl/licho/konto/Skrytka.java) uses the Windows data protection API.
- [Lobby](src/main/java/pl/licho/siec/Lobby.java) loads connection information for Party. Joining other players involves network traffic.
- [Studio](src/main/java/pl/licho/ust/Studio.java) reads local launcher preferences. Replays and screenshots may contain other players’ names or chat. Review recordings before sharing.
- [Gradle dependencies](build.gradle) and [bundled components](docs/guide.md) describe separate software with its own releases.

## Reporting a problem

If a scanner reports a detection, stop before running the affected file. Note the exact filename, version, SHA-256, scanner name, detection label and date. Contact the team through the [official contact section](https://www.lichoclient.pl/en#kontakt). Remove account details and private paths. Do not send passwords, account tokens, session files or unredacted logs.

## Launcher reports

On 1 January 2027, Microsoft Security Intelligence showed **No malware detected** for both the cloud and client scans of the Windows `Licho.exe` from release 0.9.9. The analyst's final determination was still pending at the time of this check. These results apply only to the executable below.

```text
SHA-256  e8600c0c0db8cbc33a8c310f3dcdb281eb99345764de3501cf369a6ac0440a71  Licho.exe
```

Earlier scans flagged the Windows executables and ZIP packages for 0.9.8 and 0.9.9. A local Defender scan found no threats. The cause of the differing results hasn't been confirmed. Check the [release hashes](https://www.lichoclient.pl/SHA256SUMS.txt) to identify the exact files. If your security software blocks a file, keep protection enabled and report the detection.
