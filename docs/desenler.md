# Desen yazma rehberi

Bu sayfa filtrenin nasıl karar verdiğini ve desen yazarken bilinmesi gerekenleri anlatır.
Doğası gereği küfür ve hakaret örnekleri içerir.

## Karar biçimi

Her isim iki biçimde denetlenir:

| biçim | ne yapar | örnek |
|---|---|---|
| düz | küçük harf, yalnız `a-z0-9` | `Ant1_G4y` → `ant1g4y` |
| gevşek | düz + leet çevrimi + kalan rakamlar silinir + aynı harfin tekrarı teke iner | `ant1g4y` → `antigay` |

- Desen **düz** biçimde eşleşirse → desenin kendi seviyesi
- Desen **yalnız gevşek** biçimde eşleşirse → seviye **bir eksik**

| seviye | sonuç |
|---|---|
| 3 | giriş reddedilir + Discord bildirimi |
| 2 | oyuncu girer, şüpheli listesine yazılır + Discord bildirimi |
| 1 | yalnız kayıt (sessiz izleme) |

Gevşek eşleşmede seviyeyi düşürmemek denendi ve geri alındı: `xXKimseXx` → `xkimsex` → `sex`,
`Kafa99` → `kafag` → `fag`, `Eksik34` → `eksikea` → `sike`. Bir eksiltme kuralı bu
normalleştirme gürültüsünü emmek için var.

## Ölçülerek bulunan tuzaklar

Hepsi ilk yazımda vardı, hepsi ölçülerek bulundu:

* **`yarak` = `-yarak` ulaci.** `oynayarak`, `koyarak`, `atlayarak`,
  `sayarak`... hepsi otomatik ban yiyordu. Ulac her zaman unluden sonra
  gelir, kufur gelmez -> `(?<![aeiou])yar+ak`.
* **`kari` + `sik` = KARISIK.** `Karisik` otomatik ban aliyordu. `kari`
  bilesik gruptan cikarildi, sadece `kari(tokat|dov|katil|dusman)` kaldi.
* **`siktir` = `eksiktir`.** -> `(?<!ek)siktir`
* **`sike` = ŞİKE** (mac sikesi). Kufur degil; ustelik `...si`+`kendi`
  birlesmelerine takiliyordu. Bare desen silindi, yerine `siker(im|iz|...)`,
  `sikeyim`, `sikece[kg]` geldi.
* **`amcik` = `adamcik` / `aksamcik` / `bayramcik`** kucultme eki. Ortada
  gecerse seviye 2, sadece basta seviye 3.
* **`...si` + `kendi/kerem/kimse` birlesmeleri**: `hepsikerem` -> `siker`,
  `hepsikimin` -> `sikim`. Hepsine komsu harf sarti kondu.
* **`sikil` / `sikti` / `sikis`**: sohbette ezici cogunlukla `sikildim`,
  `eksikti`, `sikistim`. Seviye 1'e indirildi.
* **`Peacock` -> `cock`, `Sexton` -> `sex`, `Kirov` -> `kiro`,
  `iside` -> `isid`, `anlamina` -> `amina`, `almicaksanazi` -> `nazi`.**
* **`rum`** etnik listeden cikarildi: `durum`, `forum`, `yorum`.
* **`kurt`** etnik listeden cikarildi ve seviye 2'ye alindi: hayvan adi.
* **Locale tuzagi**: `toLowerCase()` Turkce locale'de `I` -> `ı` yapar ve
  desenler sessizce kacar. Motor her yerde `Locale.ROOT` kullaniyor.
