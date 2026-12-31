package nl.mtvehicles.core.commands;

import nl.mtvehicles.core.infrastructure.enums.Message;
import nl.mtvehicles.core.infrastructure.modules.ConfigModule;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.List;

/**
 * /vehicle 子指令的說明與權限（說明、Tab 補全共用）。permissions 為空＝所有人可用；有多個時有其中一個就算。
 * 說明文字和參數名稱都從語言檔讀（{@link Message}），參數樣板裡的 {page}、{plate}、{vehicle}、{player}、
 * {fuel}、{radius} 會換成語言檔的 argXxx。
 * 舊指令 givecar、givevoucher、buycar、buyvoucher、benzine、refuel、baggage、about、admin 仍可用，但不列出。
 */
public final class CommandCatalog {
    public enum Section { PLAYER, ADMIN }

    public static final class Entry {
        public final Section section;
        public final String name;
        private final String argsTemplate;
        private final Message description;
        public final String[] permissions;

        Entry(Section section, String name, String argsTemplate, Message description, String... permissions) {
            this.section = section;
            this.name = name;
            this.argsTemplate = argsTemplate;
            this.description = description;
            this.permissions = permissions;
        }

        /** 參數說明（目前語言），沒有參數時是空字串。 */
        public String args() {
            if (argsTemplate.isEmpty()) return "";
            return argsTemplate
                    .replace("{page}", msg(Message.ARG_PAGE))
                    .replace("{plate}", msg(Message.ARG_PLATE))
                    .replace("{vehicle}", msg(Message.ARG_VEHICLE_NAME))
                    .replace("{player}", msg(Message.ARG_PLAYER))
                    .replace("{fuel}", msg(Message.ARG_FUEL))
                    .replace("{radius}", msg(Message.ARG_RADIUS));
        }

        /** 指令說明（目前語言）。 */
        public String description() {
            return msg(description);
        }

        public boolean allowed(CommandSender s) {
            if (permissions.length == 0) return true;
            for (String p : permissions) if (s.hasPermission(p)) return true;
            return false;
        }
    }

    public static final List<Entry> ENTRIES = new ArrayList<>();

    private static String msg(Message m) {
        return ConfigModule.messagesConfig.getMessage(m);
    }

    private static void p(String name, String args, Message desc, String... perms) {
        ENTRIES.add(new Entry(Section.PLAYER, name, args, desc, perms));
    }

    private static void a(String name, String args, Message desc, String... perms) {
        ENTRIES.add(new Entry(Section.ADMIN, name, args, desc, perms));
    }

    static {
        p("help", "[{page}]", Message.HELP_HELP);
        p("list", "[{page}]", Message.HELP_LIST);
        p("recall", "<{plate}>", Message.HELP_RECALL);
        p("buy", "<{vehicle}> [--voucher:true]", Message.HELP_NEW_BUY, "mtvehicles.buycar", "mtvehicles.buyvoucher");
        p("info", "", Message.HELP_INFO);
        p("trunk", "", Message.HELP_TRUNK);
        p("public", "", Message.HELP_PUBLIC);
        p("private", "", Message.HELP_PRIVATE);
        p("addrider", "<{player}>", Message.HELP_ADD_RIDER);
        p("removerider", "<{player}>", Message.HELP_REMOVE_RIDER);
        p("addmember", "<{player}>", Message.HELP_ADD_MEMBER);
        p("removemember", "<{player}>", Message.HELP_REMOVE_MEMBER);
        a("give", "<{player}> <{vehicle}> [--voucher:true]", Message.ADMIN_NEW_GIVE, "mtvehicles.givecar", "mtvehicles.givevoucher");
        a("menu", "", Message.ADMIN_MENU, "mtvehicles.menu");
        a("restore", "[{player}]", Message.ADMIN_RESTORE, "mtvehicles.restore");
        a("despawn", "<{plate}>", Message.ADMIN_DESPAWN, "mtvehicles.despawn");
        a("delete", "[{plate} | nearby [{radius}]]", Message.ADMIN_DELETE, "mtvehicles.delete");
        a("edit", "", Message.ADMIN_EDIT, "mtvehicles.edit");
        a("setowner", "<{player}>", Message.ADMIN_SETOWNER, "mtvehicles.setowner");
        a("fuel", "", Message.ADMIN_FUEL, "mtvehicles.benzine");
        a("givefuel", "<{player}> <{fuel}>", Message.ADMIN_GIVEFUEL, "mtvehicles.givefuel");
        a("refill", "", Message.ADMIN_REFILL, "mtvehicles.refill");
        a("repair", "", Message.ADMIN_REPAIR, "mtvehicles.repair");
        a("vault", "[setup]", Message.ADMIN_VAULT, "mtvehicles.admin");
        a("language", "", Message.ADMIN_LANGUAGE, "mtvehicles.language", "mtvehicles.admin");
        a("reload", "", Message.ADMIN_RELOAD, "mtvehicles.reload");
        a("version", "", Message.ADMIN_VERSION, "mtvehicles.admin");
        a("update", "", Message.ADMIN_UPDATE, "mtvehicles.update");
    }

    private CommandCatalog() {}

    public static List<String> allowedNames(CommandSender s) {
        List<String> out = new ArrayList<>();
        for (Entry e : ENTRIES) if (e.allowed(s)) out.add(e.name);
        return out;
    }
}
