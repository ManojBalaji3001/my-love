# R8 rules for the release build.
# The libraries the app uses (Compose, Room, Hilt, Firebase, Play services, ads) ship their own
# rules, so only app-specific rules belong here.

# Keep line numbers so release crash reports can be read.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
