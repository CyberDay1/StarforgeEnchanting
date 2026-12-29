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

For NeoEnchants coverage, install the matching NeoEnchants jar in the project's `run-gametest/mods/` folder. Starforge runs the search and purchase tests automatically. With the default NeoEnchants settings, they cover all 20 enchantments on 1.21.1 and all 24 on 26.x. Set `STARFORGE_WITH_NEOENCHANTS=1` to fail the run if NeoEnchants is missing.

For a separate NeoVeinminer 1.0.0 run, install the matching NeoVeinminer jar in an otherwise empty test mods folder and set `STARFORGE_WITH_NVM=1`. Use `STARFORGE_TESTS=overenchanting_` to focus on the vanilla limits, modded fallback, exact ID overrides, price checks and server rejection of purchases beyond the cap.

To test both mods together, install both matching jars, set both `STARFORGE_WITH_NVM=1` and `STARFORGE_WITH_NEOENCHANTS=1`, and leave `STARFORGE_TESTS` unset. The suite checks that namespace searches distinguish identically named enchantments and buys every offered enchantment from each mod.

The `autosave` tests serialize a player with Starforge open and load the save into a fresh test login. They check the upgraded item, cursor, shared payment, XP, a second login, a normal close and overflow with a full inventory. The `offhand_payment` test also places a diamond in an armor slot to verify that both the quote and the payment skip it.

The `vanishing` test compares cursed items in the input and on the cursor with a cursed inventory item after death and respawn. It checks both values of `keepInventory` and verifies that the table retains its shared diamonds. The `close` and `disconnect` tests verify that cursed items return normally while the player is alive.

### Client purchase checks

Use matching client and server builds. Starforge 1.0.3 uses protocol 7. The server sends any stricter Apothic limits with the open-menu data and synchronizes offer availability through a menu data slot. For automated screen input, use `InputConstants.MOUSE_BUTTON_LEFT` and `InputConstants.MOUSE_BUTTON_RIGHT` from the target client. The numeric values changed in 26.3.

1. Insert a book, drag the scrollbar and search for `@neoenchants`. Check that clicking in the query preserves it and right-clicking clears it.
2. With default prices, select Vein Mine V. Confirm the preview shows 800 XP and five diamonds.
3. Withdraw shared diamonds between drawing the price and handling the click. Verify the server rejects the old split without charging, even when the player can cover the difference. Only the buyer's price panel should show **Your cost changed** and **Nothing was spent.** Check that chat stays clear.
4. Repeat the withdrawal and let the menu redraw before pressing anything. Verify **Review cost** shows the new split. The first press must spend nothing. **Enchant** should reappear before a second press can buy. Repeat with a deposit to verify a cheaper split needs no extra confirmation.
5. Repeat with Ctrl+F, Down and the level keys. Check that narration includes the selected level and payment split. Ctrl+Enter should only buy a displayed, affordable upgrade outside the search field.
6. With extra levels enabled, select Vein Mine VII on a book. Check that the anvil warning and the shared payment split both fit. Hover the result to verify its full ID.
7. With three extra levels enabled, verify Lure stops at V and Silk Touch at I. Set `enchantmentLimits = ["minecraft:lure=6"]` and reopen the table after reloading. With enough funds, switch from Lure V to VI. Verify **Fish may never bite** appears at VI and that the tooltip recommends V or lower.
8. Try a translated lock or conflict message longer than five lines. Check that the preview stops above **Enchant**, the tooltip includes the last words and the narrator reads the entire message.
9. Use a resource pack that makes `starforge_enchanting.empty_list` wrap to six lines. With no item inserted, check that the hint stays above the inventory and hovering shows the full text.
10. Offer two enchantments whose 256-character IDs differ only in their final character. Enter the shared prefix, then the last character. Check that the list narrows from both enchantments to the correct one. An ID longer than 256 characters should never appear.
11. Put 10 diamonds in the hotbar, with none in the shared slot. Buy Efficiency I and close the screen in the same tick. Both the server and hotbar should show nine diamonds.
12. On 26.4.1, select an offer and press Tab twice, then Down. Verify E types into search and Ctrl+Enter cannot buy the old selection while search is focused.
13. With a book in the menu, reload a replacement `starforge_enchanting:offered` tag containing a missing required ID. Verify the menu shows **No offers** and a stale purchase leaves the book, diamonds and XP intact. Repair the tag with just Efficiency and reload. Only Efficiency should appear.

### Optional integration tests

Use disposable worlds for each profile. The integration jars belong in `run-gametest/mods/` for that version. Keep the Java and KubeJS unlock fixtures separate from claim and ceiling tests.

| Test | Setup | Expected outcome |
|---|---|---|
| `STARFORGE_TESTS=claim_access` | Install Open Parties and Claims with default settings. The test temporarily claims and releases its chunk. | The owner can buy. Transferring the claim denies the pending purchase and withdrawal, returns private items and closes the menu. Restoring access allows another purchase. |
| `STARFORGE_TESTS=apothic_levels` | Install Apothic Enchanting and dependencies on 1.21.1 or 26.1.2. Copy the [ceiling fixture](src/gametest/fixtures/apothic/starforge_enchanting-server.toml) into `config/`. Gradle includes the [test data map](src/gametest/fixtures/apothic/26.1.2/data/apothic_enchanting/data_maps/enchantment/enchantment_info.json) only for this profile on 26.1.2. | Both sides choose the lower limit. Silk Touch II and over-limit upgrades are refused. On 26.1.2, Efficiency stops at VI despite an advertised IX and Fortune is disabled. Extra levels above the normal maximum still cost double. |
| `STARFORGE_TESTS=kubejs_mastery` | Use `STARFORGE_TEST_KUBEJS=1` and the normal script profile below with the [mastery script](docs/kubejs/examples/starforge_mastery.js) alongside the tag listener. | The extra-level grant requires both conditions and disappears if either is revoked. |

Open Parties and Claims 0.34.2 on 26.4.1 needs NeoForge 26.4.1.7-beta or later. Test it on that loader in a separate workspace. On 1.21.1 the standalone GameTest server has no profile cache, which Open Parties and Claims 0.34.1 reads during startup. Use an integrated server to test the owner, claim transfer, automatic close and restoration there.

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

The four Starforge cases cover rule validation, either condition unlocking the table, both conditions unlocking Efficiency and a book conversion that activates a second enchantment. They revoke progress while the menu is open and check the exact XP and diamond charges. NeoEnchants or NeoVeinminer adds a fifth case for Vein Mine. Restore the previous config or remove the test copy before running the default suite again.

The validation case loads malformed TOML values and sections in memory. Expect 75 `Starforge purchases disabled` diagnostics during this test. The test restores the original configuration and checks that a repaired policy allows purchases again.

On 1.21.1 and 26.1.2 the script profile uses [KubeJS](docs/KUBEJS.md) and the [tag listener](docs/kubejs/server_scripts/starforge_access.js). Put the script in `kubejs/server_scripts/`, set `STARFORGE_TEST_KUBEJS=1` and use this test config. Choose the matching Vein Mine ID if you switch companion mods.

```toml
[pricing]
xpPerLevel = 37
diamondsPerLevel = 3
[overenchanting]
extraLevels = 2
extraLevelMultiplier = 1.5
[access]
requireEnchantingAccess = true
requireOverenchantingAccess = true
lockedEnchantments = ["minecraft:efficiency", "neoenchants:vein_mine"]
```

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

The five `v1.0.0` JARs were submitted manually to CurseForge and Modrinth. The workflow skips both platforms for that tag and blocks duplicate recovery uploads. Later versions use both configured platforms.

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
