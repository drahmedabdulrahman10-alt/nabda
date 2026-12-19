# نَبضة (Nabda)

تطبيق أندرويد عربي خفيف وسريع لتنظيم اليوم، يعمل بالكامل على الجهاز بدون حساب وبدون إنترنت، ومبني بـ Kotlin وJetpack Compose وMaterial 3 وSQLite.

## المميزات

- **يعمل بدون حساب وبدون إنترنت:** جميع البيانات محفوظة محليًا على جهازك فقط.
- **خفيف وسريع:** حجم نسخة الإصدار حوالي 1.5 ميجابايت مع ملف تسخين (`Baseline Profile`) لتشغيل أسرع.
- **شاشة اليوم والإضافة الذكية السريعة:**
  - واجهة عربية كاملة من اليمين لليسار (`RTL`).
  - تحليل ذكي بالعامية المصرية بدون إنترنت لإضافة المهام (مثال: `بكرة 5م اتصل بأحمد !` يضبط التاريخ، التذكير، والأولوية تلقائيًا).
  - إعادة الترتيب بالسحب والإفلات، السحب للإجراءات مع زر «تراجع»، وترحيل تلقائي اختياري للمهام غير المنجزة بعد منتصف الليل.
  - اختصارات لأيقونة التطبيق («مهمة جديدة»، «ابدأ تركيز»، «مهام بكرة») وميزة «مشاركة إلى نَبضة» من أي تطبيق آخر.
- **التقويم والأهداف:** عرض أسبوعي وشهري موحّد، أهداف مجمّعة حسب الفترة الزمنية مع إرسال خطوات الهدف مباشرة إلى أيام محددة، وتأملات أسبوعية.
- **العادات اليومية والسلاسل:** مهام يومية متكررة في أيام أسبوع محددة، عدّاد استمرارية (`🔥`)، وتنبيهات عند الانقطاع بعد عدد أيام تختاره.
- **العبادة، مواقيت الصلاة والأذكار:**
  - مواقيت الصلاة حسب موقعك مع إشعار ثابت بعدّاد للصلاة القادمة وويدجت «الصلاة الجاية».
  - وضع اختياري لتجميع مهام اليوم حول نوافذ الصلاة («يومك حوالين الصلاة») وتذكيرات مرتبطة بالصلاة («بعد الفجر» … «بعد العشاء»).
  - أذكار الصباح والمساء (من حصن المسلم) مع مسبحة رقمية مدمجة.
  - تذكير بالصلاة على النبي ﷺ مع خيار التشغيل بصوت المنبّه حتى في الوضع الصامت.
- **صلة الرحم وحِكمة اليوم:** تذكير يومي للتواصل مع أحد الأقارب أو الأصدقاء، جهات اتصال مثبّتة مع اتصال سريع ورسالة واتساب قابلة للتخصيص، وحكمة/آية متجددة يوميًا.
- **مؤقت التركيز (بومودورو):** جلسات تركيز مرتبطة بالمهام، إشعار ثابت بالعدّاد، واستعادة الجلسة بعد إعادة تشغيل الجهاز.
- **الودجات، الثيمات، الأصوات والنسخ الاحتياطي:**
  - ويدجت «مهام اليوم» مع إمكانية الإنجاز والإضافة السريعة، وويدجت «الصلاة الجاية».
  - 6 ثيمات فاتحة وداكنة مع دعم ألوان الخلفية (`Material You`) على Android 12+.
  - تخصيص نغمة الإشعارات لكل فئة مع خيار الرنين بصوت المنبّه.
  - نسخ احتياطي واستعادة محلية بصيغة JSON.

## المساعد الذكي (اختياري)

يتضمن التطبيق ميزات ذكاء اصطناعي اختيارية: تقسيم المهام المملاة بالصوت أو النص، «مساعد الأسبوع» لاقتراح مهام الأسبوع القادم، تقسيم الأهداف إلى خطوات مؤرخة، واستيراد جداول مهام بصيغة JSON. تحتاج هذه الميزات فقط إلى مفتاح `Gemini` أو `OpenRouter` خاص بك تضيفه من الإعدادات، ويُحفظ مشفّرًا على جهازك عبر `Android Keystore`. بقية التطبيق يعمل بدون إنترنت بالكامل.

## التشغيل والاختبار

المتطلبات: [Android Studio](https://developer.android.com/studio) (أو JDK 17+ مع Android SDK 36).

```bash
./gradlew assembleDebug
```

الملف الناتج: `app/build/outputs/apk/debug/app-debug.apk`.

لبناء نسخة إصدار مصغّرة:

```bash
./gradlew assembleRelease
```

بدون إعداد مفتاح توقيع، تُوقَّع نسخة الإصدار بمفتاح `debug` المحلي، وهذا يصلح للتثبيت على جهازك فقط. للنشر عرّف المتغيرات `KEYSTORE_PATH` و`STORE_PASSWORD` و`KEY_ALIAS` و`KEY_PASSWORD`.

لتشغيل اختبارات الوحدات:

```bash
./gradlew testDebugUnitTest
```

## المؤلف

**أحمد عبد الرحمن (Ahmed Abdelrahman)** — [GitHub](https://github.com/drahmedabdulrahman10-alt)

---

# Nabda (نَبضة) — English

A lightweight, offline-first Arabic-RTL Android daily planner built with **Kotlin**, **Jetpack Compose**, **Material 3**, and local **SQLite**. No account required; all your data stays on your device.

## Features

- **Offline-first & lightweight:** No sign-in, no cloud tracking, ~1.5 MB minified release APK, and a bundled `Baseline Profile` for faster startup.
- **Today & Smart Quick-Add:**
  - Full Arabic right-to-left (`RTL`) interface.
  - Offline Egyptian Arabic smart parser (e.g., `بكرة 5م اتصل بأحمد !` extracts date, reminder time, and priority automatically).
  - Drag-to-reorder, swipe actions with undo, and optional midnight auto-carry for unfinished tasks.
  - App launcher shortcuts (New Task, Start Focus, Tomorrow's Tasks) and "Share to Nabda" from any app.
- **Calendar & Goals:** Unified week/month calendar view, period-grouped goals whose milestones can be sent directly to specific days, and weekly reflections.
- **Daily Habits & Streaks:** Recurring tasks on chosen weekdays, streak badges (`🔥`), and configurable missed-days reminders.
- **Worship, Prayer Times & Azkar:**
  - Location-based prayer times with a persistent next-prayer countdown notification and a "Next Prayer" home-screen widget.
  - Optional grouping of today's tasks around prayer windows and after-prayer reminders (`after Fajr` … `after Isha`).
  - Morning & evening Azkar (from Hisn al-Muslim) with a built-in digital tasbih.
  - Salawat reminders with optional alarm-volume playback even in silent mode.
- **Family Ties (Silat al-Rahim) & Daily Quotes:** Daily relative reminder with pinned contacts, quick calling, a customizable WhatsApp message, and daily wisdom/verses.
- **Focus Timer (Pomodoro):** Built-in focus sessions linked to tasks, persistent countdown notification, and automatic recovery after device reboot.
- **Widgets, Themes, Sounds & Backup:**
  - Today's tasks widget (with quick-complete and quick-add) plus a Next Prayer widget.
  - 6 light/dark color themes plus Material You dynamic colors (Android 12+).
  - Per-category customizable notification sounds with alarm-volume option.
  - Local JSON backup and restore.

## Optional AI Assistant

Optional AI features include voice/text multi-task splitting, "Week Assistant" (suggesting next week's tasks), breaking goals down into dated steps, and bulk JSON schedule import. These require your own `Gemini` or `OpenRouter` API key, entered in Settings and stored encrypted on-device via `Android Keystore`. Everything else works 100% offline.

## Build & Test

Requirements: [Android Studio](https://developer.android.com/studio) (or JDK 17+ with Android SDK 36).

```bash
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

To build a minified release APK:

```bash
./gradlew assembleRelease
```

Without a release keystore configured, the release build is signed with the local debug key (suitable for personal installation only). For publishing, set `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`.

To run unit tests:

```bash
./gradlew testDebugUnitTest
```

## Author

**Ahmed Abdelrahman (أحمد عبد الرحمن)** — [GitHub](https://github.com/drahmedabdulrahman10-alt)
