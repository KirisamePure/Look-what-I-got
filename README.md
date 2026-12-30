# Look What I Got

Minecraft 1.21.10 Fabric mod：把物品展示到聊天栏。

## 功能

- 打开任意物品栏或容器界面，鼠标指向一个物品，按 **Ctrl+L**（macOS 为 Cmd+L），所有在线玩家都会在聊天栏看到 `玩家名 展示了 [物品]`，物品名的颜色与信息框中一致，流动变色的名字在聊天栏中也会流动。
- 打开聊天栏，把鼠标放到该物品上，会显示与物品栏中相同的完整信息（附魔、Lore、属性、收纳袋内容等），信息框右侧显示物品图标，包含数量和耐久条。
- 按键 `L` 可在"选项 → 控制 → 按键绑定"中修改，Ctrl 固定。只在容器界面中生效，不影响原版的进度界面快捷键。

## 安装

需要 Fabric Loader ≥ 0.17.3、[Fabric API](https://modrinth.com/mod/fabric-api) 和 Java 21。

| | 效果 |
| --- | --- |
| 服务端 | 必须安装，否则无法展示物品 |
| 展示物品的玩家 | 必须安装 |
| 查看物品的玩家 | 不安装也能看到消息和原版物品信息，安装后才有右侧图标 |

## 限制

- 每名玩家每秒最多展示一次。
- 数据超过 256 KiB 的物品（例如装满成书的潜影盒）不会发送。
- 物品内容由服务端读取，客户端无法伪造；创造模式物品栏只存在于客户端，因此仅对创造模式玩家接受客户端发来的物品。

## 构建

```bash
./gradlew build
```

产物在 `build/libs/`。运行客户端自动测试（需要显示器，或使用 `xvfb-run`）：

```bash
./gradlew runClientGameTest
```

## 致谢

灵感来自 [NotEnoughItems (GTNH)](https://github.com/GTNewHorizons/NotEnoughItems) 的 "Send Item to Chat" 功能。本项目为独立实现，不包含其代码，也不包含点击加入书签的功能。
