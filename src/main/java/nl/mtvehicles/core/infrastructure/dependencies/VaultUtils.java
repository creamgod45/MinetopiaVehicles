package nl.mtvehicles.core.infrastructure.dependencies;

import net.milkbowl.vault.economy.Economy;
import nl.mtvehicles.core.infrastructure.enums.Message;
import nl.mtvehicles.core.infrastructure.modules.ConfigModule;
import nl.mtvehicles.core.infrastructure.modules.DependencyModule;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * Methods for Vault soft-dependency.<br>
 * @warn <b>Do not initialise this class directly. Use {@link DependencyModule#vault} instead.</b>
 */
public class VaultUtils {
    //This must only be called if DependencyModule made sure that Vault is installed.

    /**
     * 每次都向 Vault 取目前優先級最高的經濟提供者，不在 onLoad 時快取。
     * <p>DependencyModule 在 onLoad 建立本類別，那時其他插件都還沒 onEnable，
     * 在 onEnable 才註冊的經濟插件（例如 FoilaRPG、CMI）一定查不到；舊做法把 null 快取起來，
     * 之後永遠顯示「未找到经济插件」。改成用到時才查，也能跟著提供者的優先級與重新註冊變動。</p>
     */
    private static Economy economy() {
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServer().getServicesManager().getRegistration(Economy.class);
        return rsp == null ? null : rsp.getProvider();
    }

    /**
     * Default constructor - <b>do not use this.</b><br>
     * Use {@link DependencyModule#vault} instead.
     */
    public VaultUtils(){
        // 在 onLoad 呼叫：這時經濟插件還沒註冊，不在這裡查。伺服器啟動完成後由 Main 記錄連線結果。
    }

    /**
     * 再查一次經濟提供者（/vehicle vault setup 用）。
     * @return True if an economy plugin is linked.
     */
    public boolean retryEconomySetup(){
        return isEconomySetUp();
    }

    /**
     * Check whether an economy plugin is linked.
     * @return True if an economy plugin is set up and linked.
     */
    public boolean isEconomySetUp(){
        return economy() != null;
    }

    /**
     * Get name of the economy plugin.
     */
    public String getEconomyName(){
        Economy economy = economy();
        return economy == null ? "?" : economy.getName();
    }

    /**
     * Deposit money into player's account
     * @param p Player
     * @param amount Amount of money
     *
     * @return True if the withdrawal was successful, otherwise false (usually due to an unexpected error).
     */
    public boolean depositMoneyPlayer(OfflinePlayer p, double amount){ //true - successful, false - error
        Economy economy = economy();
        if (!isPriceOk(amount) || economy == null) return false;
        if (!economy.hasAccount(p)) return false;

        return economy.depositPlayer(p, amount).transactionSuccess();
    }

    /**
     * Remove/Withdraw money from player's account
     * @param p Player
     * @param amount Amount of money
     *
     * @return True if the withdrawal was successful, otherwise false (usually due to insufficient funds).
     */
    public boolean withdrawMoneyPlayer(OfflinePlayer p, double amount){ //true - payed, false - didn't
        Economy economy = economy();
        if (!isPriceOk(amount) || economy == null) return false;
        if (!economy.hasAccount(p)) return false;
        if (!economy.has(p, amount)){
            if (p.isOnline()) ConfigModule.messagesConfig.sendMessage(p.getPlayer(), Message.INSUFFICIENT_FUNDS);
            return false;
        }

        if (economy.withdrawPlayer(p, amount).transactionSuccess()){
            if (p.isOnline()) p.getPlayer().sendMessage(String.format(ConfigModule.messagesConfig.getMessage(Message.TRANSACTION_SUCCESSFUL), getMoneyFormat(amount)));
            return true;
        }
        return false;
    }

    /**
     * Get an amount of money in a string format (e.g. 23.8901 -> '$23,89').
     * This uses format specified by your economy plugin.
     * @param amount Amount of money
     */
    public String getMoneyFormat(double amount){
        Economy economy = economy();
        return economy == null ? String.valueOf(amount) : economy.format(amount);
    }

    /**
     * Check whether the price is greater than 0.
     * @param price Price
     * @return True if price is OK
     */
    private boolean isPriceOk(double price){
        return (price > 0);
    }
}
