# Plumora: do'konlarga chiqarish

Google Play va App Store uchun hamma narsa shu papkada. Talablar 2026-12-22 da rasmiy sahifalardan
tekshirilgan (pastdagi "Tekshirilgan talablar" bo'limi).

| Fayl | Nima |
|---|---|
| `listings/{en,ru,uz}/` | Do'kon matnlari: nom, Play qisqa tavsifi, App Store subtitle, kalit so'zlar, promo matn, to'liq tavsif |
| `google-play.md` | Play Console: Data safety, Ads, Advertising ID, auditoriya, content rating javoblari |
| `app-store.md` | App Store Connect: App Privacy, yosh reytingi, review uchun izoh, eksport |
| `screenshots.md` | 6 ta skrinshot ssenariysi va o'lchamlar |
| `app-ads.md` | AdMob `app-ads.txt` ni joylash |
| `privacy/index.html` | Privacy Policy sahifasi (3 tilda), saytga joylanadi |
| `play/icon-512.png`, `play/feature-graphic.png` | Play ikonka (512×512) va feature graphic (1024×500) |

Qayta yaratish (repo ildizidan):

```bash
python3 tools/brand/brand.py          # ikonka: Android vektorlari, iOS AppIcon va LaunchLogo, Play PNG'lari
python3 tools/store/privacy_page.py   # privacy/index.html — ilovadagi privacy_policy_* satrlaridan
python3 tools/store/check_listings.py # do'kon matnlari uzunligi va taqiqlangan so'zlar
```

Privacy Policy matni ilovada (Sozlamalar → Maxfiylik siyosati) va saytda bir xil: manba
`composeApp/src/commonMain/composeResources/values*/strings.xml` dagi `privacy_policy_*` satrlari.
Matnni o'zgartirsangiz, `privacy_page.py` ni qayta ishga tushiring va sahifani qayta joylang.

## Android: imzolash va AAB

Kalit va parollar repoda bo'lmaydi. Play App Signing ishlatiladi: siz AAB'ni **upload key** bilan
imzolaysiz, ilovani foydalanuvchilarga Google o'z kaliti bilan imzolaydi.

1. Upload kalitini repodan tashqarida yarating (parolni o'zingiz kiritasiz va saqlab qo'yasiz):

   ```bash
   mkdir -p ~/keys && keytool -genkeypair -v -keystore ~/keys/plumora-upload.jks -alias plumora-upload -keyalg RSA -keysize 2048 -validity 10000
   ```

2. `~/.gradle/gradle.properties` ga (loyihadan tashqarida) qo'shing:

   ```properties
   plumora.upload.storeFile=/Users/SIZNING_NOMINGIZ/keys/plumora-upload.jks
   plumora.upload.storePassword=...
   plumora.upload.keyAlias=plumora-upload
   plumora.upload.keyPassword=...
   ```

   Xuddi shu kalitlarni `local.properties` ga (gitignore'da) yoki `-P...` bilan ham berish mumkin.
   Loyihadagi `gradle.properties` ga **yozmang**: u repoga kiradi.

3. Haqiqiy AdMob ID'lar `local.properties` da bo'lsin (`admob.android.appId` va boshqalar, 7-bosqich).

4. AAB:

   ```bash
   ./gradlew :androidApp:bundleRelease
   ```

   Natija: `androidApp/build/outputs/bundle/release/androidApp-release.aab`. Imzo yoki AdMob ID
   yetishmasa, build tushunarli xato bilan to'xtaydi (`checkReleaseSigning`, `checkReleaseAdMobIds`).
   Release'da R8 va resurs shrink yoqilgan.

5. Imzoni tekshirish:

   ```bash
   jarsigner -verify -certs androidApp/build/outputs/bundle/release/androidApp-release.aab
   ```

Upload kalitini va parolini yo'qotmang: zaxira nusxasini xavfsiz joyda saqlang. Yo'qolsa, Play
Console orqali yangi upload key so'rash mumkin, lekin bu vaqt oladi.

## iOS: archive va eksport

1. `iosApp/Configuration/Config.xcconfig` da `TEAM_ID=` ga Apple Developer Team ID'ni yozing.
2. `iosApp/Configuration/AdMob.release.xcconfig.example` dan `AdMob.release.xcconfig` yasab,
   haqiqiy AdMob ID'larni yozing (fayl gitignore'da).
3. Xcode → Settings → Accounts da Apple ID bilan kiring (avtomatik imzolash uchun).
4. Archive va eksport:

   ```bash
   xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Release -destination 'generic/platform=iOS' -archivePath build/ios/Plumora.xcarchive -allowProvisioningUpdates archive
   ```

   ```bash
   xcodebuild -exportArchive -archivePath build/ios/Plumora.xcarchive -exportOptionsPlist iosApp/ExportOptions.plist -exportPath build/ios/export -allowProvisioningUpdates
   ```

   Natija: `build/ios/export/` ichida `.ipa`. Uni Transporter ilovasi yoki Xcode → Organizer orqali
   App Store Connect'ga yuklang. Yoki archive'ni Xcode Organizer'da ochib, "Distribute App" ni bosing.

Versiya: `Config.xcconfig` dagi `MARKETING_VERSION` va `CURRENT_PROJECT_VERSION`; Android'da
`androidApp/build.gradle.kts` dagi `versionName` va `versionCode`. Har bir yuklashda build raqami
(`CURRENT_PROJECT_VERSION`, `versionCode`) oshishi kerak.

## Tekshirilgan talablar (2026-12-22)

| Talab | Holat | Manba |
|---|---|---|
| Play: yangi ilova va yangilanishlar Android 16 (API 36) yoki undan yuqorini target qilishi kerak (2026-08-31 dan) | targetSdk 37 — mos | [Target API level requirements](https://support.google.com/googleplay/android-developer/answer/11926878) |
| App Store: Xcode 26+ va iOS 26 SDK bilan build (2026-04-28 dan) | Xcode 27.2, iOS 27 SDK — mos | [Upcoming requirements](https://developer.apple.com/support/upcoming-requirements/) |
| App Store: deployment target iOS 13+ (2026-09-09 dan) | iOS 17.0 — mos | o'sha sahifa |
| iOS 27: launch screen majburiy | `UILaunchScreen` bor (LaunchLogo + fon rangi) | Apple TN3192 |
| Play matn chegaralari: nom 30, qisqa tavsif 80, to'liq tavsif 4000 | `check_listings.py` tekshiradi | [Play: app details](https://support.google.com/googleplay/android-developer/answer/9859152) |
| App Store: nom 30, subtitle 30, promo 170, tavsif 4000, kalit so'zlar 100 bayt | `check_listings.py` tekshiradi | [App information](https://developer.apple.com/help/app-store-connect/reference/app-information/app-information) |
| Play grafikasi: ikonka 512×512 PNG; feature graphic 1024×500 (alfasiz); telefon skrinshotlari 2–8 ta, tomoni 320–3840 px | `play/` dagi PNG'lar mos; skrinshotlar — `screenshots.md` | [Preview assets](https://support.google.com/googleplay/android-developer/answer/9866151) |
| App Store skrinshotlari: iPhone 6.9" 1320×2868 (yoki 1290×2796, 1260×2736); iPad 13" 2064×2752 yoki 2048×2732; alfasiz | `screenshots.md` | [Screenshot specifications](https://developer.apple.com/help/app-store-connect/reference/app-information/screenshot-specifications) |
| Play: Privacy Policy Play Console'da va ilova ichida bo'lishi kerak | Ilovada: Sozlamalar → Maxfiylik siyosati; sayt: `privacy/index.html` | [User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311) |
| Play: Android 13+ target'da AD_ID ruxsati | play-services-ads manifestidan qo'shiladi (release merged manifest'da tekshirildi) | [Advertising ID](https://support.google.com/googleplay/android-developer/answer/6048248) |
| Play'da o'zbek tilidagi listing | **Yo'q**: Play tarjima tillari ro'yxatida o'zbek tili yo'q | [Translate and localize](https://support.google.com/googleplay/android-developer/answer/9844778) |
| App Store'da o'zbek tilidagi listing | **Yo'q**: App Store lokalizatsiyalari ro'yxatida o'zbek tili yo'q (rus bor) | [App Store localizations](https://developer.apple.com/help/app-store-connect/reference/app-information/app-store-localizations) |
| Play: 2023-11-13 dan keyin ochilgan shaxsiy akkauntlar production'dan oldin kamida 12 testerli yopiq testni 14 kun ketma-ket o'tkazishi kerak | Qo'lda bajariladi | [App testing requirements](https://support.google.com/googleplay/android-developer/answer/14151465) |

`listings/uz/` matnlari do'konlarda ishlatilmaydi (o'zbek tili qo'llab-quvvatlanmaydi). Ular sayt
yoki ijtimoiy tarmoqlar uchun tayyor turadi. Ilovaning o'zi esa o'zbek tilida ishlayveradi.
