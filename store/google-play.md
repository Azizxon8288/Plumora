# Google Play Console: javoblar loyihasi

Konsoldagi nomlar ingliz tilida qoldirilgan: Play Console interfeysi inglizcha bo'lsa, xuddi shu
so'zlarni ko'rasiz. Javoblar ilovaning haqiqiy kodiga va Google'ning AdMob sahifasiga asoslangan.
Yakuniy javob uchun siz javobgarsiz: konsolda savollar o'zgargan bo'lsa, mantiqni saqlab moslang.

## Store listing (Grow users → Store presence → Main store listing)

| Maydon | Qiymat |
|---|---|
| Default language | English (United States) – en-US |
| Tarjima | Russian – ru-RU (o'zbek tili Play'da yo'q) |
| App name | `listings/en/name.txt`, `listings/ru/name.txt` |
| Short description | `listings/*/play_short_description.txt` |
| Full description | `listings/*/full_description.txt` |
| App icon | `play/icon-512.png` |
| Feature graphic | `play/feature-graphic.png` |
| Phone screenshots | `screenshots.md` dagi 6 ta (kamida 2 ta, tavsiya: 4+ ta, ≥1080 px, 9:16) |
| Tablet screenshots | Ixtiyoriy: 7" va 10" uchun kamida 4 ta, 1080–7680 px |
| App category | Game → Puzzle |
| Contact details | Email (majburiy), Website (app-ads.txt uchun kerak, `app-ads.md`) |
| Privacy policy | `privacy/index.html` joylangan URL |

## App content (Policy and programs → App content)

### Privacy policy
`privacy/index.html` joylangan ochiq URL (PDF emas, geocheklovsiz). Ilova ichida ham bor:
Sozlamalar → Maxfiylik siyosati.

### Ads
"Yes, my app contains ads".

### App access
"All functionality in my app is available without any access restrictions" — login yo'q.

### Advertising ID
- "Does your app use advertising ID?" → **Yes**.
- Purposes: Advertising or marketing; Analytics; Fraud prevention, security, and compliance.
- `com.google.android.gms.permission.AD_ID` ruxsati play-services-ads manifestidan avtomatik
  qo'shiladi (release merged manifest'da tekshirildi).

### Target audience and content
- Target age groups: **13–15, 16–17, 18 and over** (13 yoshgacha emas, CLAUDE.md bo'yicha 13+).
- "Could your store listing unintentionally appeal to children?" → **No**. Ehtiyot bo'ling: rasm
  mevali va yorqin. Google ilovani bolalarni jalb qiladi deb hisoblasa, Families siyosati
  qo'llanadi (faqat sertifikatlangan reklama tarmoqlari). Ikonka, skrinshot va matnlarda bolalarga
  qaratilgan ohang, personaj yoki "bolalar uchun" so'zlari ishlatilmagan.

### Content rating (IARC anketasi)
Kategoriya: **Game**. Kutilgan natija: eng past reyting (PEGI 3 / ESRB Everyone / IARC 3+).

| Savol mavzusi | Javob | Asos |
|---|---|---|
| Violence (zo'ravonlik, qon) | No | Faqat mevalar va bloklar |
| Fear / horror | No | |
| Sexuality, nudity | No | |
| Language (so'kinish) | No | |
| Controlled substances (alkogol, tamaki, giyohvand) | No | |
| Crude humor | No | |
| Gambling: real money / simulated gambling | No | Tasodifiy pullik mukofot yo'q |
| Loot boxes / randomized items for purchase | No | Kundalik sovg'a qat'iy ro'yxat (`ProgressConfig.DAILY_REWARDS`), pullik xarid yo'q |
| Users can interact or exchange content | No | Chat, UGC, multiplayer yo'q |
| Shares user's location with other users | No | |
| Digital purchases (IAP) | No | Tangalar faqat o'yinda olinadi |
| Contains ads | Yes | AdMob |
| Web browser / search engine / news | No | |

### Data safety
Asos: [Google Mobile Ads SDK — Google Play data disclosure](https://developers.google.com/admob/android/privacy/play-data-disclosure)
(SDK 25.6.0, ilovada aynan shu versiya). Sahifa bo'yicha SDK quyidagilarni avtomatik "collects and
shares" qiladi, maqsadlari "advertising, analytics, and fraud prevention". Ilovaning o'z kodi hech
narsa yubormaydi.

**Umumiy savollar**

| Savol | Javob |
|---|---|
| Does your app collect or share any of the required user data types? | Yes |
| Is all of the user data collected by your app encrypted in transit? | Yes (SDK ma'lumotlari TLS bilan uzatiladi) |
| Do you provide a way for users to request that their data is deleted? | No — akkaunt yo'q, dasturchida ma'lumot saqlanmaydi; qurilmadagi ma'lumot ilova o'chirilganda yo'qoladi |
| Account creation | My app does not allow users to create an account |

**Ma'lumot turlari**

| Data type (Play) | Collected | Shared | Ephemeral | Required/optional | Purposes |
|---|---|---|---|---|---|
| Location → Approximate location (IP manzildan) | Yes | Yes | No | Required | Advertising or marketing; Analytics; Fraud prevention, security, and compliance |
| App activity → App interactions (ochish, bosish, video ko'rish) | Yes | Yes | No | Required | o'sha uchta |
| App info and performance → Crash logs | Yes | Yes | No | Required | o'sha uchta |
| App info and performance → Diagnostics (ishga tushish vaqti, hang rate, energiya) | Yes | Yes | No | Required | o'sha uchta |
| Device or other IDs (reklama ID, app set ID) | Yes | Yes | No | Required | o'sha uchta |

UMP (rozilik oynasi) SDK uchun Google'ning alohida Android sahifasini o'qib bo'lmadi (havola Mobile
Ads sahifasiga olib keldi). UMP'ning iOS paketidagi manifest u taxminiy joylashuv, ishlash
ma'lumotlari va ilova bilan ishlashni "App functionality" uchun yig'ishini ko'rsatadi. Bu turlar
yuqorida allaqachon belgilangan; xohlasangiz ularga "App functionality" maqsadini qo'shing.

Javoblar Privacy Policy bilan mos kelishi kerak: siyosat aynan shu turlarni sanaydi.

### Boshqa deklaratsiyalar
Government apps — No; Financial features — No; Health — No; News — No.

## Release
1. Internal testing → AAB yuklang (`./gradlew :androidApp:bundleRelease`, `README.md`).
2. Shaxsiy akkaunt 2023-11-13 dan keyin ochilgan bo'lsa: Closed testing'da kamida **12 tester**
   **14 kun ketma-ket** qatnashishi kerak, keyin "Apply for production".
3. Pricing: Free. Countries: siz tanlaysiz.
