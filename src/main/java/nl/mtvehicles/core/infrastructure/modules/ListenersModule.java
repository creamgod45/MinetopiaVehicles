package nl.mtvehicles.core.infrastructure.modules;

import lombok.Getter;
import lombok.Setter;
import nl.mtvehicles.core.Main;
import nl.mtvehicles.core.listeners.*;
import nl.mtvehicles.core.listeners.inventory.InventoryClickListener;
import nl.mtvehicles.core.listeners.inventory.InventoryCloseListener;

/**
 * Module which registers all listeners used by the plugin
 */
public class ListenersModule {
    private static @Getter
    @Setter
    ListenersModule instance;

    public ListenersModule() {
        Main.instance.registerListener(new InventoryClickListener());
        Main.instance.registerListener(new VehiclePlaceListener());
        Main.instance.registerListener(new VehicleClickListener());
        Main.instance.registerListener(new VehicleLeaveListener());
        Main.instance.registerListener(new ChatListener());
        Main.instance.registerListener(new VehicleEntityListener());
        Main.instance.registerListener(new VehicleOtherDamageListener());
        Main.instance.registerListener(new JoinListener());
        Main.instance.registerListener(new nl.mtvehicles.core.movement.Steering());
        Main.instance.registerListener(new nl.mtvehicles.core.infrastructure.vehicle.VehicleIndex());
        Main.instance.registerListener(new VehicleVoucherListener());
        Main.instance.registerListener(new InventoryCloseListener());
        Main.instance.registerListener(new JerryCanClickListener());
        Main.instance.registerListener(new TNTSpawnListener());
        Main.instance.registerListener(new LeaveListener());
        // 先註冊 Knockdown：躺在地上的殭屍打不到人，也不會打到車窗
        Main.instance.registerListener(new nl.mtvehicles.core.movement.Knockdown());
        Main.instance.registerListener(new OccupantProtectionListener());
        Main.instance.registerListener(new nl.mtvehicles.core.movement.Ramming());
    }
}
