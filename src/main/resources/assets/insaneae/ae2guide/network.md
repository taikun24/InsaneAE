---
navigation:
  title: "Cables, Interface and Pattern Provider"
  icon: fluix_hyper_cable
  parent: index.md
  position: 50
item_ids:
  - white_hyper_cable
  - orange_hyper_cable
  - magenta_hyper_cable
  - light_blue_hyper_cable
  - yellow_hyper_cable
  - lime_hyper_cable
  - pink_hyper_cable
  - gray_hyper_cable
  - light_gray_hyper_cable
  - cyan_hyper_cable
  - purple_hyper_cable
  - blue_hyper_cable
  - brown_hyper_cable
  - green_hyper_cable
  - red_hyper_cable
  - black_hyper_cable
  - fluix_hyper_cable
  - white_compressed_dense_cable
  - orange_compressed_dense_cable
  - magenta_compressed_dense_cable
  - light_blue_compressed_dense_cable
  - yellow_compressed_dense_cable
  - lime_compressed_dense_cable
  - pink_compressed_dense_cable
  - gray_compressed_dense_cable
  - light_gray_compressed_dense_cable
  - cyan_compressed_dense_cable
  - purple_compressed_dense_cable
  - blue_compressed_dense_cable
  - brown_compressed_dense_cable
  - green_compressed_dense_cable
  - red_compressed_dense_cable
  - black_compressed_dense_cable
  - fluix_compressed_dense_cable
  - insane_interface
  - insane_interface_part
  - insane_pattern_provider
  - insane_pattern_provider_part
---

# Cables, Interface and Pattern Provider

## Insane ME Cable

<ItemImage id="fluix_hyper_cable" scale="3" />

A thin cable that carries 128 channels (the `hyperChannels` config). Bus parts can be attached to it like a
smart cable. It comes in all 16 colors and fluix.

The AE2 channel mode multiplies the capacity (512 channels in x4 mode). An ME P2P tunnel with this cable on
either end carries as many channels as the cable. An AE2 dense cable anywhere on the path still limits it
to 32 (128 in x4 mode).

<RecipeFor id="fluix_hyper_cable" />

## Compressed ME Dense Smart Cable

<ItemImage id="fluix_compressed_dense_cable" scale="3" />

A dense smart cable made thin: still 32 channels, but bus parts can be attached. It is the step before
the Insane ME Cable.

<RecipeFor id="fluix_compressed_dense_cable" />

## Insane ME Interface

<BlockImage id="insane_interface" scale="3" />

An ME interface with 81 slots that hold up to 2,147,483,647 each. The cable part version drops its
contents when broken.

<RecipeFor id="insane_interface" />

## Insane Pattern Provider

<BlockImage id="insane_pattern_provider" scale="3" />

A pattern provider with 1620 pattern slots. Unlike the Quantum CPU it accepts every kind of pattern and
pushes them out like a normal pattern provider. Processing patterns are pushed in bulk. As on the
Quantum CPU, the button left of the page arrows moves the patterns on all pages forward.

<RecipeFor id="insane_pattern_provider" />
