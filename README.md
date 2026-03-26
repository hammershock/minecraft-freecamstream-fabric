# Freecam Stream (Fabric)

一个 **Minecraft Fabric 客户端 mod**，用于渲染一个**脱离玩家主视角**的 freecam 风格第二视角，并把该画面作为原始帧流推到本地端口，供 FFmpeg / Python / 其他消费者进程使用。

这个项目的目标是：

- **不影响主游戏视角**
- 第二视角可以相对玩家保持固定偏移
- 默认始终看向玩家
- 第二视角可单独隐藏 HUD
- 通过 localhost 实时输出原始视频帧

## 当前特性

- 基于 **freecam-style capture entity** 的第二视角捕获
- 主游戏视角保持正常，不再走之前不稳定的“双 `LevelRenderer.renderLevel()`”方案
- 第二视角支持：
  - `lookAtPlayer`
  - 相对偏移 `dx / dy / dz`
  - 固定 `yaw / pitch` 模式
  - `fps`
- 第二视角推流时可**单独隐藏 HUD**，不影响主视角 HUD
- 本地控制端口：`127.0.0.1:9011`
- 本地视频端口：`127.0.0.1:9012`
- 附带：
  - 原始帧测试客户端
  - FFmpeg bridge
  - ffplay 实时预览脚本

## 环境

- Minecraft `1.21.11`
- Fabric Loader `0.18.4+`
- Java `21+`
- Fabric API `0.141.3+1.21.11`

## 安装

构建：

```bash
./gradlew build
```

产物：

```bash
build/libs/freecamstream-0.1.0.jar
```

将 jar 放到 Minecraft 的 `mods` 文件目录即可。

## 游戏内使用

1. 启动 Fabric 客户端
2. 进入单机世界或服务器
3. 按 `O` 打开配置界面
4. 打开 `Enabled`
5. 根据需要调整：
   - `Look At Player`
   - `dx / dy / dz`
   - `yaw / pitch`
   - `fps`
   - `control port`
   - `video port`

## 控制端口

默认：

- `127.0.0.1:9011`

### 读取状态

```bash
curl http://127.0.0.1:9011/state
```

返回内容包含：

- `config`
- `frameSequence`
- `capturing`
- `videoClientConnected`

### 读取当前配置

```bash
curl http://127.0.0.1:9011/config
```

### 更新配置

```bash
curl -X POST http://127.0.0.1:9011/config \
  -H 'Content-Type: application/json' \
  -d '{
    "enabled": true,
    "streamEnabled": true,
    "lookAtPlayer": true,
    "dx": 0.0,
    "dy": 2.5,
    "dz": -4.0,
    "yaw": 180.0,
    "pitch": 15.0,
    "fps": 20,
    "controlPort": 9011,
    "videoPort": 9012
  }'
```

## 视频输出协议

默认视频端口：

- `127.0.0.1:9012`

每帧格式：

```text
[4B magic][8B seq][8B ts][4B width][4B height][4B size][size bytes raw BGRA payload]
```

字段：

- `magic` = `0x43414D31` (`CAM1`)
- `sequence`
- `timestamp_nanos`
- `width`
- `height`
- `payload_size`
- `payload`

注意：当前工具链按 **BGRA** 解释原始帧。

## 工具脚本

### 1. 原始帧读取测试

```bash
python3 tools/raw_frame_client.py
```

### 2. 用 FFmpeg 桥接并推到本地 UDP

```bash
python3 tools/bridge_to_ffmpeg.py --output 'udp://127.0.0.1:10010?pkt_size=1316'
```

### 3. 直接本地预览

```bash
bash tools/ffplay_preview.sh
```

它会：

1. 从 `9012` 读取原始帧
2. 调用 FFmpeg 做低延迟编码
3. 用 `ffplay` 播放预览

## 实现思路（当前版本）

和之前尝试过的“在同一帧里二次调用 `LevelRenderer.renderLevel()`”不同，这个版本走的是：

1. 构造一个 **freecam-style capture entity**
2. 仅在捕获那一小段时间里：
   - 临时把 `Minecraft.cameraEntity` 切到 capture entity
   - 临时把主 render target 切到离屏 target
   - 渲染完整一帧
3. 读回原始像素
4. 推流到 localhost
5. 立刻恢复主游戏相机和主 render target

为了让第二视角里能正常看到本地玩家模型，当前版本额外做了：

- 在 `LevelRenderer.extractVisibleEntities()` 返回后，手动把 `mc.player` 对应的 `EntityRenderState` 追加进 `LevelRenderState.entityRenderStates`

这一步是 1.21.x 新渲染管线下的关键修复点。

## 已知说明

- 当前原始视频协议是面向本地工具链的最小实现，不是稳定公网协议
- 当前默认只做 localhost 输出
- 当前以“先稳定视角和渲染正确性”为优先，编码交给外部 FFmpeg

## 仓库结构

```text
src/client/java/ai/openclaw/demo/freecamstream/
src/client/java/ai/openclaw/demo/freecamstream/mixin/
src/main/java/ai/openclaw/demo/freecamstream/
src/client/resources/freecamstream.client.mixins.json
tools/raw_frame_client.py
tools/bridge_to_ffmpeg.py
tools/ffplay_preview.sh
```

## License

MIT
