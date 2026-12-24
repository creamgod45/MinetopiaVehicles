package nl.mtvehicles.core.commands.vehiclesubs;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import nl.mtvehicles.core.commands.CommandCatalog;
import nl.mtvehicles.core.infrastructure.models.MTVSubCommand;
import nl.mtvehicles.core.infrastructure.utils.Paged;

import java.util.ArrayList;
import java.util.List;

/**
 * <b>/vehicle help [頁]</b> - 指令說明：分玩家、管理員兩段，只列出有權限的指令，超過 20 行分頁。
 */
public class VehicleHelp extends MTVSubCommand {
    public VehicleHelp() {
        this.setPlayerCommand(false);
    }

    @Override
    public boolean execute() {
        List<Component> lines = new ArrayList<>();
        for (CommandCatalog.Section section : CommandCatalog.Section.values()) {
            List<Component> part = new ArrayList<>();
            for (CommandCatalog.Entry e : CommandCatalog.ENTRIES) {
                if (e.section != section || !e.allowed(sender)) continue;
                String usage = "/vehicle " + e.name + (e.args.isEmpty() ? "" : " " + e.args);
                part.add(Paged.legacy("&2/vehicle &a" + e.name + (e.args.isEmpty() ? "" : " &f" + e.args) + " &7- " + e.description)
                        .clickEvent(ClickEvent.suggestCommand("/vehicle " + e.name + (e.args.isEmpty() ? "" : " ")))
                        .hoverEvent(HoverEvent.showText(Paged.legacy("&e點一下填入指令\n&7" + usage))));
            }
            if (part.isEmpty()) continue;
            lines.add(Paged.legacy(section == CommandCatalog.Section.PLAYER ? "&6&l玩家指令" : "&c&l管理員指令"));
            lines.addAll(part);
        }
        int page = Paged.page(arguments, 1);
        Paged.send(sender, "&2&l載具指令說明", lines, page, "/vehicle help");
        return true;
    }
}
