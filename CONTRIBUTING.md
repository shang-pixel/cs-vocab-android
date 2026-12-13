# 参与贡献（Contributing）

欢迎为 **CS 名场面背单词（`cs-vocab-android`）** 补充更多 CS 经典赛事解说片段与四六级高频词汇！

## 如何新增一个 CS 名场面

1. 编辑 [`app/src/main/assets/scenes.json`](app/src/main/assets/scenes.json)，在 `scenes` 数组中追加一条记录：

```json
{
  "id": "unique-event-player-map-id",
  "event": "赛事名称（如 IEM Katowice 2024）",
  "player": "选手 ID（如 donk）",
  "team": "战队名称",
  "map": "地图名称",
  "stage": "赛程阶段",
  "weapon": "AK-47",
  "videoUrl": "https://... 或 android.resource://com.csvocab.app/raw/clip_name",
  "loopStartMs": 1500,
  "loopEndMs": 8500,
  "commentary": "英文解说原句...",
  "translation": "中文翻译...",
  "sourceNote": "据赛事解说改编，非逐字稿",
  "words": [
    {
      "word": "词典原形",
      "forms": ["解说中出现的变形词"],
      "phonetic": "/音标/",
      "level": "CET4 或 CET6",
      "pos": "词性",
      "meaning": "中文释义",
      "memoryTip": "词根词缀 + CS 名场面画面联想记忆法",
      "example": "补充英文例句"
    }
  ]
}
```

2. 运行单元测试，自动校验 JSON 结构、重复词检查及所有词汇是否准确命中解说原句：

```bash
./gradlew :app:testDebugUnitTest
```

3. 提交 Pull Request，说明新增赛事名场面与涵盖的四六级词条即可。
