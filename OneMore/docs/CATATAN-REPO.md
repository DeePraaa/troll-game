# Catatan sebelum push ke GitHub
- `music.wav` (+-18 MB) ada di `src/main/resources`. Boleh di-commit (di bawah 100 MB), tapi jangan di-commit berulang kali.
- Jangan commit `target/` atau `*.jar` (sudah di `.gitignore`). JAR diunggah lewat GitHub Releases: `mvn package`, lalu lampirkan `target/OneMore.jar`.
- Jangan commit `db.properties` / sandi database.
