# Licho Client • Fabric

Minecraft Java 1.21.11 · Fabric · Java 21 · **0.9.2-rc.2**

Client-side Fabric mod with a custom menu, HUD, cosmetics, replays and performance settings. This repository contains the mod, its resources, build files and client tests. Unofficial project. You need your own game and account. Mojang and Microsoft do not sponsor or endorse Licho.

## Build

Use JDK 21. Run the wrapper from the project root.

~~~sh
./gradlew build
~~~

On Windows run gradlew.bat build. The JAR is written to build/libs. Gradle gets Sodium from Modrinth for compilation. For an offline build with pre-cached Gradle dependencies, put the [Fabric build of Sodium 0.8.12](https://modrinth.com/mod/sodium/version/NFkjnzWE) in mods-dev first.

Use a separate Minecraft 1.21.11 instance. The release was tested with Fabric Loader 0.19.3 and Fabric API 0.141.6. For the Sodium integration, use Sodium 0.8.12 for Minecraft 1.21.11. Back up your worlds and remove any previous Licho JAR from that instance before updating.

## Personal settings

Open **Right Shift → FPS → Licho Tune**. Type a request into the chat, then press Enter. Try “More FPS in crowds, keep my style”, “Set 240 FPS”, “Sunset”, “Calm menu”, “Hardware”, “Status” or “Undo”. The on-device assistant is limited to game settings. It uses nearest-example classification with character trigrams and explicit settings for numbers, themes and undo. It has no remote API or general-purpose language model. Messages are held in memory while this menu is open. The chat can undo up to eight changes in the session.

You can also configure it manually. Choose a priority, a palette and your motion preferences. Apply the result or restore the original settings. The local frame-time predictor uses online linear regression on resolution, loaded entities, render distance and the current reduction level. It adjusts the input to the FPS guard during gameplay. The samples and weights stay in game memory and reset on exit. This is a target, not a guaranteed frame rate.

**FPS → Ready-made settings → Arena** uses a four-chunk render distance and limits distant passive animals, villagers, dropped items and frames. Disable Dense crowds to restore these details. The crowd filter does not apply to players.

## Tests

Use a graphical machine with OpenGL. If you have read and agree to the [Minecraft EULA](https://www.minecraft.net/eula), place Sodium in mods-dev and run the test below.

~~~sh
./gradlew runClientGameTest -PacceptEula -Pmody
~~~

The tests cover layout, profile import, tuning and undo, repeated teleports, rendering and finishers. RENDER lines measure a static render loop and exclude ordinary game logic. They do not predict frame rates on live servers.

## Po polsku

Wciśnij **prawy Shift → FPS → Licho Tune**. Wpisz „Więcej FPS w tłumie, zostaw mój styl” i zatwierdź Enterem. Wypróbuj też „Ustaw 240 FPS”, „Włącz zorzę”, „Sprzęt”, „Status” oraz „Cofnij”. Lokalny klasyfikator obsługuje ustawienia gry. Możesz też skorzystać z kafelków. Wybierz priorytet, styl i ograniczenie ruchu. „Dopasuj i zastosuj” uruchamia lokalne dostrajanie. „Wróć do moich ustawień” przywraca poprzednią konfigurację. Ustawienia Arena ograniczają dalekie szczegóły. Cel FPS nie gwarantuje wyniku.

## License

[GPL-3.0-only](LICENSE) with [additional terms](ADDITIONAL-TERMS.txt). Keep credit, mark modifications and provide corresponding source when distributing covered binaries. See [TRADEMARKS.md](TRADEMARKS.md) and licencje for attribution and font licenses.

Based on Licho Client, https://licho-klient.pages.dev
