package nl.mtvehicles.core.infrastructure.dataconfig;

import nl.mtvehicles.core.Main;
import nl.mtvehicles.core.infrastructure.enums.ConfigType;
import nl.mtvehicles.core.infrastructure.enums.Language;
import nl.mtvehicles.core.infrastructure.enums.Message;
import nl.mtvehicles.core.infrastructure.utils.TextUtils;
import nl.mtvehicles.core.infrastructure.models.MTVConfig;
import nl.mtvehicles.core.infrastructure.modules.ConfigModule;
import org.bukkit.command.CommandSender;

import java.io.File;
import java.util.Locale;

/**
 * Methods for message files.<br>
 * <b>Do not initialise this class directly. Use {@link ConfigModule#messagesConfig} instead.</b>
 */
public class MessagesConfig extends MTVConfig {
    private Language language;

    /**
     * Default constructor which gets an appropriate file based on the plugin's language (set in SuperSecretSettings) - <b>do not use this.</b><br>
     * Use {@link ConfigModule#messagesConfig} instead.
     */
    public MessagesConfig() {
        super(ConfigType.MESSAGES);
        migrateFoilaTraditionalChinese();
        for (String lang : Language.getAllLanguageCodes()) {
            saveLanguageFile(lang);
        }
        if (!setLanguageFile(ConfigModule.secretSettings.getMessagesLanguage())){
            Main.instance.getLogger().severe("Messages.yml for your desired language could not be found. Disabling the plugin...");
            Main.disablePlugin();
        }
    }

    /**
     * Foila 版：先前的版本把 messages_cn.yml 改成了繁體中文（檔案裡有 foilaTw 標記）。現在簡體中文回到 cn、
     * 繁體中文改用 messages_tw.yml。磁碟上的 cn 檔若帶 foilaTw 標記，就備份成 messages_cnOld_&lt;時間&gt;.yml
     * 再換回 jar 裡的簡體版；伺服器原本選的是 cn 的話改成 tw，讓看到的文字維持繁體中文。
     * 另外還沒選過語言（ns）的伺服器改用出廠預設 tw。
     */
    private void migrateFoilaTraditionalChinese() {
        // 出廠預設是繁體中文：還沒選過語言（ns）的伺服器直接用 tw；已經選過的不動。
        if ("ns".equalsIgnoreCase(ConfigModule.secretSettings.getMessagesLanguage())) {
            ConfigModule.secretSettings.setMessagesLanguage(Language.TW);
            Main.instance.getLogger().info("No plugin language chosen yet, using Traditional Chinese (tw). Change it with /vehicle language.");
        }
        File f = new File(Main.instance.getDataFolder(), "messages/messages_cn.yml");
        if (!f.exists()) return;
        if (!org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(f).contains("foilaTw")) return;
        String time = new java.text.SimpleDateFormat("dd_MM_yyyy-HH_mm_ss").format(new java.util.Date());
        f.renameTo(new File(f.getParentFile(), "messages_cnOld_" + time + ".yml"));
        Main.instance.saveResource("messages/messages_cn.yml", true);
        Main.instance.getLogger().info("messages_cn.yml is Simplified Chinese again (old Traditional file backed up as messages_cnOld_" + time + ".yml). Traditional Chinese is now messages_tw.yml.");
        if ("cn".equalsIgnoreCase(ConfigModule.secretSettings.getMessagesLanguage())) {
            ConfigModule.secretSettings.setMessagesLanguage(Language.TW);
            Main.instance.getLogger().info("Plugin language changed from cn to tw to keep Traditional Chinese messages.");
        }
    }

    /**
     * Get a message and fill in its placeholders, e.g. {@code format(Message.RECALL_SUCCESS, "plate", plate)}
     * replaces {@code %plate%}.
     * @param message Message (enum)
     * @param placeholders Pairs of placeholder name (without %) and value
     */
    public String format(Message message, Object... placeholders) {
        String msg = getMessage(message);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            msg = msg.replace("%" + placeholders[i] + "%", String.valueOf(placeholders[i + 1]));
        }
        return msg;
    }

    /**
     * Get a message by its key (in plugin's set language).
     * @param key Key of the message - as String
     * @deprecated This may lead to issues - use {@link #getMessage(Message)} instead.
     */
    @Deprecated
    public String getMessage(String key) {
        String msg = "";
        try {
            msg = TextUtils.colorize((String) this.getConfiguration().get(key));
        } catch (Exception e){
            Main.instance.getLogger().severe("An error occurred while retrieving a custom message from the messages.yml!");
        }
        return msg;
    }

    /**
     * Get a message by its key (in plugin's set language).
     * @param message Message (enum)
     */
    public String getMessage(Message message){
        String msg = "";
        try {
            msg = TextUtils.colorize(this.getConfiguration().getString(message.getKey()));
        } catch (Exception e){
            Main.instance.getLogger().severe("An error occurred while retrieving a custom message from the messages.yml!");
        }
        return msg;
    }

    /**
     * Send a message to a player/console by its key (in plugin's set language).
     * @param receiver Player/Console
     * @param key Key of the message - as String
     * @deprecated This may lead to issues - use {@link #sendMessage(CommandSender, Message)} instead.
     */
    @Deprecated
    public void sendMessage(CommandSender receiver, String key) {
        receiver.sendMessage(getMessage(key));
    }

    /**
     * Send a message to a player/console by its key (in plugin's set language).
     * @param receiver Player/Console
     * @param message Message (enum)
     */
    public void sendMessage(CommandSender receiver, Message message) {
        receiver.sendMessage(getMessage(message));
    }

    /**
     * Set this class to work with the appropriate language file
     * @param languageCode 'xx' in 'messages_xx.yml'
     * @return True if successful
     */
    public boolean setLanguageFile(String languageCode){
        String countryCode = (languageCode.equals("ns")) ? "en" : languageCode;
        this.language = (Language.isSupported(languageCode)) ? Language.valueOf(languageCode.toUpperCase(Locale.ROOT)) : Language.CUSTOM;
        String fileName = "messages/messages_" + countryCode + ".yml";
        File languageFile = new File(Main.instance.getDataFolder(), fileName);
        if (!languageFile.exists()) return false;

        this.setFileName(fileName);
        this.setConfigFile(new File(Main.instance.getDataFolder(), fileName));
        this.reload();
        return true;
    }

    /**
     * Save a messages file
     * @param countryCode 'xx' in 'messages_xx.yml'
     */
    private void saveLanguageFile(String countryCode){
        String fileName = "messages/messages_" + countryCode + ".yml";

        File languageFile = new File(Main.instance.getDataFolder(), fileName);
        if (!languageFile.exists()) Main.instance.saveResource(fileName, false);
    }

    /**
     * Save new language files (when updating from a lower version)
     * @param time Old messages files will be renamed and will contain this time
     */
    public void saveNewLanguageFiles(String time){
        for (String lang : Language.getAllLanguageCodes()) {
            File messagesFile = new File(Main.instance.getDataFolder(), "messages/messages_" + lang + ".yml");
            if (!messagesFile.exists()) continue;
            messagesFile.renameTo(new File(Main.instance.getDataFolder(), "messages/messages_" + lang + "Old_" + time + ".yml"));
            Main.instance.saveResource("messages/messages_" + lang + ".yml", true);
        }
    }
}
