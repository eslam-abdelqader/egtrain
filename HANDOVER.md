# HANDOVER — كل اللي محتاجه أي حد (أو إنت بعد شهر) يبني EG.Train من الصفر

الملف ده مكتوب من شغل حقيقي اتعمل على التطبيق، ومش نظريات: كل رقم فيه اتقاس، وكل بوابة
اتكسرت قبل كده واتصلحت. اقراه قبل أول بناء.

---

## ١) البناء

`app-84/build.sh` هو كل حاجة — مفيش Gradle في المشروع عن قصد.

```bash
cd app-84
JDK=/path/to/jdk-17 \
ANDROID_BUILD_TOOLS=/path/to/build-tools \
ANDROID_JAR=/path/to/android-34/android.jar \
FCM_LIB=/path/to/firebase-jars \
KEYSTORE=/path/to/ks.jks KEYSTORE_PASS_FILE=/path/to/ks.pass \
KEYSTORE_KEY_PASS_FILE=/path/to/key.pass \
PG_CONF=$PWD/fcm/r8-match.pro \
./build.sh <versionCode> <versionName> out/EG.Train-<versionName>.apk r8
```

الخطوات بالترتيب (والترتيب نفسه جزء من الصحة):

1. **بوابة الـstubs**: لو فيه `Method not decompiled` في `src/` البناء بيقف.
2. **الاختبارات**: `tests/run-tests.sh` لازم تعدّي قبل أي حاجة.
3. **الموارد**: `aapt2 compile` ثم `aapt2 link` بـ`--min-sdk-version 21 --target-sdk-version 34`.
4. **الكومبايل**: `javac -source 8 -target 8` على `src/` + الكود المولّد.
5. **الـdex**: `r8` (أو `d8` لو مش عايز تصغير). البروفايل بيتحدد بـ`PG_CONF`.
6. **الـassets**: `assets/lines.json` بيتولّد وقت البناء من `data.json` (مش متحوّش في الريبو).
7. **التغليف**: `base.apk` + `classes.dex` + `assets` في zip — **و`resources.arsc` لازم يتكتب `ZIP_STORED`**.
8. **بوابة arsc**: لو `resources.arsc` مضغوط البناء بيقف.
9. **`zipalign -p -f 4` قبل `apksigner`** — التوقيع بعد المحاذاة، مش قبلها.
10. **`apksigner sign`** بالمفتاح الأصلي (alias `egt`)، والباسوردات بتتمرر بـ`file:` مش على سطر الأوامر.
11. **بوابة المقارنة** (`scripts/verify-apk.sh`) — البوابة الخامسة، تحت.

### بروفايلات التصغير
| البروفايل | الملف | الناتج |
|---|---|---|
| مشدّد | `app-84/fcm/r8.pro` | 878 كلاس · `com/google` 169 · 522 KB |
| مطابق للمرجعي | `app-84/fcm/r8-match.pro` | 2,257 كلاس · `com/google` 1,361 · 809 KB |

البروفايل المطابق هو المطلوب للنسخة اللي تتنشر: بيحافظ على مكتبات Google/Firebase كاملة
زي ما المرجعي ١.٩.٧ سايبها، فالكود يبقى قريب من اللي المستخدمين شغالين عليه.

---

## ٢) البوابات

`scripts/verify-apk.sh <new.apk> reference/EG.Train-1.9.7.apk` بيشتغل تلقائيًا في آخر
`build.sh`، ويوقف البناء لو أي واحدة اتكسرت:

- `resources.arsc` مش `Stored`
- `zipalign -c 4` فشل
- الشهادة ≠ `8a0da2ab…e0b7a1`
- الصلاحيات مختلفة عن المرجعي (في الاتجاهين)
- `minSdk ≠ 21` أو `targetSdk ≠ 34`
- إشارات Accessibility APIs > ٥ (المرجعي ٣ — البناء غير المصغّر طلع ١٨٢)
- أي كلاس مطلوب ناقص من الـdex (المكوّنات الـ٩ + كلاسات Firebase، تحت)

`reference/EG.Train-1.9.7.apk` هو المرجع الذهبي — موجود في الريبو وفي release `v1.9.7`،
و**ممنوع يتمسح**. القيم المرجعية كلها مسجّلة في `BUILD-CONFIG.md`.

---

## ٣) التوقيع

- المفتاح: `signing/egtrain-signing.tar.gz.enc` (AES-256-CBC · PBKDF2-SHA256 · 600,000 دورة · salt عشوائي).
  جواه `ks.jks` + `ks.pass` + `key.pass`.
- **كلمة السر مش في الريبو**: محفوظة في خزنة إنستنكت باسم `EG.Train signing key backup`.
  سحبها للأجنت: `tools vault write-file --key password --name "EG.Train signing key backup" --return-channel app_chat`.

### إزاي توقّع نسخة (الطريق المجرّب — ٣٠ ديسمبر ٢٠٢٦)

البند ده **معلّم `sandbox_access: true`** في الخزنة، يعني `vault write-file` بيشتغل من غير موافقة
إضافية وبينسخ الباسورد في ملف خاص (mode 0600) وبيرجّع مساره بس — القيمة نفسها ما بتظهرش للأجنت.
الخطوات اللي اتجربت ونجحت:

```bash
VP=$(tools vault write-file --key password --name "EG.Train signing key backup" \
      --return-channel app_chat --json | jq -r .path)
openssl enc -d -aes-256-cbc -pbkdf2 -iter 600000 \
  -in signing/egtrain-signing.tar.gz.enc -out /tmp/sig/signing.tar.gz -pass file:"$VP"
tar xzf /tmp/sig/signing.tar.gz        # ks.jks  ks.pass  key.pass
apksigner sign --ks ks.jks --ks-key-alias egt \
  --ks-pass file:ks.pass --key-pass file:key.pass --out out.apk aligned.apk
rm -rf /tmp/sig "$(dirname "$VP")"     # امسح الملف المفكوك ونسخة الخزنة بعد التوقيع
```

التحقق: `keytool -list -v -keystore ks.jks -storepass:file ks.pass` لازم يطلع
`Alias name: egt` · `Owner: CN=EG.Train` · `SHA256: 8A:0D:…:B7:A1` (اتأكدت ٣٠ ديسمبر ٢٠٢٦).

**قواعد غير قابلة للكسر:** الباسورد أو الـkeystore ما يتطبعوش ولا يتكتبوا في أي log أو رسالة أو
commit؛ تمرير الباسورد بـ`-pass file:` مش في الأمر نفسه؛ الملفات المفكوكة تتمسح بعد التوقيع.

### حالة الإصدار (مهم لأي وكيل جاي)

- **آخر APK اتصدر هو ١.٩.٢٧ (٢٦ ديسمبر ٢٠٢٦).** مفيش نسخة اتصدرت بعده.
- **١.٩.٢٨ (إصلاح إحصاء Firebase) موجود كباتش بس** — اتطبق واتفحص واتبنى كـAPK غير موقّع،
  ومستني التوقيع والنشر. اللي وقّف الشغل مش المفتاح (المفتاح شغال — شوف فوق)، اللي وقفه قرار
  إن الإصلاح يتنشر مع إصدار البيانات في ٢ يناير.
- **عطلين مستقلين كانوا بيمنعوا الإحصاء** في ١.٩.٢٧، واتصلحوا في الباتش ده:
  1. مانيفست مفيش فيه `FirebaseInitProvider`، فالـ`FirebaseApp` ما كانش بيتعمل عند فتح التطبيق،
     والـAnalytics SDK ما كانش بيتبني أصلاً (كل حدث كان بيتبلع في `catch`).
  2. R8 غيّر أسماء `AppMeasurementReceiver/Service/JobService` رغم إن المانيفست بيهم بالاسم،
     فجدولة رفع الأحداث كانت ميتة.
  البوابة الجديدة في `scripts/verify-apk.sh` بتمنع تكرار الاتنين (شوف `BUILD-CONFIG.md`).
- **مكتبات Firebase مش في الريبو.** أي بناء لازم يستخدم نفس مجموعة ١.٩.٢٧؛ بناء بمجموعة ناقصة
  بيطلع APK بيشتغل عادي لكن الأحداث بتتسجل محليًا وعمرها ما تترفع (البوابة بتوقف البناء ده).
- بصمة الشهادة: `8A:0D:A2:AB:FF:A7:F8:DD:C9:B9:2A:C5:22:C3:56:66:9A:F4:DE:95:9E:C2:B9:6C:17:07:E7:F6:86:E0:B7:A1`
  (`CN=EG.Train`، صلاحية لحد ٢٠٥٤).
- **قاعدة مطلقة:** الـkeystore أو باسورداته أو كلمة سر التشفير ما يظهروش في أي ملف غير مشفّر،
  ولا في commit، ولا في أي رسالة. تغيير المفتاح = كل نسخة متثبتة تفقد القدرة على التحديث.
- الاسترجاع:
  ```bash
  openssl enc -d -aes-256-cbc -pbkdf2 -iter 600000 -in signing/egtrain-signing.tar.gz.enc -out signing.tar.gz
  tar xzf signing.tar.gz   # ks.jks  ks.pass  key.pass
  ```

---

## ٤) النشر

- التطبيق بيقرأ `https://raw.githubusercontent.com/eslam-abdelqader/egtrain/refs/heads/main/version.json`
  (وبيزوّد `?t=<ms>` كل مرة، ومش بيحفظ نسخة محلية). الصيغة:
  ```json
  {"versionCode":97,"versionName":"1.9.12","url":"https://github.com/.../releases/download/vX/EG.Train-X.apk","sha256":"..."}
  ```
- المقارنة **رقمية على `versionCode`** (`MainActivity.checkUpdate`)، مش على `versionName`.
- **خطوات النشر** (بالترتيب، وكل خطوة إلزامية):
  1. اعمل release جديد بالـtag `v<version>` وارفع عليه الـAPK بالأصل `EG.Train-<version>.apk`.
  2. ارفع **نفس الملف** تاني على نفس الـrelease بالأصل `EG.Train-latest.apk` — زر التحميل على الموقع (egtrain.pages.dev) بيشاور على `releases/latest/download/EG.Train-latest.apk`، فلو الأصل ده ناقص الزر بيرجّع 404.
  3. حدّث `version.json` في main (versionCode وversionName وurl وsha256).
- **آخر نسخة بس تفضل على GitHub** (قاعدة إسلام)، والاستثناء الوحيد `v1.9.7` المرجعي،
  ومعاه release الـ`data` (بتاع ملف المواعيد، التطبيق مش بيقراه).
- **الرجوع (rollback)**: رجّع `version.json` للنسخة القديمة **وامسح الـrelease** كمان —
  لأن `raw.githubusercontent` بيفضل يخدم النسخة القديمة دقايق بعد التعديل (كاش CDN)،
  فمسح الـrelease هو اللي يقفل التنزيل فورًا. اتأكد بعدها إن لينك النسخة الملغية بيرجّع 404.
- **بعد كل نشر — فحص إلزامي**: اللينكين دول الاتنين لازم يرجعوا **200**، والملف اللي بينزل حجمه و`sha256` بتوعه مطابقين لـ`version.json`:
  - `https://github.com/eslam-abdelqader/egtrain/releases/latest/download/EG.Train-latest.apk`
  - `https://github.com/eslam-abdelqader/egtrain/releases/download/v<version>/EG.Train-<version>.apk`
  لو أي واحد فيهم رجّع غير 200، أو الحجم أو الـsha مختلف، النشر **فاشل**: متعلنش النسخة ومتقولش إنها اتنشرت لحد ما يتصلح. فحص لينك `version.json` لوحده مش كفاية — الأصل التاني ممكن يكون ناقص والفحص يعدي، وده اللي حصل في `v1.9.27`.

---

## ٥) دروس مدفوعة التمن (٣ أعطال حقيقية)

**١. `resources.arsc` مضغوط → «App not installed».**
البناء كان بيعيد تغليف الـAPK بـ`ZIP_DEFLATED`، فـ`resources.arsc` بقى مضغوط. أندرويد ١١+
(targetSdk ≥ ٣٠) بيرفض تثبيت أي أبك كده، والرسالة على الجهاز «App not installed» من غير تفصيل.
اتكشف بمقارنة `unzip -v` بين الأبك البايع والأبك الأصلي (`Stored` مقابل `Defl:N`).
العلاج: `ZIP_STORED` + بوابة توقف البناء.

**٢. ميثودز `Method not decompiled` في نسخة منشورة.**
إعادة بناء من كود مفكوك سابت ٣ ميثودز stub (بترجع قيم فاضية). الأبك بيتثبت ويفتح، وبعدها
بيقع أو بيسلك غلط. اتكشف بـ`strings` على الـdex. العلاج: بوابة تمنع أي بناء فيه الـstub.

**٣. Play Protect: «Harmful app blocked» على بناء غير مصغّر.**
نفس الصلاحيات ونفس المفتاح ونفس المانيفست (اتقارن سطر بسطر: ١٤٤ سطر × ١٤٤ سطر)، لكن
البناء غير المصغّر كان فيه 5,211 كلاس و**182 إشارة Accessibility** (من مكتبات androidx)
مقابل 2,369 كلاس و٣ إشارات في الأصلي. التصنيف PHA بيرجع للكود/السطح، مش للصلاحيات.
العلاج: تصغير بمستوى المرجعي (بروفايل `r8-match.pro`) + بوابة ترفض أي أبك فيه إشارات
Accessibility > ٥.

**٤. Play Protect: «Harmful app blocked» على نمط الـdropper (١.٩.١٣).**
١.٩.١٣ كان مطابق للمرجعي في الصلاحيات بالحرف (`diff` فاضي: ١١ صلاحية × ١١)، وفيه **٠** إشارة
Accessibility، وبرضو اتقفل — والمرجعي ١.٩.٧ نفسه كان مقفول في نفس اليوم. يعني الكود مكانش
الفرق. اللي كان موجود في الاتنين: التطبيق بينزّل الـAPK وبيشغّل المثبّت بنفسه
(`REQUEST_INSTALL_PACKAGES` + `ACTION_INSTALL_PACKAGE` + `canRequestPackageInstalls`)، وده
نمط «تطبيق بيثبّت تطبيق»، وPlay Protect بيقفل عليه أي حاجة مش موقّعة من متجر.
العلاج (١.٩.١٤): التطبيق لسه بيقرأ `version.json` وبيتحقق من `sha256`، بس التنزيل بقى بـ
`DownloadManager` في مجلد التنزيلات العام — من غير أي permission ومن غير أي intent تثبيت —
والمستخدم بيدوس على الملف من التنزيلات، ونظام الملفات هو اللي بيثبّت. بوابة البناء بترفض أي
أبك فيه `REQUEST_INSTALL_PACKAGES` أو `ACTION_INSTALL_PACKAGE` أو `canRequestPackageInstalls`
أو `MANAGE_UNKNOWN_APP_SOURCES`.

**اللي حصل فعلاً مع ١.٩.١٥ (شاهده إسلام بنفسه، بكلامه):** الصلاحيات **١٠** (بدون
`REQUEST_INSTALL_PACKAGES`)، والتنزيل بـ`DownloadManager`، **والتنزيل خلص والملف قعد في
التنزيلات — مفيش إشعار ومفيش شاشة تثبيت فتحت. إسلام راح التنزيلات وثبّت الملف بنفسه.**
**النتيجة العملية: من غير الصلاحية التطبيق مش بيفتح شاشة التثبيت، ويسيب الملف للمستخدم.**
**اللي لسه مش معزول:** هل تحذير Play Protect كان من الصلاحية نفسها ولا من إن التطبيق هو اللي
بيفتح المثبّت — التجربتين السابقتين غيّروا المتغيرين مع بعض. **١.٩.١٦ هي اللي تجاوب على ده.**

**قاعدة إلزامية في الملف ده:** أي سطر بيوصّف سلوك على جهاز لازم يكون جنبه **مين شافه**.
«إسلام: رحت التنزيلات وثبّت بنفسي» = دليل. «التثبيت حصل من غير تحذير» = تخمين لو محدش شافه.
**التوثيق اللي بيقول أكتر من اللي اتقاس أخطر من مفيش توثيق.**

**الدرس الجامع:** أي اختلاف عن المرجعي ١.٩.٧ لازم يبقى **مقيس ومقصود**، مش نتيجة أداة
بتعمل حاجة من غير ما نطلبها.

---

## ٦) السلوك المطلوب (تطابق مع المرجعي)

**المكوّنات (لازم تتواجد بالاسم في الـdex):**
`eg.train.MainActivity` · `eg.train.UpdateJob` · `eg.train.TripService`
· `eg.train.Fcm` · `eg.train.WidgetConfig` · `eg.train.WidgetSmall` · `eg.train.WidgetMedium`
· `eg.train.WidgetLarge` — ومعاهم `com.google.firebase.components.ComponentDiscoveryService`
· `com.google.firebase.provider.FirebaseInitProvider` · `com.google.firebase.messaging.FirebaseMessagingService`
· `com.google.firebase.iid.FirebaseInstanceIdReceiver`.

**الصلاحيات (١٠ بالظبط من ١.٩.١٤، وأي اختلاف عن ده = بوابة تفشل):**
`INTERNET` · `ACCESS_NETWORK_STATE` · `POST_NOTIFICATIONS` · `RECEIVE_BOOT_COMPLETED`
· `ACCESS_FINE_LOCATION` · `ACCESS_COARSE_LOCATION` · `FOREGROUND_SERVICE`
· `FOREGROUND_SERVICE_LOCATION` · `WAKE_LOCK` · `VIBRATE`.
دي مجموعة ١.٩.٧ ناقص `REQUEST_INSTALL_PACKAGES`: التطبيق مش بيثبّت نفسه، فمش بيعلن إنه يقدر.

**إعدادات ثابتة:**
- `package eg.train` · `minSdk 21` · `targetSdk 34` · `compileSdk 34`.
- `android:debuggable` و`testOnly` و`sharedUserId`: **مش موجودين**.
- `ApkProvider` (authority `eg.train.apk`) موجود من ١.٩.١٦: بيقدّم الملف المتحقق منه للمثبّت
  بـ`ACTION_VIEW` + `application/vnd.android.package-archive` + `grantUriPermissions`.
  التطبيق نفسه ما بيثبّتش حاجة (مفيش `ACTION_INSTALL_PACKAGE` ولا `canRequestPackageInstalls`).
- Firebase: مشروع `eg-train` (FCM للإشعارات + Firebase Analytics SDK للإحصاء، من ١.٩.٢٨).
  `FirebaseInitProvider` **لازم** يفضل معلن في المانيفست (مفيش manifest merger): من غيره مفيش
  `FirebaseApp` بيتعمل عند فتح التطبيق، فالـSDK ما بيتبنيش، والأحداث التلقائية اللي GA4 بيعد
  بيها المستخدمين (`first_open` · `session_start` · `user_engagement`) ما بتتبعتش خالص.
- GoatCounter: `https://egtrain.goatcounter.com/count` بمسارات `/open/<version>-a<sdk>`،
  `/install`، `/model/…`، `/search/…`، `/session/…`، `/gov/…`.
- التحديث (من ١.٩.١٩، **مقفول**): `UpdateCheck` بيقرأ `version.json` → `ApkInstall` **بيستريم الـAPK
  بنفسه** على `cacheDir/upd` — مفيش `DownloadManager`، ومفيش أي ملف في مجلد التنزيلات، ومفيش
  متصفح → بيتحقق من الطول و`sha256` على الملف النازل (ولو مش مطابق بيتمسح) → الإشعار
  «التحديث جاهز — دوس تثبّته» + المثبّت بيفتح على `content://eg.train.apk`.
  **المنشور حالياً ١.٩.١٩ (versionCode 104).** التفاصيل المقفولة في `BUILD-CONFIG.md`.
- البيانات: `data-version.json` (الـrev) و`data.json` (الرحلات والخطوط)، و`assets/lines.json`
  بيتولّد وقت البناء من `data.json`.

**قواعد إسلام اللي لازم تتحترم في أي كود جديد:**
- مفيش أي سطر مصدر/إخلاء مسؤولية/«الموقع الرسمي» داخل واجهة التطبيق.
- التحديث بيوصل من جوه التطبيق، مش برابط يتثبت يدوي، **ومفيش ملف بيروح مجلد التنزيلات** (١.٩.١٩+).
- التطبيق ما يطلعش «ضار» عند Play Protect.
- نسخة واحدة بس على GitHub (غير المرجعي).

---

## ٧) ١.٩.٢٨-test2 (٣١ ديسمبر ٢٠٢٦)

- **١.٩.٢٨-test** (اترفع ٣٠ ديسمبر كـpre-release) بيموت على الإقلاع بـ
  `NoClassDefFoundError: Failed resolution of: Lcom/google/android/gms/common/R$string;`
  من `FirebaseInitProvider.onCreate`. السبب **مش** قواعد R8: مكتبات جوجل مابتشحنش R classes
  (بس `R.txt`)، والبناء مالوش دمج موارد ولا توليد R.java، فمكانش فيه `R$string` في أي مدخل أصلاً.
  الكراش ده كان كامن في ١.٩.٢٧ برضه (نفس الـ6 R types ناقصة) وما ظهرش إلا لما `FirebaseInitProvider`
  بقى بيشتغل عند الإقلاع.
- **١.٩.٢٨-test2**: نفس شجرة `fix/analytics-1.9.28` + دمج موارد basement/base/core + R.java ليها
  + بوابة R classes في `verify-apk.sh`. اتفحص على الـAPK نفسه: `U.<init>` بيقرا
  `getResourcePackageName(0x7f06000c)` = `string/common_google_play_services_unknown_issue`،
  صفر R type ناقص، الشهادة `8a0da2ab…b7a1`، الحجم 1,242,459، sha256 `1555a1c3…34ba`،
  `releases/latest` لسه ١.٩.٢٧.
- **لسه ماتجربش على جهاز.** مفيش محاكي في بيئة البناء، فأي سطر بيقول «التطبيق فتح» لازم يكون جنبه
  مين شافه.
