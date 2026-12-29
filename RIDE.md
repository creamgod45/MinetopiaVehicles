# 車內保護和撞殭屍

設定在 `plugins/MTVehicles/config.yml` 最後面的 `occupantProtection` 和 `vehicleRam`。舊的 `config.yml` 沒有這兩段時，插件啟動會自動補在最後面，原本的內容不動。改完用 `/vehicle reload`。

| 車種（`vehicles.yml` 的 name） | 車頂 | 怪物咬 | 最高時速 | 開到最快撞殭屍 |
| --- | --- | --- | --- | --- |
| Oxboard 平衡車 | 敞篷 | 會被咬 | 24 | 擊倒 |
| Fiets 腳踏車 | 敞篷 | 會被咬 | 32 | 擊倒 |
| Motor 機車 | 敞篷 | 會被咬 | 50 | 撞死 |
| Sportief 跑車 | 敞篷 | 會被咬 | 48 | 撞死 |
| Sedan 轎車 | 敞篷（模型沒有車頂） | 會被咬 | 47 | 擊倒 |
| Racecar 賽車 | 有車頂 | 擋掉 | 65 | 撞死 |
| Jeep 吉普車 | 敞篷 | 會被咬 | 47 | 擊倒 |
| Hotrod 改裝車 | 敞篷 | 會被咬 | 50 | 撞死 |
| Hovercraft 氣墊車 | 敞篷 | 會被咬 | 48 | 撞死 |
| SUV 休旅車 | 有車頂 | 擋掉 | 43 | 擊倒 |
| SUV 敞篷款（Cabrio Orangeblack、Redblack、Greenwhite、Lightbluewhite、Purplewhite、Pinkwhite） | 敞篷 | 會被咬 | 43 | 擊倒 |
| UFO 飛碟 | 有車頂 | 擋掉 | 48 | 撞死 |
| Tank 坦克 | 有車頂 | 擋掉 | 29 | 擊倒 |
| Raket 火箭車 | 有車頂 | 擋掉 | 29 | 擊倒 |
| Apache 直升機 | 有車頂 | 擋掉 | 50 | 不撞（在空中） |
| Plane 飛機 | 敞篷 | 會被咬 | 79 | 撞死（在地面滑行時） |
| Boat、Speedboat 船 | 敞篷 | 會被咬 | 36 | 擊倒 |
| Raft 橡皮艇 | 敞篷 | 會被咬 | 25 | 擊倒 |

車頂照材質包裡的模型分。時速＝`maxSpeed` × 72。

## 怎麼運作

- **保護**（`OccupantProtectionListener`）：在傷害事件的 LOWEST 處理。完全擋掉的這一下會取消，後面的插件（CityGen 的流血、感染、骨折、倒地，FoilaRPG 的倍率）都看不到。玩家造成的、查不出來源的爆炸、中毒、流血、摔落、溺水、岩漿一律不擋。
- **車窗**：有車頂的車被怪打會累計，每半秒最多一下，超過 `windows.hits` 就破，之後和敞篷一樣；`recoverSeconds` 秒沒被打才恢復。
- **撞擊**（`Ramming`）：載具是盔甲架，原版沒有碰撞，所以每 tick 用車子的長寬看行進方向有沒有怪。用速度和實際移動的距離算時速，頂著牆踩油門不算。傷害先送出事件，被保護區這類插件擋下就不會倒。
- **撞玩家**：`hitPlayers` 預設打開。傷害算駕駛打的，不能 PvP 的地方會被原本的規則擋下；每撞一次扣最大血量的 15%，同一個人每秒最多一次，至少留 1 滴血，只會被推開，不會倒。坐在車上的人不會被撞。
- **倒地**（`Knockdown`）：暫時的速度修飾加上躺姿，不改 AI，也不會存進世界。

## 測試

`mvn test` 會跑 `RideRulesTest`：有車頂的擋、敞篷的不擋、先擊倒、非常快才撞死、撞玩家不會死、座位數不變。哪些是專案擁有者的決定、哪些是預設選的數值，寫在 `RideSettings.blocked` 和 `RideRules.ram` 的註解。
