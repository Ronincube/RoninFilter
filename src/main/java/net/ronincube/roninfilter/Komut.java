package net.ronincube.roninfilter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/** /roninfilter - supheli nickleri gorme ve karara baglama. */
public final class Komut implements SimpleCommand {

    private static final String ON = "&cꜰiʟᴛʀᴇ &8» &f";
    private static final List<String> ALT = List.of(
            "liste", "engelliler", "dene", "durum", "temiz", "ban", "kaldir", "yenile");

    private final RoninFilter eklenti;

    public Komut(RoninFilter eklenti) {
        this.eklenti = eklenti;
    }

    private static void yaz(CommandSource k, String metin) {
        k.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(metin));
    }

    private static boolean yonetebilir(CommandSource k) {
        return k.hasPermission("roninfilter.yonet");
    }

    @Override
    public boolean hasPermission(Invocation inv) {
        return inv.source().hasPermission("roninfilter.gor") || inv.source().hasPermission("roninfilter.yonet");
    }

    @Override
    public void execute(Invocation inv) {
        CommandSource k = inv.source();
        String[] a = inv.arguments();
        if (a.length == 0) {
            yardim(k);
            return;
        }
        String alt = a[0].toLowerCase(Locale.ROOT);
        switch (alt) {
            case "liste" -> liste(k);
            case "engelliler" -> engelliler(k);
            case "durum" -> durum(k);
            case "dene" -> dene(k, a);
            case "temiz" -> temiz(k, a);
            case "ban" -> ban(k, a);
            case "kaldir", "kaldır" -> kaldir(k, a);
            case "yenile" -> yenile(k);
            default -> yardim(k);
        }
    }

    private void yardim(CommandSource k) {
        yaz(k, "");
        yaz(k, "&c&lRONINFILTER &8| &7uygunsuz nick denetimi");
        yaz(k, "&8 • &f/roninfilter liste &8- &7karar bekleyen supheli nickler");
        yaz(k, "&8 • &f/roninfilter dene <isim> &8- &7bir ismi denetimden gecir");
        yaz(k, "&8 • &f/roninfilter engelliler &8- &7engellenmis nickler");
        yaz(k, "&8 • &f/roninfilter durum &8- &7ozet");
        if (yonetebilir(k)) {
            yaz(k, "&8 • &f/roninfilter temiz <isim> &8- &7yanlis alarm, bir daha sorma");
            yaz(k, "&8 • &f/roninfilter ban <isim> [sebep] &8- &7kalici engelle + ceza kaydi");
            yaz(k, "&8 • &f/roninfilter kaldir <isim> &8- &7butun kayitlardan cikar");
            yaz(k, "&8 • &f/roninfilter yenile &8- &7desenleri yeniden oku");
        }
        yaz(k, "");
    }

    private void liste(CommandSource k) {
        List<Veri.Kayit> hepsi = eklenti.veri().bekleyenler();
        hepsi.sort((x, y) -> y.seviye != x.seviye ? y.seviye - x.seviye : Long.compare(y.son, x.son));
        if (hepsi.isEmpty()) {
            yaz(k, ON + "&7Karar bekleyen nick yok.");
            return;
        }
        yaz(k, "");
        yaz(k, "&c&lKARAR BEKLEYEN NICKLER &8(" + hepsi.size() + ")");
        int esik = eklenti.ayarlar().engellemeEsigi;
        for (Veri.Kayit ky : hepsi) {
            String durum = ky.seviye >= esik ? "&creddediliyor" : "&eoynuyor";
            yaz(k, "&8 • &f" + ky.ad + " &8[&7sv" + ky.seviye + "&8] " + durum
                    + " &8| &7" + ky.desen + " &8| &7" + ky.sayi + " deneme, " + eklenti.zaman(ky.son));
            if (!ky.not.isBlank()) yaz(k, "&8     " + ky.not);
        }
        yaz(k, "&7Karar: &f/roninfilter ban <isim> &7ya da &f/roninfilter temiz <isim>");
        yaz(k, "");
    }

    private void engelliler(CommandSource k) {
        List<Veri.Kayit> hepsi = eklenti.veri().engellenenler();
        if (hepsi.isEmpty()) {
            yaz(k, ON + "&7Engellenmis nick yok.");
            return;
        }
        yaz(k, "");
        yaz(k, "&c&lENGELLENMIS NICKLER &8(" + hepsi.size() + ")");
        for (Veri.Kayit ky : hepsi) {
            yaz(k, "&8 • &f" + ky.ad + " &8| &7" + (ky.sebep.isBlank() ? "sebep yazilmamis" : ky.sebep)
                    + " &8| &7" + (ky.yetkili.isBlank() ? "-" : ky.yetkili) + ", " + eklenti.zaman(ky.son));
        }
        yaz(k, "");
    }

    private void durum(CommandSource k) {
        Ayarlar ay = eklenti.ayarlar();
        yaz(k, "");
        yaz(k, "&c&lRONINFILTER DURUM");
        yaz(k, "&8 • &7Desen: &f" + ay.motor.desenSayisi());
        yaz(k, "&8 • &7Temiz isim: &f" + eklenti.veri().temizSayisi());
        yaz(k, "&8 • &7Karar bekleyen: &f" + eklenti.veri().bekleyenler().size());
        yaz(k, "&8 • &7Engelli: &f" + eklenti.veri().engellenenler().size());
        yaz(k, "&8 • &7Engelleme esigi: &fseviye " + ay.engellemeEsigi
                + " &8| &7bildirim: &fseviye " + ay.bildirimEsigi);
        yaz(k, "&8 • &7Discord bildirimi: &f" + (ay.webhook.isBlank() ? "kapali" : "acik")
                + " &8| &7LibertyBans: &f" + (ay.libertybans ? "acik" : "kapali"));
        yaz(k, "");
    }

    private void dene(CommandSource k, String[] a) {
        if (a.length < 2) {
            yaz(k, ON + "&7Kullanim: &f/roninfilter dene <isim>");
            return;
        }
        String ad = a[1];
        Motor.Sonuc s = eklenti.ayarlar().motor.bak(ad);
        yaz(k, "");
        yaz(k, "&c&lDENEME &8| &f" + ad);
        yaz(k, "&8 • &7duz bicim: &f" + s.duzBicim);
        yaz(k, "&8 • &7gevsek bicim: &f" + s.gevsekBicim);
        boolean temiz = eklenti.veri().temizMi(ad);
        boolean engelli = eklenti.veri().engelliMi(ad) != null;
        if (s.seviye > 0) {
            yaz(k, "&8 • &7Seviye: &f" + s.seviye + " &8(" + (s.gevsekEslesme ? "gizlenmis yazim, bir seviye dusuruldu" : "acik yazim") + "&8)");
            yaz(k, "&8 • &7Desen: &f" + s.desen + " &8| &7" + s.not);
        }
        // Listeler desenlerden ONCE bakildigi icin sonuc satiri onlara gore yazilir,
        // yoksa temiz listesindeki bir isim icin "supheli" yaziyor gibi gorunuyor.
        if (temiz) {
            yaz(k, "&8 • &aSonuc: temiz listesinde. Desen ne derse desin denetime girmez.");
        } else if (engelli) {
            yaz(k, "&8 • &cSonuc: engelli listesinde, girisi reddedilir.");
        } else if (s.seviye == 0) {
            yaz(k, "&8 • &aSonuc: temiz, hicbir desene takilmiyor.");
        } else if (s.seviye >= eklenti.ayarlar().engellemeEsigi) {
            yaz(k, "&8 • &cSonuc: giris reddedilir.");
        } else if (s.seviye >= eklenti.ayarlar().bildirimEsigi) {
            yaz(k, "&8 • &eSonuc: supheli. Oyuncu girer, yetkiliye bildirilir.");
        } else {
            yaz(k, "&8 • &7Sonuc: sadece kayit. Engel yok, bildirim yok.");
        }
        yaz(k, "");
    }

    private void temiz(CommandSource k, String[] a) {
        if (!yonetebilir(k)) {
            yaz(k, ON + "&cBunun icin yetkin yok.");
            return;
        }
        if (a.length < 2) {
            yaz(k, ON + "&7Kullanim: &f/roninfilter temiz <isim>");
            return;
        }
        eklenti.veri().temizle(a[1], kim(k));
        eklenti.kaydet();
        yaz(k, ON + "&a" + a[1] + " &7temiz listesine alindi, bir daha bildirilmeyecek.");
    }

    private void ban(CommandSource k, String[] a) {
        if (!yonetebilir(k)) {
            yaz(k, ON + "&cBunun icin yetkin yok.");
            return;
        }
        if (a.length < 2) {
            yaz(k, ON + "&7Kullanim: &f/roninfilter ban <isim> [sebep]");
            return;
        }
        String sebep = a.length > 2 ? String.join(" ", Arrays.copyOfRange(a, 2, a.length)) : "";
        eklenti.banla(a[1], sebep, kim(k));
        yaz(k, ON + "&c" + a[1] + " &7kalici engellendi. Bu nickle bir daha girilemez.");
    }

    private void kaldir(CommandSource k, String[] a) {
        if (!yonetebilir(k)) {
            yaz(k, ON + "&cBunun icin yetkin yok.");
            return;
        }
        if (a.length < 2) {
            yaz(k, ON + "&7Kullanim: &f/roninfilter kaldir <isim>");
            return;
        }
        boolean oldu = eklenti.veri().unut(a[1]);
        eklenti.kaydet();
        yaz(k, ON + (oldu ? "&a" + a[1] + " &7butun listelerden cikarildi." : "&7" + a[1] + " zaten hicbir listede yok."));
    }

    private void yenile(CommandSource k) {
        if (!yonetebilir(k)) {
            yaz(k, ON + "&cBunun icin yetkin yok.");
            return;
        }
        try {
            eklenti.yenidenYukle();
            yaz(k, ON + "&aYuklendi. &7" + eklenti.ayarlar().motor.desenSayisi() + " desen.");
        } catch (Exception ex) {
            yaz(k, ON + "&cYuklenemedi: " + ex.getMessage());
            eklenti.log().error("[RoninFilter] yenile basarisiz", ex);
        }
    }

    private static String kim(CommandSource k) {
        return k instanceof com.velocitypowered.api.proxy.Player p ? p.getUsername() : "konsol";
    }

    @Override
    public List<String> suggest(Invocation inv) {
        String[] a = inv.arguments();
        if (a.length == 0) return ALT;
        if (a.length == 1) {
            String on = a[0].toLowerCase(Locale.ROOT);
            return ALT.stream().filter(s -> s.startsWith(on)).collect(Collectors.toList());
        }
        if (a.length == 2) {
            String alt = a[0].toLowerCase(Locale.ROOT);
            String on = a[1].toLowerCase(Locale.ROOT);
            List<String> adlar = new ArrayList<>();
            if (alt.equals("ban") || alt.equals("temiz") || alt.equals("dene")) {
                for (Veri.Kayit ky : eklenti.veri().bekleyenler()) adlar.add(ky.ad);
            }
            if (alt.equals("kaldir")) {
                for (Veri.Kayit ky : eklenti.veri().engellenenler()) adlar.add(ky.ad);
                for (Veri.Kayit ky : eklenti.veri().bekleyenler()) adlar.add(ky.ad);
            }
            return adlar.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith(on)).collect(Collectors.toList());
        }
        return List.of();
    }
}
