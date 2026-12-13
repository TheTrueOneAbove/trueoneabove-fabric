# Monolith Client

A lightweight PvP and performance client for **Minecraft Java Edition 26.3**, built as a Fabric mod.
It works on **PC** and on **Android through DroidBridge** (or other Android Java launchers).

## Features

### Graphics: Vulkan + OpenGL
Minecraft 26.3 includes both a Vulkan and an OpenGL renderer. Monolith adds a smarter way to choose between them:

| Mode | What it does |
|---|---|
| **Auto (Smart)** *(default)* | PC: tries **Vulkan** first, then falls back to OpenGL. Mobile/DroidBridge: tries **OpenGL** first, then falls back to Vulkan. |
| **Vulkan** | Always try Vulkan first. |
| **OpenGL** | Always try OpenGL first. |
| **Vanilla Default** | Leaves the choice to the game (OpenGL first). |

If a Vulkan start crashes before the game finishes loading, Auto remembers it and uses OpenGL from then on. Choosing Vulkan by hand clears that memory.
Changing the renderer takes effect after you restart the game. A `--graphicsBackend` launch argument always overrides Monolith's choice.

### Interface
A clean, monochrome menu with a glass window, a sidebar with search and sections, and module cards: tap the card's footer to switch a module on or off, or tap the card itself for its options. Everything animates smoothly, and the menu is drawn with very few draw calls so it stays light on FPS. You can type anywhere in the menu to search.

The HUD uses matching dark-glass pills with a hairline edge: a quiet label and a bold value (`FPS 144`).

### FPS boost
- **FPS presets** (Potato / Balanced / Quality): one-click settings bundles built on vanilla's graphics presets. On first launch Monolith applies *Potato* on mobile and *Balanced* on PC.
- **Entity Culling**: doesn't draw entities beyond a set distance (players are skipped unless you turn that on).
- **Particle Limiter**: keeps only a percentage of new particles.
- **Block Entity Culling**: doesn't draw far-away chests, signs, banners and other block entities.
- **Dynamic FPS**: caps FPS while the game window isn't focused, which saves battery and heat.

### HUD (drag anywhere with *Edit HUD Layout*)
FPS · CPS · Keystrokes (WASD, mouse buttons with CPS, space bar) · Coordinates · Direction · Ping · Speed · Clock · Memory · Renderer (shows Vulkan or OpenGL) · Server Address · Reach Display · Combo Counter · Potion Effects · Armor Status.

### Visual
- **Motion Blur**: blends each frame with the previous ones on the GPU in a single full-screen pass. The strength is adjustable, it is frame-rate independent, and it never blurs the HUD or menus.
- **Custom Crosshair**: length, gap, thickness, centre dot, outline.
- **Block Outline**: thicker, cleaner outline on the block you're looking at.
- **Fullbright** · **Low Fire** · **No Hurt Cam** · **No Pumpkin Overlay** · **Clear Weather**

### Utility
- **Zoom**: hold **C**, scroll to adjust. Optional smooth zoom and lower sensitivity while zoomed.
- **Auto Sprint** · **Toggle Sneak**

## Controls
- **Right Shift**: open the Monolith menu.
- **C**: zoom.
- A **Monolith** button in the top-right of the title screen and pause menu opens the menu without a keyboard, for touch players.

Both keys can be changed in *Options → Controls → Key Binds → Monolith Client*.

## DroidBridge / Android
- Monolith detects Android automatically from the `ANDROID_ROOT` / `ANDROID_DATA` environment variables, known launcher variables and `/system/build.prop`. If it guesses wrong, add the JVM argument `-Dmonolith.platform=mobile` (or `=pc`).
- On mobile the menus have bigger touch targets, you can drag to scroll, and the HUD editor works by dragging with your finger.
- Auto renderer mode uses OpenGL first on mobile, since that's the most reliable option on Android launchers.

## Installing
1. Install **Fabric Loader 0.20.1+** for Minecraft **26.3**.
2. Put **Fabric API** (`0.169.4+26.3` or newer) and `monolith-client-1.0.0.jar` in your `mods` folder.
3. You need **Java 25**, the same version Minecraft 26.3 requires.

Settings are saved to `.minecraft/config/monolith.json`.

## Building
```
./gradlew build
```
The jar is written to `build/libs/monolith-client-<version>.jar`. You need JDK 25.

## Credits
- UI font: [Poppins](https://fonts.google.com/specimen/Poppins), licensed under the SIL Open Font License (`assets/monolith/font/poppins/ofl.txt`).
- The menu layout is inspired by the design of OneConfig and OneClient by Polyfrost. No code from those projects is included.
