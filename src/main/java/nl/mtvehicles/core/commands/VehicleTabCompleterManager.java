package nl.mtvehicles.core.commands;

import lombok.Getter;
import nl.mtvehicles.core.commands.vehiclesubs.VehicleEdit;
import nl.mtvehicles.core.infrastructure.vehicle.VehicleUtils;
import nl.mtvehicles.core.infrastructure.modules.CommandModule;
import nl.mtvehicles.core.infrastructure.modules.ConfigModule;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Tab completer for /mtv command
 */
public class VehicleTabCompleterManager implements org.bukkit.command.TabCompleter {

    @Getter
    private static HashMap<String, String> vehicleList = new HashMap<>();
    
    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NotNull String[] strings) {
        if (strings.length == 1) {
            // 只列出有權限的子指令
            return getApplicableTabCompleters(strings[0], CommandCatalog.allowedNames(commandSender));
        }
        if (strings.length < 2) return Collections.emptyList();
        String sub = strings[0].toLowerCase(Locale.ROOT);
        String last = strings[strings.length - 1];
        int n = strings.length;
        boolean admin = commandSender.hasPermission("mtvehicles.admin");
        // 沒有這個子指令的權限就不補全參數（避免列出別人的車牌）
        for (CommandCatalog.Entry e : CommandCatalog.ENTRIES) {
            if (e.name.equals(sub) && !e.allowed(commandSender)) return Collections.emptyList();
        }

        switch (sub) {
            case "edit":
                if (n == 2) {
                    List<String> suggestions = new ArrayList<>(onlinePlayers());
                    suggestions.addAll(VehicleEdit.getEditCommands());
                    return getApplicableTabCompleters(last, suggestions);
                } else if (n == 3 && Bukkit.getPlayer(strings[1]) != null) {
                    return getApplicableTabCompleters(last, VehicleEdit.getEditCommands());
                }
                break;
            case "give":
            case "givecar":
            case "givevoucher":
                if (n == 2) return getApplicableTabCompleters(last, onlinePlayers());
                if (n == 3 && sub.equals("give")) return getApplicableTabCompleters(last, vehicleList.keySet());
                if (n == 3) return getApplicableTabCompleters(last, vehicleList.values());
                if (n == 4 && sub.equals("give") && commandSender.hasPermission("mtvehicles.givevoucher"))
                    return getApplicableTabCompleters(last, Collections.singletonList("--voucher:true"));
                break;
            case "buy":
                if (n == 2) return getApplicableTabCompleters(last, vehicleList.keySet());
                if (n == 3 && commandSender.hasPermission("mtvehicles.buyvoucher"))
                    return getApplicableTabCompleters(last, Collections.singletonList("--voucher:true"));
                break;
            case "buycar":
            case "buyvoucher":
                if (n == 2) return getApplicableTabCompleters(last, vehicleList.values());
                break;
            case "addrider":
            case "addmember":
            case "removerider":
            case "removemember":
            case "setowner":
            case "restore":
                if (n == 2) return getApplicableTabCompleters(last, onlinePlayers());
                break;
            case "givefuel":
                if (n == 2) return getApplicableTabCompleters(last, onlinePlayers());
                if (n == 3) return getApplicableTabCompleters(last, Arrays.asList("25", "50", "100"));
                break;
            case "recall":
                if (n == 2) return getApplicableTabCompleters(last, plates(commandSender, admin));
                break;
            case "despawn":
                if (n == 2) return getApplicableTabCompleters(last, plates(commandSender, true));
                break;
            case "delete":
                if (n == 2) {
                    List<String> options = new ArrayList<>(plates(commandSender, true));
                    options.add(0, "nearby");
                    return getApplicableTabCompleters(last, options);
                }
                if (n == 3 && strings[1].equalsIgnoreCase("nearby"))
                    return getApplicableTabCompleters(last, Arrays.asList("5", "10", "20", "32"));
                break;
            case "help":
            case "admin":
            case "list":
                if (n == 2) return getApplicableTabCompleters(last, Arrays.asList("1", "2", "3"));
                break;
            case "vault":
                if (n == 2) return getApplicableTabCompleters(last, Collections.singletonList("setup"));
                break;
            default:
                break;
        }
        return Collections.emptyList();
    }

    private static List<String> onlinePlayers() {
        List<String> names = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) names.add(player.getName());
        return names;
    }

    /** 車牌補全：一般玩家只列自己的車，all=true 且有權限時列全部。 */
    private static List<String> plates(CommandSender sender, boolean all) {
        if (all) return VehicleUtils.platesOwnedBy(null);
        if (sender instanceof Player) return VehicleUtils.platesOwnedBy(((Player) sender).getUniqueId());
        return VehicleUtils.platesOwnedBy(null);
    }

    private List<String> getApplicableTabCompleters(String arg, Collection<String> completions) {
        return StringUtil.copyPartialMatches(arg, completions, new ArrayList<>(completions.size()));
    }

    public static void loadVehicleList(){
        if (!vehicleList.isEmpty()) vehicleList.clear();

        List<Map<?, ?>> vehicles = ConfigModule.vehiclesConfig.getVehicles();
        for (Map<?, ?> configVehicle : vehicles) {
            List<Map<?, ?>> skins = (List<Map<?, ?>>) configVehicle.get("cars");
            for (Map<?, ?> skin : skins) {
                String skinName = ((String) skin.get("name")).replace(" ", "_").toUpperCase(Locale.ROOT);
                String skinUuid = (String) skin.get("uuid");
                vehicleList.put(skinName, skinUuid);
            }
        }
    }

}
