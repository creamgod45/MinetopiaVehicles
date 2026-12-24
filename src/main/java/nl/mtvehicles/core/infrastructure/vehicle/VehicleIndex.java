package nl.mtvehicles.core.infrastructure.vehicle;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Folia 移植：載具盔甲架的索引（車牌 → 實體），取代原本對每個世界 getEntities() 的全世界掃描。
 * 實體進出世界（生成、區塊載入、移除、卸載）時由 Paper 事件在實體自己的區域執行緒上更新。
 * 拿到的實體可能屬於別的區域：要改它就用 {@code Main.schedulerRun(entity, ...)}；
 * 玩家當下的操作（撿車、上車）用 {@link #near}，只回傳和目前執行緒同一個區域的實體。
 */
public final class VehicleIndex implements Listener {
    private static final Map<String, Set<Entity>> BY_PLATE = new ConcurrentHashMap<>();

    /** 名稱 MTVEHICLES_<種類>_<車牌>（車牌在最後一段）。 */
    private static String plateOf(Entity e) {
        String n = e.getCustomName();
        if (n == null || !n.startsWith("MTVEHICLES_")) return null;
        int i = n.lastIndexOf('_');
        return i < 0 || i == n.length() - 1 ? null : n.substring(i + 1);
    }

    /**
     * 盔甲架改好名字後呼叫。world.spawn() 會在設名字之前就觸發 EntityAddToWorldEvent，
     * 那時名字還是空的、索引不到；剛放下的車沒有這一步就找不到實體，不能上車也不能撿車。
     */
    public static void track(Entity e) {
        String plate = plateOf(e);
        if (plate != null) BY_PLATE.computeIfAbsent(plate, k -> ConcurrentHashMap.newKeySet()).add(e);
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent e) {
        track(e.getEntity());
    }

    @EventHandler
    public void onRemove(EntityRemoveFromWorldEvent e) {
        String plate = plateOf(e.getEntity());
        if (plate == null) return;
        Set<Entity> s = BY_PLATE.get(plate);
        if (s != null) {
            s.remove(e.getEntity());
            if (s.isEmpty()) BY_PLATE.remove(plate, s);
        }
    }

    /** 名稱裡有這個車牌的實體（所有世界、所有區域）。 */
    public static List<Entity> all(String plate) {
        List<Entity> out = new ArrayList<>();
        for (Map.Entry<String, Set<Entity>> en : BY_PLATE.entrySet()) {
            if (en.getKey().contains(plate)) out.addAll(en.getValue());
        }
        out.removeIf(x -> !x.isValid() && !x.isInWorld());
        return out;
    }

    /** 和目前執行緒同一個區域、名稱裡有這個車牌的實體（給玩家當下的操作用）。 */
    public static List<Entity> near(String plate) {
        List<Entity> out = all(plate);
        out.removeIf(x -> !Bukkit.isOwnedByCurrentRegion(x));
        return out;
    }

    /** 所有載具實體（可指定世界）。 */
    public static List<Entity> every(World world) {
        List<Entity> out = new ArrayList<>();
        for (Set<Entity> s : BY_PLATE.values()) {
            for (Entity x : s) {
                if (world == null || x.getWorld().equals(world)) out.add(x);
            }
        }
        return out;
    }
}
