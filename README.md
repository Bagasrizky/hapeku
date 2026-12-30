# MySmapho 0.5.1 (Minecraft Java 26.2 · Fabric)

Smartphone interaktif: model 3D yang bisa dikustomisasi, 10 aplikasi, pesan/panggilan multiplayer,
baterai, dan penyimpanan per pemain.

> **STATUS JUJUR:** kode ini **belum pernah dikompilasi atau dijalankan**. Penulisnya tidak punya
> JDK 25 / akses internet. Hanya sintaks yang diperiksa (javac 21). Kemungkinan besar ada beberapa
> error kompilasi karena API Minecraft 26.x sering berubah; lihat bagian "Titik rawan".

## Versi target (diverifikasi dari situs Fabric/Modrinth/GitHub, Des 2026)
| Komponen | Versi |
|---|---|
| Minecraft | **26.2** |
| Java | 25 |
| Gradle | 9.5.1 (rekomendasi resmi Fabric untuk 26.2) |
| Fabric Loom | 1.17 (`net.fabricmc.fabric-loom`) |
| Fabric Loader | 0.19.3 (minimal 0.19.1) |
| Fabric API | 0.158.0+26.2 (cek versi terbaru di Modrinth) |
| **Trinkets Updated (wajib)** | 4.1.1+26.2 atau lebih baru (mod id `trinkets_updated`) |
| Simple Voice Chat (opsional) | 2.6.20+26.2 atau lebih baru |

**Membangun untuk 26.3:** kode sama, ganti `gradle.properties` (lihat komentar di dalamnya) dan versi Gradle ke 9.6.0.
Kode GUI/jaringan ditulis mengikuti dokumentasi Fabric 26.2; 26.3 belum diuji dan bisa punya perbedaan rendering.

## Cara build
1. Pasang **JDK 25**.
2. Di folder proyek: `gradle wrapper --gradle-version 9.5.1` (sekali saja), lalu `./gradlew build`.
   (Atau pakai `gradle build` jika Gradle 9.5.1 sudah terpasang.)
3. Hasil: `build/libs/mysmapho-0.5.1.jar`.

**Tanpa PC:** unggah proyek ke GitHub, jalankan workflow *build* di tab **Actions**
(`.github/workflows/build.yml`), unduh JAR dari *Artifacts*.

## Pemasangan
Taruh JAR + Fabric API di folder `mods`. Mod harus terpasang di **server dan klien**.
Zalith Launcher 2: pilih runtime Java 25 (pastikan launcher menyediakannya) dan pasang Fabric Loader 0.19.3 untuk 26.2.

## Suara panggilan (Simple Voice Chat)
- Simple Voice Chat 2.6.20+26.2 (Fabric) atau lebih baru mendukung 26.2; pasang di **server dan semua klien**.
  Mod ini hanya *menyarankan* (`suggests`) Simple Voice Chat, jadi tetap jalan tanpanya.
- Setelah panggilan dijawab, mikrofon A diteruskan ke kanal audio statis B dan sebaliknya
  (`voice/PhoneVoicechatPlugin.java`), lalu event mikrofon dibatalkan sehingga pemain di sekitar tidak ikut mendengar.
- Panggilan otomatis berakhir bila salah satu pemain kehabisan baterai, melepas smartphone dari inventaris, atau keluar.
- Layar panggilan menampilkan apakah suara aktif. Keduanya harus terhubung ke voice chat (cek ikon mikrofon, tombol V).
- **Belum diverifikasi:** `voicechat_api_version=2.6.0` di `gradle.properties` adalah perkiraan. Kode memakai
  `createStaticAudioChannel(UUID)` + `addTarget`, `AudioChannel.send(MicrophonePacket)`, `flush()`,
  `MicrophonePacketEvent.getSenderConnection()`. Bila kompilasi gagal di file plugin, naikkan versi API
  (daftar: maven.maxhenkel.de) atau kirim errornya.

## Baru di 0.5.0
- **HP di tangan kiri:** model 3D `smartphone_held` dipegang di kiri-bawah pandangan, layar menghadap kamera, rata (tanpa kemiringan),
  tanpa jari/tangan buatan. Posisi diatur di `tools/generate_assets.py` (`DISPLAY["firstperson_lefthand"]`, nilai dikalibrasi dari screenshot);
  jalankan `python3 tools/generate_assets.py` setelah mengubahnya. Sudut third person (`thirdperson_lefthand`) masih standar.
- **Layar langsung menempel di model:** `client/HeldScreenHud.java` menggambar isi layar (jam, baterai, ikon asli, atau layar panggilan
  dengan avatar) tepat di atas layar model. Posisinya DIHITUNG dari transform model dengan proyeksi kamera (konstanta `TX/TY/TZ/S` harus sama
  dengan `firstperson_lefthand`; ubah `FOV` bila FOV game bukan 70). Minecraft tidak memungkinkan GUI hidup di permukaan model item tanpa mixin,
  jadi ini overlay HUD (tidak ikut animasi mengayun tangan). Hanya tampilan; **R** untuk mode kursor. Bisa dimatikan di Quick panel ("Hand display").
- **Kursor & layar di depan pemain:** **R** = keluarkan HP; **R** lagi = mode kursor (layar HP di tengah, menghadap kamera);
  **R** di dalam layar = kembali memegang; **P** (atau Shift+R) = simpan kembali ke slot Trinkets. Pemain tetap bisa berjalan.
- **Home screen 4 ikon per baris** (16 per halaman, 2 halaman), label disesuaikan lebar kolom; layar kunci/pengaturan tetap.
- **Senter dengan cahaya dinamis** tanpa mod tambahan: blok `minecraft:light` (level 15) dipindahkan di depan pemain (terlihat semua pemain),
  dibersihkan otomatis (`server/FlashlightLogic.java`). Mod dynamic-light eksternal tidak dipakai.
- **Messages** bergaya Android/iOS (avatar, gelembung berekor, pemisah waktu, kolom ketik membulat, tombol aksi mengambang).
- **Social:** status 140 karakter, suka, ikuti pemain, notifikasi dari akun yang diikuti. Data di `<dunia>/smartphone_mod/social.json`.
- **Games:** Block Blast (ketuk potongan lalu ketuk papan).
- **ChatGJLS:** asisten. Mode offline (waktu, baterai, saldo, resep, hitung) berjalan tanpa setting. Untuk AI penuh, isi `apiKey`
  dan `"enabled": true` di `config/mysmapho-ai.json` (dibuat otomatis di server pada start pertama; kunci tetap di server, memakai
  format Anthropic Messages, model default `claude-haiku-5-5`).
- **Video call (avatar):** tombol "Video call" di detail kontak (atau "Start video" saat panggilan tersambung) menampilkan avatar wajah beranimasi pemain, juga di layar HP yang dipegang.
  Ini **bukan kamera sungguhan** (tidak mungkin di Minecraft). Suara tetap lewat Simple Voice Chat.
- **Browser:** halaman simulasi `google.com` dan `youtube.com` (pencarian halaman internal / ChatGJLS; "video" = lagu piringan hitam).
  Tidak ada akses internet sungguhan dari dalam game.
- **Bank:** modal awal 1 USD (dikonversi ke mata uang region).

## Trinkets, kunci layar, dan akun (0.4.0)
- **Trinkets Updated adalah dependensi wajib** (Modrinth/CurseForge: "Trinkets Updated"). Mod ini menambah slot **Phone**
  (grup *offhand*, ikon HP di layar inventaris). HP asli (`MySmapho Phone`) dipasang di slot itu, atau cukup dibawa di inventaris.
- **R** memunculkan *salinan tampilan* HP di tangan kiri (offhand) dan **R lagi** membuka mode kursor. Salinan itu (`smartphone_held`)
  tidak bisa didapat/dibuat, otomatis dibersihkan dari semua slot selain tangan kiri, dan hilang bila HP asli tidak ada,
  jadi tidak bisa dipakai menggandakan HP. Item di tangan kiri dipindah ke inventaris saat HP dikeluarkan.
- Slot Trinkets dibaca lewat refleksi (`server/TrinketsCompat.java`) karena API Trinkets 4.x masih berubah; bila gagal,
  tercatat di log dan HP di inventaris tetap berfungsi.
- **Layar kunci:** geser, pola (ketuk titik berurutan, min. 4), PIN (4-6 digit), atau sandi. Diatur di Settings > Security.
  Rahasia disimpan sebagai hash bersalt; 5 kali salah = terkunci 30 detik. Layar kunci muncul tiap HP dibuka.
- **Akun MySmapho** (per server/dunia, terikat ke satu pemain): buat akun saat setup atau di Settings > MySmapho account.
  Data (kontak, pesan, catatan, pengaturan, tampilan, kunci) dicadangkan otomatis ke `<dunia>/smartphone_mod/backups/`.
  Di HP baru / setelah *Factory reset*, pilih **Sign in** di langkah setup untuk mengembalikan semuanya.
  Saldo bank, nomor telepon, dan baterai sengaja **tidak** ikut dipulihkan (dikelola server) agar uang tidak bisa digandakan.
- Catatan keamanan: sandi akun dikirim ke server lewat koneksi game (terenkripsi hanya jika server *online-mode*),
  dan kolom sandi di layar belum disamarkan (bintang).

## Kontrol (0.3.0)
- **R**: keluarkan HP ke tangan kiri (offhand). **R lagi**: pakai (kursor aktif, layar HP di sisi kiri).
  **R di dalam layar**: kembali ke mode tangan. **Shift+R**: simpan HP ke inventaris.
- Layar HP hanya muncul di **first person**; di third person HP tetap terlihat di tangan tetapi UI-nya tidak.
- Saat layar HP terbuka pemain **tetap bisa berjalan** (WASD, lompat, sprint) - lihat `MoveCompat.java`.
- Ketuk **sisi kiri status bar** = panel notifikasi, **sisi kanan** = Quick panel (senter, senyap, mode gelap, jangan ganggu, mode pesawat, hemat baterai).
- Notifikasi muncul sebagai banner dengan ikon aplikasi **di atas hotbar** ("2 new messages" bila beruntun).
- Tombol R bisa diganti di Options > Controls > MySmapho.

## Setup pertama, region, dan bank
- Saat HP pertama kali dipakai: pilih bahasa -> nama perangkat -> warna -> region -> selesai (membuka rekening bank).
- Bahasa (default **English**): English, Indonesia, Melayu, Español. Tambah bahasa dengan menaruh JSON
  (kunci = teks Inggris) di `assets/smartphone_mod/phone_lang/<kode>.json` dan menambahkan kodenya di `client/Lang.java`.
  Bahasa Melayu/Spanyol baru berisi teks inti; sisanya otomatis Inggris.
- 34 region (AS, Indonesia, Malaysia, Singapura, Australia, Inggris, Kanada, Jepang, Korea, India, Eropa/Euro, Brasil, dll.),
  tiap region punya mata uang. Kurs diambil dari open.er-api.com bila server punya internet (disegarkan tiap 6 jam);
  tanpa internet dipakai **kurs perkiraan** (ditandai "Offline estimate"), bukan kurs real-time.
- Bank: saldo per pemain, transfer antar pemain (otomatis dikonversi ke mata uang penerima), setor/tarik lewat item
  (zamrud = 10 USD, berlian = 50, emas = 4, besi = 1), riwayat, dan daftar kurs. Bonus awal 50 USD.
- Kamera: foto **potret** sesuai area viewfinder, HUD disembunyikan.

## Fitur dan cara kerjanya
- **Item**: `smartphone_mod:smartphone` dan `smartphone_mod:power_cell` (tab Tools & Utilities, ada resep).
- **Model 3D**: item model `composite` berisi bagian terpisah (frame, panel belakang per material, tombol,
  layar, kamera, aksen, casing). Warna memakai *tint* dari `custom_model_data.colors`, bentuk/material
  memakai `custom_model_data.strings`. Server menulis komponen ini ke semua smartphone di inventaris
  pemain (setiap 2 detik), jadi terlihat saat dipegang, di inventaris, dijatuhkan, dan di item frame.
- **Aplikasi** (`client/app/`): Bank, Phone (keypad nomor 6 digit, kontak, riwayat), Messages, Camera, Gallery,
  Browser (halaman `sm://` dinamis), Music, Settings, Calculator, Notes, Maps.
- **Multiplayer**: semua lewat server (`server/ServerLogic.java`). Pesan disimpan di profil pengirim dan penerima;
  notifikasi + nada dikirim bila penerima online dan membawa smartphone.
- **Penyimpanan**: `<dunia>/smartphone_mod/players/<uuid>.json` + `directory.json`.
- **Baterai**: berkurang saat layar dipakai (Camera 2x), musik, dan panggilan. Isi dengan Sel Daya (+35%).
  Klien melaporkan penurunan; server hanya menerima penurunan (pengisian hanya lewat Sel Daya).
- **Kustomisasi**: Settings → Tampilan fisik (RGB/HEX, preset warna, 6 material, 3 frame, 3 kamera,
  5 aksen, 3 casing, 6 preset lengkap), Layar (tema, wallpaper gradien/foto), Ikon (bentuk & warna), Suara, Perangkat (nama).

## Batasan yang disengaja / belum ada
- Suara panggilan butuh **Simple Voice Chat** (lihat bagian di bawah). Tanpa itu, panggilan hanya dering + durasi.
- "Diletakkan" = dijatuhkan/item frame. Belum ada blok smartphone yang bisa dipasang.
- Animasi buka/tutup ada pada layar GUI, bukan pada model di tangan.
- Material hanyalah pola tekstur + tint (bukan shader); `glass` memakai tekstur semi-transparan.
- Transform tangan (`display` di JSON model) perlu disetel di dalam game; edit `tools/generate_assets.py`
  lalu `python3 tools/generate_assets.py` (butuh Pillow) untuk membuat ulang semua aset.
- Notes memakai judul + 10 baris (tanpa editor multi-baris). Tombol Enter belum mengirim pesan; pakai tombol Kirim.
- Musik = piringan hitam vanilla. Maps = terrain + posisi pemain (tanpa waypoint).

## Titik rawan API (periksa dulu jika build gagal)
Semua pemakaian API yang paling mungkin berubah dikumpulkan di file kecil:
| File | Yang dipakai |
|---|---|
| `client/compat/ScreenCompat.java` | `Minecraft.gui.setScreen/screen()` |
| `client/compat/SoundCompat.java` | `SimpleSoundInstance.forUI/forMusic`, `SoundEvent.createVariableRangeEvent` |
| `client/compat/ScreenshotCompat.java` | refleksi ke `Screenshot.takeScreenshot` |
| `client/compat/PhotoTextures.java` | `NativeImage.read/resizeSubRectTo`, `DynamicTexture(...)`, `TextureManager.register/release` |
| `server/LookApplier.java` | konstruktor `CustomModelData(floats, flags, strings, colors)` |
| `server/PhoneStore.java` | `server.getWorldPath(LevelResource.ROOT)` |
| `client/ui/Draw.java` | `GuiGraphicsExtractor.blit(RenderPipelines.GUI_TEXTURED, ...)`, `fill`, `text` |
| `client/PhoneScreen.java` | `extractRenderState`, `Screen.tick/onClose/removed`, `addRenderableWidget` |
| `client/ui/PhoneButton.java` | `Button` ctor + `extractWidgetRenderState` |
| `client/app/MapsApp.java` | `MapColor.col`, `Level.getHeight`, `hasChunk` |
| `client/ClientState.java` | `SystemToast`, `gui.toastManager()` |
| `voice/PhoneVoicechatPlugin.java` | API plugin Simple Voice Chat (lihat bagian suara panggilan) |
| `build.gradle` | nama plugin/konfigurasi Loom 1.17 (bandingkan dengan template resmi `fabric-example-mod`) |

Jika `data/smartphone_mod/recipe/*.json` menyebabkan error saat memuat dunia (format resep berubah),
hapus folder `recipe` untuk sementara.

Kirim log error Gradle/Minecraft apa adanya, lalu perbaikan dilakukan per file di atas.

## Belum ada (rencana tahap berikutnya)
Media sosial (status, follow, notifikasi), tampilan Messages ala Android/iOS, game (Block Blast), asisten AI "ChatGJLS",
dan video call. Catatan: video call dengan kamera sungguhan tidak mungkin di Minecraft; rencananya video call
menampilkan avatar pemain (wajah dan arah kepala) secara langsung.
