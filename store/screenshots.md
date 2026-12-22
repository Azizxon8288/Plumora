# 6 ta skrinshot ssenariysi

## Qanday olish
- **Toza kadr:** samolyot rejimini yoqing. O'yin oflayn ishlaydi, reklama yuklanmaydi va xaritada
  banner chiqmaydi. Debug build'dagi "Test Ad" yozuvli banner skrinshotga tushmasin.
- **Tizim paneli:** soat 9:41, to'liq batareya, bildirishnomalarsiz.
  - Android: Developer options → System UI demo mode.
  - iOS Simulator: `xcrun simctl status_bar booted override --time 9:41 --batteryLevel 100`.
- **Til:** har bir do'kon tili uchun alohida to'plam oling: en (asosiy) va ru. O'zbek tilida
  listing yo'q.
- **Yozuv:** pastdagi qisqa sarlavhalarni rasm ustiga qo'yish ixtiyoriy. Play talabi: yozuv kadrning
  20 foizidan oshmasin.
- **Ikki marta yuklash shart emas:** App Store eng katta o'lchamdan kichiklarini o'zi yasaydi,
  agar UI bir xil bo'lsa.

## O'lchamlar (2026-12-22 da tekshirilgan)

| Do'kon | Qurilma | O'lcham (portret) | Soni |
|---|---|---|---|
| Google Play | Telefon | 9:16 yoki uzunroq (tomonlar nisbati ≤ 2.3), har tomoni 320–3840 px; tavsiya 1080×1920 yoki 1080×2400 | 2–8 (o'yinlar uchun tavsiya ≥ 3, ≥1080 px) |
| Google Play | Planshet (ixtiyoriy) | 1080–7680 px, 9:16 | ≥ 4 |
| App Store | iPhone 6.9" (masalan, iPhone Pro Max simulyatori) | 1320×2868 (yoki 1290×2796, 1260×2736) | 1–10 |
| App Store | iPad 13" (iPad Pro 13" simulyatori) — ilova iPad'da ishlagani uchun majburiy | 2064×2752 (yoki 2048×2732) | 1–10 |

Format: PNG yoki JPEG, alfa kanalsiz. iOS Simulator'da `Cmd+S` simulyatorning to'liq o'lchamida
saqlaydi.

## Kadrlar

| # | Ekran va holat | Qanday tayyorlash | Sarlavha (en / ru / uz) |
|---|---|---|---|
| 1 | Xarita (bog' yo'li): o'tilgan levellar yulduzlari va joriy level toshi | 10–12 levelni o'ting, xaritani joriy levelga aylantiring | Find your way through an Eastern garden / Пройдите восточный сад / Sharqona bogʻ boʻylab |
| 2 | O'yin taxtasi: 3 ta bir xil meva qatorga terilish arafasida, tepada maqsadlar | 6–9-levellardan biri (mevalarni yig'ish), birinchi yurishdan oldin | Match three or more fruits / Собирайте три и больше / Uch va undan koʻp mevani tering |
| 3 | Maxsus donalar: taxtada raketa va bomba, iloji bo'lsa kamalak | 2–5-levellar (tutorial) yoki istalgan level: maxsus dona hosil bo'lgach kadrni oling | Rockets, bombs and rainbows / Ракеты, бомбы и радуги / Raketa, bomba va kamalak |
| 4 | Muz va qutilar: muzli kataklar va qutilar ko'rinib turgan taxta | Muz 6-leveldan, qutilar 16-leveldan, zanjirlar 31-leveldan boshlanadi; 16+ leveldan birini oling | Break ice and crates / Разбивайте лёд и ящики / Muz va qutilarni sindiring |
| 5 | Olti meva: har biri rangi va shakli bilan farq qiladi | 6 rangli levelda taxtaning to'liq kadri; sarlavha shakllarga urg'u beradi | Six fruits, six shapes / Шесть фруктов — шесть форм / Olti meva — olti shakl |
| 6 | G'alaba oynasi: 3 yulduz va tangalar | Levelni 3 yulduz bilan yuting, natija oynasi chiqqanda oling (reklama tugmalari samolyot rejimida yashirin) | Win stars, coins and daily gifts / Звёзды, монеты и подарки / Yulduz, tanga va kundalik sovgʻa |

Skrinshotlarda boshqa o'yinlar nomi, belgisi yoki "Candy/Crush/Saga" so'zlari bo'lmasin.
