# Animal Breeding and Husbandry Expansion
Community edition for Rising World Unity 0.9.4.5, maintained by CptCappi at Gamer’s Haven.

**Original plugin by MrBlueishmonkey**, credited as Tim Miller in the plugin metadata. Published with the [author’s permission to modify and redistribute](https://forum.rising-world.net/thread/15527-animal-breeding-and-husbandry-expansion/?postID=116894#post116894). This is an independent community build. Original assets and code retain their attribution.

## gh12 horse controls and mount names

Press N while mounted or looking at an eligible owned horse or stallion to open the breeding menu. Use the normal interaction key to ride. This update preserves OZ-managed mount names. Please test both horses and stallions and report any name changes after reconnecting.

Back up the world and AnimalBreeding folder together. Stop the server, replace the single AnimalBreeding JAR and restart. Keep existing data. Thanks to MrBlueishmonkey for the original plugin.

## Install or update

**Install gh12 with a full server restart.** Stop the server, replace the JAR, then start the server.

1. Stop the server. Back up your world and the entire AnimalBreeding folder together.
2. Download the [community ZIP](https://github.com/CptCappi/Rising-World-Animal-Breeding/releases/download/v0.7.46-gh12/AnimalBreeding-0.7.46-gh12.zip). Extract AnimalBreeding/AnimalBreeding.jar under Plugins. Replace the previous JAR, keeping all settings and data. Run only one copy.
3. Start on a test world first. Check the plugin log for AnimalBreeding and the HavenScan batching message during an animal update. Verify a birth, ownership and the next scan before upgrading production. Restore both backups together if rolling back.

[Related crafting and HavenWatch updates](https://github.com/CptCappi/Gamers-Haven-Rising-World-Plugins/releases/tag/rw-0.9.4.5-r9)

## gh10 chicken carrying

Owned chickens can be carried by their owner, or by a claim friend inside the matching owner's claim. Unowned chickens retain normal handling. Includes the gh9 livestock damage fix. Stop the server, back up the world and plugin data, replace the JAR and restart. Local permission checks passed. Retest with an owner, friend and guest in game.

## gh9 livestock damage

Fixes an issue where a tamed animal could ignore its owner's melee attacks. Animal Breeding now matches the hit to the following damage event and checks the attacker's existing permissions. No claim settings need to change.

Tested in game with an owned cow on Gamer's Haven. Ranged attacks retain their previous behavior.

## gh8 crop cutting

Hold one whole lettuce or pumpkin and crouch + right-click to open the cutting menu. One lettuce yields four leaves. One pumpkin yields six slices. Both conversions were verified in game on Gamer's Haven.

## gh7 horse controls

Use **F** for normal horse mounting with the default Interaction binding. Press **N** to open Animal Breeding while riding or looking at a nearby horse. Existing ownership and shared access rules apply.

## gh6 dairy storage

Equip a single wooden bucket containing milk and left-click a dry tub (10 buckets), open wooden barrel (20), trough (10) or cauldron (5). Interact empty-handed for the level or right-click with an empty wooden bucket to withdraw up to one bucket. The interaction key also works. Excess stays in your bucket. Native water stays separate. A nearby white surface approximates the fill level. Model fit, actual input handling, rain and multiplayer permissions need in-game verification.

Back up the world and the plugin's Dairy directory together. Each world has its own directory. Records contain object identity, creation time, chunk coordinates, type and quarter-buckets. A pending file locks an interrupted transfer. Compare its before and after rows with the saved bucket and vessel before manual reconciliation. Do not blindly delete pending files. Empty milk vessels before rolling back to older versions. Live player inventory saves and plugin files are separate, so a world rollback or crash can require reconciliation.

## gh6 herd care and breeding

Build with the command below and run `python test_herd.py /path/to/jdk-27 /path/to/PluginAPI.jar`. Also run `python test_gh9.py /path/to/jdk-27`. The output is `AnimalBreeding-gh10.jar`. Keep only one AnimalBreeding JAR installed. Check for the gh6 herd care log line.

* The 40 m mate search is centered on the selected animal and covers the width of a 32 × 32 pen. Opposite corners can be out of range. Nearby compatible animals you can manage may appear across claim boundaries. The six-second mating delay is unchanged.
* Right-click with food to contribute up to the remaining five portions per parent. Partial feeds carry over. Cattle take wheat, grass and lettuce leaves. Whole lettuce heads are excluded from plugin breeding feeds. Use Breed with a qualifying mate within 40 m. A single bulk feed can skip HavenRPG’s three-feed Breeder bonus.
* Crouch and right-click with a whole lettuce head or pumpkin equipped. Choose the cutting action for four leaves or six slices. Leave one backpack slot empty. The menu expires after 30 seconds.
* Shorn rams and sheep use readable default labels and participate in sheep breeding. Custom names take precedence.
* Aim at an owned animal within 5 m and use `/herd`. Natural cow pregnancies notify online owners on detection and may notify again after reload. Natural breeding remains enabled.
* Aim at your cow with one empty wooden bucket and use `/milk`. The latest completed plugin pregnancy grants one quarter-bucket. Older gh1 births are inferred from the retained attempt timestamp with pregnancy flags cleared. Uncollected portions do not accumulate. Normal milking and HavenRPG Dairy remain independent.
* Before rollout, verify actual net stack consumption alongside native feeding, menu selection, natural pregnancy alerts, owner checks, bucket contents and claim persistence after a plugin reload. Local doubles do not simulate the game engine.

## What changed in gh1
* Select the matching Vector3f spawn method on 0.9.4.5. If spawning returns null, accept a unique nearby newborn of the expected species. Pause ambiguous retries to reduce duplicate births. Inspect the world and log before retrying an uncertain birth.
* Spread animal checks across batches to reduce long pauses on populated worlds.
* Retain the texture disposal compatibility fix in the baseline. The internal version stays 0.7.46 for integrations. Use the release checksum to identify this build.

On an isolated server, a foal and a lamb spawned once each across two birth scans. A separate test covered 5,282 NPCs in 112 batches with none missing. In-game newborn ownership still needs confirmation.

## Development
The base build below produces gh10. For gh12, place the released gh10 JAR as AnimalBreeding-gh10.jar and PluginAPI.jar in the repository root. With JAVA_HOME pointing to JDK 27 on Windows, run python gh-animal11/build.py then python gh-animal12/build.py. The final JAR is in gh-animal12.

The included upstream/AnimalBreeding.before.jar is the **previously patched binary baseline** with the texture fix applied. The original project source is unavailable here. src/FixTextureDispose.java documents that prior transformation. Do not apply it twice.

Run `python build.py /path/to/jdk-27 /path/to/PluginAPI.jar` with Python 3 and the Rising World 0.9.4.5 API. BirthFix checks the baseline hash. Patch applies the scan, herd care and dairy changes. Helpers target Java 21. Compare extracted entries when rebuilding since archive timestamps vary.

[Report issues](https://github.com/CptCappi/Rising-World-Animal-Breeding/issues) with game build, plugin release, reproduction steps and a short redacted log. Leave out player identifiers, server addresses and credentials.
