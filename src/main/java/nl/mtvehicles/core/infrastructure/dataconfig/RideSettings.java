package nl.mtvehicles.core.infrastructure.dataconfig;

import nl.mtvehicles.core.infrastructure.enums.VehicleType;
import nl.mtvehicles.core.infrastructure.vehicle.RideRules.Hurt;
import org.bukkit.configuration.ConfigurationSection;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * config.yml 的 occupantProtection 和 vehicleRam。沒寫的項目用插件內附的預設值；重讀設定時整份換新。
 */
public final class RideSettings {
    private final ConfigurationSection config;

    public final boolean protect;
    public final double bites;
    public final double ranged;
    public final double mobExplosions;
    public final double environment;
    public final boolean windowsBreak;
    public final int windowHits;
    public final long windowRecoverMillis;

    public final boolean ram;
    public final Set<VehicleType> ramTypes = EnumSet.noneOf(VehicleType.class);
    public final double knockSpeed;
    public final double killSpeed;
    public final long knockMillis;
    public final double damageSlow;
    public final double damageFast;
    public final double toughMaxDamage;
    public final double slowKnock;
    public final double slowKill;
    public final double slowTough;
    public final double carDamageKnock;
    public final double carDamageKill;
    public final boolean hitPlayers;
    public final double playerDamage;

    public RideSettings(ConfigurationSection c) {
        this.config = c;
        String p = "occupantProtection.";
        protect = c.getBoolean(p + "enabled");
        bites = share(c, p + "block.bites");
        ranged = share(c, p + "block.ranged");
        mobExplosions = share(c, p + "block.mobExplosions");
        environment = share(c, p + "block.environment");
        windowsBreak = c.getBoolean(p + "windows.breakable");
        windowHits = Math.max(1, c.getInt(p + "windows.hits"));
        windowRecoverMillis = Math.max(1, c.getLong(p + "windows.recoverSeconds")) * 1000;

        String r = "vehicleRam.";
        ram = c.getBoolean(r + "enabled");
        for (String t : c.getStringList(r + "types")) {
            try {
                ramTypes.add(VehicleType.valueOf(t.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
                // 打錯字的種類當作沒寫
            }
        }
        knockSpeed = Math.max(1, c.getDouble(r + "knockSpeed"));
        killSpeed = Math.max(1, c.getDouble(r + "killSpeed"));
        knockMillis = Math.round(Math.max(0, c.getDouble(r + "knockSeconds")) * 1000);
        damageSlow = Math.max(0, c.getDouble(r + "damagePercentSlow"));
        damageFast = Math.max(0, c.getDouble(r + "damagePercentFast"));
        toughMaxDamage = Math.max(0, c.getDouble(r + "toughMaxDamage"));
        slowKnock = share(c, r + "slowdownKnock");
        slowKill = share(c, r + "slowdownKill");
        slowTough = share(c, r + "slowdownTough");
        carDamageKnock = Math.max(0, c.getDouble(r + "vehicleDamageKnock"));
        carDamageKill = Math.max(0, c.getDouble(r + "vehicleDamageKill"));
        hitPlayers = c.getBoolean(r + "hitPlayers");
        playerDamage = share(c, r + "playerDamagePercent");
    }

    /** 百分比轉成 0～1。 */
    private static double share(ConfigurationSection c, String path) {
        return Math.max(0, Math.min(100, c.getDouble(path))) / 100;
    }

    /**
     * 坐在這款車裡，這種傷害擋掉多少（0～1）。駕駛和乘客一樣。
     *
     * <p><b>專案擁有者 2026-12-29 的決定，要改先問他們：</b></p>
     * <ul>
     *   <li>有車頂的車，車裡的人有保護：怪咬不到，身體狀態也不會上身。原因：人坐在車裡卻照樣受傷，不合邏輯。</li>
     *   <li>敞篷車照樣會被咬。原因：沒有車頂，本來就咬得到。</li>
     * </ul>
     * <p>不是擁有者說的，是做的時候選的（對方沒有反對，也沒有明說同意，可以調）：機車、腳踏車、船算敞篷；每款車有沒有車頂照模型判斷；
     * 遠程和怪物爆炸只擋一半；玩家造成的傷害不擋；車窗會被打破。數值都在 config.yml 的 occupantProtection。</p>
     * <p>守住這幾條的測試：RideRulesTest。</p>
     */
    public double blocked(Hurt hurt, String model, String skin) {
        if (!protect || !roof(model, skin)) return 0;
        return switch (hurt) {
            case BITE -> bites;
            case RANGED -> ranged;
            case MOB_EXPLOSION -> mobExplosions;
            case ENVIRONMENT -> environment;
            case PASS -> 0;
        };
    }

    /** 這款車有沒有車頂：先看款式，再看車種，都沒寫就用 roofDefault。 */
    public boolean roof(String model, String skin) {
        for (String path : new String[]{"roofBySkin." + skin, "roof." + model}) {
            Object v = config.get("occupantProtection." + path);
            if (v instanceof Boolean b) {
                return b;
            }
        }
        return config.getBoolean("occupantProtection.roofDefault");
    }

    /** 車子的 {長, 寬}。 */
    public double[] size(String model) {
        for (String name : new String[]{model, "default"}) {
            List<Double> l = config.getDoubleList("vehicleRam.size." + name);
            if (l.size() == 2 && l.get(0) > 0 && l.get(1) > 0) {
                return new double[]{l.get(0), l.get(1)};
            }
        }
        return new double[]{3.5, 2.0};
    }
}
