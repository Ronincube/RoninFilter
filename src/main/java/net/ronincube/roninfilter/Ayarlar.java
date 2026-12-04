package net.ronincube.roninfilter;

import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.yaml.snakeyaml.Yaml;

/** config.yml + desenler.yml okur. Ikisi de yoksa jar icinden kopyalanir. */
public final class Ayarlar {

    public int engellemeEsigi = 3;
    public int bildirimEsigi = 2;
    public String webhook = "";
    public boolean libertybans = true;
    public boolean bildirimdeIp = true;
    public String banSebebi = "Uygunsuz nick";
    public List<String> mesaj = new ArrayList<>();
    public Motor motor = new Motor(List.of());

    public static Ayarlar yukle(Path dizin) throws Exception {
        Files.createDirectories(dizin);
        kopyala(dizin, "config.yml");
        kopyala(dizin, "desenler.yml");

        Ayarlar a = new Ayarlar();
        Map<String, Object> c = oku(dizin.resolve("config.yml"));
        a.engellemeEsigi = sayi(c.get("engelleme-esigi"), 3);
        a.bildirimEsigi = sayi(c.get("bildirim-esigi"), 2);
        a.webhook = metin(c.get("discord-webhook"), "");
        a.libertybans = c.get("libertybans") == null || Boolean.TRUE.equals(c.get("libertybans"));
        a.bildirimdeIp = c.get("bildirimde-ip") == null || Boolean.TRUE.equals(c.get("bildirimde-ip"));
        a.banSebebi = metin(c.get("ban-sebebi"), "Uygunsuz nick");
        Object m = c.get("mesaj");
        if (m instanceof List<?> l) for (Object o : l) a.mesaj.add(String.valueOf(o));
        if (a.mesaj.isEmpty()) a.mesaj.add("&cUygunsuz nick.");

        Map<String, Object> d = oku(dizin.resolve("desenler.yml"));
        List<Motor.Desen> desenler = new ArrayList<>();
        Object ham = d.get("desenler");
        if (ham instanceof List<?> l) {
            for (Object o : l) {
                if (!(o instanceof Map<?, ?> mp)) continue;
                int seviye = sayi(mp.get("seviye"), 0);
                String desen = metin(mp.get("desen"), "");
                if (seviye < 1 || desen.isEmpty()) continue;
                desenler.add(new Motor.Desen(seviye, desen, metin(mp.get("not"), "")));
            }
        }
        a.motor = new Motor(desenler);
        return a;
    }

    /** Sadece test araci icin: tek basina desen dosyasindan motor kurar. */
    public static Motor sadeceMotor(Path desenDosyasi) throws Exception {
        Map<String, Object> d = oku(desenDosyasi);
        List<Motor.Desen> desenler = new ArrayList<>();
        for (Object o : (List<?>) d.get("desenler")) {
            Map<?, ?> mp = (Map<?, ?>) o;
            desenler.add(new Motor.Desen(sayi(mp.get("seviye"), 0), metin(mp.get("desen"), ""), metin(mp.get("not"), "")));
        }
        return new Motor(desenler);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> oku(Path p) throws Exception {
        try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            Object o = new Yaml().load(r);
            return o instanceof Map ? (Map<String, Object>) o : Map.of();
        }
    }

    private static void kopyala(Path dizin, String ad) throws Exception {
        Path hedef = dizin.resolve(ad);
        if (Files.exists(hedef)) return;
        try (InputStream in = Ayarlar.class.getResourceAsStream("/" + ad)) {
            if (in != null) Files.copy(in, hedef);
        }
    }

    private static int sayi(Object o, int v) {
        return o instanceof Number n ? n.intValue() : v;
    }

    private static String metin(Object o, String v) {
        return o == null ? v : String.valueOf(o);
    }
}
