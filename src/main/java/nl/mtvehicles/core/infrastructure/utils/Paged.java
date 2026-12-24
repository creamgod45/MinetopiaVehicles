package nl.mtvehicles.core.infrastructure.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;

import java.util.List;

/**
 * 長列表分頁：每頁最多 {@link #PAGE_LINES} 行，超過就分頁，底下附可點的上一頁／下一頁。
 */
public final class Paged {
    public static final int PAGE_LINES = 20;

    private Paged() {}

    /** 把 &amp; 色碼文字轉成元件。 */
    public static Component legacy(String text) {
        return LegacyComponentSerializer.legacySection().deserialize(TextUtils.colorize(text));
    }

    /** 解析頁碼參數；不是數字就回傳 1。 */
    public static int page(String[] args, int index) {
        if (args.length <= index) return 1;
        try {
            return Math.max(1, Integer.parseInt(args[index]));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    /**
     * @param command 換頁時執行的指令（不含頁碼），例如 "/vehicle help"
     */
    public static void send(CommandSender to, String title, List<Component> lines, int page, String command) {
        int pages = Math.max(1, (lines.size() + PAGE_LINES - 1) / PAGE_LINES);
        page = Math.max(1, Math.min(page, pages));
        to.sendMessage(legacy(title + (pages > 1 ? " &7（第 " + page + "／" + pages + " 頁）" : "")));
        int from = (page - 1) * PAGE_LINES;
        for (int i = from; i < Math.min(lines.size(), from + PAGE_LINES); i++) to.sendMessage(lines.get(i));
        if (pages <= 1) return;
        Component nav = Component.empty();
        if (page > 1) {
            nav = nav.append(Component.text("« 上一頁", NamedTextColor.AQUA)
                    .clickEvent(ClickEvent.runCommand(command + " " + (page - 1)))
                    .hoverEvent(HoverEvent.showText(Component.text("到第 " + (page - 1) + " 頁"))));
        } else {
            nav = nav.append(Component.text("« 上一頁", NamedTextColor.DARK_GRAY));
        }
        nav = nav.append(Component.text("   " + page + "／" + pages + "   ", NamedTextColor.GRAY));
        if (page < pages) {
            nav = nav.append(Component.text("下一頁 »", NamedTextColor.AQUA)
                    .clickEvent(ClickEvent.runCommand(command + " " + (page + 1)))
                    .hoverEvent(HoverEvent.showText(Component.text("到第 " + (page + 1) + " 頁"))));
        } else {
            nav = nav.append(Component.text("下一頁 »", NamedTextColor.DARK_GRAY));
        }
        to.sendMessage(nav);
    }
}
