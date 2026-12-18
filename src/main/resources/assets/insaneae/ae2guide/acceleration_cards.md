---
navigation:
  title: "Acceleration Cards"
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

# Acceleration Cards

<Row>
  <ItemImage id="turbo_card" scale="2" />
  <ItemImage id="overclock_card" scale="2" />
  <ItemImage id="hypersonic_card" scale="2" />
  <ItemImage id="warp_card" scale="2" />
</Row>

Higher-tier <ItemLink id="ae2:speed_card" />s: Turbo ×8, Overclock ×64, Hypersonic ×512 and Warp ×4096.
They multiply the machine's own speed instead of counting as more cards. They fit import and export buses,
molecular assemblers, inscribers and the ME IO port, and the ExtendedAE and AdvancedAE machines that
accept acceleration cards.

<RecipeFor id="turbo_card" />

## Insane Acceleration Card

<ItemImage id="insane_acceleration_card" scale="2" />

Instead of a multiplier, it runs each machine as fast as it can go.

- ME IO port: moves everything it can every tick. When both the cell and the drive cell are Insane ME cells,
  it moves amounts beyond 9.2 quintillion in one step.
- Import and export buses: move up to about 2.1 billion per tick.
- Molecular assembler and inscriber: finish one item per tick.
- ExtendedAE and AdvancedAE machines: 16 times the speed of the Warp card.

Power per item stays the same as in AE2, so power per tick grows with the speed.

<RecipeFor id="insane_acceleration_card" />
