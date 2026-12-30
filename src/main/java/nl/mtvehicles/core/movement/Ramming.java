package nl.mtvehicles.core.movement;

import nl.mtvehicles.core.events.VehicleDamageEvent;
import nl.mtvehicles.core.infrastructure.dataconfig.RideSettings;
import nl.mtvehicles.core.infrastructure.enums.VehicleType;
import nl.mtvehicles.core.infrastructure.modules.ConfigModule;
import nl.mtvehicles.core.infrastructure.vehicle.RideRules;
import nl.mtvehicles.core.infrastructure.vehicle.RideRules.Ram;
import nl.mtvehicles.core.infrastructure.vehicle.VehicleData;
import nl.mtvehicles.core.infrastructure.vehicle.VehicleModel;
import nl.mtvehicles.core.listeners.VehicleEntityListener;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Flying;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Slime;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 開車撞怪：車子是盔甲架，原版沒有碰撞，所以每 tick 自己看車頭前面有誰。
 * 在駕駛的區域執行緒上跑；車子旁邊幾格的怪一定在同一個區域，不在的就跳過。
 */
public final class Ramming implements Listener {
    /** 同一隻怪隔多久才會再被同一台或別台車撞到。 */
    private static final long AGAIN = 1000;
    private static final int MOST_PER_TICK = 6;
    private static final Set<String> OTHER_PLUGINS = Set.of("elitemobs", "mythicmobs", "magmacore");
    /** CityGen 自己人的標記：友方巡邏隊。無人機、遙控車、NPC 也是用標記認。 */
    private static final NamespacedKey PATROL = new NamespacedKey("citygen", "patrol");
    private static final Set<String> CITYGEN_OWN = Set.of("npc", "drone", "craft_id", "craft_parked", "survivor_npc");

    private record Track(double x, double z) {
    }

    /** 正在撞的這一下：傷害事件在 damage() 返回前就觸發完，看有沒有被別的插件擋掉。 */
    private static final class Hit {
        final double amount;
        boolean landed;

        Hit(double amount) {
            this.amount = amount;
        }
    }

    private static final Map<String, Track> LAST = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> RECENT = new ConcurrentHashMap<>();
    private static final ThreadLocal<Hit> HIT = new ThreadLocal<>();

    /** 駕駛下車：下次上車重新開始算。 */
    public static void forget(String plate) {
        LAST.remove(plate);
    }

    static void tick(Player driver, String plate, VehicleType type, ArmorStand car) {
        RideSettings s = ConfigModule.defaultConfig.ride();
        if (!s.ram || !s.ramTypes.contains(type)) return;
        Location at = car.getLocation();
        Track last = LAST.put(plate, new Track(at.getX(), at.getZ()));
        double speed = VehicleData.speed.getOrDefault(plate, 0.0);
        if (last == null || speed == 0) return;
        double kmh = RideRules.kmh(speed, Math.hypot(at.getX() - last.x, at.getZ() - last.z));
        Ram ram = RideRules.ram(kmh, s.knockSpeed, s.killSpeed);
        if (ram == Ram.NONE) return;

        double[] size = s.size(VehicleModel.of(plate).model());
        double yaw = Math.toRadians(at.getYaw());
        double dirX = -Math.sin(yaw);
        double dirZ = Math.cos(yaw);
        double step = Math.abs(speed);
        double reach = Math.hypot(size[0] / 2 + step, size[1] / 2) + 1;
        long now = System.currentTimeMillis();
        if (RECENT.size() > 256) RECENT.values().removeIf(t -> t <= now);

        int count = 0;
        for (Entity e : car.getNearbyEntities(reach, 2.5, reach)) {
            if (count >= MOST_PER_TICK) break;
            if (!(e instanceof LivingEntity v) || !Bukkit.isOwnedByCurrentRegion(e) || !target(v, driver, s)) continue;
            Location l = v.getLocation();
            if (l.getY() > at.getY() + 2 || l.getY() + v.getHeight() < at.getY() - 0.5) continue;
            if (!RideRules.touches(l.getX() - at.getX(), l.getZ() - at.getZ(), dirX, dirZ, speed > 0,
                    size[0], size[1], step, v.getWidth() / 2)) continue;
            Long until = RECENT.get(v.getUniqueId());
            if (until != null && now < until) continue;
            RECENT.put(v.getUniqueId(), now + AGAIN);
            if (strike(driver, plate, car, v, ram, kmh, speed, dirX, dirZ, s)) count++;
        }
    }

    /** 會被撞的：敵對怪物；hitPlayers 開著時也有玩家（決定見 {@link RideRules#playerDamage}）。坐在車上的、CityGen 的友軍和 NPC、無敵的都不算。 */
    private static boolean target(LivingEntity v, Player driver, RideSettings s) {
        if (!v.isValid() || v.isDead() || v.isInvulnerable() || v.isInsideVehicle()) return false;
        if (v instanceof Player p) {
            return s.hitPlayers && !p.equals(driver) && p.getGameMode() != GameMode.CREATIVE && p.getGameMode() != GameMode.SPECTATOR;
        }
        if (!(v instanceof Enemy)) return false;
        var data = v.getPersistentDataContainer();
        if (data.has(PATROL, PersistentDataType.STRING) && "friendly".equals(data.get(PATROL, PersistentDataType.STRING))) return false;
        for (NamespacedKey k : data.getKeys()) {
            if (k.getNamespace().equals("citygen") && CITYGEN_OWN.contains(k.getKey())) return false;
        }
        return true;
    }

    /** 王、史萊姆、體型大的、別的插件自己算血量的怪：撞不倒、撞不死，只扣一點血。 */
    private static boolean tough(LivingEntity v) {
        if (!(v instanceof Mob) || v instanceof Boss || v instanceof Slime || v instanceof Flying
                || v.getWidth() > 1.5 || v.getHeight() > 2.6 && !Knockdown.lying(v.getUniqueId())) return true;
        for (NamespacedKey k : v.getPersistentDataContainer().getKeys()) {
            if (OTHER_PLUGINS.contains(k.getNamespace())) return true;
        }
        for (String tag : v.getScoreboardTags()) {
            String t = tag.toLowerCase(Locale.ROOT);
            if (t.contains("mythic") || t.contains("elite")) return true;
        }
        return false;
    }

    private static boolean strike(Player driver, String plate, ArmorStand car, LivingEntity v, Ram ram, double kmh, double speed,
                                  double dirX, double dirZ, RideSettings s) {
        boolean player = v instanceof Player;
        boolean tough = !player && tough(v);
        AttributeInstance attr = v.getAttribute(Attribute.MAX_HEALTH);
        double max = attr == null ? v.getHealth() : attr.getValue();
        double amount;
        if (player) {
            amount = RideRules.playerDamage(max, v.getHealth(), s.playerDamage);
        } else if (!tough && ram == Ram.KILL) {
            amount = v.getHealth() * 10 + 20; // 穿著盔甲也撐不過
        } else {
            amount = max * RideRules.percent(kmh, s.knockSpeed, s.killSpeed, s.damageSlow, s.damageFast) / 100;
            if (tough) amount = Math.min(amount, s.toughMaxDamage);
        }
        if (!(amount > 0) || !hurt(driver, car, v, amount)) return false;

        Vector out = new Vector(dirX, 0, dirZ).multiply(Math.signum(speed) * Math.min(1.2, Math.abs(speed) * 1.2));
        if (v.isValid() && !v.isDead()) {
            if (tough) {
                v.setVelocity(out.multiply(0.2));
            } else {
                boolean floored = v instanceof Mob m && Knockdown.floor(m, s.knockMillis);
                if (floored || player) v.setVelocity(out.multiply(player ? 0.5 : 0.8).setY(0.25));
            }
        }
        car.getWorld().playSound(v.getLocation(), Sound.ENTITY_ZOMBIE_ATTACK_IRON_DOOR, 0.6f, 0.6f);

        boolean killed = v.isDead();
        double slow = tough ? s.slowTough : killed ? s.slowKill : s.slowKnock;
        VehicleData.speed.put(plate, VehicleData.speed.getOrDefault(plate, 0.0) * (1 - slow));
        wear(driver, plate, v, killed ? s.carDamageKill : s.carDamageKnock);
        return true;
    }

    /** 傷害有沒有真的打到；無敵、保護區這些被別的插件擋掉就是 false，那也不會撞倒。 */
    private static boolean hurt(Player driver, ArmorStand car, LivingEntity v, double amount) {
        Hit hit = new Hit(amount);
        HIT.set(hit);
        try {
            v.setNoDamageTicks(0);
            if (v instanceof Player) {
                v.damage(amount, driver); // 攻擊者寫駕駛，PvP、營區、隊友的規則才認得出來
            } else {
                // 直接打到的是車、算在駕駛頭上：擊殺算他的，但不會用他手上武器的攻擊力重算
                v.damage(amount, DamageSource.builder(DamageType.PLAYER_ATTACK).withCausingEntity(driver).withDirectEntity(car).build());
            }
        } finally {
            HIT.remove();
        }
        return hit.landed;
    }

    /** 車子的損耗；config.yml 的 damageEnabled 關著時不會扣。 */
    private static void wear(Player driver, String plate, LivingEntity v, double damage) {
        if (damage <= 0) return;
        VehicleDamageEvent api = new VehicleDamageEvent();
        api.setPlayer(driver);
        api.setDamager(v);
        api.setDamageCause(EntityDamageEvent.DamageCause.CONTACT);
        api.setLicensePlate(plate);
        api.setDamage(damage);
        api.call();
        if (!api.isCancelled()) VehicleEntityListener.damage(api.getLicensePlate(), api.getDamage());
    }

    /** FoilaRPG 會用駕駛的攻擊力重算玩家打玩家的傷害；撞擊用設定的數值，所以在它之後寫回來。 */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void keepAmount(EntityDamageEvent e) {
        Hit h = HIT.get();
        if (h != null && e.getEntity() instanceof Player) e.setDamage(h.amount);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void landed(EntityDamageEvent e) {
        Hit h = HIT.get();
        if (h != null) h.landed = true;
    }
}
