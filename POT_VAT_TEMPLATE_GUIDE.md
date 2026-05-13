# TFC Pot Rule Breaker 配方模板合辑

本文档面向 `tfcpotrulebreaker` 使用者，整理启用模组后 `TFC Pot` 与 `Firmalife Vat` 的合法配方形态、与原版规则的区别、可直接复用的模板，以及最常见的负例。

说明范围以当前 `1.21.1` 实现为准。

## 1. Pot 与原版区别

原版 TFC `pot` 更偏向固定输入结构；启用 `tfcpotrulebreaker` 后，`pot` 允许只写一侧输入，并且可把液体和物品输出放在同一条配方里。

### 主要变化

- 允许 `fluid-only`：只写 `fluid_ingredient`，不写 `ingredients`
- 允许 `item-only`：只写 `ingredients`，不写 `fluid_ingredient`
- 允许 `item_output` 与 `fluid_output` 同时存在
- 仍然要求至少有一侧输入存在
- 单边输入时，另一侧必须保持为空
- `item_output` 如果依赖输入物品，在没有物品输入的配方里会被拒绝

### Pot 新增合法模板

#### 模板 A：`fluid-only + item_output`

```json
{
  "type": "tfc:pot",
  "duration": 1200,
  "fluid_ingredient": {
    "amount": 200,
    "fluid": "tfc:salt_water"
  },
  "ingredients": [],
  "item_output": [
    {
      "count": 4,
      "id": "tfc:powder/salt"
    }
  ],
  "temperature": 300.0
}
```

#### 模板 B：`item-only + fluid_output`

```json
{
  "type": "tfc:pot",
  "duration": 2400,
  "ingredients": [
    {
      "item": "minecraft:black_dye"
    }
  ],
  "fluid_output": {
    "amount": 1000,
    "id": "tfc:black_dye"
  },
  "temperature": 600.0
}
```

#### 模板 C：`fluid-only + 双输出`

```json
{
  "type": "tfc:pot",
  "duration": 1200,
  "fluid_ingredient": {
    "amount": 200,
    "fluid": "tfc:salt_water"
  },
  "ingredients": [],
  "item_output": [
    {
      "count": 4,
      "id": "tfc:powder/salt"
    }
  ],
  "fluid_output": {
    "amount": 1000,
    "id": "minecraft:water"
  },
  "temperature": 300.0
}
```

#### 模板 D：`item + fluid + 双输出`

```json
{
  "type": "tfc:pot",
  "duration": 1200,
  "fluid_ingredient": {
    "amount": 200,
    "fluid": "minecraft:water"
  },
  "ingredients": [
    {
      "item": "minecraft:egg"
    }
  ],
  "item_output": [
    {
      "count": 1,
      "id": "minecraft:glass_bottle"
    }
  ],
  "fluid_output": {
    "amount": 250,
    "id": "minecraft:water"
  },
  "temperature": 300.0
}
```

### Pot 典型负例

- 两侧输入都空，直接被拒绝
- `fluid-only` 但锅里额外塞了物品，匹配失败
- `item-only` 但锅里还保留了液体，匹配失败
- `item_output` 依赖输入物品，但配方没有物品输入，校验失败
- 输入物品种类不对，或液体种类不对，匹配失败

## 2. Vat 与原版区别

原版 Firmalife `vat` 更偏向“物品输入 + 液体输入”同时存在的固定模型。启用 `tfcpotrulebreaker` 后，`vat` 也允许只保留一侧输入。

### 主要变化

- 允许省略 `input_item`
- 允许省略 `input_fluid`
- 允许 `output_item`、`output_fluid`、`jar_output` 作为可选输出字段
- 仍然要求至少有一侧输入存在
- 单边输入时，另一侧必须保持为空
- 双输入同时存在时，仍按原有批次数关系判断是否匹配

### Vat 新增合法模板

#### 模板 A：`fluid-only + output_item`

```json
{
  "type": "firmalife:vat",
  "input_fluid": {
    "amount": 200,
    "fluid": "tfc:salt_water"
  },
  "length": 600,
  "output_item": {
    "count": 4,
    "id": "tfc:powder/salt"
  },
  "temperature": 300.0
}
```

#### 模板 B：`item-only + output_fluid`

```json
{
  "type": "firmalife:vat",
  "input_item": {
    "count": 1,
    "item": "minecraft:dirt"
  },
  "length": 600,
  "output_fluid": {
    "amount": 250,
    "id": "minecraft:water"
  },
  "temperature": 300.0
}
```

#### 模板 C：`item + fluid + output_item`

```json
{
  "type": "firmalife:vat",
  "input_item": {
    "count": 1,
    "item": "tfc:food/soybean"
  },
  "input_fluid": {
    "amount": 1000,
    "fluid": "tfc:salt_water"
  },
  "length": 600,
  "output_item": {
    "count": 1,
    "id": "firmalife:food/soy_mixture"
  },
  "temperature": 300.0
}
```

#### 模板 D：`item + fluid + output_fluid`

```json
{
  "type": "firmalife:vat",
  "input_item": {
    "count": 1,
    "item": "tfc:blubber"
  },
  "input_fluid": {
    "amount": 200,
    "fluid": "minecraft:water"
  },
  "length": 600,
  "output_fluid": {
    "amount": 200,
    "id": "tfc:tallow"
  },
  "temperature": 300.0
}
```

#### 模板 E：保留 `jar_output` 的常规 vat 写法

```json
{
  "type": "firmalife:vat",
  "input_item": {
    "count": 1,
    "item": "minecraft:banana"
  },
  "input_fluid": {
    "amount": 500,
    "fluid": "firmalife:sugar_water"
  },
  "length": 600,
  "output_item": {
    "count": 1,
    "id": "tfc:jar/banana"
  },
  "jar_output": {
    "count": 1,
    "id": "minecraft:glass_bottle"
  },
  "temperature": 300.0
}
```

### Vat 典型负例

- 两侧输入都空，直接被拒绝
- `fluid-only` 但 vat 里额外放了物品，匹配失败
- `item-only` 但 vat 里还保留了液体，匹配失败
- 单边输入配方却写了另一侧的残留输入，匹配失败
- 双输入同时存在，但物品数量不足，无法支撑液体批次，匹配失败

## 3. 写配方时的实用建议

- 如果只需要固定结果，优先用固定 `item_output` / `output_item` / `output_fluid`
- 如果配方只想吃液体，`pot` 可以直接写成 `fluid-only`
- 如果配方只想吃物品，`vat` 可以直接写成 `item-only`
- 不要在缺失输入侧的配方里使用依赖输入状态的输出 provider
- 双输入配方仍然要保留正确的数量关系，不要只看字段是否能省略

