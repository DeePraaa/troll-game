package onemore.util;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import onemore.exception.SaveFileException;
import onemore.model.Level;
import onemore.model.ScoreEntry;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat utilitas log dan ekspor CSV (syarat 4, 5).
/** Ekspor papan skor ke berkas CSV (UTF-8, bisa dibuka di Excel / Google Sheets). */
public final class CsvExporter {
    private CsvExporter() { }

    /** Tulis 'rows' ke 'file'. Urutan baris sama dengan urutan daftar. */
    public static void write(List<ScoreEntry> rows, Path file) throws SaveFileException {
        try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            w.write(header());
            w.newLine();
            for (int i = 0; i < rows.size(); i++) {
                w.write(line(i + 1, rows.get(i)));
                w.newLine();
            }
        } catch (IOException e) {
            throw new SaveFileException("Skor tidak bisa diekspor ke " + file + ". Periksa izin folder tujuan.", e);
        }
    }

    static String header() {
        StringBuilder sb = new StringBuilder("peringkat,nama,total_mati,waktu_ms,waktu");
        for (int k = 1; k <= Level.count(); k++) sb.append(",mati_L").append(k);
        return sb.toString();
    }

    static String line(int rank, ScoreEntry e) {
        StringBuilder sb = new StringBuilder();
        sb.append(rank).append(',').append(escape(e.getPlayerName())).append(',')
          .append(e.getDeaths()).append(',').append(e.getTimeMs()).append(',')
          .append(formatTime(e.getTimeMs()));
        for (int k = 1; k <= Level.count(); k++) sb.append(',').append(e.getLevelDeaths(k));
        return sb.toString();
    }

    /** Menit:detik, misalnya 125000 ms menjadi "2:05". */
    public static String formatTime(int ms) {
        int sec = ms / 1000;
        return (sec / 60) + ":" + (sec % 60 < 10 ? "0" : "") + (sec % 60);
    }

    /** Kutip sel yang mengandung koma, tanda kutip, atau baris baru (aturan CSV standar). */
    static String escape(String s) {
        if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0) {
            return '"' + s.replace("\"", "\"\"") + '"';
        }
        return s;
    }
}
