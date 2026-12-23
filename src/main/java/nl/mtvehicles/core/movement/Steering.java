package nl.mtvehicles.core.movement;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import nl.mtvehicles.core.Main;
import org.bukkit.Input;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 方向盤（取代原本用 netty 反射讀 ServerboundPlayerInputPacket 的 PacketHandler）。
 * 玩家按鍵時 Paper 發 PlayerInputEvent；坐在載具上時每 tick 在玩家自己的排程上跑一次 {@link VehicleMovement}
 * （載具的盔甲架被玩家騎著，和玩家在同一個區域）。下車就停。
 */
public final class Steering implements Listener {
    private static final Map<UUID, Input> INPUTS = new ConcurrentHashMap<>();
    private static final Map<UUID, ScheduledTask> TASKS = new ConcurrentHashMap<>();

    @EventHandler
    public void onInput(PlayerInputEvent e) {
        Player p = e.getPlayer();
        INPUTS.put(p.getUniqueId(), e.getInput());
        if (!p.isInsideVehicle() || TASKS.containsKey(p.getUniqueId())) {
            return;
        }
        ScheduledTask t = p.getScheduler().runAtFixedRate(Main.instance, task -> {
            Input in = INPUTS.get(p.getUniqueId());
            if (!p.isOnline() || !p.isInsideVehicle() || in == null) {
                task.cancel();
                TASKS.remove(p.getUniqueId());
                return;
            }
            new VehicleMovement().vehicleMovement(p, in);
        }, () -> TASKS.remove(p.getUniqueId()), 1L, 1L);
        if (t != null) {
            TASKS.put(p.getUniqueId(), t);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        forget(e.getPlayer());
    }

    static void forget(Player p) {
        INPUTS.remove(p.getUniqueId());
        ScheduledTask t = TASKS.remove(p.getUniqueId());
        if (t != null) {
            t.cancel();
        }
    }
}
