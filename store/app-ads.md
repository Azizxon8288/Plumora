# AdMob app-ads.txt

`app-ads.txt` reklama sotib oluvchilarga Plumora reklamasini faqat sizning AdMob akkauntingiz
sotishini tasdiqlaydi. Usiz AdMob ogohlantiradi va daromad kamayishi mumkin.
Manba: [AdMob Help: Set up an app-ads.txt file](https://support.google.com/admob/answer/9363762)
(2026-12-22 da o'qilgan).

## Qadamlar
1. **Sayt.** Developer website kerak: o'z domeningiz yoki GitHub Pages / Firebase Hosting.
   Privacy Policy (`privacy/index.html`) shu saytda tursa, ikkala ish bitta joyda bo'ladi.
2. **Saytni do'konlarga yozing:**
   - Google Play: Grow users → Store presence → Store settings → Store listing contact details →
     Website.
   - App Store: version sahifasidagi Marketing URL.
   AdMob saytni shu yerdan topadi.
3. **Fayl qatori.** AdMob → Apps → app-ads.txt → "How to set up app-ads.txt" dagi shaxsiy qatorni
   nusxalang va o'zgartirmasdan qo'ying. Ko'rinishi: `google.com, pub-0000000000000000, DIRECT`;
   unda sizning publisher ID'ingiz turadi, ba'zan oxirida yana bitta maydon bo'ladi.
4. **Joylash.** Faylni saytning ildiziga qo'ying, ya'ni `https://SIZNING-SAYTINGIZ/app-ads.txt`
   ochilishi kerak. Qoidalar:
   - AdMob avval `https://`, keyin `http://` manzilni tekshiradi;
   - `www.` va `m.` olib tashlanadi, bitta subdomen darajasigacha qaraladi;
   - redirect mumkin.
5. **Tekshirish.** AdMob crawler 24 soatgacha tekshiradi. Tezlatish uchun: AdMob → Apps →
   app-ads.txt → ilova qatorini oching → "Check for updates".
6. **Holat.** O'sha sahifada "Verified" chiqishi kerak. Har ikki platformadagi ilova (Android va
   iOS) bir xil saytni ko'rsatsa, bitta fayl ikkalasiga ham yetadi.

GitHub Pages'da domen `foydalanuvchi.github.io` bo'lsa, fayl repozitoriy nomli papkada emas,
domen ildizida bo'lishi kerak. Buning uchun `foydalanuvchi.github.io` nomli repozitoriy kerak.
