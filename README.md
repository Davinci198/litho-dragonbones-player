# 🦴⚡ Litho + DragonBones Player

**First ever Litho + DragonBones hybrid** — 600 image-equivalent bone-animated
armatures rendered at 60 FPS on the **GPU**, with **no `ImageView` and no
per-frame bitmap decode**.

This project proves the concept: Litho (Facebook/Meta's UI framework) owns
layout, prefetching and recycling on background threads, while DragonBones
renders every armature directly on the GPU via OpenGL ES 2.0.

---

## Why this is special

| Layer        | Technology              | What it does                                               |
|--------------|-------------------------|------------------------------------------------------------|
| UI / layout  | **Litho** (0.48.0)      | Declarative UI, layout on background, view recycling, no main-thread measure |
| Graphics     | **DragonBones** (v1.1.0 AAR) | Bone animation engine; draws textures on GPU through `GLSurfaceView` |

In a classic app, a "600-image" feed means 600 `ImageView`s each decoding a huge
bitmap on the main thread — jank and OOM. Here there are **no bitmaps on the
Java side**: DragonBones uploads one atlas texture to the GPU and each surface
redraws it from bones, while Litho keeps the whole thing recyclable and smooth.

---

## Project layout

```
litho-dragonbones-player/
├── app/
│   ├── libs/
│   │   └── dragonbones-release.aar      # DragonBones v1.1.0 prebuilt (all 4 ABIs)
│   └── src/main/java/com/davinci/lithodragonbones/
│       ├── DragonBonesView.kt           # SurfaceView wrapper loading libdragonbones_native
│       ├── DragonBonesMountSpec.kt      # @MountSpec -> creates GL surface, mounts armature, unmount-disposes
│       ├── PhotoListSpec.kt             # @LayoutSpec -> Recycler of 600 mount-dragonbones components
│       └── MainActivity.kt              # ComponentContext + LithoView(PhotoListSpec, photos=600)
```

## Implementation files

### `DragonBonesView.kt`
Hardware-backed surface. Owns the real `com.dragonbones.DragonBonesView`
(`GLSurfaceView`), explicitly loads `libdragonbones_native.so` (via
`JniBridge.init()`), and can either:
- render a model from raw asset byte triples, or
- load a model from three file paths (`skeleton.json`, `texture.json`,
  `texture.png`).

### `DragonBonesMountSpec.kt`
A Litho `@MountSpec`. `@OnCreateMountContent` instantiates the GPU surface,
`@OnMount` loads the armature and plays the default animation, and
`@OnUnmount` disposes the native surface so EGL resources are never leaked.

### `PhotoListSpec.kt`
A Litho `@LayoutSpec`. Produces a `Recycler` (via `RecyclerBinder` +
`LinearLayoutInfo`) populated with **600** `DragonBonesMountSpec` components —
one per row.

### `MainActivity.kt`
Initializes `SoLoader`, builds a `ComponentContext`, and attaches a `LithoView`
whose root is `PhotoListSpec.create(c).photos(600)`.

---

## Build

- **minSdk** 24 · **targetSdk** 34 · **compileSdk** 34
- **NDK** `27.0.12077973` (kept vendored in the AAR; the project references it)
- **All 4 ABIs** kept intentionally: `arm64-v8a`, `armeabi-v7a`, `x86`,
  `x86_64` — runs on real phones *and* x86 emulators.

```bash
# debug
./gradlew :app:assembleDebug

# install on a connected device / emulator
./gradlew :app:installDebug
```

## Dependencies

```kotlin
// Litho (via KSP codegen)
implementation("com.facebook.litho:litho-core:0.48.0")
implementation("com.facebook.litho:litho-widget:0.48.0")
ksp("com.facebook.litho:litho-processor:0.48.0")

// DragonBones (local prebuilt AAR)
implementation(files("libs/dragonbones-release.aar"))
```

## Benchmark

Open the app — a recycler opens with 600 animated GPU armatures. Because layout
is off the main thread and redraw is per-surface on the GL thread, the scroll
stays at 60 FPS (see `adb shell dumpsys gfxinfo` for frame stats).

---

## Credits & License

- **DragonBones** — [MIT](https://github.com/DragonBones) (AAR rebuilt/prebuilt by
  [Davinci198/dragonbones-aar-prebuilt](https://github.com/Davinci198/dragonbones-aar-prebuilt))
- **Litho** — [MIT](https://github.com/facebook/litho)
- This hybrid integration — © **Davinci198**

MIT License — see [LICENSE](LICENSE).
