# EG.Train 1.9.13 — كود جديد من الأول · خريطة التحقق

المصدر الجديد: `app/src/eg/train/` — ٢٨ ملف · ٥٨٦٢ سطر · مكتوب من الأول.
البناء: `app/build.sh` (نفس الخطوات الـ١١ في HANDOVER، بدون Gradle).
الناتج: `out/EG.Train-1.9.13.apk` · 760,050 بايت · versionCode 98 · sha256 `a7298316938091586eb1900b02765874ea8fe0510e0c016a30bde1b85c66061d`

## ١) السلوك المطلوب — كل بند ومكانه في الكود

| المطلوب (HANDOVER §٦) | المكان في الكود الجديد | إزاي اتأكدت |
|---|---|---|
| التحديث الذاتي: `version.json` → تنزيل → sha256 → تثبيت من ApkProvider | `UpdateCheck.java` (قراءة ومقارنة رقمية على versionCode) · `ApkInstall.java` (تنزيل + تحقق + نية التثبيت) · `HttpFetch.java` (stream + sha + إعادة تسمية ذرّية) · `ApkProvider.java` (authority `eg.train.apk` + grantUriPermissions) | `verify-apk.sh` عدّى: الكلاسّات موجودة، والمانيفست فيه الـprovider بنفس الـauthority. التنزيل بيتحقق من الحجم والـsha256 قبل التثبيت، وملف `.part` مش بيستبدل ملف سليم. |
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
| مفيش صلاحية ترفع Play Protect + الصلاحيات الـ١١ | `AndroidManifest.xml` | `aapt2 dump permissions` = ١١ بالظبط، ومطابقة للمرجعي في الاتجاهين (بوابة ٤). |
| صفر إشارات Accessibility APIs | — (مفيش أي استخدام) | البوابة: `new 0` مقابل `reference 3` (الحد ٥). |

## ٢) البوابات — نتيجة آخر بناء

```
PASSED all 39 checks            (planner regression, unchanged fixture)
PASSED all 45 feed checks       (normalisation, parsing, feed validation, real data)
resources.arsc: stored uncompressed OK
classes: new 1971, reference 2369
accessibility refs: new 0, reference 3 (limit 5)
gate 5 OK: arsc stored, aligned, cert, permissions, sdk 21/34, dex surface
```

التوقيع: `CN=EG.Train` · SHA-256 `8a0da2ab…e0b7a1` · v1+v2+v3 · نفس مفتاح ١.٩.٧.

## ٣) المانيفست مقابل المرجعي

`aapt2 dump xmltree` للاتنين: **١٤٤ سطر لكل واحد**، والفرق كله ٤ سطور:
`versionCode 92→98` · `versionName 1.9.7→1.9.13` · `compileSdkVersion 35→34` · `platformBuildVersionCode 35→34`.
مفيش أي اختلاف في المكوّنات أو الصلاحيات أو الـmeta-data.

## ٤) الملفات (٢٨)

البيانات: `Model` `FeedSpec` `Store` `FeedSync` · التخطيط: `Planner` · النصوص: `Fmt`
الشبكة: `Http` `HttpFetch` · التحديث: `UpdateCheck` `ApkInstall` `ApkProvider` `UpdateJob`
الإحصاء: `Stats` · الإشعارات: `Notifs` · الواجهة: `Theme` `MainActivity` `SearchTab` `NextTrainCard` `TripTab`
الرحلة: `TripService` · الويدجت: `WidgetBase` `WidgetPaint` `WidgetConfig` `WidgetSmall/Medium/Large`
أخرى: `Fcm` `BuildFlags`

## ٥) اللي لسه محتاج جهاز

مفيش محاكي في البيئة، فالحاجات دي متحققتش بالتشغيل:
فتح التطبيق أول مرة · البحث الحي · تركيب ويدجت · إشعار FCM حقيقي · رحلة GPS فعلية · تنزيل تحديث وتثبيته.
البوابات والاختبارات بتغطي المنطق والتحزيم والتوقيع، مش واجهة على شاشة.
