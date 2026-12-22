# Keep Telecom services and receivers
-keep class com.metrophone.dialer.service.MetroInCallService { *; }
-keep class com.metrophone.dialer.service.CallActionReceiver { *; }
-keep class com.metrophone.dialer.MainActivity { *; }
-keep class com.metrophone.dialer.InCallActivity { *; }
-keep class com.metrophone.dialer.MetroPhoneApp { *; }

# Keep Coil reflection-free internals quiet if warnings occur
-dontwarn okhttp3.**
-dontwarn okio.**
