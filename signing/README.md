# Signing material (encrypted backup)

`egtrain-signing.tar.gz.enc` is the EG.Train signing keystore plus its two password
files, encrypted with AES-256-CBC (PBKDF2-SHA256, 600000 iterations, random salt).

**كلمة سر التشفير مش في الريبو ومش في أي ملف هنا** — محفوظة في خزنة إنستنكت باسم
`EG.Train signing key backup`، وصاحب المشروع عنده نسخة منها.
من غيرها الملف ده مش قابل للفتح، وده المقصود: الريبو عام.

## المحتوى
- `ks.jks` — مفتاح التوقيع الأصلي (alias `egt`)
- `ks.pass` — باسورد الـkeystore
- `key.pass` — باسورد المفتاح

## الشهادة
`CN=EG.Train`
SHA-256: `8A:0D:A2:AB:FF:A7:F8:DD:C9:B9:2A:C5:22:C3:56:66:9A:F4:DE:95:9E:C2:B9:6C:17:07:E7:F6:86:E0:B7:A1`

كل نسخة تتنشر لازم تتوقّع بالمفتاح ده. تغييره = كل مستخدم حالي مش هيقدر يحدّث.

## الاسترجاع
```bash
openssl enc -d -aes-256-cbc -pbkdf2 -iter 600000 \
  -in signing/egtrain-signing.tar.gz.enc -out signing.tar.gz
tar xzf signing.tar.gz          # ks.jks  ks.pass  key.pass
```
هيسأل عن كلمة السر. بعدها استخدم الملفات كـ`KEYSTORE` و`KEYSTORE_PASS_FILE`
و`KEYSTORE_KEY_PASS_FILE` مع `app-84/build.sh` (شوف `BUILD-CONFIG.md`).
