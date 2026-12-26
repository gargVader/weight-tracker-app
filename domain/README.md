# Domain contracts

`SaveMeasurement` persists a reading and pending export before invoking the
shared `WeightExportCoordinator`. Reuse one coordinator instance for foreground
exports and retries so its mutex serializes both paths. Health permission
requests belong to platform UI; the store checks permission but never launches
it. Implementations must export only the finalized weight, timestamp, and zone
offset, using the measurement ID as the stable external record ID.

An unavailable provider, missing permission, or failed write leaves the local
reading intact and its outbox row eligible for a later explicit retry.
Cancellation and unexpected exceptions propagate. Platform stores translate
expected provider/permission failures into `WeightWriteResult`; exceptions
from availability or permission checks can be reported with
`HealthStoreAccessException`. Exceptions from local storage are not hidden.

`Profile.ageAt` treats a known birth month as beginning on its first day; if
the month is unknown it uses the year difference. Profile-dependent
recalculations use `saveWithRecalculatedMeasurements` to update the profile and
derived columns in one transaction. Coordinate concurrent reading creation
with recalculation so the supplied list includes all relevant readings.

Call `Profile.validationErrors(asOf)` before saving a profile; it uses the
supplied local date to validate age. `Measurement.validationErrors()` checks
the weight, and `SaveMeasurement` rejects invalid readings before persisting.
