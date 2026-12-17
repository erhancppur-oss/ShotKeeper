# Room and WorkManager ship their own consumer rules.
# WorkManager keeps its internal Room database (see the Bubblant R8 crash).
-keep class androidx.work.impl.** { *; }
