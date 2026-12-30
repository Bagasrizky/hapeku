# MySmapho - catatan serah-terima (untuk chat baru)

## 1. Status jujur
- **File terbaru yang benar-benar tersimpan: `mysmapho-26.2-source.zip` = versi 0.5.1.** Itu masih memakai Trinkets, Power Cell, model HP buatan saya, dan
  ikon gambar-kode.
- **Perombakan 0.6.0 (model + ikon milik pengguna, font Inter, baterai perangkat, toko, senter terarah, wallpaper lock/home, dst.) dikerjakan di
  folder kerja yang HILANG saat lingkungan reset, dan tidak pernah dikemas.** Tidak ada di ZIP mana pun. Yang selamat hanya skrip aset
  (`tools/build_assets.py`, sudah diuji jalan) dan semua spesifikasi di bawah. Kode Java 0.6.0 harus ditulis ulang (desainnya sudah jelas).
- Build 0.5.1 belum dikonfirmasi lolos. Build terakhir yang saya lihat gagal hanya karena `Options.hideGui` (sudah diganti `HudCompat`
  berbasis refleksi di 0.5.1). Pengguna pernah menjalankan versi 0.5.0 di game (mod jalan, slot Trinkets muncul).

## 2. Stack & versi (terverifikasi)
Minecraft 26.2 - Fabric Loader >=0.19.1 (0.19.3) - Fabric API 0.158.0+26.2 - Loom 1.17 (`net.fabricmc.fabric-loom`) - Gradle 9.5.1 - Java 25.
Mod id internal `smartphone_mod` (nama tampil MySmapho). Simple Voice Chat opsional (`voicechat_api_version=2.6.0`, API compileOnly).
Build via GitHub Actions: ZIP proyek diunggah ke root repo, workflow mengekstrak lalu `gradle build` di folder `smartphone-mod`.
Folder di dalam ZIP harus tetap bernama `smartphone-mod` (workflow bergantung padanya).

## 3. Arsitektur 0.5.1 (ringkas)
- `com.smartphonemod` (main): `ModItems`, `SmartphoneMod`, `data/` (PhoneProfile/Settings/Look, Regions, Shop*, LockUtil, Json),
  `net/` (3 payload: Sync/Event S2C, Action C2S; semua JSON), `server/` (ServerLogic = pusat aksi, PhoneStore = JSON per pemain,
  AccountStore, BankLogic, ExchangeRates, SocialLogic, AiLogic, FlashlightLogic, HandLogic, LookApplier), `voice/` (plugin SVC).
- `client/`: `PhoneScreen` (badan HP, status bar, transisi, host aplikasi), `PhoneApp` (interface), `app/*App` (14 aplikasi + Setup/Lock/Call/Panel),
  `ui/` (Draw, Ui, PhoneButton, SecretInput, AvatarFace, Fmt), `compat/` (titik rawan API: ScreenCompat, SoundCompat, ScreenshotCompat,
  PhotoTextures, HudCompat), `HeldScreenHud`, `NotificationHud`, `HandController`, `MoveCompat`, `Lang` (terjemahan; kunci = teks Inggris).
- Data pemain di `<dunia>/smartphone_mod/players/<uuid>.json`; akun & cadangan di `accounts.json`, `backups/`; sosial di `social.json`.

## 4. Fitur yang sudah ada di 0.5.1
14 aplikasi (Phone, Messages, Camera, Gallery, Browser, Music, Maps, Notes, Calculator, Settings, Bank, Social, Games/Block Blast, ChatGJLS),
setup awal (bahasa/akun/nama/warna/region), layar kunci (geser/pola/PIN/sandi), akun MySmapho + cadangan, bank multi-mata-uang (kurs live
bila server online), notifikasi + Quick panel, panggilan suara (SVC) + video avatar, flashlight blok cahaya, bahasa en/id (lengkap) + ms/es (sebagian).

## 5. Pelajaran API 26.2 (dari log build nyata)
- Record payload tidak boleh punya komponen bernama `type` (bentrok dengan `CustomPacketPayload.type()`): pakai `kind`.
- `ServerPlayer.displayClientMessage` hilang -> `sendSystemMessage`. `Options.hideGui` hilang -> `Minecraft.gui.hud.isHidden()` (setter tak
  terdokumentasi: refleksi di `HudCompat`).
- `AbstractButton.extractWidgetRenderState` bersifat `final`: override `extractContents(GuiGraphicsExtractor,int,int,float)`.
- GUI: `GuiGraphicsExtractor` (`fill`, `text`, `blit(RenderPipelines.GUI_TEXTURED, id, x,y,u,v,w,h,rw,rh,tw,th)`), `Screen.extractRenderState`,
  `Minecraft.gui.setScreen`. Keybind: `KeyMappingHelper.registerKeyMapping`, `KeyMapping.Category.register`. HUD: `HudElementRegistry.attachElementBefore`.
- Teks UI: `Style.withFont` diganti tipe parameternya (Identifier / FontDescription.Resource) -> pakai refleksi.
- Selalu cek impor antar-paket saya sendiri (build pernah gagal hanya karena kurang `import ...net.Net`).

## 6. Spesifikasi 0.6.0 (yang HARUS ditulis ulang)
**Hapus:** Trinkets (dependensi, `data/trinkets`, `TrinketsCompat`, slot, ikon slot), item/kelas/resep/lang Power Cell, item `smartphone_held`,
tombol P / keybind stow lama (sisakan R; Shift+R simpan), tile "Battery saver", logika isi daya & drain baterai.
R: HP di inventaris -> pindah ke offhand (swap); R lagi = mode kursor; HandLogic memindahkan item asli (tanpa salinan tampilan).

**Baterai = baterai perangkat asli** (klien membaca, kirim ke server tiap ~5 dtk, server menerima nilai apa pun 0-100):
Android (`/system/build.prop` atau env `ANDROID_ROOT`) -> `/sys/class/power_supply/*/capacity` (type Battery, scope bukan Device; status "Charging");
Windows -> PowerShell `Get-CimInstance Win32_Battery` (EstimatedChargeRemaining;BatteryStatus); macOS -> `pmset -g batt`;
Linux -> sysfs. Tidak ada baterai (PC) = tak terbatas (tampil "∞"); tak terbaca = anggap 100 dan tandai "--". Baca di thread latar tiap 30 dtk.

**Model milik pengguna** (`tools/assets/Smartphone.bbmodel`, format bebas, 7 kubus tanpa rotasi: body, frame(pelat kamera), volume, power, 3x cam):
layar = sisi +X (tekstur body 64x64, uv_width 32 -> faktor uv 16/32), punggung = -X, lebar di sumbu Z, tinggi di Y.
Konversi (sudah ada di `build_assets.py`): putar -90 derajat sumbu Y agar layar menghadap +Z: `x'=8.5-z, y'=y-1.5, z'=x+8`;
peta sisi north->east, east->south, south->west, west->north, up/down tetap (rotation 90/270). Geometri TIDAK diubah.
Varian warna = tekstur body/volume/power/camframe diwarnai ulang (layar dijaga hitam); varian kamera = hanya pelat + lensa (single/dual/quad/bar).
Item definition: composite [select(strings[0]=warna)->body, select(warna)->select(strings[1]=kamera)->cam]. `flags[0]` = senter menyala.
Transform tangan kiri (rata, layar ke kamera, hasil kalibrasi dari screenshot pengguna): `firstperson_lefthand` rotation [0,0,0],
translation [-2.3,6.8,2.7] (x DIBALIK Minecraft untuk tangan kiri), scale 0.42.

**Layar di model:** tidak bisa menggambar GUI di permukaan model item tanpa mixin -> `HeldScreenHud` menggambar overlay HUD yang posisinya DIHITUNG:
pusat model di ruang kamera `cx=-0.56-TX/16, cy=-0.52+TY/16, cz=-0.72+TZ/16`; `f=0.5/tan(FOV/2)` (FOV vertikal 70, satuan tinggi layar);
layar inti model: setengah lebar 4.0*S/16, setengah tinggi 7.0*S/16, kedalaman permukaan `cz+1.0*S/16`; `px = W/2 + f*H*(x/d)`, `py = H/2 - f*H*(y/d)`.
Isi: jam, baterai, ikon asli, atau layar panggilan (avatar). Tidak ikut animasi ayun tangan.

**Ikon:** `tools/assets/app_icons_sheet.png` (1254x1254, 14 ikon). Kotak potong ada di `build_assets.py`; urutan = phone, messages, camera, gallery,
browser, music, maps, notes, calculator, settings, bank, social, games, chatgjls. Dipotong, diberi mask squircle (n=4.2, inset 0.03) -> 128 px,
`.png.mcmeta {"texture":{"blur":true}}`; digambar dengan `blit(...)` dari `textures/gui/app/<id>.png`. Hapus halaman "App icons" di Settings.

**Font:** Inter (OFL) dari `/usr/share/fonts/opentype/inter/Inter-Medium.otf` & `Inter-SemiBold.otf`, disubset ke Latin (fontTools.subset, unicodes
U+0020-007E,00A0-024F,02C6-02DC,2010-2027,2030-203A,20A0-20BF,2190-2193,2212,2022,221E,2713,2192) -> `font/phone.otf`, `font/phone_bold.otf`;
`font/phone.json`: `{"providers":[{"type":"ttf","file":"smartphone_mod:phone.otf","shift":[0,0],"size":9.0,"oversample":4.0},{"type":"reference","id":"minecraft:default"}]}`.
Sertakan teks lisensi OFL. Semua teks lewat `Draw` -> `UiFont.comp(s,bold)` (`Component.literal(s).withStyle(style)`, style via refleksi `Style.withFont`).

**Wallpaper:** `PhoneSettings` punya wallpaper home (`wallpaper`,`wallpaperPhoto`) dan lock (`wallpaperLock`,`wallpaperLockPhoto`). Gambar dipilih dari perangkat:
desktop -> dialog berkas asli lewat refleksi `org.lwjgl.util.tinyfd.TinyFileDialogs.tinyfd_openFileDialog(title, path, null, null, false)`;
**Android/Zalith: dialog Android asli TIDAK bisa dipanggil dari mod** -> folder `<gameDir>/mysmapho/import` yang diisi lewat aplikasi berkas.
File yang dipilih DISALIN ke `<gameDir>/mysmapho/wallpapers/` (permanen). Gallery menampilkan gambar perangkat (screenshots, foto kamera, import, wallpapers;
png/jpg/bmp/gif) dan memilih target Home/Lock/Both. Transisi lock->home: home melebar dari strip bawah (clip expand).

**Toko:** katalog di `data/Shop` (USD minor units): warna graphite 0, silver 200, ocean 300, emerald 300, crimson 400, rose_gold 500, gold 800;
kamera triple 0, single 150, dual 300, quad 600, bar 800. Server (`ShopLogic`): `shop_buy` memvalidasi, memotong saldo bank HANYA setelah lolos,
menyimpan `owned` ("color:silver"...) per pemain; `shop_apply` hanya untuk item dimiliki. Hapus aksi `set_look` dari klien. `owned` tidak ikut cadangan
akun (dikelola server seperti saldo). UI: `StoreApp` (tab Warna/Kamera, preview `textures/gui/shop/<warna>__<kamera>.png`, tombol Buy/Apply).

**Senter terarah:** hanya aktif saat HP dipegang (main/offhand). Sinar `level.clip(ClipContext)` dari mata sejauh 24 blok; satu blok `minecraft:light`
(level 12) diletakkan di udara di depan permukaan yang kena sorot. HP dijatuhkan/dilempar dengan senter menyala (flag di custom_model_data) ->
cahaya di posisi ItemEntity (item tak punya arah hadap). Bersihkan saat mati/tak dipegang/keluar/stop server. Batasan: mesin cahaya vanilla radial,
bukan lampu sorot sejati.

## 7. Tidak bisa / perlu jujur ke pengguna
- **Google & YouTube asli di dalam game: tidak bisa dijamin.** Butuh browser tertanam (mis. MCEF/Chromium), hanya desktop, kompatibilitas 26.2 belum
  diverifikasi, tidak ada di Android/Zalith; DRM/codec YouTube bermasalah. Halaman Google/YouTube tiruan sudah dihapus dari rencana (pengguna melarang tiruan).
- Dialog galeri Android asli: tidak bisa (lihat atas).
- Layar interaktif sungguhan di permukaan model 3D: butuh mixin/renderer khusus yang belum bisa saya verifikasi.
- Video call = avatar wajah, bukan kamera. Terjemahan ms/es baru sebagian.

## 8. Cara lanjut di chat baru
1. Unggah: `mysmapho-26.2-source.zip`, ZIP serah-terima ini, `Smartphone.bbmodel`, ikon sheet (sudah ada di ZIP ini: `tools/assets/`).
2. Pesan awal: "Lanjutkan MySmapho dari HANDOFF.md: tulis ulang 0.6.0 (bagian 6) di atas ZIP 0.5.1, lalu kemas ZIP dan build.yml."
3. Setelah build: kirim log Actions dan screenshot posisi HP supaya transform/overlay disetel.

## 9. build.yml
Isinya sama seperti terakhir dipakai: checkout, ekstrak ZIP root, setup-java 25, setup-gradle 9.5.1, `gradle build --stacktrace` di `smartphone-mod`,
upload `smartphone-mod/build/libs/*.jar` (kecuali `-sources`).

## 10. Status tahap 1 (30 Des 2026), belum pernah di-build
SELESAI: hapus Trinkets/Power Cell/smartphone_held/keybind stow/Battery saver/drain; baterai perangkat asli (client/DeviceBattery.java);
R memindahkan HP asli ke offhand; ikon dari sheet; hapus halaman App icons; versi 0.6.0.
BELUM: model bbmodel + varian warna/kamera + toko (bagian 6 "Toko"), transform & overlay HeldScreenHud baru, font Inter,
wallpaper lock/home + Gallery, senter terarah.
CATATAN: build_assets.py juga membuat model & items/smartphone.json; jalankan utuh hanya bersamaan dengan kode toko.
