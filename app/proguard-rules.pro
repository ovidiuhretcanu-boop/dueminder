# kotlinx.serialization keeps its generated serializers via its own consumer rules.
# Keep the sync snapshot models stable for JSON field names.
-keep class app.householdperiodic.sync.Snapshot** { *; }
