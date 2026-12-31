# BUILD-CONFIG — القيم الثابتة اللي لازم أي بناء يلتزم بيها

> **الشجرة اللي بتتبني هي `app/`.** المسارات القديمة اللي تحت (`app-84/...`) بتشاور على شجرة الكود
> المفكوك اللي اتولدت منها إعادة الكتابة، وهي مرجع تاريخي بس. أي بناء أو قاعدة R8 أو بوابة تعدّلها
> لازم تكون في `app/` و`scripts/`.


أي بناء بيطلع منه أبك للمستخدم لازم يطابق القيم دي. الفحص الآلي في `app-84/build.sh` بيمنع البناء لو أي واحدة اتكسرت.

## الأداة والـSDK

| البند | القيمة |
|---|---|
| JDK | 17 (`toolchain/jdk-17.0.21.1+2`) |
| build-tools | `android-14` (aapt2, d8, apksigner, zipalign) |
| android.jar | platform-34 |
| compileSdkVersion | 34 |
| minSdkVersion | 21 |
| targetSdkVersion | 34 |
| package | `eg.train` |

## التغليف (نقطة الفشل اللي حصلت فعلاً)

- `resources.arsc` **لازم يكون Stored (غير مضغوط)**. أندرويد 11+ بيرفض تثبيت أي أبك فيه `resources.arsc` مضغوط، والرسالة على الجهاز «App not installed» من غير أي تفصيل.
- `AndroidManifest.xml` يفضل مضغوط عادي (زي الأصلي).
- `zipalign -p -f 4` **قبل** `apksigner`، والترتيب مهم: التوقيع بعد المحاذاة.
- التوقيع بالمفتاح الأصلي (alias `egt`)، والشهادة `CN=EG.Train`، بصمة SHA-256:
  `8A:0D:A2:AB:FF:A7:F8:DD:C9:B9:2A:C5:22:C3:56:66:9A:F4:DE:95:9E:C2:B9:6C:17:07:E7:F6:86:E0:B7:A1`
- تغيير المفتاح = كل مستخدم حالي مش هيقدر يحدّث. ممنوع.

## بوابات إجبارية في `build.sh`

1. `Method not decompiled` موجود في `src/` → البناء يقف.
2. `resources.arsc` مضغوط في الأبك الناتج → البناء يقف.
3. الاختبارات (`tests/run-tests.sh`) لازم تعدّي الأول.
4. (٥) **مقارنة آلية بالمرجعي**: `scripts/verify-apk.sh` بيشتغل في آخر `build.sh` على
   `reference/EG.Train-1.9.7.apk` ويوقف البناء لو: `resources.arsc` مش Stored · `zipalign -c 4` فشل ·
   الشهادة ≠ `8a0da2ab…e0b7a1` · الصلاحيات ≠ المرجعي (في الاتجاهين) · minSdk/targetSdk ≠ 21/34 ·
   **إشارات Accessibility > ٥** (المرجعي ٣) · أي كلاس من الـ٩ مكوّنات أو كلاسات Firebase ناقص.

## المرجع الذهبي: الأبك الأصلي ١.٩.٧

| البند | القيمة |
|---|---|
| الملف | release `v1.9.7` — `EG.Train-1.9.7.apk` (متحفظ للأبد، ميتحذفش) |
| الحجم | 829,748 بايت |
| sha256 | `ae937358e6dc008041ae3b6fa606b4082998fcdf0235e481478c24c5c6244b1a` |
| versionCode / versionName | 92 / 1.9.7 |
| targetSdk / minSdk | 34 / 21 |
| الشهادة SHA-256 | `8a0da2abffa7f8ddc9b92ac522c356669af4de959ec2b96c1707e7f686e0b7a1` |

## مكتبات Firebase (FCM_LIB)

البناء بياخد نسخة واحدة بس من كل مكتبة؛ وجود نسختين من نفس المكتبة بيوقف R8 (تعارض كلاسات). القائمة اللي اتبنى بيها ١.٩.١٠:

```
activity-1.0.0.aar
annotation-1.5.0.jar
annotations-13.0.jar
collection-1.1.0.jar
concurrent-futures-1.1.0.jar
core-1.2.0.aar
documentfile-1.0.0.aar
error_prone_annotations-2.26.0.jar
firebase-annotations-16.2.0.jar
firebase-common-21.0.0.aar
firebase-common-ktx-21.0.0.aar
firebase-components-18.0.0.aar
firebase-datatransport-18.2.0.aar
firebase-encoders-17.0.0.jar
firebase-encoders-json-18.0.0.aar
firebase-encoders-proto-16.0.0.jar
firebase-iid-interop-17.1.0.aar
firebase-installations-17.2.0.aar
firebase-installations-interop-17.1.1.aar
firebase-measurement-connector-19.0.0.aar
firebase-messaging-24.0.0.aar
fragment-1.1.0.aar
javax.inject-1.jar
kotlin-stdlib-1.8.22.jar
kotlin-stdlib-common-1.8.22.jar
kotlin-stdlib-jdk7-1.8.22.jar
kotlin-stdlib-jdk8-1.8.22.jar
kotlinx-coroutines-core-jvm-1.6.4.jar
kotlinx-coroutines-play-services-1.6.4.jar
legacy-support-core-utils-1.0.0.aar
lifecycle-runtime-2.0.0.aar
lifecycle-viewmodel-2.0.0.aar
listenablefuture-1.0.jar
loader-1.0.0.aar
localbroadcastmanager-1.0.0.aar
play-services-base-18.0.1.aar
play-services-basement-18.3.0.aar
play-services-cloud-messaging-17.2.0.aar
play-services-stats-17.0.2.aar
play-services-tasks-18.1.0.aar
print-1.0.0.aar
transport-api-3.1.0.aar
transport-backend-cct-3.1.9.aar
transport-runtime-3.1.9.aar
versionedparcelable-1.1.0.aar
viewpager-1.0.0.aar
```

## أمر البناء

```bash
cd app-84
JDK=/path/to/jdk-17 ANDROID_BUILD_TOOLS=/path/to/build-tools ANDROID_JAR=/path/to/android-34/android.jar \
FCM_LIB=/path/to/firebase-jars KEYSTORE=/path/to/ks.jks KEYSTORE_PASS_FILE=/path/to/ks.pass \
KEYSTORE_KEY_PASS_FILE=/path/to/key.pass ./build.sh 95 1.9.10 out/EG.Train-1.9.10.apk r8
```
آخر وسيط `r8` بيصغّر (518 KB). **النسخة المنشورة ١.٩.١٠ اتبنت من غير تصغير (d8, 2.39 MB) عن قصد**:
بناء R8 كان بيشيل كلاسات Firebase اللي المانيفست بينده عليها بالاسم. اتصلحت قواعد الـkeep في
`app-84/fcm/r8.pro` (ComponentDiscoveryService / FirebaseInitProvider) بس التصغير ميتفعّلش
للنسخة المنشورة غير بعد ما يثبت إنه شغال على جهاز.

## نسخة المفتاح المشفّرة
`signing/egtrain-signing.tar.gz.enc` = keystore + الباسوردات، AES-256. كلمة السر **مش في الريبو**.
طريقة الاسترجاع في `signing/README.md`.

## أرقام المقارنة (آخر بناء مصغّر R8، 1.9.11 / code 96)
| القياس | المرجعي ١.٩.٧ | 1.9.11 (R8) | 1.9.10 (d8 بدون تصغير) |
|---|---|---|---|
| حجم APK | 829,748 | 522,482 | 2,390,258 |
| حجم classes.dex | 1,231,700 | 403,364 | 5,785,736 |
| عدد الكلاسات | 2,369 | 878 | 5,211 |
| إشارات Accessibility APIs | 3 | **0** | 182 |
| الصلاحيات | ١١ | مطابقة | مطابقة |
| arsc | Stored | Stored | Stored |
| الشهادة | 8a0da2ab… | مطابقة | مطابقة |
| v1+v2+v3 | — | ✅ | ✅ |

الفرق في عدد الكلاسات (878 مقابل 2,369) متوقع: المرجعي تصغيرُه صاحبه بإعداد أقل شراسة،
وبناءنا بيشيل أكتر. عشان كده البوابة بتتحقق من **وجود** كلاسّات محددة بالاسم (المكوّنات + Firebase)
مش من العدد. البناء غير المصغّر (d8) هو اللي بيطلع 5,211 كلاس و182 إشارة accessibility —
وده اللي اتصنّف PHA من Play Protect، فالتصغير مطلوب لكل نسخة تتنشر.

## بروفايلات التصغير
| البروفايل | الملف | الاستخدام |
|---|---|---|
| مشدّد | `app-84/fcm/r8.pro` | 878 كلاس · `com/google` 169 · 522 KB |
| مطابق للمرجعي (B) | `app-84/fcm/r8-match.pro` | 2,257 كلاس · `com/google` 1,361 · 809 KB |

بناء ببروفايل B:
```bash
PG_CONF=$PWD/app-84/fcm/r8-match.pro ./build.sh 97 1.9.12 out/EG.Train-1.9.12.apk r8
```
بروفايل B هو المطابق لدرجة تصغير المرجعي ١.٩.٧ (الأصل 2,369 كلاس · `com/google` 1,517 · 829 KB)،
وده اللي المفروض يتنشر. البروفايل المشدّد بيسيب فرق كبير في الكود عن اللي المستخدمين شغالين عليه.


---

## المرجع المقفول: ١.٩.١٩ (٢٣ ديسمبر ٢٠٢٦) — أي تغيير هنا محتاج موافقة إسلام الصريحة

كلامه: «تمام كده احتفظ بالاعدادات اللي عملتها في النسخه دي لأن هي المطلوبه فعلا».
الإعدادات دي هي المرجع لأي بناء جاي. البوابات الآلية بتمنع الانزلاق عنها، وأي تغيير فيها
لازم يبقى مقصود ومذكور قبل البناء، مش نتيجة أداة أو سهو.

| البند | القيمة المقفولة | إزاي بتتحقق |
|---|---|---|
| النسخة المرجعية | `1.9.19` · versionCode `104` · `sha256 0010b55e…84c0` | release `v1.9.19` |
| الحجم | 760,050 بايت | `stat -c%s` على الـAPK |
| تنزيل التحديث | التطبيق بيستريم الـAPK على `cacheDir/upd` | `grep -a DownloadManager` في الـdex لازم يطلع **صفر** |
| مجلد التنزيلات | **مفيش أي ملف بيتكتب فيه** | نفس الفحص + مراجعة كود `ApkInstall` |
| التحقق قبل التثبيت | الطول + `sha256` من `version.json`، والملف غير المطابق بيتمسح | مراجعة `ApkInstall.checkSha` |
| فتح المثبّت | `ACTION_VIEW` على `content://eg.train.apk` بنوع `application/vnd.android.package-archive` | بوابات ٧ في `verify-apk.sh` |
| التطبيق يثبّت بنفسه | **ممنوع** (`ACTION_INSTALL_PACKAGE` · `canRequestPackageInstalls` · `MANAGE_UNKNOWN_APP_SOURCES`) | بوابات ٧ |
| الصلاحيات | **١١** بالحرف، زي `reference/EG.Train-1.9.7.apk` | `diff` في الاتجاهين |
| الشهادة | `8a0da2ab…e0b7a1` · v1+v2+v3 | `apksigner` |
| `resources.arsc` | Stored | بوابات ١ |
| SDK | min 21 · target 34 | بوابات ٥ |
| إشارات Accessibility | 0 (الحد ٥) | بوابات ٦ |
| تحميل ملف البيانات | بـ`?t=<millis>` على الرابط (`FeedSync.bust`) عشان كاش GitHub ما يخدمش نسخة قديمة | مراجعة الكود + قياس الرابط |
| الجدول المدمج | `data.json` بنفس rev المنشور | `bundled timetable: rev N` في مخرجات البناء |

**بوابات `scripts/verify-apk.sh` كلها جزء من القفل.** البند ٧ اتغيّر في ٢٣ ديسمبر: كان بيشترط
وجود `DownloadManager`، وبقى بيشترط **غيابه** ووجود التنزيل الداخلي (بيتعرف على السلسلة
`EG.Train (Android)` لأن R8 بيعيد تسمية الكلاس). اللي بعدها زي ما هو: `ACTION_VIEW`، نوع الـAPK،
authority `eg.train.apk`، `grantUriPermissions`، ومنع أي رمز تثبيت ذاتي.

**الرجوع عن القفل ده ممنوع من غير موافقته**، حتى لو الحاجة شكلها تحسين: التنزيل على مجلد
التنزيلات اتجرّب واترفض (١.٩.١٤ و١.٩.١٥)، والتنزيل الداخلي هو اللي طلبه من الأول.

---

## مسار إحصاء Firebase — بوابة جديدة (٣٠ ديسمبر ٢٠٢٦)

الإحصاء مش بيكتمل بوجود كلاسات الـanalytics وبس: المكتبة بتسلّم الأحداث لـdatatransport runtime،
واللي بيجدول الرفع بيستخدم مكوّنات `AppMeasurement*` اللي المانيفست بيسميها بالاسم.

| القياس | ١.٩.٢٧ المنشورة | بناء بمكتبات ناقصة (٣٠ ديسمبر) | الحد الأدنى في البوابة |
|---|---|---|---|
| `com/google/android/datatransport/` | ٢٤٩ | ٦ | ١٠٠ |
| `com/google/android/gms/cloudmessaging/` | ٤٠ | ٣ | ٢٠ |
| `com/google/android/gms/measurement/AppMeasurementReceiver/Service/JobService` | **ناقصة (R8 غيّر أسماءها)** | موجودة (بعد قواعد r8.pro الجديدة) | مطلوبة بالاسم |

- **١.٩.٢٧ ناقصة التلاتة `AppMeasurement*` بالاسم** رغم إن المانيفست بيعملها declare: R8 مش شايف
  المانيفست، ومفيش كانت قاعدة keep ليهم. يعني حتى لو الـSDK اتبنى، مكوّنات الرفع مكانتش هتشتغل.
  القواعد الجديدة في `app/fcm/r8.pro` بتحفظهم.
- `scripts/verify-apk.sh` بقى بيوقف البناء لو أي كلاس من دول ناقص بالاسم، أو لو عدد كلاسات
  `datatransport` / `cloudmessaging` أقل من الحد الأدنى — عشان بناء بمكتبات Firebase ناقصة
  ما يعدّيش ويطلع نسخة "شكلها شغالة" ومفيش حدث واحد بيوصل.
- أي بناء للنشر لازم يستخدم نفس مجموعة مكتبات ١.٩.٢٧: قائمة ١.٩.١٠ اللي فوق + `firebase-analytics`
  و`play-services-measurement` و`play-services-measurement-api` و`play-services-measurement-sdk`
  و`play-services-measurement-base` و`play-services-measurement-sdk-api` و`firebase-measurement-connector`.

---

## مسار إحصاء Firebase: R classes وبوابة جديدة (٣١ ديسمبر ٢٠٢٦)

البناء ده مفيش فيه Gradle: مفيش دمج موارد للمكتبات، ومفيش توليد R classes ليها. مكتبات جوجل بتشحن
`R.txt` مش `R.class`، والكود المترجم بتاعها بيقرا حقول الـR وقت التشغيل. `StringResourceValueReader.<init>`
(بيظهر في الـdex باسم `com.google.android.gms.common.internal.U`) بينادي
`getResourcePackageName(R.string.common_google_play_services_unknown_issue)` في المُنشئ، و`FirebaseInitProvider.onCreate`
بيوصل له من `FirebaseOptions.fromResource`. من غير الكلاس ده التطبيق بيموت قبل ما يفتح:

```
java.lang.NoClassDefFoundError: Failed resolution of: Lcom/google/android/gms/common/R$string;
  at com.google.android.gms.common.internal.U.<init>
  at com.google.firebase.z.h  (FirebaseOptions.fromResource)
  at com.google.firebase.provider.FirebaseInitProvider.onCreate
```

**العلاج المطبّق (١.٩.٢٨-test2):**

- `app/build.sh` بيدمج موارد تلات مكتبات بـaapt2 (`play-services-basement` · `play-services-base` · `androidx.core`)
  وبيطلب R.java ليها بـ`--extra-packages`، وبيحتفظ بـ`values` و`values-ar` بس (باقي ~80 لغة بتزوّد ~150 KB
  من غير أي فايدة).
- `app/fcm/r8.pro` و`app/fcm/r8-match.pro`: `-keep,allowobfuscation class **.R$* { *; }`. الاسم ممكن يتغيّر
  (كل الإشارات compiled وبتتكتب مع التغيير) لكن الحقول لازم تفضل موجودة.
- `scripts/verify-apk.sh`: بوابة جديدة بتوقف البناء لو فيه R type متشار إليه في الـdex ومش معرّف فيه،
  وبتحسبهم من `class_defs` مش بالاسم.

| القياس | ١.٩.٢٧ | ١.٩.٢٨-test (اللي كراش) | ١.٩.٢٨-test2 |
|---|---|---|---|
| R types متشار إليها ومش معرّفة | 6 | 6 | **0** |
| `gms/measurement/internal` | 417 | 106 | 397 |
| `gms/internal/measurement` | 547 | 412 | 569 |
| `datatransport` | 249 | 249 | 249 |
| إشارات Accessibility | 0 | 0 | 0 |
| الحجم (بايت) | 1,177,842 | 1,046,770 | 1,242,459 |

**مكتبات الإحصاء لازم تكون كاملة:** `firebase-analytics` · `play-services-measurement` ·
`play-services-measurement-api` · `play-services-measurement-sdk` · `play-services-measurement-base` ·
`play-services-measurement-sdk-api` · `play-services-measurement-impl` · `play-services-ads-identifier`
(كلها 21.6.2 و18.0.0). بناء ١.٩.٢٨-test كان ناقصه `play-services-measurement-impl`، وده اللي نزّل
`gms/measurement/internal` من 417 لـ106: نص مكتبة القياس كان مش موجود أصلاً.
