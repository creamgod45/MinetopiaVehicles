package nl.mtvehicles.core.commands;

import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.List;

/**
 * /vehicle 子指令的說明與權限（說明、Tab 補全共用）。permissions 為空＝所有人可用；有多個時有其中一個就算。
 * 舊指令 givecar、givevoucher、buycar、buyvoucher、benzine、refuel、baggage、about、admin 仍可用，但不列出。
 */
public final class CommandCatalog {
    public enum Section { PLAYER, ADMIN }

    public static final class Entry {
        public final Section section;
        public final String name;
        public final String args;
        public final String description;
        public final String[] permissions;

        Entry(Section section, String name, String args, String description, String... permissions) {
            this.section = section;
            this.name = name;
            this.args = args;
            this.description = description;
            this.permissions = permissions;
        }

        public boolean allowed(CommandSender s) {
            if (permissions.length == 0) return true;
            for (String p : permissions) if (s.hasPermission(p)) return true;
            return false;
        }
    }

    public static final List<Entry> ENTRIES = new ArrayList<>();

    private static void p(String name, String args, String desc, String... perms) {
        ENTRIES.add(new Entry(Section.PLAYER, name, args, desc, perms));
    }

    private static void a(String name, String args, String desc, String... perms) {
        ENTRIES.add(new Entry(Section.ADMIN, name, args, desc, perms));
    }

    static {
        p("help", "[頁]", "顯示指令說明");
        p("list", "[頁]", "列出你的載具（可點［收回］）");
        p("recall", "<車牌>", "把你的載具收回成物品，不管它停在哪裡");
        p("buy", "<載具名稱> [--voucher:true]", "買載具（加 --voucher:true 是買兌換券）", "mtvehicles.buycar", "mtvehicles.buyvoucher");
        p("info", "", "查看載具資訊（坐在車上或手拿載具）");
        p("trunk", "", "打開後車廂（坐在車上或手拿載具）");
        p("public", "", "讓所有人都能乘坐你的載具");
        p("private", "", "只讓有權限的人乘坐");
        p("addrider", "<玩家>", "允許玩家駕駛你的載具");
        p("removerider", "<玩家>", "取消玩家的駕駛權限");
        p("addmember", "<玩家>", "允許玩家乘坐你的載具");
        p("removemember", "<玩家>", "取消玩家的乘坐權限");
        a("give", "<玩家> <載具名稱> [--voucher:true]", "給玩家載具或兌換券", "mtvehicles.givecar", "mtvehicles.givevoucher");
        a("menu", "", "開啟所有載具的選單（點了就給一台新車）", "mtvehicles.menu");
        a("restore", "[玩家]", "復原選單：把資料裡的載具拿回成物品", "mtvehicles.restore");
        a("despawn", "<車牌>", "把世界上的這台車收走（資料保留）", "mtvehicles.despawn");
        a("delete", "[車牌 | nearby [半徑]]", "刪除載具和資料（不填＝手上那台）", "mtvehicles.delete");
        a("edit", "", "編輯手上載具的設定", "mtvehicles.edit");
        a("setowner", "<玩家>", "設定車主", "mtvehicles.setowner");
        a("fuel", "", "開啟油桶選單", "mtvehicles.benzine");
        a("givefuel", "<玩家> <燃油>", "給玩家燃油", "mtvehicles.givefuel");
        a("refill", "", "幫手上的載具加滿油", "mtvehicles.refill");
        a("repair", "", "修理手上的載具", "mtvehicles.repair");
        a("vault", "[setup]", "查看或重新連接經濟插件", "mtvehicles.admin");
        a("language", "", "設定插件語言", "mtvehicles.language", "mtvehicles.admin");
        a("reload", "", "重新載入設定檔", "mtvehicles.reload");
        a("version", "", "顯示插件與伺服器版本", "mtvehicles.admin");
        a("update", "", "更新插件", "mtvehicles.update");
    }

    private CommandCatalog() {}

    public static List<String> allowedNames(CommandSender s) {
        List<String> out = new ArrayList<>();
        for (Entry e : ENTRIES) if (e.allowed(s)) out.add(e.name);
        return out;
    }
}
