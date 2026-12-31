package nl.mtvehicles.core.commands.vehiclesubs;

import nl.mtvehicles.core.infrastructure.enums.Message;
import nl.mtvehicles.core.infrastructure.models.MTVSubCommand;
import nl.mtvehicles.core.infrastructure.vehicle.Vehicle;
import nl.mtvehicles.core.infrastructure.vehicle.VehicleIndex;
import nl.mtvehicles.core.infrastructure.vehicle.VehicleUtils;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * <b>/vehicle recall &lt;車牌&gt;</b> - 車主把自己的載具收回成物品（放在世界上的會先收走）。
 * 伺服器端檢查：背包裡已經有同車牌的物品、或別人正在開這台車時不給，所以不會複製出第二台。
 */
public class VehicleRecall extends MTVSubCommand {
    public VehicleRecall() {
        this.setPlayerCommand(true);
    }

    @Override
    public boolean execute() {
        if (arguments.length < 2) {
            sendMessage(Message.RECALL_USAGE);
            return true;
        }
        String plate = VehicleUtils.resolvePlate(arguments[1]);
        if (plate == null) {
            sendMessage(Message.RECALL_PLATE_NOT_FOUND, "plate", arguments[1]);
            return true;
        }
        Vehicle vehicle = VehicleUtils.getVehicle(plate);
        if (vehicle == null) {
            sendMessage(Message.VEHICLE_NOT_FOUND);
            return true;
        }
        if (!vehicle.isOwner(player) && !player.hasPermission("mtvehicles.admin")) {
            sendMessage(Message.NOT_YOUR_CAR);
            return true;
        }
        for (ItemStack it : player.getInventory().getContents()) {
            if (it != null && it.hasItemMeta() && plate.equals(VehicleUtils.getLicensePlate(it))) {
                sendMessage(Message.VEHICLE_ALREADY_IN_INVENTORY, "plate", plate);
                return true;
            }
        }
        Player driver = VehicleUtils.getCurrentDriver(plate);
        if (driver != null && !driver.equals(player)) {
            sendMessage(Message.RECALL_BEING_DRIVEN, "player", driver.getName());
            return true;
        }
        if (player.getInventory().firstEmpty() == -1) {
            sendMessage(Message.NO_INVENTORY_SPACE);
            return true;
        }
        if (!VehicleIndex.all(plate).isEmpty()) VehicleUtils.despawnVehicle(plate);
        player.getInventory().addItem(VehicleUtils.plateItem(plate));
        sendMessage(Message.RECALL_SUCCESS, "plate", plate);
        return true;
    }
}
