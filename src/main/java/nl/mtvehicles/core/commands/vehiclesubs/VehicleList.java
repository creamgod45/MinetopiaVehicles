package nl.mtvehicles.core.commands.vehiclesubs;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import nl.mtvehicles.core.infrastructure.dataconfig.VehicleDataConfig;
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
            sendMessage("&e你目前沒有載具。可以用 /vehicle buy <載具名稱> 買一台。");
            return true;
        }
        List<Component> lines = new ArrayList<>();
        for (String plate : plates) {
            Object name = ConfigModule.vehicleDataConfig.get(plate, VehicleDataConfig.Option.NAME);
            boolean placed = !VehicleIndex.all(plate).isEmpty();
            lines.add(Paged.legacy("&a" + plate + " &7" + (name == null ? "" : name) + (placed ? " &2（放在世界上）" : " &8（收起來）") + " ")
                    .append(Paged.legacy("&b［收回］")
                            .clickEvent(ClickEvent.runCommand("/vehicle recall " + plate))
                            .hoverEvent(HoverEvent.showText(Paged.legacy("&e把 " + plate + " 收回成物品放進背包")))));
        }
        Paged.send(sender, "&2&l你的載具（" + plates.size() + " 台）", lines, Paged.page(arguments, 1), "/vehicle list");
        return true;
    }
}
