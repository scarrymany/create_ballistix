# Known issues

- **Not compiled yet.** The authoring environment could not reach the Minecraft/NeoForge/Create mavens.
  The first `./gradlew runData build` on a normal PC is the real compile; expect a small number of
  signature fixes. Hotspots are listed in `BUILD_NOTES.md`.
- **Create artifact build number.** `create_version=6.0.10-+` resolves the newest 6.0.10 build; pin it in
  `gradle.properties` after the first resolve.
- **EMI and Jade versions** in `gradle.properties` were not verified; adjust to whatever the mavens list.
- **GameTests and client run not executed.** They need the compiled jar.
