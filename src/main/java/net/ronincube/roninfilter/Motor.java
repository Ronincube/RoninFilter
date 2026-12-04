package net.ronincube.roninfilter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Nick denetim motoru. Velocity'ye bagimli DEGILDIR; boylece Deneme sinifi
 * ile komut satirindan bagimsiz test edilebilir (bkz. dene.sh).
 *
 * IKI BICIM MANTIGI:
 *   duz    = kucuk harf + harf/rakam disi her sey atilir.   "Ant1_G4y" -> "ant1g4y"
 *   gevsek = duz + leet cevrimi + kalan rakamlar atilir +
 *            ayni harfin tekrari teke iner.                 "ant1g4y" -> "antigay"
 *
 * Desen DUZ bicimde eslesirse  -> desenin kendi seviyesi  (apacik)
 * Desen sadece GEVSEK eslesirse-> seviye bir eksik         (supheli)
 * Boylece "AntiGay" engellenir, "4nt1_G4y" yetkiliye bildirilir.
 *
 * DESEN YAZMA KURALI: desende {n} gibi tekrar niceleyicisi KULLANMA.
 * Gevsek bicim icin desendeki ustuste ayni harfler de teke indiriliyor
 * ("nigger" -> "niger"); niceleyici bu donusumu bozar.
 */
public final class Motor {

    public static final class Desen {
        public final int seviye;
        public final String metin;
        public final String not;
        final Pattern duz;
        final Pattern gevsek;

        public Desen(int seviye, String metin, String not) {
            this.seviye = seviye;
            this.metin = metin;
            this.not = not == null ? "" : not;
            this.duz = Pattern.compile(metin);
            this.gevsek = Pattern.compile(harfTekrariniKis(metin));
        }
    }

    /** Tek bir ismin denetim sonucu. */
    public static final class Sonuc {
        public final int seviye;      // 0 temiz, 1 kayit, 2 supheli, 3 engelle
        public final String desen;
        public final String not;
        public final boolean gevsekEslesme;
        public final String duzBicim;
        public final String gevsekBicim;

        Sonuc(int seviye, String desen, String not, boolean gevsekEslesme, String duzBicim, String gevsekBicim) {
            this.seviye = seviye;
            this.desen = desen;
            this.not = not;
            this.gevsekEslesme = gevsekEslesme;
            this.duzBicim = duzBicim;
            this.gevsekBicim = gevsekBicim;
        }
    }

    private final List<Desen> desenler;

    public Motor(List<Desen> desenler) {
        this.desenler = new ArrayList<>(desenler);
    }

    public int desenSayisi() {
        return desenler.size();
    }

    public Sonuc bak(String ad) {
        String d = duz(ad);
        String g = gevsek(d);
        int enYuksek = 0;
        Desen kazanan = null;
        boolean gevsekti = false;
        for (Desen de : desenler) {
            boolean duzVar = de.duz.matcher(d).find();
            int s = duzVar ? de.seviye : (de.gevsek.matcher(g).find() ? de.seviye - 1 : 0);
            if (s > enYuksek) {
                enYuksek = s;
                kazanan = de;
                gevsekti = !duzVar;
            }
        }
        if (kazanan == null) return new Sonuc(0, "", "", false, d, g);
        return new Sonuc(enYuksek, kazanan.metin, kazanan.not, gevsekti, d, g);
    }

    // --- bicimler -------------------------------------------------------

    /** Kucuk harf, sadece a-z0-9. Alt cizgi ve diger isaretler atilir. */
    public static String duz(String ad) {
        // Locale.ROOT sart: Turkce locale'de "I".toLowerCase() = "i" degil "i"nin noktasizi,
        // sunucu locale'i tr ise desenler sessizce kacar.
        String k = ad.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(k.length());
        for (int i = 0; i < k.length(); i++) {
            char c = k.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) sb.append(c);
        }
        return sb.toString();
    }

    /** Leet cevrimi + kalan rakamlar silinir + ayni harfin tekrari teke iner. */
    public static String gevsek(String duzBicim) {
        StringBuilder sb = new StringBuilder(duzBicim.length());
        char son = 0;
        for (int i = 0; i < duzBicim.length(); i++) {
            char c = duzBicim.charAt(i);
            switch (c) {
                case '0': c = 'o'; break;
                case '1': c = 'i'; break;
                case '3': c = 'e'; break;
                case '4': c = 'a'; break;
                case '5': c = 's'; break;
                case '7': c = 't'; break;
                case '8': c = 'b'; break;
                case '9': c = 'g'; break;
                // 2 ve 6 bilerek eslenmedi: zayif benzerlik, gereksiz gurultu uretiyor.
                case '2': case '6': continue;
                default: break;
            }
            if (c == son) continue;
            sb.append(c);
            son = c;
        }
        return sb.toString();
    }

    /** Desen metnindeki ustuste ayni HARFLERI teke indirir ("nigger" -> "niger"). */
    static String harfTekrariniKis(String desen) {
        StringBuilder sb = new StringBuilder(desen.length());
        char son = 0;
        for (int i = 0; i < desen.length(); i++) {
            char c = desen.charAt(i);
            boolean harf = c >= 'a' && c <= 'z';
            if (harf && c == son) continue;
            sb.append(c);
            son = harf ? c : 0;
        }
        return sb.toString();
    }
}
