# Development Guide

Starforge Enchanting builds five NeoForge jars from one Stonecutter workspace. Run the Gradle wrapper from the repository root. On Windows, use `.\gradlew.bat` in place of `./gradlew`.

## Build Commands

```bash
./gradlew chiseledBuild                       # Package all five versions
./gradlew :1.21.1-neoforge:build               # Package one version
./gradlew :1.21.1-neoforge:gametestClasses     # Compile the test mod
./gradlew :1.21.1-neoforge:runGameTestServer   # Run headless GameTests
./gradlew :1.21.1-neoforge:runServer           # Start a dedicated server without a GUI
```

Install JDK 25 for the Gradle daemon and the 26.x targets. The 1.21.1 compiler also needs JDK 21. Replace `1.21.1-neoforge` in the commands with the project you want to test.

| Gradle project | Java | NeoForge build |
|---|---|---|
| `1.21.1-neoforge` | 21 | `21.1.268` |
| `26.1.2-neoforge` | 25 | `26.1.2.130` |
| `26.2-neoforge` | 25 | `26.2.0.95` |
| `26.3-neoforge` | 25 | `26.3.0.119` |
| `26.4.1-neoforge` | 25 | `26.4.1.3-beta` |

Find each jar in `versions/<project>/build/libs/`. To check the screen and block renderer, install the matching jar in a test client's `mods/` folder. For multiplayer, use the same build on the server. The dedicated development server uses `versions/<project>/run-server/`.

## Workspace

Edit shared sources under `src/`. Stonecutter generates the version-specific copies under `versions/`. The checked-in source targets 1.21.1. Keep version checks close to the Minecraft API calls that differ.

| Path | What to change |
|---|---|
| [settings.gradle.kts](settings.gradle.kts) and [neoforge.gradle.kts](neoforge.gradle.kts) | Project list, source sets, run configurations and optional dependencies |
| `versions/<project>/gradle.properties` | Minecraft, NeoForge and Java versions for one build |
| [Java sources](src/main/java/com/cyberday1/starforge) | Table logic in `common/`, rendering in `client/`, version helpers in `adapter/` and registration in `neoforge/` |
| [Resources](src/main/resources) | Models, textures, translations and the `starforge_enchanting:offered` enchantment tag |
| [Versioned data](src/data) | Recipes split at 1.21.2. Loot tables and recipe advancements split at 26.3 |
| [GameTests](src/gametest/java/com/cyberday1/starforge/test) | Register cases in [StarforgeTests](src/gametest/java/com/cyberday1/starforge/test/StarforgeTests.java), share fixtures in [GameTestSupport](src/gametest/java/com/cyberday1/starforge/test/GameTestSupport.java) and keep assertions in the relevant feature suite. |

## Headless GameTests

Run `./gradlew runGameTestServer` separately from packaging to test all five builds. Each project has its own `run-gametest/` directory. Start with default Starforge settings and check `logs/latest.log` in each directory for the required test results.

To run a subset, set `STARFORGE_TESTS` to a registered test name prefix. For example, this runs the shared diamond tests on one version.

```bash
STARFORGE_TESTS=diamond_ ./gradlew :1.21.1-neoforge:runGameTestServer
```

For NeoVeinminer coverage, install the matching NeoVeinminer jar in the project's `run-gametest/mods/` folder. Starforge registers the extra cases automatically. Set `STARFORGE_WITH_NVM=1` to fail the run if NeoVeinminer is missing.

### Advancement and player tag unlocks

Use a disposable GameTest directory without KubeJS or other grant listeners. Save any existing Starforge test config first. The [unlock fixture](src/gametest/fixtures/unlocks/starforge_enchanting-server.toml) uses custom prices and a deliberately missing advancement to check that Fortune stays locked.

```bash
mkdir -p versions/1.21.1-neoforge/run-gametest/config
cp src/gametest/fixtures/unlocks/starforge_enchanting-server.toml versions/1.21.1-neoforge/run-gametest/config/
STARFORGE_TEST_UNLOCKS=1 ./gradlew :1.21.1-neoforge:runGameTestServer
```

In PowerShell, copy the same file into the test project's `run-gametest/config/` folder, then run the following commands.

```powershell
$env:STARFORGE_TEST_UNLOCKS = '1'
try {
    .\gradlew.bat :1.21.1-neoforge:runGameTestServer
} finally {
    Remove-Item Env:STARFORGE_TEST_UNLOCKS
}
```

The three Starforge cases cover rule validation, either condition unlocking the table, and both conditions unlocking Efficiency. They also revoke progress while the menu is open and check the exact XP and diamond charges. NeoVeinminer adds a fourth case for Vein Mine. Restore the previous config or remove the test copy before running the default suite again.

For the optional script integration on 1.21.1 and 26.1.2, see the [KubeJS guide](docs/KUBEJS.md).

## Publishing

The [Build and release workflow](.github/workflows/release.yml) builds all five NeoForge JARs from one commit. Pull requests, pushes to `master` and manual **preview** runs build and test the mod without publishing. Download the `starforge-vX.Y.Z` artifact to inspect the files.

### Preview locally

Use a clean checkout with JDKs 21 and 25 and Python 3.11 or newer. On Windows, substitute `py -3` for `python3`.

```bash
python3 -B -m unittest discover -s .github/scripts
python3 .github/scripts/release.py plan
./gradlew --no-parallel --max-workers=2 chiseledBuild check runGameTestServer
python3 .github/scripts/release.py stage
```

The [release script](.github/scripts/release.py) checks the JARs and copies them into `build/release/`. The 26.1.2 JAR covers 26.1, 26.1.1 and 26.1.2. The 26.4.1 JAR covers 26.4 and 26.4.1. Builds using a beta NeoForge version publish as beta on the mod platforms.

### Configure destinations

In the Starforge GitHub repository, open **Settings → Secrets and variables → Actions**. Add each project ID under **Variables** and its upload token under **Secrets**. Use the project IDs for Starforge Enchanting.

| Destination | Repository variable | Repository secret |
|---|---|---|
| CurseForge | `CURSEFORGE_PROJECT_ID` | `CURSEFORGE_TOKEN` |
| Modrinth | `MODRINTH_PROJECT_ID` | `MODRINTH_TOKEN` |

Leaving a project ID unset skips that destination. GitHub Releases uses the workflow's built-in token. The repository can stay private while configured mod platforms receive public uploads.

The five `v1.0.0` JARs were submitted manually to CurseForge. The workflow skips CurseForge for that tag and blocks duplicate recovery uploads. Later versions use both configured platforms.

### Publish a version

1. Set `mod_version` in [gradle.properties](gradle.properties), review the release notes and verify the preview for the intended commit.
2. Create one annotated tag on that commit. Replace `vX.Y.Z` with the matching version and supply the approved Markdown file. Use `git tag -a vX.Y.Z --cleanup=verbatim -F notes.md` to preserve headings. Check the text with `git tag -l vX.Y.Z --format="%(contents)"`.
3. **Pushing that tag starts publication.** Push only the approved tag with `git push origin refs/tags/vX.Y.Z`. The workflow checks the tag and version, runs the headless tests and creates one GitHub release with five JARs. It then publishes each JAR once per configured platform.

### Recover a missing upload

Check the destination first. A failed run can still leave a published file. In **Actions → Build and release → Run workflow**, enter the existing tag and choose `curseforge` or `modrinth`. Select the missing JAR by its Minecraft suffix. Choose `all` only if all five are missing on that platform. Recovery reuses the GitHub release files and notes.

If no GitHub release exists, use `github` to create only that release or `release` to include all configured platforms. Both require an existing tag. The optional changelog field replaces the tag text for a new release. A lightweight tag requires explicit notes.

## Preview the documentation

The [guides](docs/START_HERE.md) use Jekyll and Just the Docs. With Ruby and Bundler available, run these commands from the repository root.

```bash
cd docs
bundle install
bundle exec jekyll serve
```

Open the local URL printed by Jekyll. Check search, code blocks, the narrow navigation menu and both themes. Use `bundle exec jekyll build --baseurl /StarforgeEnchanting` to check links under a project path.

Set each page's title, parent and navigation order in its front matter. Use relative Markdown links between pages so they work in the repository and the built site.

The site uses a copy of [the GUI texture](src/main/resources/assets/starforge_enchanting/textures/gui/enchanting_table.png) in [docs/assets/images](docs/assets/images). If you update the sheet, refresh `table-ui.png` and check the sprite positions in [starforge.css](docs/assets/starforge.css). The [Jersey 10](https://fontsource.org/fonts/jersey-10) display font ships with its [license](docs/assets/fonts/jersey-10-LICENSE.txt).
