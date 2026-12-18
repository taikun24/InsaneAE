---
navigation:
  title: "加速カード"
  icon: warp_card
  parent: index.md
  position: 70
item_ids:
  - turbo_card
  - overclock_card
  - hypersonic_card
  - warp_card
  - insane_acceleration_card
---

# 加速カード

<Row>
  <ItemImage id="turbo_card" scale="2" />
  <ItemImage id="overclock_card" scale="2" />
  <ItemImage id="hypersonic_card" scale="2" />
  <ItemImage id="warp_card" scale="2" />
</Row>

<ItemLink id="ae2:speed_card" /> の上位版で、ターボは 8 倍、オーバークロックは 64 倍、ハイパーソニックは 512 倍、ワープは 4096 倍の速度になります。
カードの枚数を増やすのではなく、機械の速度そのものに倍率が乗算されます。インポートバス、エクスポートバス、分子組立装置、刻印機、
ME IO ポートや、加速カードを挿せる ExtendedAE / AdvancedAE の機械で使用できます。

<RecipeFor id="turbo_card" />

## 超次元加速カード

<ItemImage id="insane_acceleration_card" scale="2" />

倍率ではなく、機械ごとに出せる限りの速さにします。

- ME IO ポート: 毎 tick 移せるだけ移します。セルとドライブの両方が超次元 ME セルなら、922 京を超える量も 1 回で移します。
- インポートバス / エクスポートバス: 1 tick に約 21 億個まで動かします。
- 分子組立装置 / 刻印機: 1 tick で 1 個仕上げます。
- ExtendedAE / AdvancedAE の機械: ワープ加速カードの 16 倍の速さになります。

消費電力は 1 個あたり AE2 の機械と同じなので、速い分だけ 1 tick あたりの電力が増えます。

<RecipeFor id="insane_acceleration_card" />
