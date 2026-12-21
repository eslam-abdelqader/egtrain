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

### المفتاح — تصحيح ٢١ ديسمبر ٢٠٢٦
كان مكتوب هنا إن المفتاح الأصلي اتفقد وإن ١.٩.٨+ اتوقّعت بمفتاح جديد. **ده مش صح.**
المفتاح الأصلي موجود ومتشال من الريبو بشكل مشفّر: `signing/egtrain-signing.tar.gz.enc`
(AES-256-CBC · PBKDF2-SHA256 · 600,000 دورة)، وجواه `ks.jks` + `ks.pass` + `key.pass`،
والشهادة اللي جواه هي الأصلية:

`CN=EG.Train` · SHA-256 `8A:0D:A2:AB:FF:A7:F8:DD:C9:B9:2A:C5:22:C3:56:66:9A:F4:DE:95:9E:C2:B9:6C:17:07:E7:F6:86:E0:B7:A1`
· alias `egt` · صالحة لحد ٢٠٥٤.

كلمة سر التشفير مش في الريبو؛ في خزنة إنستنكت باسم `EG.Train signing key backup`، والاسترجاع:

```bash
openssl enc -d -aes-256-cbc -pbkdf2 -iter 600000 \
  -in signing/egtrain-signing.tar.gz.enc -out signing.tar.gz
tar xzf signing.tar.gz     # ks.jks  ks.pass  key.pass
```

**الأثر:** مفيش تغيير في الهوية. أي نسخة جديدة موقّعة بالمفتاح ده بتتركب فوق أي نسخة
متثبتة من ١.٩.٧ أو ١.٩.١٠ (الاتنين اتوقّعوا بنفس الشهادة — شوف `BUILD-CONFIG.md`).

## التشغيل — من ١.٩.١٣ وفوق
السورس الجديد (مكتوب من الأول، مش مفكوك) في `app/` وله `app/build.sh` بنفس الخطوات والبوابات،
و`app/BEHAVIOR-MAP.md` بيربط كل بند في `HANDOVER.md` بمكانه في الكود. `app-84/` بيفضل كمرجع
للمقارنة مع ١.٩.٧ بس.

```bash
cd app
JDK=/path/to/jdk-17 ANDROID_BUILD_TOOLS=/path/to/build-tools \
ANDROID_JAR=/path/to/android-34/android.jar FCM_LIB=/path/to/firebase-jars \
KEYSTORE=../private/ks.jks KEYSTORE_PASS_FILE=../private/ks.pass \
KEYSTORE_KEY_PASS_FILE=../private/key.pass \
PG_CONF=$PWD/fcm/r8-match.pro \
./build.sh 98 1.9.13 out/EG.Train-1.9.13.apk r8
```

## التشغيل (app-84، المرجع القديم)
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
