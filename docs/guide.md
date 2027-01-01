# Licho Client 0.9.10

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

Select **Licho Client** in the launcher to load the game client and 13 add-ons. Twelve are bundled. The launcher downloads EntityCulling from its author and checks its SHA-512. The standalone development JAR does not include them.

Use **Right Shift → FPS → Ready-made settings → Sprint** or type **Sprint** in the Tune chat. The preset targets throughput. It uses four chunks, reduces chest range to 12 blocks and simplifies armor on distant hostile mobs beyond eight blocks. Helmets and held items stay visible. The armor simplification and stationary mob cache skip players. The crowd filter limits distant passive animals and dropped items. Glint on distant equipment is reduced. These visual trade-offs can be disabled. They do not guarantee a frame rate.

<details>
<summary>13 add-ons used by the Licho FPS profile</summary>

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

You can also configure it manually. Choose a priority, a palette and your motion preferences. Apply the result or restore the original settings. The local frame-time predictor uses online linear regression on resolution, loaded entities, render distance and the current reduction level. It adjusts the input to the FPS guard during gameplay. The samples and weights stay in game memory and reset on exit. Actual frame rates vary by hardware and scene.

**FPS → Ready-made settings → Arena** uses a four-chunk render distance and limits distant passive animals, villagers, dropped items and frames. Disable Dense crowds to restore these details. The crowd filter does not apply to players.

## Tests

Use a graphical machine with OpenGL. If you have read and agree to the [Minecraft EULA](https://www.minecraft.net/eula), place Sodium in mods-dev and run the test below.

~~~sh
./gradlew runClientGameTest -PacceptEula -Pmody
~~~

Use -Dlicho.testAllFinishers=true on the game test JVM to capture the complete set and selected side angles. Add -Dlicho.captureOnly=true to skip the static rendering benchmark during captures.

The tests cover layout, profile import, tuning and undo, repeated teleports, rendering and finishers. RENDER lines measure a static render loop and exclude ordinary game logic. They do not predict frame rates on live servers.

## Arena and live controls 

Choose **Arena Licho** from the game title screen or start it from the launcher. Training uses a separate local adventure world with a random folder name under saves. Your other worlds are not touched and no remote server is needed.

| Setting | Choices |
| --- | --- |
| Mode | Targets, duel, waves, 60 second challenge |
| Map | Three |
| Kit | Everything, sword, axe and shield, bow, mace |
| Opponents | 1 to 4, three difficulty levels |

Opponents strafe, jump in, back off and raise shields. The arena counts time, kills, combo and accuracy. Records and recent scores are stored in the game directory and never uploaded.

Press **F8** or open **Licho Studio** from the pause menu to change the session graphics preset and edit Studio switches without exiting the game. Selecting an arena mode starts a new round and resets your training kit. Return to the game title screen before leaving another world for training. Window dimensions and JVM flags apply at the next launch.

## Menu shortcuts

Click the number next to a slider to type an exact value. Enter accepts it, Escape cancels it and a right click restores the default. **Ctrl+Z** or **Undo** reverts the last change, up to 60 steps.

## Party

Party connects to the lobby only over TLS. The client compares the SHA-256 fingerprint of the server key with the published one and refuses any other server.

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
