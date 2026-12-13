package onemore.model;

import java.util.List;

/** Objek domain yang bisa dijadikan satu baris CSV (dipakai PlayerProfile dan ScoreEntry). */
public interface Exportable {
    /** Nama kolom, urutannya sama dengan {@link #toCsvFields()}. */
    List<String> csvHeader();

    /** Nilai tiap kolom untuk satu baris CSV. */
    List<String> toCsvFields();
}
