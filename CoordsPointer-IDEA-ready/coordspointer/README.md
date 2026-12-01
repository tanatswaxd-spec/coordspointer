# CoordsPointer

A client-side Fabric mod that displays a compass pointer to a coordinate target.

## Requirements

- **IntelliJ IDEA** (Community or Ultimate)
- **JDK 25** (not JDK 21)
- A Gradle 9.x installation, or the Gradle wrapper generated from the matching Fabric template
- Minecraft **26.3-snapshot-6**, Fabric Loader **0.19.5**, and Fabric API **0.156.1+26.3**

> This project targets a Minecraft snapshot. Keep the Minecraft, Loom, Loader and Fabric API versions aligned; changing only one version can cause mapping/API compilation errors.

## Open and build in IntelliJ IDEA

1. Install a JDK 25 distribution and make sure IDEA can see it.
2. Extract the project ZIP to a normal writable folder.
3. In IDEA, choose **File → Open** and select the folder containing `settings.gradle` (the `coordspointer` project root).
4. Choose **Open as Project** / **Load Gradle Project** when prompted.
5. Open **Settings → Build, Execution, Deployment → Build Tools → Gradle**.
6. Set **Gradle JVM** to JDK 25. Also check **Project Structure → Project SDK** is JDK 25.
7. Wait for Gradle sync to finish, then open the Gradle tool window and run **Tasks → build → build**.
8. The distributable mod JAR will be in `build/libs/`. Use the JAR without `-sources` in your Minecraft `mods` folder, together with Fabric API.

### Gradle wrapper note

The supplied ZIP does not contain `gradlew`, `gradlew.bat`, or `gradle/wrapper/gradle-wrapper.jar`. If you want a one-click, reproducible build from a terminal, generate/copy the wrapper from a Fabric template for the same Minecraft snapshot, or use IDEA's configured local Gradle installation. Do not create an empty wrapper JAR or mix wrapper files from unrelated Gradle versions.

## Controls

- **G** — enter a target (`X Y Z` or `X Z`)
- **H** — show/hide the HUD
- Open **Options → Controls → CoordsPointer** to change key bindings
- `/coordspointer set <x> <y> <z>` — set a target
- `/coordspointer clear` — clear the target
- Click recognized three-number coordinates in normal chat to set them as the target

The settings screen lets you change the HUD corner, scale, distance label and side statistics. Settings and the active target are stored in `config/coordspointer.json`.

## Troubleshooting

- **Unsupported class file / Java version errors:** set the Gradle JVM to JDK 25 and restart Gradle sync.
- **Could not resolve Fabric/Loom dependencies:** check internet access and retry Gradle sync; the first build downloads Minecraft and Fabric dependencies.
- **Missing Minecraft classes or methods:** verify that the exact snapshot and dependency versions above are being used. Snapshot APIs can change between releases.
- **No Gradle task window:** right-click `build.gradle` and select **Link Gradle Project**.
