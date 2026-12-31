package nl.mtvehicles.core.infrastructure.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import nl.mtvehicles.core.infrastructure.enums.Message;
import nl.mtvehicles.core.infrastructure.modules.ConfigModule;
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

    /** 語言檔文字轉成元件；文字裡沒指定顏色時用 color。 */
    private static Component text(Message message, NamedTextColor color) {
        return legacy(ConfigModule.messagesConfig.getMessage(message)).colorIfAbsent(color);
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
        to.sendMessage(legacy(title + (pages > 1 ? ConfigModule.messagesConfig.format(Message.PAGE_INDICATOR, "page", page, "pages", pages) : "")));
        int from = (page - 1) * PAGE_LINES;
        for (int i = from; i < Math.min(lines.size(), from + PAGE_LINES); i++) to.sendMessage(lines.get(i));
        if (pages <= 1) return;
        Component nav = Component.empty();
        if (page > 1) {
            nav = nav.append(text(Message.PAGE_PREVIOUS, NamedTextColor.AQUA)
                    .clickEvent(ClickEvent.runCommand(command + " " + (page - 1)))
                    .hoverEvent(HoverEvent.showText(legacy(ConfigModule.messagesConfig.format(Message.PAGE_GO_TO, "page", page - 1)))));
        } else {
            nav = nav.append(text(Message.PAGE_PREVIOUS, NamedTextColor.DARK_GRAY));
        }
        nav = nav.append(Component.text("   ").append(legacy(ConfigModule.messagesConfig.format(Message.PAGE_COUNTER, "page", page, "pages", pages)).colorIfAbsent(NamedTextColor.GRAY)).append(Component.text("   ")));
        if (page < pages) {
            nav = nav.append(text(Message.PAGE_NEXT, NamedTextColor.AQUA)
                    .clickEvent(ClickEvent.runCommand(command + " " + (page + 1)))
                    .hoverEvent(HoverEvent.showText(legacy(ConfigModule.messagesConfig.format(Message.PAGE_GO_TO, "page", page + 1)))));
        } else {
            nav = nav.append(text(Message.PAGE_NEXT, NamedTextColor.DARK_GRAY));
        }
        to.sendMessage(nav);
    }
}
