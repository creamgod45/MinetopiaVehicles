package nl.mtvehicles.core.infrastructure.vehicle;

import nl.mtvehicles.core.infrastructure.dataconfig.VehicleDataConfig;
import nl.mtvehicles.core.infrastructure.modules.ConfigModule;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 一輛車是 vehicles.yml 裡的哪一種（model，例如 SUV）、哪一款（skin，例如 SUV Cabrio Orangeblack）。
 * 照外觀物品對，不看車子自己的名字，改過名字的車也對得到。
 */
public record VehicleModel(String model, String skin) {
    private static final VehicleModel UNKNOWN = new VehicleModel("", "");
    private static final Map<String, VehicleModel> CACHE = new ConcurrentHashMap<>();

    /** 重讀設定時呼叫。 */
    public static void clear() {
        CACHE.clear();
    }

    /** 這位玩家坐的 MTVehicles 座位的車牌（駕駛座和乘客座都算）；沒坐在車上是 null。 */
    @Nullable
    public static String plateOfSeat(Player p) {
        Entity seat = p.getVehicle();
        if (!(seat instanceof ArmorStand)) return null;
        String name = seat.getCustomName();
        if (name == null || !name.startsWith("MTVEHICLES_MAINSEAT_") && !name.startsWith("MTVEHICLES_SEAT")) return null;
        return name.substring(name.lastIndexOf('_') + 1);
    }

    public static VehicleModel of(String plate) {
        Object item = ConfigModule.vehicleDataConfig.get(plate, VehicleDataConfig.Option.SKIN_ITEM);
        Object damage = ConfigModule.vehicleDataConfig.get(plate, VehicleDataConfig.Option.SKIN_DAMAGE);
        Object nbt = ConfigModule.vehicleDataConfig.get(plate, VehicleDataConfig.Option.NBT_VALUE);
        if (item == null || damage == null) return UNKNOWN;
        return CACHE.computeIfAbsent(item + "|" + damage + "|" + nbt,
                k -> find(ConfigModule.vehiclesConfig.getVehicles(), item, damage, nbt));
    }

    static VehicleModel find(List<Map<?, ?>> vehicles, Object item, Object damage, @Nullable Object nbt) {
        for (Map<?, ?> v : vehicles) {
            if (!(v.get("cars") instanceof List<?> skins)) continue;
            for (Object o : skins) {
                if (o instanceof Map<?, ?> s && damage.equals(s.get("itemDamage")) && item.equals(s.get("SkinItem"))
                        && (s.get("nbtValue") == null || s.get("nbtValue").equals(nbt))) {
                    return new VehicleModel(String.valueOf(v.get("name")), String.valueOf(s.get("name")));
                }
            }
        }
        return UNKNOWN;
    }
}
