# TeslaY Client Mod

[TeslaY Client](https://teslay.com.tr) botlarını kendi Minecraft'ından yönet ve kendin oyna. (English below)

- Botlarını gör, başlat, durdur, oluştur, ayarlarını değiştir.
- Bir botu seçip **Oyna** de: dünyası Minecraft'ında açılır, onu sen oynarsın. Bu sırada kendi hesabın sunucusunda bekler.
- Client'ın başka bir bilgisayarda ya da sunucuda çalışıyor olabilir.
- Botun sürümü Minecraft'ınınkinden farklı olabilir: gereken çeviriciler modun içindedir.

## Kurulum

1. Minecraft sürümün için [Fabric Loader](https://fabricmc.net) kur (1.13'ten eski sürümler için [Legacy Fabric](https://legacyfabric.net)).
2. Sürümüne uyan mod dosyasını `.minecraft/mods` klasörüne koy. Başka bir dosya gerekmez.
3. Oyunda **Z** tuşuna bas (Seçenekler → Kontroller → "TeslaY Client" ile değiştirilir).
4. Discord'da `/bağla` yaz, gelen kodu moda gir, TeslaY Client penceresinde izin ver.

## Hangi Minecraft'tan hangi bot oynanır

| Minecraft'ın | Aynı sürümdeki bot | Başka sürümdeki bot |
|---|---|---|
| 26.1 - 26.4.1, 1.21.11, 1.20.5 - 1.20.6, 1.19.4, 1.18.2 | Evet | Evet |
| 1.17.1, 1.16.4 - 1.16.5, 1.15.2, 1.14.4 | Evet | Evet, Minecraft Java 17 ya da daha yenisiyle açılırsa |
| 1.12.2, 1.8.9 | Evet | Evet, 1.21.5'e kadar |
| 1.8 - 1.21.10 arasındaki diğer sürümler (1.13 hariç) | Evet | Hayır |

## Güvenlik

Mod yalnızca `teslay.com.tr` ile şifreli konuşur; yüzleri çizmek için Mojang'dan skin indirir. Discord hesabını bağlayan anahtar
`.minecraft/config` içinde durur, kimseyle paylaşma. Kararları mod değil, TeslaY Client ve ana sunucu verir: her mod için
client'ta ayrıca izin istenir. Bir açık bulursan lütfen önce Discord'dan TeslaY ekibine yaz.

## Derleme

Java 21 ile Gradle 9.2.1 (Minecraft 26.x için Java 25 ile Gradle 9.9.4):

```
gradle -Pmc=1.21.11 remapJar
gradle -Pmc=26.3 jar
```

Sürümlerin listesi `versions` klasöründedir; dosya `build/<sürüm>/libs` içine çıkar.

---

# English

Manage your [TeslaY Client](https://teslay.com.tr) bots from your own Minecraft, and play them yourself: see, start, stop, create and
edit them, or press **Play** to take one over while your own account waits on its server. The client may run on another computer.
A bot may be on another Minecraft version than your game: the translators it takes are part of the mod.

**Install:** Fabric Loader for your Minecraft (Legacy Fabric before 1.13), the mod file of your version into `.minecraft/mods`, nothing
else. Press **Z** in the game (Options → Controls → "TeslaY Client"), type `/bağla` on Discord and enter the code.

**Other versions:** 26.1 - 26.4.1, 1.21.11, 1.20.5 - 1.20.6, 1.19.4 and 1.18.2 can play bots of other versions; 1.17.1, 1.16.4 - 1.16.5,
1.15.2 and 1.14.4 when Minecraft runs on Java 17 or newer; 1.12.2 and 1.8.9 up to 1.21.5. The remaining versions play bots of their own version.

**Build:** `gradle -Pmc=1.21.11 remapJar` (Java 21, Gradle 9.2.1) or `gradle -Pmc=26.3 jar` (Java 25, Gradle 9.9.4).

## Licence / Lisans

The code is under the [GNU GPL version 3](LICENSE). Copyright (C) 2026 TeslaY Projects. What else is in the mod, and under which licence:
[THIRD-PARTY.md](THIRD-PARTY.md). The TeslaY name and logo are not part of the licence. Not an official Minecraft product; not approved by
or associated with Mojang or Microsoft.
