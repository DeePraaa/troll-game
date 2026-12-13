package onemore.model;

import java.time.LocalDateTime;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat model profil pemain untuk MySQL (syarat khusus game).
/** Profil pemain yang tersimpan di tabel {@code players}. Satu profil punya banyak skor. */
public class PlayerProfile {
    private final int id;
    private final String name;
    private final LocalDateTime createdAt;

    public PlayerProfile(int id, String name, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }

    public String getName() { return name; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public String toString() { return name; }
}
