# WarungKu

Aplikasi web manajemen warung dalam satu file HTML (HTML, CSS, JavaScript) dengan penyimpanan lokal melalui `localStorage`.

## Fitur
- Tambah, edit, dan hapus barang.
- Upload foto barang (gambar dikompresi di browser).
- Kategori barang yang dapat dibuat dan dihapus manual.
- Pencatatan penjualan dan perhitungan omzet serta laba/rugi otomatis.
- Peringatan saat harga jual lebih rendah dari harga modal.
- Backup dan restore data dalam format JSON.
- Tema terang dan gelap.
- Laporan harian, mingguan (Senin–Minggu), dan bulanan.
- Layout responsif untuk HP dan tablet.

## Menjalankan
Buka `index.html` melalui browser modern. Data disimpan di browser/perangkat yang digunakan. Hapus data browser atau berganti perangkat dapat menghilangkan akses ke data lokal; gunakan Backup secara berkala.

## Mengaktifkan GitHub Pages
1. Buka repository **Settings**.
2. Masuk ke **Pages**.
3. Pada **Build and deployment**, pilih **Deploy from a branch**.
4. Pilih branch **main** dan folder **/(root)**, lalu tekan **Save**.
5. Tunggu proses publikasi selesai. URL biasanya: https://wann98-id.github.io/WarungKu/

## Catatan
Aplikasi ini belum menggunakan server atau sinkronisasi cloud. Data `localStorage` hanya tersedia pada browser dan perangkat tempat data dibuat.