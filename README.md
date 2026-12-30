# TeslaY Client Mod

[TeslaY Client](https://teslay.com.tr) botlarını kendi Minecraft'ından yönet ve kendin oyna. (English below)

- Botlarını gör, başlat, durdur, oluştur, ayarlarını değiştir.
- Bir botu seçip **Oyna** de: dünyası Minecraft'ında açılır, onu sen oynarsın. Bu sırada kendi hesabın sunucusunda bekler.
- Client'ın başka bir bilgisayarda ya da sunucuda çalışıyor olabilir.
- Botun sürümü Minecraft'ınınkinden farklı olabilir: gereken çeviriciler modun içindedir.

## Kurulum

1. Minecraft sürümün için bir mod yükleyici kur: [Fabric](https://fabricmc.net) (1.13'ten eski sürümler için [Legacy Fabric](https://legacyfabric.net)), [Quilt](https://quiltmc.org), [Forge](https://files.minecraftforge.net) ya da [NeoForge](https://neoforged.net).
2. Sürümüne uyan mod dosyasını `.minecraft/mods` klasörüne koy. Fabric ve Quilt aynı dosyayı açar; Forge ve NeoForge için adı `-forge` ile biten dosyayı al.
3. Oyunda **Z** tuşuna bas (Seçenekler → Kontroller → "TeslaY Client" ile değiştirilir).
4. Discord'da `/bağla` yaz, gelen kodu moda gir, TeslaY Client penceresinde izin ver.

## Hangi Minecraft'tan hangi bot oynanır

Fabric ve Quilt:

| Minecraft'ın | Aynı sürümdeki bot | Başka sürümdeki bot |
|---|---|---|
| 26.1 - 26.4.1, 1.21.11, 1.20.5 - 1.20.6, 1.19.4, 1.18.2 | Evet | Evet |
| 1.17.1, 1.16.4 - 1.16.5, 1.15.2, 1.14.4 | Evet | Evet, Minecraft Java 17 ya da daha yenisiyle açılırsa |
| 1.12.2, 1.8.9 | Evet | Evet, 1.21.5'e kadar |
| 1.8 - 1.21.10 arasındaki diğer sürümler (1.13 hariç) | Evet | Hayır |

Forge ve NeoForge: aynı sürümdeki botlar oynanır. Başka sürümdeki bot için ücretsiz [ViaForge](https://modrinth.com/mod/viaforge) modunu da
kur (onun bulunduğu sürümlerde). NeoForge dosyası 1.20.5 ve sonrası içindir.

Oynanarak denenenler: Fabric 1.8.9, 1.21.11, 26.3 ve 26.4.1; Quilt 1.21.11 ve 26.3; NeoForge 1.21.11 ve 26.3; Forge 1.8.9, 1.12.2, 1.16.5, 1.20.1,
1.21.11 ve 26.3. Öteki dosyalar aynı koddan derlenir ama her biri tek tek oynanmadı.

## Güvenlik

Mod yalnızca `teslay.com.tr` ile şifreli konuşur; yüzleri çizmek için Mojang'dan skin indirir. Discord hesabını bağlayan anahtar
`.minecraft/config` içinde durur, kimseyle paylaşma. Kararları mod değil, TeslaY Client ve ana sunucu verir: her mod için
client'ta ayrıca izin istenir.

**Verilerin nereden geçiyor?** Mod ile client'ın, TeslaY ana sunucusu üzerinden konuşur; böylece kimsenin port açması gerekmez. Oynadığın
botun oyun verisi ve moda yazdıkların (sohbet, komutlar, `/login` gibi şifreler dahil) oradan yalnızca aktarılır, içeriği kaydedilmez. Yol
iki yanda da şifrelidir ama uçtan uca değildir: veri ana sunucunun belleğinden (ve önündeki Cloudflare'den) geçer. Bu bağlantı için ana sunucuda yalnızca bağladığın Discord hesabı,
Minecraft adın ve bağlanma tarihlerin durur; 90 gün kullanılmayan bağlantı silinir.

Bir açık bulursan lütfen önce Discord'dan TeslaY ekibine yaz.

## Derleme

Java 21 ile Gradle 9.2.1 (Minecraft 26.x için Java 25 ile Gradle 9.9.4):

```
gradle -Pmc=1.21.11 remapJar
gradle -Pmc=26.3 jar
gradle -Pmc=1.21.11 forgeJar
```

Sürümlerin listesi `versions` klasöründedir; dosya `build/<sürüm>/libs` içine çıkar.

---

# English

Manage your [TeslaY Client](https://teslay.com.tr) bots from your own Minecraft, and play them yourself: see, start, stop, create and
edit them, or press **Play** to take one over while your own account waits on its server. The client may run on another computer.
A bot may be on another Minecraft version than your game: the translators it takes are part of the mod.

**Install:** Fabric (Legacy Fabric before 1.13), Quilt, Forge or NeoForge for your Minecraft, the mod file of your version into
`.minecraft/mods`: the one ending in `-forge` for Forge and NeoForge, the other for Fabric and Quilt. Press **Z** in the game (Options → Controls → "TeslaY Client"), type `/bağla` on Discord and enter the code.

**Where does your data go?** The mod and your client talk through the TeslaY main server, so nobody has to open a port. The game data of the
bot you play and what you type in the mod (chat, commands and passwords such as `/login` included) are only passed on there; their content
is not stored. Both legs are encrypted, but not end to end: the data passes through the memory of the main server (and Cloudflare in front of it). For this link the main server keeps only the
Discord account you linked, your Minecraft name and the dates you connected; a link unused for 90 days is deleted.

**Other versions, on Fabric and Quilt:** 26.1 - 26.4.1, 1.21.11, 1.20.5 - 1.20.6, 1.19.4 and 1.18.2 can play bots of other versions; 1.17.1, 1.16.4 - 1.16.5,
1.15.2 and 1.14.4 when Minecraft runs on Java 17 or newer; 1.12.2 and 1.8.9 up to 1.21.5. The remaining versions play bots of their own version.
Forge and NeoForge (NeoForge from 1.20.5 on) need the free mod [ViaForge](https://modrinth.com/mod/viaforge) for bots of other versions.

**Played in tests:** Fabric 1.8.9, 1.21.11, 26.3, 26.4.1; Quilt 1.21.11, 26.3; NeoForge 1.21.11, 26.3; Forge 1.8.9, 1.12.2,
1.16.5, 1.20.1, 1.21.11, 26.3. The other files are built from the same code but were not each played.

**Build:** `gradle -Pmc=1.21.11 remapJar` or `forgeJar` (Java 21, Gradle 9.2.1), `gradle -Pmc=26.3 jar` (Java 25, Gradle 9.9.4).

## Licence / Lisans

The code is under the [GNU GPL version 3](LICENSE). Copyright (C) 2026 TeslaY Projects. What else is in the mod, and under which licence:
[THIRD-PARTY.md](THIRD-PARTY.md). The TeslaY name and logo are not part of the licence. Not an official Minecraft product; not approved by
or associated with Mojang or Microsoft.
