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
        upgradeTraditionalChinese();
        for (String lang : Language.getAllLanguageCodes()) {
            saveLanguageFile(lang);
        }
        if (!setLanguageFile(ConfigModule.secretSettings.getMessagesLanguage())){
            Main.instance.getLogger().severe("Messages.yml for your desired language could not be found. Disabling the plugin...");
            Main.disablePlugin();
        }
    }

    /**
     * Foila 版：messages_cn.yml 換成繁體中文。磁碟上的檔案沒有 foilaTw 標記（或版本較舊）就備份成
     * messages_cnOld_<時間>.yml，再寫入 jar 裡的新版。
     */
    private void upgradeTraditionalChinese() {
        java.io.File f = new java.io.File(Main.instance.getDataFolder(), "messages/messages_cn.yml");
        if (!f.exists()) return;
        int bundled = 1;
        int onDisk = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(f).getInt("foilaTw", 0);
        if (onDisk >= bundled) return;
        String time = new java.text.SimpleDateFormat("dd_MM_yyyy-HH_mm_ss").format(new java.util.Date());
        f.renameTo(new java.io.File(f.getParentFile(), "messages_cnOld_" + time + ".yml"));
        Main.instance.saveResource("messages/messages_cn.yml", true);
        Main.instance.getLogger().info("messages_cn.yml 已換成繁體中文版（舊檔備份為 messages_cnOld_" + time + ".yml）");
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
