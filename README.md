# RoninFilter

Uygunsuz kullanıcı adlarını **giriş anından önce** yakalayan Velocity eklentisi. Türkçe için ayarlı,
leet yazımını (`h3ll0` gibi) tanır.

> **English:** A Velocity plugin that blocks offensive usernames at `PreLoginEvent`, before the player
> reaches any backend. Tuned for Turkish.

Eylül 2026'dan beri [Ronincube](https://ronincube.net) ağında canlıda.

## Özellikler

- **Proxy'de çalışır:** reddedilen oyuncu hiçbir sunucuya ulaşmaz, adı TAB listesinde bile görünmez.
- **Üç seviye:** açık olanı reddeder, şüpheliyi içeri alıp yetkiliye bildirir, gerisini yalnız kaydeder.
- **Yanlış alarma dikkat:** `oynayarak`, `Karisik`, `eksiktir` gibi masum kelimelere takılmaz.
- **Discord bildirimi** ve isteğe bağlı ban eklentisi (LibertyBans vb.) kaydı.

## Kurulum

1. [Releases](../../releases) sayfasından jar'ı indir, Velocity'nin `plugins/` klasörüne koy (Velocity 3.4+, Java 21+).
2. Proxy'yi başlat; `plugins/roninfilter/` altında `config.yml` ve `desenler.yml` oluşur.
3. `desenler.yml`'de `sunucuadi` geçen satırları kendi sunucu adınla değiştir.
4. Mevcut oyuncularını `/roninfilter temiz <isim>` ile temiz listeye al.
5. İstersen `config.yml`'e Discord webhook adresini yaz, sonra `/roninfilter yenile`.

## Komutlar

`/roninfilter` (izinler: `roninfilter.gor`, `roninfilter.yonet`)

| komut | ne yapar |
|---|---|
| `liste` | karar bekleyen şüpheli isimler |
| `dene <isim>` | ismi denetimden geçirir, neden takıldığını gösterir |
| `temiz <isim>` | yanlış alarm, bir daha sorma |
| `ban <isim> [sebep]` | kalıcı engel |
| `kaldir <isim>` | bütün listelerden çıkar |
| `engelliler`, `durum`, `yenile` | engelli liste, özet, yeniden yükle |

## Desen eklemek

Desenler `desenler.yml`'de, Java regex. Nasıl çalıştığı ve dikkat edilecekler:
[docs/desenler.md](docs/desenler.md). Değişiklikten sonra `./gradlew test` çalıştır.

## Derleme

```bash
./gradlew build      # build/libs/RoninFilter-<sürüm>.jar
```

## Not

[Claude](https://claude.ai) (Anthropic) ile birlikte geliştirildi. Lisans: [MIT](LICENSE).
