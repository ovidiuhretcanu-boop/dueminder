package app.householdperiodic.domain

import kotlinx.serialization.Serializable

@Serializable
enum class AssetType { CAR, HOUSE, APARTMENT, OTHER }

@Serializable
enum class Category { INSURANCE, INSPECTION, SERVICE, TYRES, TAX, MAINTENANCE, OTHER }

@Serializable
enum class IntervalUnit { DAYS, WEEKS, MONTHS, YEARS }

/**
 * How the next due date is computed when an item is marked done.
 * FIXED_SCHEDULE keeps anniversaries (insurance renews on the same date every year, even if paid late).
 * FROM_COMPLETION restarts the clock on the day the work was done (service, filter changes).
 */
@Serializable
enum class Anchor { FIXED_SCHEDULE, FROM_COMPLETION }

/** Ordered from least to most urgent. */
enum class DueStatus { OK, UPCOMING, DUE, OVERDUE }
