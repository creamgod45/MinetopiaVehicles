package nl.mtvehicles.core.movement;

import org.bukkit.entity.Player;

/**
 * Folia 移植版：方向盤改由 {@link Steering}（Paper 的 PlayerInputEvent）處理，不再對玩家連線注入封包處理器。
 */
public class MovementManager {
    /** 保留給原本的呼叫點（登入、重新載入）；方向盤在玩家按鍵時自動開始。 */
    public static void MovementSelector(Player player) {
        Steering.forget(player);
    }
}
