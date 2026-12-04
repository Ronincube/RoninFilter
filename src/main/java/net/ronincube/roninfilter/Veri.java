package net.ronincube.roninfilter;

import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

/**
 * veri.yml - eklentinin hatirladigi uc liste.
 *   temiz     : yetkilinin onayladigi isimler. Bir daha hic bakilmaz.
 *   beklemede : supheli isimler. Oyuncu GIRDI, yetkili karar verecek.
 *   engelli   : yetkilinin elle engelledigi isimler. Giris reddedilir.
 * Anahtarlar kucuk harftir; gorunen ad kaydin icinde durur.
 */
public final class Veri {

    public static final class Kayit {
        public String ad = "";
        public int seviye;
        public String desen = "";
        public String not = "";
        public String ip = "";
        public long ilk;
        public long son;
        public int sayi;
        public String yetkili = "";
        public String sebep = "";
    }

    private final Path dosya;
    private final Map<String, Kayit> beklemede = new LinkedHashMap<>();
    private final Map<String, Kayit> engelli = new LinkedHashMap<>();
    private final Map<String, String> temiz = new LinkedHashMap<>();

    public Veri(Path dosya) {
        this.dosya = dosya;
    }

    private static String anahtar(String ad) {
        return ad.toLowerCase(Locale.ROOT);
    }

    public synchronized boolean temizMi(String ad) {
        return temiz.containsKey(anahtar(ad));
    }

    public synchronized Kayit engelliMi(String ad) {
        return engelli.get(anahtar(ad));
    }

    /** Supheliyi kaydeder. Bu isim ilk defa goruluyorsa true doner (bildirim icin). */
    public synchronized boolean supheliGordu(String ad, Motor.Sonuc s, String ip) {
        String k = anahtar(ad);
        Kayit ky = beklemede.get(k);
        boolean yeni = ky == null;
        if (yeni) {
            ky = new Kayit();
            ky.ad = ad;
            ky.ilk = System.currentTimeMillis();
            beklemede.put(k, ky);
        }
        ky.seviye = Math.max(ky.seviye, s.seviye);
        ky.desen = s.desen;
        ky.not = s.not;
        ky.ip = ip;
        ky.son = System.currentTimeMillis();
        ky.sayi++;
        return yeni;
    }

    public synchronized void engelle(String ad, String sebep, String yetkili) {
        String k = anahtar(ad);
        Kayit ky = beklemede.remove(k);
        if (ky == null) {
            ky = new Kayit();
            ky.ad = ad;
            ky.ilk = System.currentTimeMillis();
        }
        ky.sebep = sebep;
        ky.yetkili = yetkili;
        ky.son = System.currentTimeMillis();
        temiz.remove(k);
        engelli.put(k, ky);
    }

    public synchronized void temizle(String ad, String yetkili) {
        String k = anahtar(ad);
        beklemede.remove(k);
        engelli.remove(k);
        temiz.put(k, ad + " (" + yetkili + ")");
    }

    /** Engeli ya da temiz kaydini kaldirir. Kaldirilan varsa true. */
    public synchronized boolean unut(String ad) {
        String k = anahtar(ad);
        return beklemede.remove(k) != null | engelli.remove(k) != null | temiz.remove(k) != null;
    }

    public synchronized List<Kayit> bekleyenler() {
        return new ArrayList<>(beklemede.values());
    }

    public synchronized List<Kayit> engellenenler() {
        return new ArrayList<>(engelli.values());
    }

    public synchronized int temizSayisi() {
        return temiz.size();
    }

    /** Kurulusta mevcut oyuncularin hepsini temiz listesine yazar. */
    public synchronized int topluTemizle(List<String> adlar, String kim) {
        int n = 0;
        for (String ad : adlar) {
            if (temiz.putIfAbsent(anahtar(ad), ad + " (" + kim + ")") == null) n++;
        }
        return n;
    }

    // --- disk ------------------------------------------------------------

    @SuppressWarnings("unchecked")
    public synchronized void yukle() throws Exception {
        beklemede.clear();
        engelli.clear();
        temiz.clear();
        if (!Files.exists(dosya)) return;
        Object o;
        try (var r = Files.newBufferedReader(dosya, StandardCharsets.UTF_8)) {
            o = new Yaml().load(r);
        }
        if (!(o instanceof Map)) return;
        Map<String, Object> kok = (Map<String, Object>) o;
        haritaOku(kok.get("beklemede"), beklemede);
        haritaOku(kok.get("engelli"), engelli);
        Object t = kok.get("temiz");
        if (t instanceof Map<?, ?> tm) {
            for (Map.Entry<?, ?> e : tm.entrySet()) temiz.put(String.valueOf(e.getKey()), String.valueOf(e.getValue()));
        }
    }

    @SuppressWarnings("unchecked")
    private static void haritaOku(Object ham, Map<String, Kayit> hedef) {
        if (!(ham instanceof Map<?, ?> m)) return;
        for (Map.Entry<?, ?> e : m.entrySet()) {
            if (!(e.getValue() instanceof Map<?, ?> v)) continue;
            Map<String, Object> mv = (Map<String, Object>) v;
            Kayit k = new Kayit();
            k.ad = str(mv.get("ad"));
            k.seviye = mv.get("seviye") instanceof Number n ? n.intValue() : 0;
            k.desen = str(mv.get("desen"));
            k.not = str(mv.get("not"));
            k.ip = str(mv.get("ip"));
            k.ilk = mv.get("ilk") instanceof Number n2 ? n2.longValue() : 0L;
            k.son = mv.get("son") instanceof Number n3 ? n3.longValue() : 0L;
            k.sayi = mv.get("sayi") instanceof Number n4 ? n4.intValue() : 0;
            k.yetkili = str(mv.get("yetkili"));
            k.sebep = str(mv.get("sebep"));
            hedef.put(String.valueOf(e.getKey()), k);
        }
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    public synchronized void kaydet() throws Exception {
        Map<String, Object> kok = new LinkedHashMap<>();
        kok.put("temiz", new LinkedHashMap<>(temiz));
        kok.put("beklemede", haritaYaz(beklemede));
        kok.put("engelli", haritaYaz(engelli));

        DumperOptions d = new DumperOptions();
        d.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        d.setIndent(2);
        Path gecici = dosya.resolveSibling(dosya.getFileName() + ".yeni");
        try (Writer w = Files.newBufferedWriter(gecici, StandardCharsets.UTF_8)) {
            w.write("# RoninFilter durum dosyasi. Elle duzenlemek yerine /roninfilter komutlarini kullan.\n");
            new Yaml(d).dump(kok, w);
        }
        Files.move(gecici, dosya, StandardCopyOption.REPLACE_EXISTING);
    }

    private static Map<String, Object> haritaYaz(Map<String, Kayit> kaynak) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, Kayit> e : kaynak.entrySet()) {
            Kayit k = e.getValue();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("ad", k.ad);
            m.put("seviye", k.seviye);
            m.put("desen", k.desen);
            m.put("not", k.not);
            m.put("ip", k.ip);
            m.put("ilk", k.ilk);
            m.put("son", k.son);
            m.put("sayi", k.sayi);
            if (!k.yetkili.isEmpty()) m.put("yetkili", k.yetkili);
            if (!k.sebep.isEmpty()) m.put("sebep", k.sebep);
            out.put(e.getKey(), m);
        }
        return out;
    }
}
