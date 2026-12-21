# Animal Breeding and Husbandry Expansion
Community edition for Rising World Unity 0.9.4.5, maintained by CptCappi at Gamer’s Haven.

**Original plugin by MrBlueishmonkey**, credited as Tim Miller in the plugin metadata. Published with the [author’s permission to modify and redistribute](https://forum.rising-world.net/thread/15527-animal-breeding-and-husbandry-expansion/?postID=116894#post116894). This is an independent community build. Original assets and code retain their attribution.

## Install or update
1. Stop the server. Back up your world and the entire AnimalBreeding folder together.
2. Download the [community ZIP](https://github.com/CptCappi/Rising-World-Animal-Breeding/releases/download/v0.7.46-gh1/AnimalBreeding-0.7.46-gh1.zip). Extract AnimalBreeding/AnimalBreeding.jar under Plugins. Replace the previous JAR, keeping all settings and data. Run only one copy.
3. Start on a test world first. Check the plugin log for AnimalBreeding and the HavenScan batching message during an animal update. Verify a birth, ownership and the next scan before upgrading production. Restore both backups together if rolling back.

## What changed in gh1
* Select the matching Vector3f spawn method on 0.9.4.5. If spawning returns null, accept a unique nearby newborn of the expected species. Pause ambiguous retries to reduce duplicate births. Inspect the world and log before retrying an uncertain birth.
* Spread animal checks across batches to reduce long pauses on populated worlds.
* Retain the texture disposal compatibility fix in the baseline. The internal version stays 0.7.46 for integrations. Use the release checksum to identify this build.

On an isolated server, a foal and a lamb spawned once each across two birth scans. A separate test covered 5,282 NPCs in 112 batches with none missing. In-game newborn ownership still needs confirmation.

## Development
The included upstream/AnimalBreeding.before.jar is the **previously patched binary baseline** with the texture fix applied. The original project source is unavailable here. src/FixTextureDispose.java documents that prior transformation. Do not apply it twice.

Run `python build.py /path/to/jdk-27 /path/to/PluginAPI.jar` with Python 3 and the Rising World 0.9.4.5 API. BirthFix checks the baseline hash. Patch applies the scan changes. Helpers target Java 21. Compare extracted entries when rebuilding since archive timestamps vary.

[Report issues](https://github.com/CptCappi/Rising-World-Animal-Breeding/issues) with game build, plugin release, reproduction steps and a short redacted log. Leave out player identifiers, server addresses and credentials.
