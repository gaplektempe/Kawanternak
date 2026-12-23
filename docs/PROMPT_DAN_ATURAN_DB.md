# Aturan Inti & 10 Contoh Uji AI Bridge — Kawan Ternak v1

## Aturan Frozen Core Room Database (v1)
1. **Tidak ada** `fallbackToDestructiveMigration()` (dicek otomatis di CI).
2. **Primary Key = UUID** (`String`); label manusia (`KL-J01`, `Blok A`, `Kolam 2`) boleh diubah kapan saja tanpa memutus relasi.
3. **Ekstensi aman:** tambahkan atribut kecil ke `extra_json` atau tabel `entity_attributes` tanpa mengubah struktur tabel inti.
4. **Migrasi wajib Additive-Only:** hanya `ALTER TABLE ... ADD COLUMN` nullable/default konstan atau `CREATE TABLE IF NOT EXISTS`.
5. **Pre-Migration Snapshot:** `DbSnapshotManager` menjalankan `PRAGMA wal_checkpoint(FULL)` lalu menyalin `.db` ke `filesDir/db_backups/` sebelum naik versi atau sebelum Restore JSON.

## 10 Contoh Kalimat Harian untuk Pengujian AI Bridge
1. `pelet kelinci PK-01 habis 1 karung, buka PK-02 25kg 240rb`
2. `jual 2 bakalan blok A laku 180rb tunai ke Pak Budi`
3. `ayam kandang 1 dapat 42 butir retak 2`
4. `kolam 2 mati 5 ekor karena air keruh`
5. `sortir kolam 1 pindah 200 ekor ke kolam 3`
6. `induk KL-B01 kawin dengan KL-J01 hari ini`
7. `sapi S01 IB straw kode LIM-2026`
8. `kambing D03 disuntik antibiotik, tahan panen 7 hari`
9. `ganti air kolam 2 + kasih EM4`
10. `potong 1 kelinci buat lauk rumah bobot hidup 2.1kg karkas 1.1kg`
