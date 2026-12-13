# Class Diagram Akhir — One More

Diagram ini mengikuti kode di `src/onemore` (bukan usulan). GitHub menampilkan blok Mermaid ini otomatis.

```mermaid
classDiagram
    direction LR

    class Trap {
        <<abstract>>
        #int x
        #int y
        #Level level
        ~update(Player)
        ~isSolid() boolean
        ~isDeadly() boolean
        ~isExit() boolean
        ~getBounds()* Rectangle
        ~onStageStart(int)
        ~hasTriggeredDoor() boolean
        ~checkpointStage() int
    }
    Trap <|-- Spike
    Spike <|-- DecoySpike
    Trap <|-- HiddenSpike
    Trap <|-- DropSpike
    Trap <|-- PulseSpike
    Trap <|-- FallingFloor
    Trap <|-- InvisibleBlock
    Trap <|-- GhostWall
    Trap <|-- MovingPlatform
    Trap <|-- Saw
    Trap <|-- Crusher
    Trap <|-- Spring
    Trap <|-- GravityPad
    Trap <|-- InvertPad
    Trap <|-- ExitDoor
    ExitDoor <|-- FakeExit
    Trap <|-- Checkpoint
    Trap <|-- RunawayExit

    class Level {
        +step(Player, l, r, jump) int
        +spawn(Player, stage, gravity, invert)
        +create(index, stage)$ Level
    }
    class Player {
        +update(l, r, jump, solids)
    }
    class TrapFactory {
        <<Factory Method>>
        -Map~Character,TrapCreator~ CREATORS
        +create(symbol, col, row, altC, altR)$ Trap
        +register(symbol, creator)$
    }

    Level "1" *-- "many" Trap : komposisi
    Level ..> TrapFactory : membuat jebakan
    TrapFactory ..> Trap : membuat
    Trap --> Level : level (asosiasi balik)
    Level ..> Player : step()

    class Persistable {
        <<interface>>
        +save()
        +load()
    }
    class Progress
    class RunRecord
    Persistable <|.. Progress
    Persistable <|.. RunRecord

    class GameEngine {
        +tick() Set~GameEvent~
        +startLevel(int) boolean
        +persistAll()
    }
    GameEngine o-- Progress : agregasi
    GameEngine o-- RunRecord : agregasi
    GameEngine *-- Player : komposisi
    GameEngine --> Level : level aktif
    GameEngine o-- "2" Persistable

    class GameLoop {
        +start()
        +stop()
    }
    class LeaderboardController {
        +arrange(rows, SortMode, name)$ List
        +load(Runnable)
        +saveAndLoad(name, RunSummary, Runnable)
        +exportVisible(Path, Runnable)
    }
    class ProfileService {
        +add(name) PlayerProfile
        +rename(id, name)
        +remove(id)
    }
    class ScoreDao {
        <<interface>>
        +saveRun(...) int
        +findTop(limit) List
    }
    class ProfileDao {
        <<interface>>
        +create(name)
        +findAll()
        +rename(id, name)
        +delete(id)
    }
    ScoreDao <|.. MySqlScoreDao
    ProfileDao <|.. MySqlProfileDao
    LeaderboardController --> ScoreDao
    LeaderboardController --> ProfileService
    ProfileService --> ProfileDao
    MySqlScoreDao ..> ScoreEntry
    MySqlProfileDao ..> PlayerProfile
    PlayerProfile "1" --> "0..*" ScoreEntry : memiliki skor

    class GamePanel {
        <<view>>
    }
    class TrapPainters {
        <<view>>
        +paintLevel(Graphics2D, Level)$
    }
    class ProfileDialog {
        <<view>>
    }
    GamePanel --> GameEngine
    GamePanel o-- GameLoop
    GamePanel --> LeaderboardController
    GamePanel ..> TrapPainters
    GamePanel ..> ProfileDialog
    ProfileDialog --> ProfileService

    class GameException
    GameException <|-- InvalidInputException
    GameException <|-- DatabaseException
    GameException <|-- SaveFileException
    GameException <|-- LevelFormatException
```

## Hubungan kelas domain

| Relasi | Jenis | Keterangan |
|---|---|---|
| Level — Trap | Komposisi | jebakan dibuat dan dimiliki satu level; level hilang, jebakan ikut hilang |
| GameEngine — Player | Komposisi | satu engine memiliki satu pemain |
| GameEngine — Progress / RunRecord | Agregasi | objek disuntikkan dari luar (mudah diganti saat uji) |
| PlayerProfile — ScoreEntry | Asosiasi 1..* | satu profil punya banyak skor (FK `scores.player_id`) |
| Trap — Level | Asosiasi | jebakan perlu tahu tembok level (Crusher, DropSpike) |
