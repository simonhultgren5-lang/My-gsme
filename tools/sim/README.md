# Arena simulator

Plays the real arena rules without Android, with a bot that only attacks and one that dodges and dashes.

1. Compile the rules in `app/src/main/java/com/example` that need no Android, plus `ArenaSim.kt`, with `kotlinc`.
   `InventoryRepository` needs `org.json` and a stand-in for `android.content.Context`.
2. Run `java -cp <output>:<org.json>:<kotlin-stdlib.jar> ArenaSimKt <mode>`. The modes are listed at the top of `ArenaSim.kt`.

`SIM_FPS=60` runs 60 steps a second instead of 30. The rules use unseeded random numbers, so results move a few percent.
