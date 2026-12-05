# Herecraft

A Minecraft-inspired voxel sandbox built from scratch in **Java**, using **Vulkan** through **LWJGL**.

Herecraft is a learning-focused rendering project that explores how a block-based world can be built without relying on an existing game engine. Current systems include Vulkan rendering, chunk-based terrain, textured blocks, first-person movement, collision, raycasting, and block interaction.

> Herecraft is an independent project and is not affiliated with, endorsed by, or associated with Mojang Studios or Microsoft.

## Current Features

- Vulkan-based rendering through LWJGL
- Chunk-based world system (16 × 16 × 16 blocks per chunk)
- Procedural terrain with hills
- Block types including air, grass, stone, cobblestone, dirt, oak planks, and oak sapling
- Face culling between adjacent solid blocks
- Automatic chunk loading around the player
- GPU texture-array rendering with nearest-neighbour filtering
- First-person mouse look and movement
- Raycast-based block selection
- Block breaking and placement
- Block particle entities
- Block-selection outline
- Main menu and world selection interface
- World details and a loading screen when entering a world
- Caves generated underneath the ground
- Debug screen with version, frame-rate, and chunk-update information
- World saving

## Development History

### Build 1
- Added air, grass, and stone blocks.
- Introduced world generation and the chunk system.
- Added face culling, chunk loading, texture-array rendering, and block selection.
- Implemented first-person mouse look, raycasting, block breaking, and block placement.

### Build 2
- Added cobblestone, dirt, and oak planks.
- Added grass side overlays and a colormap.
- Introduced the main menu and world selection menu.
- Updated terrain generation to include hills.

### Build 3
- Added block particle entities.

### rd-161348
- Added the oak sapling.
- Fixed raycast-based block selection.

### 0.0.2a
- Added a debug screen with version, frame-rate, and chunk-update information.
- Introduced the font system.
- Updated particle textures.
- Added world saving.

### 0.0.3a
- Updated world selection with world details and a dirt-texture background.
- Added a loading screen when entering a world.
- Added caves underneath the ground.

## Project Focus
Herecraft is an ongoing exploration of graphics programming, rendering architecture, world generation, and core sandbox-game systems.
