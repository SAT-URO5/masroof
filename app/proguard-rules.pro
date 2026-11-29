# قواعد R8 — بتتطبق بس لو فعّلت isMinifyEnabled = true في app/build.gradle.kts
# مكتبات Room و WorkManager و DataStore و Compose بتيجي بقواعدها الخاصة.
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class com.masroof.app.reminder.ReminderWorker { *; }
-dontwarn org.jetbrains.annotations.**
