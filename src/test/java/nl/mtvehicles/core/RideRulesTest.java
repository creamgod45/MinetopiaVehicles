package nl.mtvehicles.core;

import nl.mtvehicles.core.infrastructure.dataconfig.RideSettings;
import nl.mtvehicles.core.infrastructure.vehicle.RideRules;
import nl.mtvehicles.core.infrastructure.vehicle.RideRules.Glass;
import nl.mtvehicles.core.infrastructure.vehicle.RideRules.Hurt;
import nl.mtvehicles.core.infrastructure.vehicle.RideRules.Ram;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 守住專案擁有者 2026-12-29 定的載具規則，用插件內附的 config.yml 和 vehicles.yml 檢查。
 * owner 開頭的測試失敗＝改到那些決定，先問擁有者，不要為了通過測試而改；chosen 開頭的是當時選的預設值，可以調。
 */
class RideRulesTest {
    private static final RideSettings S = new RideSettings(yaml("/config.yml"));
    private static final List<String> ROOFED = List.of("Racecar", "SUV", "UFO", "Tank", "Raket", "Apache");
    private static final List<String> OPEN = List.of("Oxboard", "Fiets", "Sportief", "Sedan", "Jeep", "Hotrod", "Hovercraft", "Plane", "Boat", "Raft");

    private static YamlConfiguration yaml(String name) {
        return YamlConfiguration.loadConfiguration(
                new InputStreamReader(RideRulesTest.class.getResourceAsStream(name), StandardCharsets.UTF_8));
    }

    @Test
    void ownerRoofedVehiclesProtectTheRiders() {
        for (String model : ROOFED) {
            assertEquals(1, S.blocked(Hurt.BITE, model, model + " X"), model + " 有車頂，咬不到");
        }
    }

    @Test
    void ownerOpenVehiclesStillGetBitten() {
        for (String model : OPEN) {
            for (Hurt h : Hurt.values()) {
                assertEquals(0, S.blocked(h, model, model + " X"), model + " 是敞篷，不擋 " + h);
            }
        }
        for (String skin : List.of("SUV Cabrio Orangeblack", "SUV Redblack", "SUV Greenwhite", "SUV Lightbluewhite", "SUV Purplewhite", "SUV Pinkwhite")) {
            assertEquals(0, S.blocked(Hurt.BITE, "SUV", skin), skin + " 是敞篷款");
        }
    }

    @Test
    void ownerRammingKnocksDownFirstAndKillsOnlyWhenVeryFast() {
        assertTrue(S.ram);
        assertTrue(S.knockMillis > 0);
        assertEquals(Ram.KNOCK, ram(20));
        assertEquals(Ram.KNOCK, ram(40));
        assertEquals(Ram.KILL, ram(65));
        // 還沒到撞死的時速時，滿血的殭屍一定活著
        for (double kmh = S.knockSpeed; kmh < S.killSpeed; kmh += 0.5) {
            assertEquals(Ram.KNOCK, ram(kmh));
            assertTrue(RideRules.percent(kmh, S.knockSpeed, S.killSpeed, S.damageSlow, S.damageFast) < 100);
        }
    }

    @Test
    void ownerRammingHurtsPlayersButNeverKills() {
        assertTrue(S.hitPlayers);
        assertEquals(0.15, S.playerDamage);
        assertEquals(3, RideRules.playerDamage(20, 20, S.playerDamage), 1e-9);
        for (double hp = 20; hp > 0; hp -= 0.5) {
            assertTrue(hp - Math.max(0, RideRules.playerDamage(20, hp, S.playerDamage)) >= Math.min(hp, 1), "剩 " + hp + " 滴血也撞不死");
        }
    }

    @Test
    void ownerSeatsStayAsTheyWere() {
        Map<String, Integer> seats = new LinkedHashMap<>();
        // 用一般的 YAML 讀：vehicles.yml 裡有物品，Bukkit 的讀法要有伺服器才認得
        Map<String, List<Map<String, Object>>> file = new Yaml().load(RideRulesTest.class.getResourceAsStream("/vehicles.yml"));
        for (Map<String, Object> v : file.get("voertuigen")) {
            seats.put((String) v.get("name"), ((List<?>) v.get("seats")).size());
        }
        assertEquals(Map.ofEntries(Map.entry("Oxboard", 1), Map.entry("Fiets", 1), Map.entry("Motor", 1), Map.entry("Sportief", 1),
                Map.entry("Sedan", 2), Map.entry("Racecar", 1), Map.entry("Jeep", 2), Map.entry("Hotrod", 1), Map.entry("Hovercraft", 1),
                Map.entry("SUV", 4), Map.entry("UFO", 1), Map.entry("Tank", 1), Map.entry("Raket", 1), Map.entry("Apache", 1),
                Map.entry("Plane", 2), Map.entry("Boat", 4), Map.entry("Raft", 4)), seats);
    }

    @Test
    void chosenDefaults() {
        assertEquals(0, S.blocked(Hurt.BITE, "Motor", "Motor Orange"), "機車算敞篷");
        assertEquals(0, S.blocked(Hurt.BITE, "MyOwnCar", "X"), "沒寫到的車算敞篷");
        assertEquals(0, S.blocked(Hurt.PASS, "SUV", "SUV Blue"), "玩家造成的不擋");
        assertEquals(0.5, S.blocked(Hurt.RANGED, "SUV", "SUV Blue"));
        assertEquals(15, S.knockSpeed);
        assertEquals(47, S.killSpeed);
        assertEquals(4000, S.knockMillis);
        // 頂著牆踩油門，車沒有動就不算有速度
        assertEquals(Ram.NONE, ram(RideRules.kmh(0.9, 0)));
        // 車窗：連續打 30 秒（60 下）內都擋得住，再一下就破，60 秒沒被打才恢復
        RideRules.Windows w = new RideRules.Windows();
        long t = 1_000_000;
        for (int i = 0; i < S.windowHits; i++, t += 500) {
            assertEquals(Glass.HOLDS, w.hit(t, S.windowHits, S.windowRecoverMillis));
        }
        assertEquals(Glass.BREAKS, w.hit(t, S.windowHits, S.windowRecoverMillis));
        assertEquals(Glass.BROKEN, w.hit(t + 100, S.windowHits, S.windowRecoverMillis));
        assertEquals(Glass.HOLDS, w.hit(t + 100 + S.windowRecoverMillis, S.windowHits, S.windowRecoverMillis));
    }

    private static Ram ram(double kmh) {
        return RideRules.ram(kmh, S.knockSpeed, S.killSpeed);
    }
}
