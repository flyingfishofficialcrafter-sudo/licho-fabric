# Licho Client

**Minecraft Java launcher and game client** · Minecraft 1.21.11 · 0.9.7

Choose a game version, manage your add-ons and customize your character in **Licho Launcher**. Once you’re in the game, press **Right Shift** to customize your HUD, equip cosmetics, set up replays or tune performance with **Licho Tune**.

### Licho Client 0.9.7 for Windows, Linux and macOS

Extract the complete ZIP and keep the included folders together. The Linux and macOS builds require .NET Runtime 8 or later and still need testing on those systems. The Mac app is unsigned.

### Navigation and combat in 0.9.7

The new finishing effects use drifting ash, fractured ice and wind-blown petals. Watch the phoenix spread its wings and the aurora ripple across the arena in the launcher preview.

Use Ctrl+K in the launcher to jump to a page. In the game menu, use Ctrl+F to search, the arrow keys to select a card and Enter to open it. Home and End select the first and last cards.

All 26 finishers use the defeated character’s captured model. Fire, frost, wind and lightning affect the silhouette in different ways. Effect geometry stays client-side. In the launcher, open the Combat tab under Style, click the preview and use the arrow keys to browse. The enlarged viewer also lets you pause a clip. Your selected effect stays the same. Enable Classic animations in the finisher settings to switch back. Studio only overrides the effect colour when tinting is enabled.

### HUD controls

Open chat with **T**. Drag a widget, a server scoreboard or the **TAB** handle. Scroll over it to resize or right-click to reset. For more options, open **Right Shift → HUD**. Sprinting keeps the selected trail unless you enable the override in Energy.

### What's on GitHub

This repository contains the open-source **in-game client**, including its assets, build files and tests. The client runs on Fabric and Java 21. Building it produces the client JAR. The launcher for Windows, Linux and macOS is maintained separately.

Licho is an unofficial project. You need your own game and account. Mojang and Microsoft do not sponsor or endorse Licho.

## Build

Use JDK 21. Run the wrapper from the project root.

~~~sh
./gradlew build
~~~

On Windows run gradlew.bat build. The JAR is written to build/libs. Gradle gets Sodium from Modrinth for compilation. For an offline build with pre-cached Gradle dependencies, put the [Fabric build of Sodium 0.8.12](https://modrinth.com/mod/sodium/version/NFkjnzWE) in mods-dev first.

Use a separate Minecraft 1.21.11 instance. The release was tested with Fabric Loader 0.19.3 and Fabric API 0.141.6. For the Sodium integration, use Sodium 0.8.12 for Minecraft 1.21.11. Back up your worlds and remove any previous Licho JAR from that instance before updating.

## Launcher profiles

In Licho Launcher, select the FPS button above **Play**. The client recognizes four startup choices. Window sizes apply in windowed mode.

| Profile | Window | Terrain | Trade-off |
| --- | --- | --- | --- |
| Turbo | 960 × 540 | 3 chunks | Simplifies distant hostile armor past 5 blocks, limits chests to 8 blocks |
| Sprint | 1280 × 720 | 4 chunks | Simplifies distant hostile armor past 8 blocks, limits chests to 12 blocks |
| PvP | 854 × 480 | 2 chunks | Limits ordinary mobs to 8 blocks and reduces armor detail. Distant threats can be hidden |
| Moje / Mine | User settings | User settings | Restores graphics settings saved before the launcher presets |

The chosen profile applies at startup. In-game changes can be overridden on the next launch. Switch to **Mine** before customizing persistent settings. The standalone client leaves this feature inactive unless the launcher supplies a recognized profile.

## Sprint

Select **Licho Client** in the launcher to load the game client and its 13 bundled add-ons. The standalone development JAR does not include them.

Use **Right Shift → FPS → Ready-made settings → Sprint** or type **Sprint** in the Tune chat. The preset targets throughput. It uses four chunks, reduces chest range to 12 blocks and simplifies armor on distant hostile mobs beyond eight blocks. Helmets and held items stay visible. The armor simplification and stationary mob cache skip players. The crowd filter limits distant passive animals and dropped items. Glint on distant equipment is reduced. These visual trade-offs can be disabled. They do not guarantee a frame rate.

<details>
<summary>13 dependencies included in the Licho FPS profile</summary>

- [cloth-config-21.11.153-fabric.jar](https://cdn.modrinth.com/data/9s6osm5g/versions/xuX40TN5/cloth-config-21.11.153-fabric.jar)
- [ferritecore-8.2.0-fabric.jar](https://cdn.modrinth.com/data/uXXizFIs/versions/Ii0gP3D8/ferritecore-8.2.0-fabric.jar)
- [iris-fabric-1.10.7+mc1.21.11.jar](https://cdn.modrinth.com/data/YL57xq9U/versions/fDpuVzVr/iris-fabric-1.10.7%2Bmc1.21.11.jar)
- [lithium-fabric-0.21.4+mc1.21.11.jar](https://cdn.modrinth.com/data/gvQqBUqZ/versions/Ow7wA0kG/lithium-fabric-0.21.4%2Bmc1.21.11.jar)
- [modernfix-5.26.3-build.1.jar](https://cdn.modrinth.com/data/TjSm1wrD/versions/yPCwXBn8/modernfix-5.26.3-build.1.jar)
- [moreculling-fabric-1.21.11-1.6.2.jar](https://cdn.modrinth.com/data/51shyZVL/versions/wOzykoLV/moreculling-fabric-1.21.11-1.6.2.jar)
- [sodium-fabric-0.8.12+mc1.21.11.jar](https://cdn.modrinth.com/data/AANobbMI/versions/NFkjnzWE/sodium-fabric-0.8.12%2Bmc1.21.11.jar)
- [fabric-api-0.141.6+1.21.11.jar](https://cdn.modrinth.com/data/P7dR8mSH/versions/6qAuTtLR/fabric-api-0.141.6%2B1.21.11.jar)
- [BadOptimizations-3.0.3-1.21.10-11.jar](https://cdn.modrinth.com/data/g96Z4WVZ/versions/TzhBjUI6/BadOptimizations-3.0.3-1.21.10-11.jar)
- [entityculling-fabric-1.12.3-mc1.21.11.jar](https://cdn.modrinth.com/data/NNAgCjsB/versions/TEVSrwME/entityculling-fabric-1.12.3-mc1.21.11.jar)
- [ImmediatelyFast-Fabric-1.14.5+1.21.11.jar](https://cdn.modrinth.com/data/5ZwdcRci/versions/cXgZrUSN/ImmediatelyFast-Fabric-1.14.5%2B1.21.11.jar)
- [krypton-0.2.10.jar](https://cdn.modrinth.com/data/fQEb0iXm/versions/O9LmWYR7/krypton-0.2.10.jar)
- [ScalableLux-0.1.6+fabric.c25518a-all.jar](https://cdn.modrinth.com/data/Ps1zyz6x/versions/PV9KcrYQ/ScalableLux-0.1.6%2Bfabric.c25518a-all.jar)

</details>

## Personal settings

Open **Right Shift → FPS → Licho Tune**. Type a request into the chat, then press Enter. Try “More FPS in crowds, keep my style”, “Set 240 FPS”, “Sunset”, “Calm menu”, “Hardware”, “Status” or “Undo”. The on-device assistant is limited to game settings. It uses nearest-example classification with character trigrams and explicit settings for numbers, themes and undo. It has no remote API or general-purpose language model. Messages are held in memory while this menu is open. The chat can undo up to eight changes in the session.

You can also configure it manually. Choose a priority, a palette and your motion preferences. Apply the result or restore the original settings. The local frame-time predictor uses online linear regression on resolution, loaded entities, render distance and the current reduction level. It adjusts the input to the FPS guard during gameplay. The samples and weights stay in game memory and reset on exit. This is a target, not a guaranteed frame rate.

**FPS → Ready-made settings → Arena** uses a four-chunk render distance and limits distant passive animals, villagers, dropped items and frames. Disable Dense crowds to restore these details. The crowd filter does not apply to players.

## Tests

Use a graphical machine with OpenGL. If you have read and agree to the [Minecraft EULA](https://www.minecraft.net/eula), place Sodium in mods-dev and run the test below.

~~~sh
./gradlew runClientGameTest -PacceptEula -Pmody
~~~

Use -Dlicho.testAllFinishers=true on the game test JVM to capture the complete set and three side angles. Add -Dlicho.captureOnly=true to skip the static rendering benchmark during captures.

The tests cover layout, profile import, tuning and undo, repeated teleports, rendering and finishers. RENDER lines measure a static render loop and exclude ordinary game logic. They do not predict frame rates on live servers.

## Po polsku

Licho Client to launcher i klient Minecraft Java. W launcherze wybierasz wersję gry, zarządzasz dodatkami i zmieniasz wygląd postaci. Na GitHubie znajdziesz kod klienta działającego w grze. Launcher dla Windows, Linuksa i macOS jest rozwijany osobno.

W wydaniu 0.9.7 rozpakuj cały ZIP launchera dla swojego systemu. Na Linuksie i macOS zainstaluj .NET Runtime 8 lub nowszy. Obie wersje czekają na testy na docelowych systemach. Aplikacja na Maca nie ma podpisu.

Naciśnij **T**, żeby przeciągnąć element HUD, tablicę wyników serwera lub uchwyt **TAB**. Kółko myszy zmienia rozmiar, a prawy przycisk przywraca ustawienie. Więcej opcji znajdziesz pod **prawym Shiftem → HUD**.

W launcherze przycisk nad „Graj” wybiera profil na kolejne uruchomienia gry. „Moje” przywraca wcześniejsze ustawienia grafiki. PvP ogranicza zasięg zwykłych mobów do 8 bloków, więc możesz nie zauważyć zagrożenia.

W profilu Licho Client gra automatycznie wczytuje wszystkie 13 dodatków. Sprint upraszcza pancerz mobów poza 8 m i ogranicza zasięg skrzyń do 12 m. W czacie Tune możesz wpisać „Sprint” lub „cofnij”. Wciśnij **prawy Shift → FPS → Licho Tune**. Wpisz „Więcej FPS w tłumie, zostaw mój styl” i zatwierdź Enterem. Wypróbuj też „Ustaw 240 FPS”, „Włącz zorzę”, „Sprzęt”, „Status” oraz „Cofnij”. Lokalny klasyfikator obsługuje ustawienia gry. Możesz też skorzystać z kafelków. Wybierz priorytet, styl i ograniczenie ruchu. „Dopasuj i zastosuj” uruchamia lokalne dostrajanie. „Wróć do moich ustawień” przywraca poprzednią konfigurację. Ustawienia Arena ograniczają dalekie szczegóły. Cel FPS nie gwarantuje wyniku.

## License

[GPL-3.0-only](LICENSE) with [additional terms](ADDITIONAL-TERMS.txt). Keep credit, mark modifications and provide corresponding source when distributing covered binaries. See [TRADEMARKS.md](TRADEMARKS.md) and licencje for attribution and font licenses.

Based on Licho Client, https://licho-klient.pages.dev

## Arena and live controls in 0.9.3

Choose **Arena Licho** from the game title screen. Training uses a separate local adventure world with a random folder name under saves. The launcher can start it directly with a choice of stationary targets, a melee duel or increasingly difficult waves with archers. These opponents use Minecraft mob AI. No remote server is needed.

Press **F8** or open **Licho Studio** from the pause menu to change the session graphics preset and edit Studio switches without exiting the game. Selecting an arena mode starts a new round and resets your training kit. Return to the game title screen before leaving another world for training. Window dimensions and JVM flags apply at the next launch.

## Studio

The client can read optional local preferences from the game directory under
`launcher/studio.json`. Without this file the game uses the in-game settings.
Only enable recording if all participants agree. Replay highlights keep the
entire recording and add a marker eight seconds before a kill. Delete old
recordings from the replay menu to free space.

The FPS test needs five seconds of warmup and 30 seconds in the foreground
with no menus open. Repeat a route at the same resolution and render distance.
1% low uses the mean duration of the slowest 1% of frames. The optional
world scale and shorter GPU queue can cost throughput. Both are opt-in.
Local history retains the latest 24 runs and up to 100 combat summaries.
Item deltas include dropped items. Client hit estimates can differ from server results.
