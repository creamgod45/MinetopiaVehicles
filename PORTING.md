# MTVehicles → Folia 26.3 移植（分支 claude/folia-port）

只支援 Folia 26.3，不留 Spigot／舊版相容。每一步推上去讓 GitHub Actions 編譯。

## 步驟
- [x] F0 pom 改 folia-api 26.3.build.31-stable、Java release 21；加 .github/workflows/build.yml。
- [x] F1 改名的 API：javax.annotation → org.jetbrains.annotations、ARROW_INFINITE → INFINITY、HIDE_POTION_EFFECTS → HIDE_ADDITIONAL_TOOLTIP、
      SMOKE_NORMAL → SMOKE、EXPLOSION_LARGE → EXPLOSION、spigot EntityDismountEvent → org.bukkit 版本。
- [ ] F2 刪 commons-lang（RandomStringUtils）改自己的亂數車牌。
- [ ] F3 方向盤：刪 netty 反射（PacketHandler），改用 Paper 的 PlayerInputEvent；VehicleMovement 收 org.bukkit.Input，
      steerIsJumping／steerGetXxa／steerGetZza 直接讀 Input。刪 VehicleMovement1_12 與 ServerVersion 舊版分支。
- [ ] F4 排程：Main.schedulerRun 與所有 Bukkit.getScheduler() 改成實體／玩家／區域／全域排程。
      載具每 tick 的移動在駕駛玩家的排程上跑（盔甲架是玩家騎的載具，同一個區域）。
- [ ] F5 移動：載著玩家的盔甲架不能用 teleport()；用 NMS absSnapTo（已經有反射版的 teleportSeat）或 teleportAsync＋RETAIN_PASSENGERS。
- [ ] F6 VehicleUtils 的 world.getEntities() 全世界掃描（9 處）改成車牌 → 實體 UUID 索引，只在實體自己的排程上操作。
- [ ] F7 VehicleDataConfig 的 BukkitRunnable 存檔改非同步排程。
- [ ] F8 plugin.yml 加 folia-supported: true；CI 加 Folia 實機開服檢查。
