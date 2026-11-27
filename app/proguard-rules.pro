# IrpTransmogrifier uses ANTLR generated parsers and reflective XML handling.
-keep class org.harctoolbox.** { *; }
-keep class org.antlr.** { *; }
-keep class javax.xml.** { *; }
-dontwarn java.awt.**
-dontwarn javax.swing.**
-dontwarn org.antlr.v4.gui.**
-dontwarn javax.xml.**
-dontwarn java.beans.**
