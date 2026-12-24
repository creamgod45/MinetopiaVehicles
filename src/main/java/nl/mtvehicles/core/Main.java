package nl.mtvehicles.core;

import nl.mtvehicles.core.infrastructure.dataconfig.DefaultConfig;
import nl.mtvehicles.core.infrastructure.enums.SoftDependency;
import nl.mtvehicles.core.infrastructure.modules.*;
import nl.mtvehicles.core.infrastructure.utils.PluginUpdater;
import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * The plugin's main class
 */
public class Main extends JavaPlugin {
    /**
     * The plugin instance
     */
    public static Main instance;

    /**
     * <b>Version of config.yml AND vehicles.yml - must be equal to the version in SuperSecretSettings.</b><br>
     *
     * We might not change config in every version, why bother creating a new config file on every update then?
     * Change this EVERY TIME you edit config. OTHERWISE, DON'T TOUCH IT.
     *
     * @see nl.mtvehicles.core.infrastructure.dataconfig.SecretSettingsConfig
     */
    final public static String configVersion = "2.5.6-b";
    /**
     * <b>Version of messages_xx.yml files - must be equal to the version in SuperSecretSettings.</b><br>
     *
     * This variable works exactly as {@link #configVersion}.
     */

    final public static String messagesVersion = "2.5.8-dev7";

    @Override
    public void onEnable() {

        instance = this;

        if (!new VersionModule().isSupportedVersion()) return;

        logInfo("Plugin has been loaded!");
        if (VersionModule.isPreRelease) logWarning("Be aware: You are using a pre-release. It might not be stable and it's generally not advised to use it on a production server.");
        logInfo("--------------------------");
        logInfo("Welcome by MTVehicles v" + VersionModule.getPluginVersion() + "!");
        logInfo("Thanks for using our plugin.");
        logInfo("--------------------------");

        disableNBTAPIVersionMessages();
        loadSkript();

        new CommandModule();
        new ListenersModule();
        new MetricsModule();
        new LoopModule();
        new ConfigModule();

        if ((boolean) ConfigModule.defaultConfig.get(DefaultConfig.Option.AUTO_UPDATE)) PluginUpdater.checkNewVersion(getServer().getConsoleSender());

        // 經濟插件在各自的 onEnable 才向 Vault 註冊；等伺服器啟動完成（第一個全域 tick）再記錄有沒有連上。
        Bukkit.getGlobalRegionScheduler().runDelayed(this, t -> logEconomyHook(), 1L);
    }

    private void logEconomyHook(){
        if (!DependencyModule.isDependencyEnabled(SoftDependency.VAULT)) {
            if (getServer().getPluginManager().getPlugin("Vault") == null) return;
            // onLoad 時 Vault 還沒載入（載入順序不同）：現在補上
            DependencyModule.vault = new nl.mtvehicles.core.infrastructure.dependencies.VaultUtils();
            DependencyModule.loadedDependencies.add(SoftDependency.VAULT);
        }
        if (DependencyModule.vault.isEconomySetUp()) {
            logInfo("Vault economy hooked: " + DependencyModule.vault.getEconomyName());
        } else {
            logWarning("MTVehicles connected to Vault, but found no linked economy plugin (checked again on every purchase).");
        }
    }

    @Override
    public void onLoad(){
        new DependencyModule();
    }

    @Override
    public void onDisable(){
        ConfigModule.vehicleDataConfig.saveToDisk();
        if (DependencyModule.isDependencyEnabled(SoftDependency.PLACEHOLDER_API)) DependencyModule.placeholderAPI.unregisterOnDisable();
    }

    public static String getFileAsString() {
        return String.valueOf(Main.instance.getFile());
    }

    /**
     * Register a listener
     * @see ListenersModule
     */
    public void registerListener(Listener listener) {
        Bukkit.getPluginManager().registerEvents(listener, this);
    }

    private void disableNBTAPIVersionMessages(){
        de.tr7zw.changeme.nbtapi.utils.MinecraftVersion.disableUpdateCheck();
    }

    private void loadSkript(){
        if (DependencyModule.isDependencyEnabled(SoftDependency.SKRIPT)){
            try {
                DependencyModule.skript.load();
            } catch (Exception e){
                Bukkit.getLogger().severe("MTVehicles could not load Skript addon. (Maybe you've just reloaded the plugin with PlugMan?)");
            }
        }
    }

    /**
     * Disable the plugin (when a fatal error occurs)
     */
    public static void disablePlugin(){
        logSevere("Disabling the plugin (a critical bug might have occurred)...");
        instance.setEnabled(false);
    }

    /**
     * Log an informative message to the console
     */
    public static void logInfo(String text){
        instance.getLogger().info(text);
    }

    /**
     * Log a warning to the console (yellow)
     */
    public static void logWarning(String text){
        instance.getLogger().warning(text);
    }

    /**
     * Log a message warning about a severe issue to the console (red)
     */
    public static void logSevere(String text){
        instance.getLogger().severe(text);
    }

    /**
     * Run a task using a bukkit scheduler
     */
    public static void schedulerRun(Runnable task){
        // Folia：沒有實體的工作放全域排程
        Bukkit.getGlobalRegionScheduler().execute(instance, task);
    }

    /** Folia：在實體所在的區域執行緒上跑；已經在那個執行緒上就直接跑。 */
    public static void schedulerRun(org.bukkit.entity.Entity entity, Runnable task){
        if (Bukkit.isOwnedByCurrentRegion(entity)) {
            task.run();
        } else {
            entity.getScheduler().run(instance, t -> task.run(), null);
        }
    }

    /**
     * Check if all objects are not null
     * @param objects Objects to check
     * @return True if all objects are not null, false otherwise
     */
    public static boolean isNotNull(Object... objects){
        for (Object object : objects) {
            if (object == null) {
                return false;
            }
        }
        return true;
    }
}
