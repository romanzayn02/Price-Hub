# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Room entities & models
-keep class com.rzlabs.pricehub.model.** { *; }
-keep class com.rzlabs.pricehub.network.GoogleDocFileSummary { *; }
-keep class com.rzlabs.pricehub.ui.CatalogViewModel { <init>(android.app.Application); }
