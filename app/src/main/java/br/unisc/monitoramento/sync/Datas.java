package br.unisc.monitoramento.sync;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Conversões de data sem {@code java.time}, que exige API 26. */
public final class Datas {

    private Datas() {
    }

    /** Lê datas como {@code 2026-11-27T18:20:20.123456+00:00}, sempre em UTC. */
    public static long deIso(String iso, long padrao) {
        if (iso == null || iso.length() < 19) {
            return padrao;
        }
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        try {
            return f.parse(iso.substring(0, 19)).getTime();
        } catch (ParseException e) {
            return padrao;
        }
    }

    public static String exibir(Long millis) {
        if (millis == null) {
            return "nunca";
        }
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("pt", "BR"))
                .format(new Date(millis));
    }
}
