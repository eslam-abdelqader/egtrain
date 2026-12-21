# EG.Train 1.9.14 — كود جديد من الأول · خريطة التحقق

المصدر الجديد: `app/src/eg/train/` — ٢٧ ملف · ٥٨٧٢ سطر · مكتوب من الأول.
البناء: `app/build.sh` (نفس الخطوات الـ١١ في HANDOVER، بدون Gradle).
الناتج: `out/EG.Train-1.9.14.apk` · 760,050 بايت · versionCode 99 · sha256 `484408c1b13976fa600061441f44d44a86c2a90e6ff3e88d9f8e68c1761e63e4`

## ١) السلوك المطلوب — كل بند ومكانه في الكود

| المطلوب (HANDOVER §٦) | المكان في الكود الجديد | إزاي اتأكدت |
|---|---|---|
| التحديث: `version.json` → تنزيل → sha256 → المستخدم يدوس على الملف في التنزيلات | `UpdateCheck.java` (قراءة ومقارنة رقمية على versionCode) · `ApkInstall.java` (تنزيل بـ`DownloadManager` في `DIRECTORY_DOWNLOADS` + تحقق sha256 على الملف النهائي + حذفه لو مش مطابق) · `HttpFetch.java` (stream + sha + إعادة تسمية ذرّية) · `MainActivity.showUpdateReady` (بانر + زر يفتح التنزيلات) | البوابة بترفض أي أبك فيه `REQUEST_INSTALL_PACKAGES` أو `ACTION_INSTALL_PACKAGE` أو `canRequestPackageInstalls` أو `MANAGE_UNKNOWN_APP_SOURCES`، وبتشترط وجود `Landroid/app/DownloadManager;` في الـdex. فحص `strings`: الخمسة كلهم = ٠. |
| Firebase push (topic `broadcast`) | `Fcm.java` — تهيئة يدوية بـFirebaseOptions، اشتراك في `broadcast`، عرض الإشعار مع منع التكرار بـ`id` | المانيفست فيه `FirebaseMessagingService` (.Fcm) و`FirebaseInstanceIdReceiver` و`ComponentDiscoveryService` بنفس الـmeta-data. البوابة بتتحقق من كلاسات Firebase في الـdex. |
| GoatCounter: `open/<versionName>-a<sdk>` · `/install` · `/model/` · `/search/` · `/session/` · `/gov/` | `Stats.java` — `tag()` بيرجّع `versionName-a<sdk>`، وكل المسارات زي ما هي | المسارات مكتوبة حرفيًا في `Stats`، والـ`open` هو أول ضربة في `ping()`. صامت عند أي فشل (كل نداء داخل try/catch وبيرجع). |
| الويدجت: ٣ أحجام، كل واحد provider منفصل، لكل واحد محطاته | `WidgetSmall/Medium/Large` (extends `WidgetBase`) + `WidgetPaint` + `WidgetConfig` | المانيفست فيه الـ٣ receivers بالـmeta-data بتاعتهم و`WidgetConfig` كـconfigure. الـids (`w_row1..4`, `w_n1..4`, `w_t1..4`, `w_d1..4`) كلها مستخدمة من الـlayouts المرفقة. |
| رحلتي: GPS + تنبيه قبل المحطة وبها، والشاشة مقفولة | `TripTab.java` (الشاشة والاختيار) + `TripService.java` (foreground service بنوع location + WakeLock + تنبيهين) | الخدمة مسجّلة `foregroundServiceType="location"`، والصلاحيات الـ١١ فيها FOREGROUND_SERVICE_LOCATION وWAKE_LOCK وVIBRATE. |
| البحث المحلي من `lines.json` المدمج + تطبيع ة/ه · أ/ا · ي/ى + مفيش لينك للموقع الرسمي | `Fmt.norm()` · `Planner.direct/plan` · `SearchTab` | ٤٥ اختبار وحدة بيغطّوا التطبيع والتحقق من البيانات الحقيقية (1354 رحلة، ٤٥ فحص). صفر نص «الموقع الرسمي» أو `enr.gov.eg` في الـdex (فحص `strings`). |
| علامة «مش شغال يوم الجمعة» لكل قطار | `Fmt.daysNote()` + `Model.runsOn()` + عرض `✕` في `SearchTab.render` | اختبار: `nofri` بيمنع الجمعة وبيسيب باقي الأيام؛ ونص العلامة متطابق. |
| الوضع الفاتح (#1 calm green) + الغامق افتراضي + الاختيار محفوظ | `Theme.java` (جدولا DARK/LIGHT بنفس قيم 1.9.7) + `MainActivity.switchTheme` | القيم الـ27 محوّلة من نفس الأعداد الصحيحة اللي في 1.9.7 (مقارنة قيمة بقيمة). الاختيار في `egt_ui/light`. |
| RTL ثابت مهما كانت لغة الجهاز + مسافات زي 4.13 | `MainActivity.attachBaseContext` (ar + RTL + fontScale 1.0) و`Theme.column/row` بـRTL | كل الحاويات بتتبني بـ`LAYOUT_DIRECTION_RTL`، والـlocale مثبّت في الـActivity. |
| الخطوط: MiSans للنص، Outfit للاسم، مدمجة | `Theme.fonts()` + `assets/fonts/` | نفس ملفات الخطوط في الأبك (اتأكدت من `unzip -l`). |
| مفيش جمل مصدر/توضيح/تنبيه | كل النصوص في `MainActivity`/`SearchTab`/`TripTab` | فحص `strings` على الـdex: صفر تطابق لـ«المصدر:» أو «الموقع الرسمي». |
| مفيش صلاحية ترفع Play Protect + الصلاحيات الـ١٠ | `AndroidManifest.xml` | `aapt2 dump permissions` = ١٠ بالظبط = مجموعة ١.٩.٧ ناقص `REQUEST_INSTALL_PACKAGES`، والبوابة بتفشل لو رجع. |
| صفر إشارات Accessibility APIs | — (مفيش أي استخدام) | البوابة: `new 0` مقابل `reference 3` (الحد ٥). |

## ٢) البوابات — نتيجة آخر بناء

```
PASSED all 39 checks            (planner regression, unchanged fixture)
PASSED all 45 feed checks       (normalisation, parsing, feed validation, real data)
resources.arsc: stored uncompressed OK
classes: new 1973, reference 2369
accessibility refs: new 0, reference 3 (limit 5)
gate 5 OK: arsc stored, aligned, cert, permissions (10, no REQUEST_INSTALL_PACKAGES), sdk 21/34, dex surface, no installer
```

التوقيع: `CN=EG.Train` · SHA-256 `8a0da2ab…e0b7a1` · v1+v2+v3 · نفس مفتاح ١.٩.٧.

## ٣) المانيفست مقابل المرجعي

`aapt2 dump xmltree` للمرجعي: **١٤٤ سطر**. الفرق عن المرجعي في ١.٩.١٤ مقصود ومحدود:
`versionCode 92→99` · `versionName 1.9.7→1.9.14` · `compileSdkVersion 35→34` ·
`platformBuildVersionCode 35→34` · **`REQUEST_INSTALL_PACKAGES` اتشال** · **provider
`eg.train.apk` اتشال**. مفيش أي اختلاف تاني في المكوّنات أو الـmeta-data.

## ٤) الملفات (٢٧)

البيانات: `Model` `FeedSpec` `Store` `FeedSync` · التخطيط: `Planner` · النصوص: `Fmt`
الشبكة: `Http` `HttpFetch` · التحديث: `UpdateCheck` `ApkInstall` `UpdateJob`
الإحصاء: `Stats` · الإشعارات: `Notifs` · الواجهة: `Theme` `MainActivity` `SearchTab` `NextTrainCard` `TripTab`
الرحلة: `TripService` · الويدجت: `WidgetBase` `WidgetPaint` `WidgetConfig` `WidgetSmall/Medium/Large`
أخرى: `Fcm` `BuildFlags`

## ٥) اللي لسه محتاج جهاز

مفيش محاكي في البيئة، فالحاجات دي متحققتش بالتشغيل:
فتح التطبيق أول مرة · البحث الحي · تركيب ويدجت · إشعار FCM حقيقي · رحلة GPS فعلية · تنزيل تحديث من التنزيلات وتثبيته من مدير الملفات.
البوابات والاختبارات بتغطي المنطق والتحزيم والتوقيع، مش واجهة على شاشة.
