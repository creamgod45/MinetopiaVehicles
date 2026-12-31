package nl.mtvehicles.core.commands.vehiclesubs;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import nl.mtvehicles.core.commands.CommandCatalog;
import nl.mtvehicles.core.infrastructure.enums.Message;
import nl.mtvehicles.core.infrastructure.models.MTVSubCommand;
import nl.mtvehicles.core.infrastructure.modules.ConfigModule;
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
                String args = e.args();
                String usage = "/vehicle " + e.name + (args.isEmpty() ? "" : " " + args);
                part.add(Paged.legacy("&2/vehicle &a" + e.name + (args.isEmpty() ? "" : " &f" + args) + " &7- " + e.description())
                        .clickEvent(ClickEvent.suggestCommand("/vehicle " + e.name + (args.isEmpty() ? "" : " ")))
                        .hoverEvent(HoverEvent.showText(Paged.legacy(msg(Message.HELP_CLICK_TO_FILL) + "\n&7" + usage))));
            }
            if (part.isEmpty()) continue;
            lines.add(Paged.legacy(msg(section == CommandCatalog.Section.PLAYER ? Message.HELP_SECTION_PLAYER : Message.HELP_SECTION_ADMIN)));
            lines.addAll(part);
        }
        int page = Paged.page(arguments, 1);
        Paged.send(sender, msg(Message.HELP_TITLE), lines, page, "/vehicle help");
        return true;
    }

    private static String msg(Message message) {
        return ConfigModule.messagesConfig.getMessage(message);
    }
}
