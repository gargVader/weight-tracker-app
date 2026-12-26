# Room data

`RoomProfileRepository` and `RoomMeasurementRepository` share an `AppDatabase`.
Construct it with `createDatabase(context)` on Android or `createDatabase()` on
iOS. Version 1 stores the single profile, raw and derived measurements, and a
weight export outbox. Saving a reading and pending export is atomic; profile
recalculation changes only derived columns and preserves raw and export data.

Room KSP exports schemas per target to `schemas@jvm`, `schemas@android`,
`schemas@iosArm64`, and `schemas@iosSimulatorArm64` when those targets compile.
Future schema changes require explicit migrations; there is no destructive
fallback.

Run the Room JVM tests from the project root:

```sh
./kotlin test -p jvm -m data
```
