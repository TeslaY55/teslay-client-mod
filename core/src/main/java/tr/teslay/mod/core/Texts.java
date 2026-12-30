package tr.teslay.mod.core;

import java.util.HashMap;
import java.util.Map;

/** The words of the menu, Turkish and English. */
public final class Texts {
    private static final Map<String, String[]> ALL = new HashMap<>();
    static boolean turkish = true;

    private Texts() {}

    static {
        put("link.title", "Discord hesabını bağla", "Link your Discord account");
        put("link.1", "Discord sunucumuzda /bağla yaz, sana gelen kodu buraya gir.", "Type /bağla on our Discord server and enter the code you get here.");
        put("link.button", "Bağla", "Link");
        put("link.working", "Kontrol ediliyor…", "Checking…");
        put("connecting", "Ana sunucuya bağlanılıyor…", "Connecting to the main server…");
        put("clients.none", "Açık client yok", "No client is running");
        put("clients.help", "TeslaY Client'ı aç ve aynı Discord hesabına bağla. Birkaç saniye içinde burada görünür.", "Start TeslaY Client and link it to the same Discord account. It shows up here within a few seconds.");
        put("client.bots", "{0}/{1} bot açık", "{0} of {1} bots on");
        put("client.rename", "Adını değiştir", "Rename");
        put("link.data", "Mod, client'ınla TeslaY ana sunucusu üzerinden konuşur. Oyun verisi ve yazdıkların (şifreler dahil) oradan yalnızca aktarılır, içeriği kaydedilmez.", "The mod talks to your client through the TeslaY main server. Game data and what you type (passwords included) are only passed on there; their content is not stored.");
        put("wait.title", "Bu client'ta izin gerekiyor", "This client has to allow it once");
        put("wait.1", "TeslaY Client penceresindeki soruya İzin ver de. Bunu her client için bir kez yaparsın.", "Answer the question in the TeslaY Client window with Allow. You do this once per client.");
        put("wait.2", "İki ekranda da aynı kod yazmalı:", "Both screens have to show the same code:");
        put("denied.title", "İzin verilmedi", "Not allowed");
        put("denied.1", "Client'ta Reddet denmiş. 10 dakika sonra yeniden sorulur.", "It was refused in the client. It asks again after 10 minutes.");
        put("asking", "Client'a soruluyor…", "Asking the client…");
        put("loading", "Yükleniyor…", "Loading…");
        put("search", "Bot ara", "Search bots");
        put("new", "Yeni bot", "New bot");
        put("bots.none", "Bu client'ta henüz bot yok.", "This client has no bots yet.");
        put("bots.nomatch", "Aramaya uyan bot yok.", "No bot matches the search.");
        put("play", "Oyna", "Play");
        put("release", "Botu bırak", "Let go");
        put("start", "Başlat", "Start");
        put("stop", "Durdur", "Stop");
        put("rejoin", "Yeniden bağla", "Rejoin");
        put("online", "Sunucuda", "Online");
        put("connectingbot", "Bağlanıyor", "Connecting");
        put("offline.bot", "Kapalı", "Off");
        put("tip.rejoin", "Oynayabilmen için bot bir kez yeniden bağlanmalı.", "To be played, the bot has to join once more.");
        put("tip.translate", "Bot {0} sürümünde ve bu Minecraft sürümünde çevirici yok. Oynamak için Minecraft'ı {0} ya da 1.21.11 ile aç.", "The bot is on {0} and there is no translator for this Minecraft version. Open Minecraft {0} or 1.21.11 to play it.");
        put("tip.translateforge", "Bot {0} sürümünde. Oynamak için ViaForge modunu da kur ya da Minecraft'ı {0} ile aç.", "The bot is on {0}. Install the mod ViaForge too, or open Minecraft {0}, to play it.");
        put("tip.translatejava", "Bot {0} sürümünde. Oynamak için Minecraft'ı Java 17 ya da daha yenisiyle aç.", "The bot is on {0}. Start Minecraft with Java 17 or newer to play it.");
        put("tip.translateold", "Bot {0} sürümünde. Çevirici, bu Minecraft'tan o sürüme geçemiyor. Minecraft'ı daha yeni bir sürümle aç.", "The bot is on {0}. The translator cannot go from this Minecraft to that version. Open a newer Minecraft.");
        put("tip.busy", "Bot şu an başka yerden oynanıyor.", "Somebody plays this bot already.");
        put("tip.mine", "Bu botu şu an sen oynuyorsun. Scriptleri, oto-yanıtları ve diğer otomatik işleri bekliyor; bırakınca kaldıkları yerden devam eder.", "You are playing this bot. Its scripts, auto replies and other automatic work wait and go on where they were when you let go.");
        put("waits", "Ana hesabın {0} sunucusunda bekliyor.", "Your own account waits on {0}.");
        put("signin", "Bot Microsoft girişi bekliyor. Kod: {0}", "The bot waits for the Microsoft sign-in. Code: {0}");
        put("signin.open", "Giriş sayfasını aç", "Open the sign-in page");
        put("signin.copy", "Linki kopyala", "Copy the link");
        put("copied", "Kopyalandı", "Copied");
        put("tab.live", "Durum", "Status");
        put("tab.general", "Genel", "General");
        put("tab.link", "Bağlantı", "Connection");
        put("tab.scripts", "Scriptler", "Scripts");
        put("tab.replies", "Oto-yanıt", "Auto reply");
        put("live.up", "Açık kalma", "Online for");
        put("live.at", "Konum", "Position");
        put("live.scripts", "Script", "Script");
        put("live.replies", "Oto-yanıt", "Auto reply");
        put("live.none", "Yok", "None");
        put("live.idle", "Beklemede", "Idle");
        put("live.paused", "Duraklatıldı", "Paused");
        put("live.rules", "{0} kural açık", "{0} rules on");
        put("live.quiet", "Henüz konuşma yok.", "Nothing was said yet.");
        put("say", "Mesaj ya da /komut yaz", "Write a message or /command");
        put("send", "Gönder", "Send");
        put("time.d", "{0} gün {1} sa", "{0} d {1} h");
        put("time.h", "{0} sa {1} dk", "{0} h {1} min");
        put("time.m", "{0} dk", "{0} min");
        put("time.s", "{0} sn", "{0} s");
        put("name", "Bot adı", "Bot name");
        put("server", "Sunucu adresi", "Server address");
        put("version", "Minecraft sürümü", "Minecraft version");
        put("version.auto", "Otomatik", "Automatic");
        put("auth", "Giriş türü", "Account type");
        put("auth.offline", "Offline / Crack", "Offline / cracked");
        put("auth.microsoft", "Microsoft / Premium", "Microsoft / premium");
        put("email", "Microsoft e-postası", "Microsoft e-mail");
        put("count", "Kaç bot", "How many");
        put("count.hint", "Birden fazlaysa adlara sıra numarası eklenir: {0}, {1}…", "With more than one the names get numbers: {0}, {1}…");
        put("enabled", "Listede aktif", "Active in the list");
        put("proxy", "Proxy", "Proxy");
        put("proxy.none", "Yok, doğrudan bağlan", "None, connect directly");
        put("proxy.auto", "Otomatik dağıtım açık", "Shared out automatically");
        put("limit", "Trafik sınırı (MB)", "Traffic limit (MB)");
        put("unlimited", "Sınırsız", "Unlimited");
        put("password", "Sunucu giriş şifresi", "Server login password");
        put("password.saved", "Kayıtlı. Değiştirmek için yaz", "Saved. Type to change it");
        put("password.hint", "/login ve /register için", "For /login and /register");
        put("password.gone", "Kaydedince silinecek", "Goes away when you save");
        put("password.remove", "Kayıtlı şifreyi sil", "Remove the saved password");
        put("password.keep", "Silme", "Keep it");
        put("reconnect", "Sunucudan düşünce yeniden bağlan", "Reconnect after a disconnect");
        put("reconnect.min", "En az bekleme (sn)", "Shortest wait (s)");
        put("reconnect.max", "En çok bekleme (sn)", "Longest wait (s)");
        put("reconnect.tries", "En fazla deneme", "Most tries");
        put("reconnect.ban", "Ban yerse deneme", "Stop when banned");
        put("scripts.none", "Bu botun scripti yok.", "This bot has no scripts.");
        put("script.add", "Script ekle", "Add a script");
        put("script.remove", "Scripti sil", "Remove script");
        put("script.commands", "{0} komut", "{0} commands");
        put("script.name", "Script adı", "Script name");
        put("script.text", "Komutlar (her satıra bir tane)", "Commands (one per line)");
        put("script.hint", "/skyblock\n/warp afk", "/skyblock\n/warp afk");
        put("script.pause", "Komut arası (sn)", "Between commands (s)");
        put("script.loop", "Bitince baştan tekrarla", "Start over when done");
        put("script.again", "Tekrar bekleme (sn)", "Wait before repeating (s)");
        put("script.when", "Zamanlama", "Schedule");
        put("script.hour", "Saat", "Hour");
        put("script.minute", "Dakika", "Minute");
        put("script.day", "Ayın günü", "Day of the month");
        put("script.weekday", "Gün", "Day");
        put("script.cron", "Cron (saniye dakika saat gün ay hafta-günü)", "Cron (second minute hour day month weekday)");
        put("when.", "Yok (giriş yapınca)", "None (after joining)");
        put("when.minute", "Her dakika", "Every minute");
        put("when.hourly", "Her saat", "Every hour");
        put("when.daily", "Her gün", "Every day");
        put("when.weekly", "Her hafta", "Every week");
        put("when.monthly", "Her ay", "Every month");
        put("when.custom", "Özel (cron)", "Custom (cron)");
        put("weekday.0", "Pazar", "Sunday");
        put("weekday.1", "Pazartesi", "Monday");
        put("weekday.2", "Salı", "Tuesday");
        put("weekday.3", "Çarşamba", "Wednesday");
        put("weekday.4", "Perşembe", "Thursday");
        put("weekday.5", "Cuma", "Friday");
        put("weekday.6", "Cumartesi", "Saturday");
        put("replies.none", "Bu botun oto-yanıtı yok.", "This bot has no auto replies.");
        put("reply.add", "Kural ekle", "Add a rule");
        put("reply.remove", "Kuralı sil", "Remove rule");
        put("reply.new", "Yeni kural", "New rule");
        put("reply.pattern", "Sohbette bu yazı geçince", "When this is said in the chat");
        put("reply.action", "Botun yanıtı ya da /komutu", "The bot answers or runs");
        put("reply.console", "Konsola not", "Note in the console");
        put("reply.pause", "Gecikme (sn)", "Delay (s)");
        put("reply.regex", "Regex kullan", "Use a regex");
        put("changed", "Kaydedilmedi", "Not saved");
        put("changed.running", "Kaydedince bot yeniden bağlanır", "The bot rejoins when you save");
        put("changed.leave", "Kaydedilmemiş değişiklik var. Vazgeçmek için tekrar bas.", "There are unsaved changes. Press again to drop them.");
        put("cancel", "Vazgeç", "Cancel");
        put("save", "Kaydet", "Save");
        put("saving", "Kaydediliyor…", "Saving…");
        put("create", "Botu oluştur", "Create the bot");
        put("create.many", "{0} bot oluştur", "Create {0} bots");
        put("delete", "Botu sil", "Delete the bot");
        put("delete.sure", "Silmek için tekrar bas", "Press again to delete");
        put("sent", "Gönderildi", "Sent");
        put("saved", "Kaydedildi", "Saved");
        put("created", "Bot oluşturuldu", "Bot created");
        put("deleted", "Bot silindi", "Bot deleted");
        put("started", "Başlatılıyor", "Starting");
        put("stopped", "Durduruluyor", "Stopping");
        put("rejoining", "Yeniden bağlanıyor", "Rejoining");
        put("unlink", "Hesabı ayır", "Unlink the account");
        put("unlink.sure", "Ayırmak için tekrar bas", "Press again to unlink");
        put("main.lost", "TeslaY: Ana hesabının sunucu bağlantısı koptu. Botu bırakınca o sunucuya yeniden girersin.", "TeslaY: Your own account lost its server. When you let go of the bot, you join it again.");
        put("e.code", "Kod yanlış ya da süresi dolmuş. /bağla ile yeni kod al.", "The code is wrong or too old. Get a new one with /bağla.");
        put("e.rate", "Çok fazla deneme. Bir dakika bekle.", "Too many tries. Wait a minute.");
        put("e.token", "Hesabın ayrılmış. Yeniden bağla.", "The account was unlinked. Link it again.");
        put("e.offline", "Ana sunucuyla bağlantı koptu. Yeniden dene.", "The connection to the main server ended. Try again.");
        put("e.net.name", "teslay.com.tr adresi bulunamadı. İnternetini ya da DNS ayarını kontrol et.", "teslay.com.tr was not found. Check your internet or DNS.");
        put("e.net.trust", "Güvenli bağlantı doğrulanamadı. Antivirüs ya da VPN araya giriyor ya da bilgisayarın saati yanlış.", "The secure connection was not trusted. An antivirus or VPN interferes, or the clock is wrong.");
        put("e.net.secure", "Güvenli bağlantı kurulamadı. Antivirüs ya da VPN engelliyor olabilir.", "No secure connection. An antivirus or VPN may block it.");
        put("e.net.slow", "Ana sunucu cevap vermedi. VPN ya da güvenlik duvarı engelliyor olabilir.", "The main server did not answer. A VPN or firewall may block it.");
        put("e.net.refused", "Ana sunucu bağlantıyı kabul etmedi.", "The main server refused the connection.");
        put("e.net.cut", "Ana sunucu bağlantısı kesildi. VPN ya da güvenlik duvarı engelliyor olabilir.", "The connection was cut. A VPN or firewall may block it.");
        put("net.log", "Ayrıntı: {0}", "Details: {0}");
        put("e.client", "Client şu an açık değil.", "The client is not running now.");
        put("e.locked", "Bu client moda izin vermiyor.", "This client does not allow the mod.");
        put("e.notready", "Bot henüz hazır değil. Birkaç saniye sonra dene.", "The bot is not ready yet. Try again in a few seconds.");
        put("e.busybot", "Bot şu an başka yerden oynanıyor.", "Somebody plays this bot already.");
        put("e.busy", "Çok fazla bağlantı açık. Biraz sonra dene.", "Too many connections. Try again later.");
        put("e.timeout", "Client cevap vermedi. Tekrar dene.", "The client did not answer. Try again.");
        put("e.old", "Bu client'ın sürümü eski. TeslaY Client'ı güncelle.", "This client is too old. Update TeslaY Client.");
        put("e.other", "Olmadı: {0}", "It did not work: {0}");
    }

    private static void put(String key, String tr, String en) {
        ALL.put(key, new String[] {tr, en});
    }

    public static void language(String code) {
        turkish = code == null || code.isEmpty() || code.toLowerCase(java.util.Locale.ROOT).startsWith("tr");
    }

    public static String of(String key, Object... with) {
        String[] both = ALL.get(key);
        String text = both == null ? key : both[turkish ? 0 : 1];
        for (int i = 0; i < with.length; i++) {
            text = text.replace("{" + i + "}", String.valueOf(with[i]));
        }
        return text;
    }

    /** A reason of the main server or the client in words. */
    static String reason(String reason) {
        if (reason.startsWith("Desteklenmeyen") || reason.startsWith("Geçersiz")) {
            return of("e.old");
        }
        if (reason.contains("zaman aşımı")) {
            return of("e.timeout");
        }
        if (reason.contains("çevrimdışı") || reason.isEmpty()) {
            return of("e.client");
        }
        return ALL.containsKey("e." + reason) ? of("e." + reason) : of("e.other", reason);
    }
}
