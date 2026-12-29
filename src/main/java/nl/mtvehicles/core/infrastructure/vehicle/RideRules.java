package nl.mtvehicles.core.infrastructure.vehicle;

/**
 * 車內保護和撞殭屍的純計算（不碰伺服器，方便單獨測試）。
 */
public final class RideRules {
    /** VehicleData.speed 是每 tick 幾格；1 格＝1 公尺，每秒 20 tick。 */
    public static final double KMH = 20 * 3.6;

    private RideRules() {
    }

    /** 打到車裡的人的是什麼。 */
    public enum Hurt {
        /** 玩家造成的，或不歸車子管的（中毒、流血、摔落、溺水、岩漿、虛空）：不擋 */
        PASS,
        BITE, RANGED, MOB_EXPLOSION, ENVIRONMENT
    }

    public enum Ram { NONE, KNOCK, KILL }

    /** 時速。moved 是上一 tick 實際移動的格數：頂著牆踩油門時車沒有動，就不能算有速度。 */
    public static double kmh(double speed, double moved) {
        double s = Math.abs(speed);
        return (moved >= s * 0.5 ? s : moved) * KMH;
    }

    /**
     * 撞到殭屍的結果。
     *
     * <p><b>專案擁有者 2026-12-29 的決定，要改先問他們：</b>載具要撞得到殭屍；撞到不是百分之百死，先擊倒，
     * 時速非常快才會直接撞死。原因：不要讓開車變成碰到就清光殭屍。</p>
     * <p>不是擁有者說的，是做的時候選的（可以調）：時速 15 擊倒、47 撞死、倒地 4 秒、傷害百分比、王和大型怪撞不倒。
     * 數值都在 config.yml 的 vehicleRam。</p>
     * <p>守住這幾條的測試：RideRulesTest。</p>
     */
    public static Ram ram(double kmh, double knockSpeed, double killSpeed) {
        if (!(kmh > 0) || kmh < Math.min(knockSpeed, killSpeed)) {
            return Ram.NONE;
        }
        return kmh >= killSpeed ? Ram.KILL : Ram.KNOCK;
    }

    /** 沒撞死的這一下扣最大血量的幾 %，照車速從 slow 增加到 fast。 */
    public static double percent(double kmh, double knockSpeed, double killSpeed, double slow, double fast) {
        double t = killSpeed <= knockSpeed ? 1 : (kmh - knockSpeed) / (killSpeed - knockSpeed);
        return slow + (fast - slow) * Math.max(0, Math.min(1, t));
    }

    /**
     * 撞到玩家扣多少血；0 以下就是不扣。
     *
     * <p><b>專案擁有者 2026-12-29 的決定，要改先問他們：</b>車子撞得到玩家（config.yml 的 hitPlayers 預設打開）。
     * 只在本來就能 PvP 的地方，每撞一次扣最大血量的 15%，不會撞死，也不會撞倒。
     * 傷害算駕駛打的，所以不能 PvP 的地方由原本的規則擋下。</p>
     * <p>守住這條的測試：RideRulesTest。</p>
     */
    public static double playerDamage(double maxHealth, double health, double share) {
        return Math.min(maxHealth * share, health - 1);
    }

    /**
     * 車身有沒有碰到：dx、dz 是目標相對車子中心的位置，dirX、dirZ 是車頭方向（單位向量），forward＝往前開（倒車是 false），
     * step 是這一 tick 會走的距離，r 是目標寬度的一半。只看行進方向那半邊，停在車尾旁邊的不算撞到。
     */
    public static boolean touches(double dx, double dz, double dirX, double dirZ, boolean forward,
                                  double length, double width, double step, double r) {
        double along = (dx * dirX + dz * dirZ) * (forward ? 1 : -1);
        double side = Math.abs(dx * -dirZ + dz * dirX);
        return along >= 0 && along <= length / 2 + step + r && side <= width / 2 + r;
    }

    /** 車窗被打一下之後：還擋得住、這一下剛好破掉（這一下就擋不住了）、早就破了。 */
    public enum Glass { HOLDS, BREAKS, BROKEN }

    public static final class Windows {
        private double hits;
        private long lastCounted;
        private long lastHit;
        private boolean broken;

        public synchronized Glass hit(long now, int max, long recoverMillis) {
            if (now - lastHit >= recoverMillis) {
                hits = 0;
                broken = false;
            }
            lastHit = now;
            if (broken) {
                return Glass.BROKEN;
            }
            if (now - lastCounted >= 500) {
                lastCounted = now;
                hits++;
            }
            broken = hits > max;
            return broken ? Glass.BREAKS : Glass.HOLDS;
        }

        /** 還剩幾 %。 */
        public synchronized int left(int max) {
            return broken || max <= 0 ? 0 : (int) Math.round(Math.max(0, 100 - 100.0 * hits / max));
        }

        public synchronized boolean idle(long now, long recoverMillis) {
            return now - lastHit >= recoverMillis;
        }
    }
}
