package net.ronincube.roninfilter;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Desen dosyasinin iki yonlu testi: yakalanmasi gerekenler yakalaniyor mu,
 * masum isimler takiliyor mu. Eklentinin canli motorunu kullanir.
 */
class DesenTest {

    private static Motor motor;

    @BeforeAll
    static void yukle() throws Exception {
        motor = Ayarlar.sadeceMotor(Path.of("src/main/resources/desenler.yml"));
    }

    private static List<String> satirlar(String dosya) throws Exception {
        List<String> l = new ArrayList<>();
        for (String s : Files.readAllLines(Path.of("src/test/resources", dosya), StandardCharsets.UTF_8)) {
            if (!s.isBlank() && !s.startsWith("#")) l.add(s);
        }
        return l;
    }

    @Test
    void yakalanmasiGerekenlerYakalanir() throws Exception {
        List<String> kacan = new ArrayList<>();
        for (String s : satirlar("test-kotu.txt")) {
            String[] p = s.split("\t");
            int beklenen = Integer.parseInt(p[0].trim());
            String ad = p[1].trim();
            int bulunan = motor.bak(ad).seviye;
            if (bulunan < beklenen) kacan.add(ad + " (beklenen >=" + beklenen + ", cikan " + bulunan + ")");
        }
        assertTrue(kacan.isEmpty(), "Kacan isimler: " + kacan);
    }

    @Test
    void masumIsimlerTakilmaz() throws Exception {
        List<String> takilan = new ArrayList<>();
        for (String s : satirlar("test-masum.txt")) {
            String ad = s.split("\t")[0].trim();
            Motor.Sonuc r = motor.bak(ad);
            if (r.seviye >= 2) takilan.add(ad + " (seviye " + r.seviye + ", desen " + r.desen + ")");
        }
        assertTrue(takilan.isEmpty(), "Takilan masum isimler: " + takilan);
    }
}
