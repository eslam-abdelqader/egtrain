# بناء EG.Train من السورس

## من فين جيه السورس
الـAPK المنشور (1.9.7، versionCode 92) اتفك بـjadx وapktool، والكود اترجع لـ`app-84/src/eg/train/`.
الكود ده **مش** نسخة حرفية من سورس المطوّر: جاي بعد R8، ففيه تعديلات ميكانيكية اتصلحت (ثوابت
اتطوت زي `""`/`"from"`/`"url"`/`500`، أسماء حقول زي `f351n` رجعت لأصلها، `static` على الفئات
الداخلية، أنواع الـgenerics اللي jadx ضيّعها، وإعادة تركيب try/catch في `TripService` و`Widget`).
المنطق ما اتغيّرش، والدليل: اختبارات المستودع بتعدّي (`tests/run-tests.sh` → `PASSED all 39 checks`).

## المطلوب
- JDK 17 (نفس نسخة البناء الأصلية: `jdk-17.0.21.1+2`)
- Android build-tools (aapt2, d8, apksigner, zipalign) + `android.jar` (API 34)
- مكتبات Firebase (firebase-messaging/firebase-common/firebase-installations/play-services-*/transport-*)
- **مفتاح التوقيع** `private/ks.jks` + كلمة سره في `private/ks.pass` (alias `egt`).

### تغيير المفتاح — ٢١ ديسمبر ٢٠٢٦
المفتاح الأصلي (`CN=EG.Train`, sha256 `8A:0D:A2:AB:FF:A7:F8:DD:C9:B9:2A:C5:22:C3:56:66:9A:F4:DE:95:9E:C2:B9:6C:17:07:E7:F6:86:E0:B7:A1`)
اتفقد: الملف `private/ks.jks` مش موجود في المستودع ولا كلمة سره، فمفيش نسخة جديدة تقدر تتوقّع بنفس الهوية.

**المفتاح الحالي (من ١.٩.٨):**
- RSA 2048، alias `egt`، صالح ٢٥ سنة (٢١ ديسمبر ٢٠٢٦ → ١٥ ديسمبر ٢٠٥١)
- sha256: `24:62:CE:83:69:C8:25:36:D2:2B:64:FF:8A:94:7B:01:9B:2E:28:0B:1A:F3:E8:D1:10:2C:64:DE:EA:E3:E2:18`
- ملفه `egtrain-ks-2026-12-21.jks` (برة المستودع، وكلمة سره في الـvault).

**الأثر على المستخدمين:** أي نسخة موقّعة بالمفتاح الجديد **مش هتتركب فوق** نسخة موقّعة بالقديم (أندرويد بيرفض اختلاف التوقيع).
كل مستخدم لازم يمسح النسخة القديمة ويثبّت الجديدة يدويًا مرة واحدة؛ بعد كده التحديث الذاتي بيشتغل عادي
بالشرط إن كل النسخ الجاية تتوقّع بنفس المفتاح الجديد.

## التشغيل
```bash
cd app-84
JDK=/path/to/jdk-17 \
ANDROID_BUILD_TOOLS=/path/to/build-tools \
ANDROID_JAR=/path/to/android-34/android.jar \
FCM_LIB=/path/to/firebase-jars \
KEYSTORE=../private/ks.jks KEYSTORE_PASS_FILE=../private/ks.pass \
./build.sh 95 1.9.10
```
الاختبارات بتشتغل أول حاجة؛ لو فشلت البناء بيقف.

## الحجم (R8)
`build.sh` بيبني بـ`d8` من غير تصغير، فالحجم بيطلع ~٢.٤ م.ب. للنسخة اللي تتنشر استخدم الوضع الرابع:
```bash
./build.sh 95 1.9.10 out.apk r8
```
ده بيشغّل R8 بـ`fcm/r8.pro` (اللي بيضم قواعد الـAARs من `fcm/aar-rules.pro`) ويطلع APK ~٥١٤ ك.ب.
اتأكدت إن كل مكوّنات المانيفست (MainActivity, WidgetSmall/Medium/Large, WidgetConfig, TripService,
UpdateJob, ApkProvider, Fcm) بتفضل موجودة بالاسم بعد التصغير، بس **لازم يتجرب على جهاز قبل النشر**
لأن التصغير بيشيل أي حاجة بتتحمّل بالاسم من غير `-keep`.

## بيانات التحديث
`data/data.json` (rev 67) فيه إصلاح P2 (شال مدخل خط بيشاور على رحلة مش موجودة).
لنشره: ارفعه كـrelease باسم `data` وحدّث `data-version.json` (rev + sha + bytes) في المستودع.
`app-84/assets/coords.json` اتولّد من أسماء المحطات الحالية (إصلاح P1: التغطية 431 من 584 بدل 350).
