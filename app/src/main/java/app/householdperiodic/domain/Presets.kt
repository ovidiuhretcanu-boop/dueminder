package app.householdperiodic.domain

data class Preset(
    val title: String,
    val category: Category,
    val interval: Interval,
    val anchor: Anchor,
    val intervalKm: Int? = null,
    val leadDays: Int = 14,
)

/** Suggested items offered when an asset is created. Users can edit or skip any of them. */
object Presets {
    fun forType(type: AssetType): List<Preset> = when (type) {
        AssetType.CAR -> listOf(
            Preset("Mandatory insurance (RCA)", Category.INSURANCE, Interval(1, IntervalUnit.YEARS), Anchor.FIXED_SCHEDULE, leadDays = 21),
            Preset("Comprehensive insurance (CASCO)", Category.INSURANCE, Interval(1, IntervalUnit.YEARS), Anchor.FIXED_SCHEDULE, leadDays = 21),
            Preset("Technical inspection (ITP)", Category.INSPECTION, Interval(2, IntervalUnit.YEARS), Anchor.FIXED_SCHEDULE, leadDays = 30),
            Preset("Road vignette (rovinietă)", Category.TAX, Interval(1, IntervalUnit.YEARS), Anchor.FIXED_SCHEDULE, leadDays = 7),
            Preset("Service: oil and filters", Category.SERVICE, Interval(1, IntervalUnit.YEARS), Anchor.FROM_COMPLETION, intervalKm = 15_000),
            Preset("Seasonal tyre change", Category.TYRES, Interval(6, IntervalUnit.MONTHS), Anchor.FIXED_SCHEDULE, leadDays = 14),
            Preset("First-aid kit expiry", Category.OTHER, Interval(3, IntervalUnit.YEARS), Anchor.FROM_COMPLETION),
        )
        AssetType.HOUSE, AssetType.APARTMENT -> listOfNotNull(
            Preset("Home insurance (PAD)", Category.INSURANCE, Interval(1, IntervalUnit.YEARS), Anchor.FIXED_SCHEDULE, leadDays = 21),
            Preset("Optional home insurance", Category.INSURANCE, Interval(1, IntervalUnit.YEARS), Anchor.FIXED_SCHEDULE, leadDays = 21),
            Preset("Gas boiler check (revizie centrală)", Category.INSPECTION, Interval(2, IntervalUnit.YEARS), Anchor.FROM_COMPLETION, leadDays = 30),
            Preset("Gas installation check (verificare gaz)", Category.INSPECTION, Interval(2, IntervalUnit.YEARS), Anchor.FROM_COMPLETION, leadDays = 30),
            Preset("Gas installation inspection (revizie gaz)", Category.INSPECTION, Interval(10, IntervalUnit.YEARS), Anchor.FROM_COMPLETION, leadDays = 60),
            Preset("Property tax", Category.TAX, Interval(1, IntervalUnit.YEARS), Anchor.FIXED_SCHEDULE, leadDays = 21),
            if (type == AssetType.HOUSE) Preset("Chimney sweep", Category.MAINTENANCE, Interval(1, IntervalUnit.YEARS), Anchor.FROM_COMPLETION) else null,
            Preset("AC cleaning", Category.MAINTENANCE, Interval(1, IntervalUnit.YEARS), Anchor.FROM_COMPLETION),
            Preset("Smoke detector batteries", Category.MAINTENANCE, Interval(1, IntervalUnit.YEARS), Anchor.FROM_COMPLETION),
        )
        AssetType.OTHER -> emptyList()
    }
}
