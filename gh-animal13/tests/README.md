# AnimalBreeding nameplate integration test

Run from the repository root using Python 3 and a JDK with Java 21 support.

```powershell
python -B gh-animal13/tests/run.py gh-animal12/AnimalBreeding.jar --baseline
python -B gh-animal13/tests/run.py gh-animal13/AnimalBreeding.jar
```

Pass `--jdk PATH` or set `JAVA_HOME` to select a JDK. The remaining API signatures come from `PluginAPI.jar` or the file passed with `--api PATH`.

The runner invokes the supplied plugin's actual `syncAllNameplates` and gh13 `onConnect` bytecode. It puts synthetic API types first on the test classpath, creates 6,259 NPCs with 167 owned and 47 custom names, and counts world scans, attribute value reads and presence checks. Eight immediate polls model the first sync and seven subsequent callbacks before the next six-second deadline. The test forces expiry by setting the helper's last-scan timestamp.

The synthetic harness checks join, leave, fast reconnect, cleanup, loss of ownership, death, missing NPCs, renaming, native name import and preservation of protected mount names. It does not measure native memory, game scheduling or client rendering. Keep every file here outside production JARs and plugin folders.
