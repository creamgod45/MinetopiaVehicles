package nl.mtvehicles.core.commands.vehiclesubs;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import nl.mtvehicles.core.infrastructure.dataconfig.VehicleDataConfig;
import nl.mtvehicles.core.infrastructure.enums.Message;
import nl.mtvehicles.core.infrastructure.models.MTVSubCommand;
import nl.mtvehicles.core.infrastructure.modules.ConfigModule;
import nl.mtvehicles.core.infrastructure.utils.Paged;
import nl.mtvehicles.core.infrastructure.vehicle.VehicleIndex;
import nl.mtvehicles.core.infrastructure.vehicle.VehicleUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * <b>/vehicle list [頁]</b> - 列出自己的載具：車牌、名稱、在不在世界上，每行可點［收回］。
 */
public class VehicleList extends MTVSubCommand {
    public VehicleList() {
        this.setPlayerCommand(true);
    }

    @Override
    public boolean execute() {
        List<String> plates = VehicleUtils.platesOwnedBy(player.getUniqueId());
        if (plates.isEmpty()) {
            sendMessage(Message.LIST_EMPTY);
            return true;
        }
        List<Component> lines = new ArrayList<>();
        for (String plate : plates) {
            Object name = ConfigModule.vehicleDataConfig.get(plate, VehicleDataConfig.Option.NAME);
            boolean placed = !VehicleIndex.all(plate).isEmpty();
            String where = ConfigModule.messagesConfig.getMessage(placed ? Message.LIST_PLACED : Message.LIST_STORED);
            lines.add(Paged.legacy("&a" + plate + " &7" + (name == null ? "" : name) + " " + where + " ")
                    .append(Paged.legacy(ConfigModule.messagesConfig.getMessage(Message.LIST_RECALL_BUTTON))
                            .clickEvent(ClickEvent.runCommand("/vehicle recall " + plate))
                            .hoverEvent(HoverEvent.showText(Paged.legacy(ConfigModule.messagesConfig.format(Message.LIST_RECALL_HOVER, "plate", plate))))));
        }
        Paged.send(sender, ConfigModule.messagesConfig.format(Message.LIST_TITLE, "count", plates.size()), lines, Paged.page(arguments, 1), "/vehicle list");
        return true;
    }
}
