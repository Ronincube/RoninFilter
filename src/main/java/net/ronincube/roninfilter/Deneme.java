package net.ronincube.roninfilter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * Komut satiri test araci. Standart girdiden satir satir isim okur,
 * her biri icin seviyeyi ve eslesen deseni basar. Eklentinin CANLI
 * motorunu kullanir, yani testle uretim ayrisamaz.
 *
 *   java -cp RoninFilter.jar:velocity.jar net.ronincube.roninfilter.Deneme desenler.yml
 */
public final class Deneme {
    public static void main(String[] args) throws Exception {
        Motor motor = Ayarlar.sadeceMotor(Path.of(args[0]));
        System.err.println("desen sayisi: " + motor.desenSayisi());
        BufferedReader r = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String ad;
        while ((ad = r.readLine()) != null) {
            ad = ad.trim();
            if (ad.isEmpty()) continue;
            Motor.Sonuc s = motor.bak(ad);
            if (s.seviye == 0) continue;
            System.out.println(s.seviye + "\t" + ad + "\t" + s.desen + "\t"
                    + (s.gevsekEslesme ? "gevsek" : "duz") + "\t" + s.gevsekBicim + "\t" + s.not);
        }
    }
}
