# ELEMENTAL POWER

Mod RPG action untuk Minecraft Java **1.21.4** (Fabric, Java 21, GeckoLib 4.8).

> **Status:** kod ini BELUM di-compile atau diuji dalam game. Build pertama mungkin memaparkan error.
> Salin log error itu dan hantar semula untuk dibaiki.

## Bina

**Cara 1: GitHub Actions (tidak perlu PC berkuasa)**
1. Buat repository baru dan muat naik semua isi folder ini, termasuk folder `.github`.
2. Buka tab **Actions**, pilih **build**.
3. Selepas siap, muat turun artifact `elementalpower-jar`. Guna jar yang tiada `-sources` pada namanya.

**Cara 2: Di PC**
Pasang JDK 21 dan Gradle 8.12, kemudian jalankan `gradle build`. Jar berada di `build/libs/`.
Untuk terus menguji: `gradle runClient`.

## Pasang
Fabric Loader 0.16.9 atau lebih baru, dan letakkan dalam folder `mods`:
- Fabric API (1.21.4)
- GeckoLib 4.8 (Fabric 1.21.4)
- jar mod ini

Untuk multiplayer, pasang pada server dan semua pemain.

## Kawalan (boleh ditukar dalam Options > Controls)
| Kekunci | Fungsi |
|---|---|
| Z | Combat Stance (hidupkan dahulu untuk bertarung) |
| Klik kiri | Light attack, 3 combo |
| X | Heavy attack |
| Left Alt | Dash |
| R, G, C | Skill 1 hingga 3 |
| V | Ultimate |
| B | Kunci sasaran |
| Klik kanan (senjata) | Special ability |
| H | Menu skill |
| J | Pilih elemen |
| K | Forge (craft dan upgrade) |

Semasa Combat Stance, anda tidak boleh melombong. Tekan Z untuk keluar.

## Cara bermain
1. Pilih elemen pertama semasa masuk dunia.
2. Dapatkan **shard** daripada ore (Y -40 hingga 40), monster, shrine atau dungeon.
3. Tekan K untuk craft senjata, armor, core dan altar.
4. Bunuh musuh untuk XP. Skill 2 terbuka pada Lv 3, skill 3 pada Lv 6.
5. Ultimate: capai Lv 10, kemudian guna satu lagi core elemen itu.
6. Core elemen lain membuka elemen tersebut.
7. Boss: klik kanan altar dengan tangan kosong sambil membawa 4 shard yang sepadan.

**Dungeon:** cari tiang bercahaya di permukaan dan turun melalui tangga. Di bawah dewan utama,
pecahkan lantai *cracked stone bricks* untuk mencari bilik boss tersembunyi.
Struktur hanya muncul dalam chunk baru di Overworld.

## Struktur projek
`src/main/java/com/elementalpower/`: elements, combat, abilities, animations, entities, bosses, items,
weapons, armor, gui, hud, progression, data, registry, network, world, client, mixin.

`tools/generate_assets.py` menjana semula semua texture, model, animasi, bunyi dan fail bahasa
(perlukan Pillow, numpy dan ffmpeg).

## Had semasa
- Tiada datapack: tiada recipe atau advancement vanilla. Crafting melalui Forge (K), achievement dalam menu H.
- Animasi pemain guna sistem keyframe sendiri. Senjata guna model kiub 3D, digerakkan oleh animasi pemain.
  GeckoLib digunakan untuk boss dan kesan sihir.
- "Lighting" ialah model yang bercahaya, bukan cahaya dinamik yang menerangi dunia.
- Seni ialah pixel art ringkas yang dijana, dan bunyi disintesis. Boleh diganti dengan fail buatan Blockbench.
- Keseimbangan damage, cooldown dan kekerapan struktur belum diuji.
