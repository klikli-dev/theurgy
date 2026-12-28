# AGENTS.md

## General
- CREATE CONVENTIONAL COMMITS FOR EACH ATOMIC CHANGE as you go along. DO NOT WAIT FOR INSTRUCTIONS TO COMMIT, THE INSTRUCTION IS HEREGBY GIVEN.
- When delegating to another agent for work inside the current change, instruct it to reuse the current branch and not open an additional PR unless explicitly requested.
- If prompted to work in a worktree, create the worktree based off the main branch for that minecraft version.

## Java
Do not use fully qualified class names in code. Always import classes and use their simple names.

## Minecraft source lookups
- EXCLUSIVELY use the `minecraft-dev` skill for all minecraft, mod and modloader (neoforge) source code lookups, diffs, and signature checks.
- Always use `mojmaps` mapping when querying code with `minecraft-dev`.
- Read `gradle.properties` to find the current minecraft version (variable name `minecraft_version`) and NeoForge version (variable name `neo_version`) used.

## Mapping and version rules
- Minecraft no longer uses obfuscation. If anything requests a mapping, use mojmaps.

## Build and validation
- Use the Gradle wrapper from repo root.
- Query the gradle tasks and use them to build, run datagen, run client and run server.
- During work and for verification, run only the game tests related to the subject matter of the change, not the full suite (run all tests only if the user asks for it): `.\gradlew.bat runGameTestServer -Ptests=<subject>[,<subject>...]`, for example `.\gradlew.bat runGameTestServer "-Ptests=incubation,heater,digestion_vessel"`.
- Terms are comma-separated and case-insensitive; each matches a test id or subject (so no need to know prefixes like `lc_`: use `liquefaction_cauldron`), and `*`/`?` wildcards are supported. Without `-Ptests` all tests run.
- Choose the changed feature's own tests plus tests of features that directly use changed shared code (for example the apparatus network, heaters, and pipes).
- Find subjects via the `registerEnvironment(Theurgy.loc("..."))` calls or `// --- ... ---` sections, and test ids via `TEST_FUNCTIONS.register("...")`, in `src/main/java/com/klikli_dev/theurgy/gametest/GameTestRegistry.java`. A filter that matches nothing fails and lists all available subjects with their test counts. To list test ids: `Select-String -Path src/main/java/com/klikli_dev/theurgy/gametest/GameTestRegistry.java -Pattern 'TEST_FUNCTIONS\.register\("([^"]+)"' | ForEach-Object { $_.Matches[0].Groups[1].Value } | Sort-Object -Unique`.
- When reporting, state which `-Ptests` filter was used and how many tests ran.

## Repo conventions
- Follow the REUSE standard for SPDX license file headers.
- Generated resources live in `src/generated/resources`; main assets/data live in `src/main/resources`.
- Never manually create generated resources, always run the appropriate runData gradle task.
- Several integrations are intentionally excluded in `build.gradle`; do not re-enable them.