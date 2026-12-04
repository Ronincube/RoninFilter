package net.ronincube.roninfilter;

import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PreLoginEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.slf4j.Logger;

/**
 * RoninFilter - uygunsuz nick denetimi (Velocity).
 *
 * Nicin proxy'de: Bukkit eklentisi oyuncuyu lobiye ALDIKTAN sonra atar,
 * o arada isim TAB listesinde gorunur. PreLoginEvent'te reddedilen oyuncu
 * hicbir backend'e ulasmaz.
 *
 * LibertyBans ile birlikte calisir: bu dinleyici PostOrder.LAST ile calisir
 * ve olay ZATEN reddedilmisse hic dokunmaz, yani gercek bir ban ekrani
 * bizim nick mesajimiz tarafindan ezilmez.
 */
public final class RoninFilter {

    private final ProxyServer proxy;
    private final Logger log;
    private final Path dizin;
    private final Discord discord;

    private Ayarlar ayarlar;
    private Veri veri;

    @Inject
    public RoninFilter(ProxyServer proxy, Logger log, @DataDirectory Path dizin) {
        this.proxy = proxy;
        this.log = log;
        this.dizin = dizin;
        this.discord = new Discord(log);
    }

    @Subscribe
    public void baslat(ProxyInitializeEvent e) {
        veri = new Veri(dizin.resolve("veri.yml"));
        try {
            yenidenYukle();
        } catch (Exception ex) {
            log.error("[RoninFilter] Ayarlar yuklenemedi, eklenti pasif kaldi", ex);
            return;
        }
        CommandMeta meta = proxy.getCommandManager().metaBuilder("roninfilter").plugin(this).build();
        proxy.getCommandManager().register(meta, new Komut(this));
        log.info("[RoninFilter] {} desen, {} temiz isim, {} bekleyen, {} engelli.",
                ayarlar.motor.desenSayisi(), veri.temizSayisi(), veri.bekleyenler().size(), veri.engellenenler().size());
    }

    public void yenidenYukle() throws Exception {
        ayarlar = Ayarlar.yukle(dizin);
        veri.yukle();
    }

    public Ayarlar ayarlar() {
        return ayarlar;
    }

    public Veri veri() {
        return veri;
    }

    public ProxyServer proxy() {
        return proxy;
    }

    public Logger log() {
        return log;
    }

    @Subscribe(order = PostOrder.LAST)
    public void girisOncesi(PreLoginEvent e) {
        if (ayarlar == null || !e.getResult().isAllowed()) return;
        String ad = e.getUsername();
        if (veri.temizMi(ad)) return;

        String ip = "";
        if (e.getConnection().getRemoteAddress() instanceof InetSocketAddress sa && sa.getAddress() != null) {
            ip = sa.getAddress().getHostAddress();
        }

        Veri.Kayit engel = veri.engelliMi(ad);
        if (engel != null) {
            e.setResult(PreLoginEvent.PreLoginComponentResult.denied(kickMesaji()));
            return;
        }

        Motor.Sonuc s = ayarlar.motor.bak(ad);
        if (s.seviye == 0) return;

        boolean engelle = s.seviye >= ayarlar.engellemeEsigi;
        if (engelle) e.setResult(PreLoginEvent.PreLoginComponentResult.denied(kickMesaji()));

        boolean yeni = veri.supheliGordu(ad, s, ip);
        kaydet();

        if (yeni && s.seviye >= ayarlar.bildirimEsigi) bildir(ad, s, ip, engelle);

        log.info("[RoninFilter] {} seviye {} ({}) desen '{}' -> {}",
                ad, s.seviye, s.gevsekEslesme ? "gevsek" : "duz", s.desen, engelle ? "REDDEDILDI" : "supheli listesine alindi");
    }

    // --- eylemler --------------------------------------------------------

    /** Ismi kalici engeller; LibertyBans'a ceza kaydi acar, cevrimiciyse atar. */
    public void banla(String ad, String sebep, String yetkili) {
        veri.engelle(ad, sebep, yetkili);
        kaydet();
        String tamSebep = ayarlar.banSebebi + (sebep.isBlank() ? "" : ": " + sebep);
        if (ayarlar.libertybans) {
            proxy.getCommandManager()
                    .executeImmediatelyAsync(proxy.getConsoleCommandSource(), "ban " + ad + " " + tamSebep)
                    .thenAccept(oldu -> {
                        if (!Boolean.TRUE.equals(oldu)) {
                            log.warn("[RoninFilter] LibertyBans ban komutu calismadi, oyuncu sadece proxy'den atildi: {}", ad);
                            at(ad);
                        }
                    });
        } else {
            at(ad);
        }
    }

    private void at(String ad) {
        proxy.getPlayer(ad).ifPresent(p -> p.disconnect(kickMesaji()));
    }

    public Component kickMesaji() {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(String.join("\n", ayarlar.mesaj));
    }

    public void kaydet() {
        proxy.getScheduler().buildTask(this, () -> {
            try {
                veri.kaydet();
            } catch (Exception ex) {
                log.error("[RoninFilter] veri.yml yazilamadi", ex);
            }
        }).schedule();
    }

    private void bildir(String ad, Motor.Sonuc s, String ip, boolean engelle) {
        List<String[]> alanlar = new ArrayList<>();
        alanlar.add(new String[]{"Nick", "`" + ad + "`", "1"});
        alanlar.add(new String[]{"Seviye", s.seviye + (engelle ? " (reddedildi)" : " (supheli)"), "1"});
        alanlar.add(new String[]{"Eslesen desen", "`" + s.desen + "`" + (s.gevsekEslesme ? " (gizlenmis yazim)" : ""), "0"});
        if (!s.not.isBlank()) alanlar.add(new String[]{"Not", s.not, "0"});
        if (ayarlar.bildirimdeIp && !ip.isBlank()) alanlar.add(new String[]{"IP", "||" + ip + "||", "1"});
        alanlar.add(new String[]{"Ne yapabilirsin",
                "`/roninfilter ban " + ad + "` engelle\n`/roninfilter temiz " + ad + "` yanlis alarm, bir daha sorma", "0"});

        String baslik = engelle ? "Uygunsuz nick reddedildi" : "Supheli nick, karar bekliyor";
        int renk = engelle ? 0xE74C3C : 0xF1C40F;
        discord.gonder(ayarlar.webhook, baslik, renk, alanlar, "RoninFilter");
    }

    public String zaman(long ms) {
        if (ms <= 0) return "-";
        long fark = (System.currentTimeMillis() - ms) / 1000;
        if (fark < 60) return fark + " sn once";
        if (fark < 3600) return (fark / 60) + " dk once";
        if (fark < 86400) return (fark / 3600) + " sa once";
        return (fark / 86400) + " gun once";
    }

    public static String kucuk(String s) {
        return s.toLowerCase(Locale.ROOT);
    }
}
