# Smart Profile – Auto Mode

Android Studio starter project written in Kotlin.

## Included in this starter build
- Home, Work, Sleep and Silent profile cards.
- Daily time picker and exact alarm scheduling.
- Re-schedules enabled profiles after device reboot.
- Requests Android Do Not Disturb access before attempting silent mode.
- Stores profile settings locally using SharedPreferences.

## Important limitations
This is a starter source project, not a tested APK. Build and test it on a physical device.
Android versions and manufacturers restrict background execution and audio policy changes.
Exact alarms may require the user to grant "Alarms & reminders" access.
Silent mode may require Do Not Disturb access.
Location geofencing and battery-trigger execution are shown as planned setup points but are
not implemented in this starter build. The battery threshold can be saved in the UI only.
The daily alarm currently fires once; for reliable recurring automation, a production build
should reschedule the next day's alarm after each profile activation and add battery/geofence
receivers with manufacturer-specific testing.

## Build
1. Open this folder in Android Studio (recent stable version).
2. Allow Gradle sync to finish.
3. Connect an Android device or start an emulator.
4. Choose Build > Build Bundle(s) / APK(s) > Build APK(s).
5. Test permissions and behavior on Samsung, Xiaomi, OPPO and stock Android separately.
