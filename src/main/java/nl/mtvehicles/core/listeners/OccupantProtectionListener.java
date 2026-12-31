package nl.mtvehicles.core.listeners;

import com.destroystokyo.paper.entity.RangedEntity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import nl.mtvehicles.core.infrastructure.dataconfig.RideSettings;
import nl.mtvehicles.core.infrastructure.enums.Message;
import nl.mtvehicles.core.infrastructure.modules.ConfigModule;
import nl.mtvehicles.core.infrastructure.utils.TextUtils;
import nl.mtvehicles.core.infrastructure.vehicle.RideRules;
import nl.mtvehicles.core.infrastructure.vehicle.RideRules.Hurt;
import nl.mtvehicles.core.infrastructure.vehicle.VehicleModel;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 有車頂的車替駕駛和乘客擋怪物的傷害；敞篷的照平常受傷（專案擁有者的決定，見 {@link RideSettings#blocked}）。
 *
 * <p>在 LOWEST 就取消：後面的插件（FoilaRPG 的倍率、CityGen 的流血、感染、骨折、倒地）都看不到這一下，
 * 所以不用認識它們，身體狀態也不會上身。每位玩家的事件在自己的區域執行緒上，這裡沒有共用的可變欄位。</p>
 */
public class OccupantProtectionListener implements Listener {
    /** 近身的怪物摸得到幾格；更遠的「攻擊」是 NPC 開槍。 */
    private static final double REACH = 5;

    private final Map<String, RideRules.Windows> windows = new ConcurrentHashMap<>();
    private final Map<UUID, Long> told = new ConcurrentHashMap<>();

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        String plate = VehicleModel.plateOfSeat(p);
        if (plate == null) return;
        RideSettings s = ConfigModule.defaultConfig.ride();
        if (!s.protect) return;

        Hurt hurt = kind(e, p);
        if (hurt == Hurt.PASS) return;
        VehicleModel car = VehicleModel.of(plate);
        double cut = s.blocked(hurt, car.model(), car.skin());
        if (cut <= 0) return;
        if (!holds(plate, p, s, hurt)) return;

        if (cut >= 1) e.setCancelled(true);
        else e.setDamage(e.getDamage() * (1 - cut));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        told.remove(e.getPlayer().getUniqueId());
    }

    /** 車窗還擋不擋得住；怪物打的才會傷到車窗。 */
    private boolean holds(String plate, Player p, RideSettings s, Hurt hurt) {
        if (!s.windowsBreak || hurt == Hurt.ENVIRONMENT) return true;
        long now = System.currentTimeMillis();
        if (windows.size() > 200) windows.values().removeIf(w -> w.idle(now, s.windowRecoverMillis));
        RideRules.Windows w = windows.computeIfAbsent(plate, k -> new RideRules.Windows());
        RideRules.Glass glass = w.hit(now, s.windowHits, s.windowRecoverMillis);
        if (glass == RideRules.Glass.HOLDS) {
            int left = w.left(s.windowHits);
            if (left <= 50) tell(p, now, ConfigModule.messagesConfig.format(Message.WINDOW_CRACKING, "percent", left), NamedTextColor.YELLOW);
            return true;
        }
        if (glass == RideRules.Glass.BREAKS) {
            told.remove(p.getUniqueId()); // 剛破的這一下一定要說
            p.playSound(p.getLocation(), Sound.BLOCK_GLASS_BREAK, 1f, 0.8f);
        }
        tell(p, now, ConfigModule.messagesConfig.format(Message.WINDOW_BROKEN, "seconds", s.windowRecoverMillis / 1000), NamedTextColor.RED);
        return false;
    }

    private void tell(Player p, long now, String text, NamedTextColor color) {
        Long last = told.get(p.getUniqueId());
        if (last != null && now - last < 2000) return;
        told.put(p.getUniqueId(), now);
        p.sendActionBar(LegacyComponentSerializer.legacySection().deserialize(TextUtils.colorize(text)).colorIfAbsent(color));
    }

    private static Hurt kind(EntityDamageEvent e, Player victim) {
        switch (e.getCause()) {
            case CONTACT, FIRE, CAMPFIRE, HOT_FLOOR, SUFFOCATION, FALLING_BLOCK, FREEZE -> {
                return Hurt.ENVIRONMENT;
            }
            case ENTITY_ATTACK, ENTITY_SWEEP_ATTACK, PROJECTILE, ENTITY_EXPLOSION, BLOCK_EXPLOSION -> {
            }
            default -> {
                return Hurt.PASS;
            }
        }
        Entity from = attacker(e);
        // 玩家打的、玩家的寵物打的、查不出是誰的（可能是玩家的手榴彈）都不擋
        if (!(from instanceof LivingEntity) || from instanceof Player) return Hurt.PASS;
        if (from instanceof Tameable t && t.getOwnerUniqueId() != null) return Hurt.PASS;
        return switch (e.getCause()) {
            case PROJECTILE -> Hurt.RANGED;
            case ENTITY_EXPLOSION, BLOCK_EXPLOSION -> Hurt.MOB_EXPLOSION;
            default -> shot(from, victim) ? Hurt.RANGED : Hurt.BITE;
        };
    }

    /** 敵方 NPC 的槍也是「攻擊」事件：會射擊的怪，或離得比手還遠的，當成開槍。溺屍算殭屍。 */
    private static boolean shot(Entity from, Player victim) {
        if (from instanceof RangedEntity && !(from instanceof Zombie)) return true;
        return !Bukkit.isOwnedByCurrentRegion(from) || !from.getWorld().equals(victim.getWorld())
                || from.getLocation().distanceSquared(victim.getLocation()) > REACH * REACH;
    }

    @Nullable
    private static Entity attacker(EntityDamageEvent e) {
        Entity from = e.getDamageSource().getCausingEntity();
        if (from == null && e instanceof EntityDamageByEntityEvent by) from = by.getDamager();
        if (from instanceof Projectile pr) return pr.getShooter() instanceof Entity s ? s : null;
        if (from instanceof TNTPrimed t) return t.getSource();
        return from;
    }
}
