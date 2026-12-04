package net.ronincube.roninfilter;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;

/** Yetkili kanalina webhook ile bildirim gonderir. Her cagri arka planda. */
public final class Discord {

    private final HttpClient istemci = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();
    private final Logger log;

    public Discord(Logger log) {
        this.log = log;
    }

    public void gonder(String webhook, String baslik, int renk, List<String[]> alanlar, String altYazi) {
        if (webhook == null || webhook.isBlank()) return;
        StringBuilder j = new StringBuilder();
        j.append("{\"embeds\":[{\"title\":\"").append(kacir(baslik)).append("\",\"color\":").append(renk);
        j.append(",\"fields\":[");
        List<String> parca = new ArrayList<>();
        for (String[] a : alanlar) {
            parca.add("{\"name\":\"" + kacir(a[0]) + "\",\"value\":\"" + kacir(a[1])
                    + "\",\"inline\":" + ("1".equals(a.length > 2 ? a[2] : "0") ? "true" : "false") + "}");
        }
        j.append(String.join(",", parca)).append("]");
        if (altYazi != null && !altYazi.isBlank()) {
            j.append(",\"footer\":{\"text\":\"").append(kacir(altYazi)).append("\"}");
        }
        j.append("}]}");

        HttpRequest istek = HttpRequest.newBuilder(URI.create(webhook))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(j.toString(), StandardCharsets.UTF_8))
                .build();
        istemci.sendAsync(istek, HttpResponse.BodyHandlers.ofString())
                .thenAccept(c -> {
                    if (c.statusCode() >= 300) log.warn("[RoninFilter] Discord bildirimi basarisiz: {} {}", c.statusCode(), c.body());
                })
                .exceptionally(t -> {
                    log.warn("[RoninFilter] Discord bildirimi gonderilemedi: {}", t.toString());
                    return null;
                });
    }

    private static String kacir(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': break;
                case '\t': sb.append(" "); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }
}
