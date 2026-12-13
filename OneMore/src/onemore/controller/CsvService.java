package onemore.controller;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import onemore.exception.StorageException;
import onemore.exception.ValidationException;
import onemore.model.Exportable;
import onemore.model.Level;
import onemore.model.PlayerProfile;

// [AI-assisted: format CSV dan aturan impor dibuat dengan bantuan Claude (Anthropic); sudah saya baca dan pahami]
/** Ekspor dan impor CSV (UTF-8). Sel yang mengandung koma atau tanda kutip diberi tanda kutip. */
public final class CsvService {
    private CsvService() { }

    /** Hasil impor: baris yang sah dan daftar pesan untuk baris yang ditolak. */
    public static final class ImportResult {
        public final List<PlayerProfile> valid = new ArrayList<>();
        public final List<String> errors = new ArrayList<>();
    }

    /** Tulis daftar objek Exportable ke file CSV. {@code header} dipakai walau daftarnya kosong. */
    public static void write(File file, List<String> header, List<? extends Exportable> rows) throws StorageException {
        try (BufferedWriter w = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            w.write(joinRow(header));
            w.newLine();
            for (Exportable r : rows) {
                w.write(joinRow(r.toCsvFields()));
                w.newLine();
            }
        } catch (IOException e) {
            throw new StorageException("File CSV gagal ditulis: " + file.getName(), e);
        }
    }

    /** Baca file CSV menjadi daftar baris (baris kosong dilewati). */
    public static List<List<String>> read(File file) throws StorageException {
        List<List<String>> rows = new ArrayList<>();
        try (BufferedReader r = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.trim().isEmpty()) rows.add(parseLine(line));
            }
        } catch (IOException e) {
            throw new StorageException("File CSV tidak bisa dibaca: " + file.getName(), e);
        }
        return rows;
    }

    /**
     * Ubah baris CSV menjadi profil pemain. Baris pertama harus header yang benar;
     * baris yang salah tidak menghentikan impor, hanya dicatat di {@code errors}.
     *
     * @throws ValidationException kalau header salah / file kosong
     */
    public static ImportResult toProfiles(List<List<String>> rows) throws ValidationException {
        if (rows.isEmpty()) throw new ValidationException("File CSV kosong");
        List<String> expected = new PlayerProfile("x").csvHeader();
        if (!rows.get(0).equals(expected)) {
            throw new ValidationException("Header CSV salah. Harus: " + String.join(",", expected));
        }
        ImportResult res = new ImportResult();
        for (int i = 1; i < rows.size(); i++) {
            try {
                res.valid.add(parseProfile(rows.get(i)));
            } catch (ValidationException e) {
                res.errors.add("Baris " + (i + 1) + ": " + e.getMessage());
            }
        }
        return res;
    }

    private static PlayerProfile parseProfile(List<String> f) throws ValidationException {
        if (f.size() != 5) throw new ValidationException("harus 5 kolom, ada " + f.size());
        PlayerProfile p = new PlayerProfile(NameValidator.validate(f.get(0)));
        int completed;
        long frames;
        try {
            completed = Integer.parseInt(f.get(1).trim());
            frames = Long.parseLong(f.get(4).trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("completed/frames bukan angka");
        }
        if (completed < 0 || completed > Level.count()) {
            throw new ValidationException("completed harus 0.." + Level.count());
        }
        if (frames < 0) throw new ValidationException("frames tidak boleh negatif");
        p.setGameData(completed, PlayerProfile.parseInts(f.get(2).replace(';', ',')),
                PlayerProfile.parseFlags(f.get(3).replace(';', ',')), frames);
        return p;
    }

    // ------------------------------------------------------------ format sel

    static String joinRow(List<String> fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(fields.get(i)));
        }
        return sb.toString();
    }

    static String escape(String s) {
        if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0) {
            return '"' + s.replace("\"", "\"\"") + '"';
        }
        return s;
    }

    static List<String> parseLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                else if (c == '"') quoted = false;
                else cur.append(c);
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                out.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        out.add(cur.toString());
        return out;
    }
}
