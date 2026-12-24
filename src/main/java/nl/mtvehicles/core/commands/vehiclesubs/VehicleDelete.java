package nl.mtvehicles.core.commands.vehiclesubs;

import nl.mtvehicles.core.infrastructure.enums.Message;
import nl.mtvehicles.core.infrastructure.models.MTVSubCommand;
import nl.mtvehicles.core.infrastructure.vehicle.VehicleUtils;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * <b>/vehicle delete</b> - 刪除手上的載具（只刪資料）。<br>
 * <b>/vehicle delete &lt;車牌&gt;</b> - 移除世界上這台車並刪除資料（主控台也能用）。<br>
 * <b>/vehicle delete nearby [半徑]</b> - 移除自己附近（預設 5 格、最多 32 格）的所有載具並刪除資料。<br>
 * Permission: mtvehicles.delete
 * @see VehicleDespawn
 */
public class VehicleDelete extends MTVSubCommand {
    public VehicleDelete() {
        this.setPlayerCommand(false);
    }

    @Override
    public boolean execute() {
        if (!checkPermission("mtvehicles.delete")) return true;

        if (arguments.length >= 2 && arguments[1].equalsIgnoreCase("nearby")) {
            if (player == null) {
                sendMessage("&c主控台請用 /vehicle delete <車牌>");
                return true;
            }
            double radius = 5;
            if (arguments.length >= 3) {
                try {
                    radius = Double.parseDouble(arguments[2]);
                } catch (NumberFormatException e) {
                    sendMessage("&c用法：/vehicle delete nearby [半徑，1～32]");
                    return true;
                }
            }
            radius = Math.max(1, Math.min(32, radius));
            // 指令在玩家所在的區域執行緒上跑，附近的實體屬於同一個區域
            Set<String> plates = new LinkedHashSet<>();
            for (Entity e : player.getNearbyEntities(radius, radius, radius)) {
                if (!VehicleUtils.isVehicle(e)) continue;
                String plate = VehicleUtils.getLicensePlate(e);
                if (plate != null) plates.add(plate);
                e.remove();
            }
            if (plates.isEmpty()) {
                sendMessage("&c附近 " + (int) radius + " 格內沒有載具。");
                return true;
            }
            for (String plate : plates) deletePlate(plate);
            sendMessage("&a已移除並刪除 " + plates.size() + " 台載具：" + String.join(", ", plates));
            return true;
        }

        if (arguments.length >= 2) {
            String plate = VehicleUtils.resolvePlate(arguments[1]);
            if (plate == null) {
                sendMessage("&c找不到車牌 " + arguments[1] + "。車牌就是載具物品說明裡的綠字，可以按 Tab 選。");
                return true;
            }
            int removed = deletePlate(plate);
            sendMessage("&a已刪除載具 " + plate + "（移除 " + removed + " 個實體）。");
            return true;
        }

        if (player == null) {
            sendMessage("&c用法：/vehicle delete <車牌>");
            return true;
        }

        ItemStack item = player.getInventory().getItemInMainHand();

        if (!isHoldingVehicle()) return true;

        try {
            String licensePlate = VehicleUtils.getLicensePlate(item);
            VehicleUtils.getVehicle(licensePlate).delete();
            sendMessage(Message.VEHICLE_DELETED);
        } catch (Exception e){
            sendMessage(Message.VEHICLE_ALREADY_DELETED);
        }

        player.getInventory().getItemInMainHand().setAmount(0);
        return true;
    }

    /** 移除世界上的實體（車牌索引），再刪掉 vehicleData.yml 裡的資料。回傳移除的實體數。 */
    private int deletePlate(String plate) {
        int removed = 0;
        if (!VehicleUtils.existsByLicensePlate(plate)) return 0;
        try {
            removed = VehicleUtils.despawnVehicle(plate);
        } catch (IllegalArgumentException ignored) {
        }
        try {
            VehicleUtils.getVehicle(plate).delete();
        } catch (Exception ignored) {
        }
        return removed;
    }
}
