# App Store Connect: javoblar loyihasi

Konsol nomlari ingliz tilida. Javoblar ilova kodiga va SDK'lar bilan keladigan privacy
manifestlarga asoslangan (GoogleMobileAds 13.13.0 va UserMessagingPlatform 3.1.0 ichidagi
`PrivacyInfo.xcprivacy` fayllari o'qilgan).

## App Information

| Maydon | Qiymat |
|---|---|
| Primary language | English (U.S.); qo'shimcha: Russian (o'zbek tili App Store'da yo'q) |
| Name | `listings/en/name.txt`, `listings/ru/name.txt` |
| Subtitle | `listings/*/appstore_subtitle.txt` |
| Category | Games → Puzzle (ikkinchisi: Games → Casual, ixtiyoriy) |
| Content Rights | Uchinchi tomon kontenti yo'q: grafika, ovoz va level'lar o'zimizniki |
| Privacy Policy URL | `privacy/index.html` joylangan URL (majburiy) |

Version sahifasi: Description, Keywords, Promotional Text — `listings/*/`. Support URL majburiy va
aloqa ma'lumotiga olib borishi kerak. Marketing URL — app-ads.txt joylanadigan sayt (`app-ads.md`).

## App Privacy

Ilovaning o'z kodi hech narsa yig'maydi va kuzatmaydi (`iosApp/iosApp/PrivacyInfo.xcprivacy`).
Formada SDK'lar yig'adigan ma'lumot ham ko'rsatilishi shart: Apple "third-party partners"
ma'lumotini ham talab qiladi.

"Do you or your third-party partners collect data from this app?" → **Yes**.

| Data type | Purposes | Linked to user | Used for tracking | Manba |
|---|---|---|---|---|
| Location → Coarse Location | Third-Party Advertising; Developer's Advertising or Marketing; Analytics; App Functionality | Yes | No | GMA (linked), UMP (app functionality) |
| Identifiers → Device ID | Third-Party Advertising; Developer's Advertising or Marketing; Analytics | Yes | **Yes** | GMA |
| Usage Data → Product Interaction | Third-Party Advertising; Developer's Advertising or Marketing; Analytics; App Functionality | Yes | No | GMA, UMP |
| Usage Data → Advertising Data | Third-Party Advertising; Developer's Advertising or Marketing; Analytics | Yes | No | GMA |
| Diagnostics → Crash Data | Analytics | No | No | GMA |
| Diagnostics → Performance Data | Third-Party Advertising; Developer's Advertising or Marketing; Analytics; App Functionality | No | No | GMA, UMP |
| Diagnostics → Other Diagnostic Data | Third-Party Advertising; Developer's Advertising or Marketing; Analytics | No | No | GMA |

Device ID kuzatish uchun ishlatiladi, shuning uchun ilova ATT ruxsatini so'raydi
(`AppleAdPlatform.swift`, `NSUserTrackingUsageDescription` 3 tilda). Rad etilsa, IDFA ishlatilmaydi.

## Privacy manifest
- `iosApp/iosApp/PrivacyInfo.xcprivacy` — ilova kodi uchun. `NSPrivacyTracking = false`, yig'iladigan
  ma'lumot yo'q.
- Required reason API'lar release framework'dan `nm -u` bilan topilgan:
  - `stat`/`fstat`/`lstat` → File timestamp, sabab `C617.1` (ilova konteyneridagi fayllar);
  - `mach_absolute_time` → System boot time, sabab `35F9.1` (ilova ichidagi vaqt oraliqlari).
- GoogleMobileAds va UMP o'z manifestlari bilan keladi; Xcode ularni privacy report'da birlashtiradi.
  Tekshirish: Xcode → Organizer → archive → "Generate Privacy Report".

## Age Rating
Anketa (Apple'ning yangi tizimi): hamma bandlar **None / No**, faqat:

| Band | Javob |
|---|---|
| Advertising | Yes |
| Parental Controls | No |
| Age Assurance | No |
| Unrestricted Web Access | No |
| User-Generated Content | No |
| Messaging and Chat | No |
| Social Media | No |
| Shared Location | No |
| Gambling / Simulated Gambling / Contests / Loot Boxes | No |
| Violence, Mature Themes, Sexuality, Medical | None |

Apple reytingni javoblardan o'zi hisoblaydi; bunday javoblar bilan natija eng past reyting
bo'ladi (sahifa bo'yicha 4+ reklamani ham o'z ichiga olishi mumkin). Bu ilova mazmuni haqida;
13+ auditoriya — bizning mo'ljalimiz.

## Export compliance
`Info.plist` da `ITSAppUsesNonExemptEncryption = NO`: ilova o'zi shifrlash ishlatmaydi, tarmoq
faqat AdMob SDK'ning HTTPS'i orqali. Shuning uchun har yuklashda savol berilmaydi.

## App Review Information
Sign-in required: **No**. Notes (inglizcha, nusxa olib qo'ying):

> Plumora is an offline match-3 puzzle game. No account or sign-in is needed, and there are no
> in-app purchases. Ads are served by Google AdMob: a banner on the map screen, an occasional
> interstitial after a finished level (from level 8 on), and optional rewarded ads (extra moves after a loss, an extra life on the map, more
> coins after a win). On first launch the app may show Google's consent form (UMP) where required,
> then Apple's App Tracking Transparency prompt. The privacy policy is in the app under
> Settings → Privacy policy. Consent choices can be changed in Settings → Privacy settings when
> the consent form applies.

## iPad
Ilova iPad'da ham ishlaydi (`TARGETED_DEVICE_FAMILY = 1,2`), shuning uchun iPad 13" skrinshotlari
majburiy. Xcode 27 SDK bilan iPadOS 27'da `UIRequiresFullScreen` endi e'tiborsiz qoladi: oyna
o'lchamini foydalanuvchi o'zgartira oladi (Apple TN3192). Layout moslashuvchan, lekin buni iPad'da
qo'lda tekshiring.
