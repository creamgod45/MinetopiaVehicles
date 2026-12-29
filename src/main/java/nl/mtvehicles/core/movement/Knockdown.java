package nl.mtvehicles.core.movement;

import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import nl.mtvehicles.core.Main;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Pose;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.inventory.EquipmentSlotGroup;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 被車撞倒的怪：躺在地上，不能走、不能攻擊，時間到自己站起來。
 *
 * <p>只用不會存進世界的東西（暫時的速度修飾、固定的躺姿），不碰 setAI：區塊卸載或重開服之後讀回來就是正常站著的。</p>
 */
public final class Knockdown implements Listener {
    /** 站起來之後多久內不會再被撞倒，免得一台車就把牠永遠壓在地上。 */
    private static final long IMMUNE = 1000;
    private static final Map<UUID, Long> DOWN = new ConcurrentHashMap<>();

    private static NamespacedKey key() {
        return new NamespacedKey(Main.instance, "ram_knockdown");
    }

    /** 躺在地上；任何執行緒都能問。 */
    public static boolean lying(UUID id) {
        Long until = DOWN.isEmpty() ? null : DOWN.get(id);
        return until != null && System.currentTimeMillis() < until;
    }

    /** 撞倒（怪自己的區域執行緒）；已經躺著或剛站起來就不重來，回傳 false。 */
    static boolean floor(Mob m, long millis) {
        UUID id = m.getUniqueId();
        if (millis <= 0 || DOWN.putIfAbsent(id, System.currentTimeMillis() + millis) != null) return false;
        freeze(m, true);
        m.setPose(Pose.SLEEPING, true);
        boolean[] stood = {false};
        if (m.getScheduler().runAtFixedRate(Main.instance, t -> {
            Long until = DOWN.get(id);
            long now = System.currentTimeMillis();
            if (until == null || !m.isValid() || m.isDead()) {
                t.cancel();
                DOWN.remove(id);
            } else if (now < until) {
                m.getPathfinder().stopPathfinding();
            } else if (!stood[0]) {
                stood[0] = true;
                freeze(m, false);
                if (m.getPose() == Pose.SLEEPING) m.setPose(Pose.STANDING, false);
            } else if (now >= until + IMMUNE) {
                t.cancel();
                DOWN.remove(id);
            }
        }, () -> DOWN.remove(id), 2L, 4L) == null) {
            DOWN.remove(id);
        }
        return true;
    }

    private static void freeze(Mob m, boolean on) {
        AttributeInstance speed = m.getAttribute(Attribute.MOVEMENT_SPEED);
        if (speed == null) return;
        NamespacedKey k = key();
        if (speed.getModifier(k) != null) speed.removeModifier(k);
        if (on) {
            speed.addTransientModifier(new AttributeModifier(k, -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
        }
    }

    // LOWEST：車內保護也在這個時間點，躺著的怪打人不該算在車窗上，所以這個類別先註冊
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Projectile) && lying(e.getDamager().getUniqueId())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent e) {
        if (lying(e.getEntity().getUniqueId())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent e) {
        if (!DOWN.isEmpty() && e.getEntity().getShooter() instanceof Mob m && lying(m.getUniqueId())) e.setCancelled(true);
    }

    @EventHandler
    public void onRemove(EntityRemoveFromWorldEvent e) {
        if (!DOWN.isEmpty()) DOWN.remove(e.getEntity().getUniqueId());
    }
}
