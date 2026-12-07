# 生命树结构配置

三种结构统一使用 `LivingTreeStructure`，结构 JSON 的 `type` 均为 `confluence:living_tree`。
结构 ID、群系和 structure_set 仍分别保留：

- `living_tree`：森林生命树。
- `living_mahogany_tree`：丛林生命红树。
- `small_living_mahogany_tree`：沼泽小型生命红树。

配置位于 `src/main/resources/data/confluence/worldgen/structure/` 下对应的 JSON；修改后重新加载世界进行验证。

## tree 配置

| 字段 | 用途 |
| --- | --- |
| `trunk` | 树干高度范围、水平末端偏移、起止半径 |
| `branches` | 树枝长度、数量、末端高度偏移、起止半径 |
| `roots` | 普通根开关、形状、末端方块、末端路径点数、包裹点数 |
| `large_root` | 地下中空主根开关、长度范围、偏移、半径、入口空腔半径 |
| `foliage` | 枝端与树顶树冠范围、叶团半径、采样密度与填充概率 |
| `materials` | 木材与树叶的完整方块状态；叶片建议设置 `persistent: true` |
| `placement` | 距世界原点的最小距离、最低地表相对海平面的偏移 |
| `features` | 可选地物列表，每项包含 `feature` ID 和相对树基部的 `offset` |
| `cavities` | 可选空腔列表，每项用相对树基部的 `from` / `to` 指定长方体 |
| `room` | 可选地下房间：模板名称和偏移；沿用共用库 `simple_template/` 路径 |

`height` / `length` 范围的 `min`、`max` **均包含端点**。
`length_random_addition`、`count_random_addition`、`start_radius_random_addition` 的实际结果为基础值 + [0, addition-1]；设为 1 表示固定值。
这些 addition 必须大于 0；树干最小高度为 9，避免路径太短导致分枝取点无效。

`roots.end_segment` 表示路径末端使用 `end_block` 的点数，默认三种配置均为 5；`end_wrap_count` 以木材包裹其中靠近树干的部分。
`large_root.length` 即使关闭主根也仍会抽样，以保留旧版随机数序列。
`room.offset` 是未旋转时相对地下主根随机锚点的位置，会随房间一起旋转。
`features`、`cavities` 的偏移均以地表树基部为原点，不跟随地下房间旋转。

本次迁移保留原有宝箱地物和战利品配置；距离平方改用 long，避免远距离整数溢出。
外部数据包如使用旧的两个 StructureType ID，需要改为统一 type 并提供 tree 配置。
