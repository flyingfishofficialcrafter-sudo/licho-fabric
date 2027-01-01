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

The following observations were recorded on 1 January 2027. The links show the current reports for the original files. The launcher is separate from the client source in this repository. No vendor has confirmed a cause.

| File | 0.9.8 | 0.9.9 |
| --- | ---: | ---: |
| Licho.exe | [5/70](https://www.virustotal.com/gui/file/e5563749d09bcd86cb65b15b1396e1afb0586faff2a28c944cb6f4c753443b41/detection) | [5/70](https://www.virustotal.com/gui/file/e8600c0c0db8cbc33a8c310f3dcdb281eb99345764de3501cf369a6ac0440a71/detection) |
| Windows ZIP | [1/60](https://www.virustotal.com/gui/file/5095d357182cf15c930e6f17c1b816067ee8c307a7b8727091e1d4d9b84829e2/detection) | [1/55](https://www.virustotal.com/gui/file/e7ddf113eb495d97b34590efd8619ceef756d5bdbee44c64355f925e81724320/detection) |
| Linux ZIP | [1/58](https://www.virustotal.com/gui/file/40e4af0e83f29fb2bc902f5f95fc3d91df53ed3a7bf836ef5d347b2235523dc3/detection) | [1/56](https://www.virustotal.com/gui/file/0adeeaed108405e93b0bf3896c94897857d5df314952da67e2035fe9dc5856c5/detection) |
| macOS ZIP | [1/55](https://www.virustotal.com/gui/file/8f62845f34f9e70ddcaa549243456922f789fa97600ca8914cccd74d6b9d10b3/detection) | [1/54](https://www.virustotal.com/gui/file/afa531d40a35e5db3d77cc6b7c9e4be5415959eab23471253aceb2bc71b07a64/detection) |

Microsoft on VirusTotal flagged both Windows launchers as Trojan:Win32/Wacatac.B!ml. A local Microsoft Defender scan with definitions 1.469.53.0 reported no threats in these eight files or either client JAR. The discrepancy remains unresolved. Keep protection enabled.
