# RoninFilter

Uygunsuz kullanıcı adlarını **giriş anından önce** yakalayan Velocity eklentisi.
Türkçe ve İngilizce küfür, hakaret, ayrımcılık ve leet yazımı (`4nt1_G4y`) tanır.

> **English summary:** A Velocity plugin that blocks offensive usernames at `PreLoginEvent`,
> before the player reaches any backend. Tuned for Turkish servers (Turkish profanity,
> leetspeak, Turkish-locale pitfalls) with a two-stage "block / report to staff" model.

Eylül 2026'dan beri Türk bir Minecraft ağında ([Ronincube](https://ronincube.net)) canlıda çalışıyor.

## Neden

Hazır eklentiler (NameFilter, AntiName, NameBlock...) genelde
`isim.toLowerCase().contains("kelime")` yapar, Bukkit tarafında çalışır ve leet yazımı görmez.

- **Proxy'de çalışır.** Bukkit eklentisi oyuncuyu sunucuya *aldıktan sonra* atar; o arada isim TAB
  listesinde görünür. `PreLoginEvent`'te reddedilen oyuncu hiçbir backend'e ulaşmaz.
- **İki aşamalı karar.** Açık hakaret reddedilir; şüpheli olan girer ama yetkiliye bildirilir.
  Yanlış ban yerine insan kararı.
- **Türkçe için ayarlı.** `oynayarak`, `Karisik`, `eksiktir`, `adamcik` gibi masum kelimelere takılmaz
  (aşağıda "tuzaklar").

## Nasıl karar verir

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

## Kurulum

1. [Releases](../../releases) sayfasından jar'ı indir, Velocity'nin `plugins/` klasörüne koy (Velocity 3.4+ , Java 21+).
2. Proxy'yi başlat. `plugins/roninfilter/` altında `config.yml` ve `desenler.yml` oluşur.
3. `desenler.yml`'de `sunucuadi` geçen satırları kendi sunucu adınla değiştir.
4. **Önemli:** mevcut oyuncularını `/roninfilter temiz <isim>` ile temiz listeye al. Filtre böylece
   yalnız yeni gelenlere işler.
5. İstersen `config.yml`'e yetkili kanalının Discord webhook adresini yaz.
6. `/roninfilter yenile`.

## Komutlar

`/roninfilter` (izinler: `roninfilter.gor` görmek, `roninfilter.yonet` karar vermek)

```
liste                  karar bekleyen şüpheli isimler
dene <isim>            bir ismi denetimden geçir, neden takıldığını göster
engelliler             engellenmiş isimler
durum                  özet
temiz <isim>           yanlış alarm, bir daha sorma
ban <isim> [sebep]     kalıcı engelle (+ konsoldan ban komutu)
kaldir <isim>          bütün listelerden çıkar
yenile                 desenleri ve ayarları yeniden oku
```

## Ban eklentileriyle ilişki (LibertyBans vb.)

- Dinleyici `PostOrder.LAST` ile çalışır ve olay **zaten reddedilmişse dokunmaz**. Gerçek bir ban
  ekranı bu eklentinin mesajıyla ezilmez.
- `/roninfilter ban` konsoldan `ban <isim> <sebep>` çalıştırır; ceza geçmişine girer.
  Ban eklentisi hiç oynamamış bir ismi tanımıyorsa ("bulunamadı") kayıt düşmez, ama engel yine
  çalışır: isim RoninFilter'ın kendi engelli listesindedir ve girişte reddedilir.
- `config.yml` → `libertybans: false` ile ban komutu hiç gönderilmez.

## Desen eklemek

Desenler Java regex'idir, küçük harf `a-z0-9` dizisine uygulanır. Kurallar `desenler.yml`'nin başında.
Desen değiştirdikten sonra testleri çalıştır:

```bash
./gradlew test
```

İki test var: `test-kotu.txt`'teki isimlerin beklenen seviyede yakalanması ve `test-masum.txt`'teki
(daha önce yanlış alarm vermiş) isimlerin takılmaması. Testler eklentinin canlı motorunu kullanır.

Elle denemek için: `/roninfilter dene <isim>` ya da

```bash
echo "Ant1_G4y" | java -cp build/libs/RoninFilter-*.jar:velocity.jar net.ronincube.roninfilter.Deneme src/main/resources/desenler.yml
```

## Testlerin yakaladığı gerçek tuzaklar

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

## Derleme

```bash
./gradlew build      # jar: build/libs/RoninFilter-<sürüm>.jar
```

## Geliştirme notu

Bu eklenti [Claude](https://claude.ai) (Anthropic) ile birlikte geliştirildi. Kararlar, desen
seçimi ve canlı sunucudaki testler Ronincube ekibine aittir.

## Lisans

[MIT](LICENSE)
