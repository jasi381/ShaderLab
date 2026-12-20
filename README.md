# ShaderLab

<div align="center">

## 🚀 [**Try the live demo →**](https://jasi381.github.io/ShaderLab/)

**Fractals, a black hole, an ocean and two sealed snow globes, running live in your browser. No install.**

<sub>Needs Chrome 119+, Firefox 120+ or Safari 18.2+</sub>

</div>

Real-time GPU shaders with one Kotlin codebase. Every screen is a single fragment shader that runs on **Android** (AGSL via `RuntimeShader`), **iOS**, **Desktop** and **Web** (SkSL via Skia) through Compose Multiplatform.

## Experiments

### 1. Mandelbrot & Julia explorer

![Mandelbrot and Julia set shader running on Android, iOS and Desktop](docs/media/mandelbrot.gif)

Pinch to zoom into six famous spots, switch to Julia mode and drag to morph `c`, or let Orbit animate it.

📝 Article: [One Shader, Three Platforms](https://medium.com/@sjasmeet438/one-shader-three-platforms-6ed4c620a852) covers the cross-platform shader pipeline, smooth colouring, log-space zoom and the 32-bit float limit.

### 2. Black hole

![Black hole shader with a lensed accretion disk on Android, iOS and Desktop](docs/media/blackhole.gif)

Light bent around a Schwarzschild black hole, 240 steps per pixel, with a banded accretion disk and photon ring in the style of Interstellar's Gargantua. Drag to orbit, pinch to zoom, or turn on Cinematic.

📝 Article: [A Black Hole in a Shader](https://medium.com/@sjasmeet438/a-black-hole-in-a-shader-8fd9cb79c91e) covers ray marching curved light, lensed disk images, the movie look and running it on a phone.

### 3. Open ocean

![Procedural ocean with a lighthouse at sunset, at night, in a storm and in daylight](docs/media/ocean.gif)

A ray-marched sea with Fresnel reflections and sun glitter, a lighthouse that switches on at night, and a storm with rain and lightning. Drag up and down to move the sun, sideways to look around.

📝 Article: [An Ocean Made of Math](https://medium.com/@sjasmeet438/an-ocean-made-of-math-e4c04ed1aa40) covers height-field ray marching, wave shaping, water shading and AGSL's "program is too large" error.

### 4. Snow globe

[![Two snow globes filled with a blizzard, each with a countdown engraved on its base](docs/media/snowglobe.gif)](https://jasi381.github.io/ShaderLab/)

Two water-filled globes, and both are sealed: there is a blizzard behind the glass and a live countdown engraved on the base. The first opens on 25 December 2026, the second on 1 January 2027, each at midnight where you are. Shake your phone (or tap) for a glimpse.

🌐 [Open it in your browser](https://jasi381.github.io/ShaderLab/)

📝 Articles, out on 24 December 2026 (they show what is inside):
- [A Snow Globe in a Shader](https://medium.com/p/1889b69156a3) covers signed distance functions, refraction, snow without flakes and what a pixel costs.
- [What Got Out of the Snow Globe](https://medium.com/p/35159499a769) covers fireworks without memory, one camera for two renderers, Verlet ropes and settling snow.

## How it works

- [`AppShader`](shared/src/commonMain/kotlin/com/jasmeet/shaderlab/shader/AppShader.kt) is an `expect` class with two `actual`s: [Android](shared/src/androidMain/kotlin/com/jasmeet/shaderlab/shader/AppShader.kt) wraps `RuntimeShader`, and [iOS/Desktop/Web](shared/src/skiaMain/kotlin/com/jasmeet/shaderlab/shader/AppShader.kt) wraps Skia's `RuntimeEffect`.
- [`ShaderCanvas`](shared/src/commonMain/kotlin/com/jasmeet/shaderlab/shader/ShaderCanvas.kt) feeds the shader its resolution and time, caches it in an offscreen layer, and can render at a lower resolution while things move.
- Shader sources live in [`Shaders.kt`](shared/src/commonMain/kotlin/com/jasmeet/shaderlab/shader/Shaders.kt) and [`SnowGlobeShaders.kt`](shared/src/commonMain/kotlin/com/jasmeet/shaderlab/shader/SnowGlobeShaders.kt).

Android needs API 33+ for `RuntimeShader`; older devices show a solid background.

## Credits

These shaders build on other people's work:

- Cosine palettes and smooth iteration count: Inigo Quilez, [palettes](https://iquilezles.org/articles/palettes/) and [smooth iteration count](https://iquilezles.org/articles/msetsmooth/).
- Light bending with a Newtonian force: Riccardo Antonelli's [Starless](https://rantonels.github.io/starless/).
- Black hole art direction: [Gravitational Lensing by Spinning Black Holes in Astrophysics, and in the Movie Interstellar](https://arxiv.org/abs/1502.03808).
- `exp(sin(x) - 1)` waves with drag: afl_ext's [Very fast procedural ocean](https://www.shadertoy.com/view/MdXyzX).
- Snow globe shapes: Inigo Quilez's [distance functions](https://iquilezles.org/articles/distfunctions/).
- Fresnel: [Schlick's approximation](https://en.wikipedia.org/wiki/Schlick%27s_approximation).
- Tone mapping: Krzysztof Narkowicz's [ACES filmic curve fit](https://knarkowicz.wordpress.com/2016/01/06/aces-filmic-tone-mapping-curve/).
- Fonts, all under the SIL Open Font License: Great Vibes, Bricolage Grotesque, Italiana and Instrument Serif ([licenses](third_party)).

## Project structure

* [/iosApp](./iosApp/iosApp) contains the iOS application entry point.
* [/webApp](./webApp/src/wasmJsMain) contains the web (Kotlin/Wasm) entry point.
* [/shared](./shared/src) holds the code shared across all targets:
  - [commonMain](./shared/src/commonMain/kotlin) for code common to all targets (screens, shaders, navigation).
  - [skiaMain](./shared/src/skiaMain/kotlin) for code shared by iOS, Desktop and Web (Skia shader wrapper).
  - Other folders hold platform-specific code, for example [androidMain](./shared/src/androidMain/kotlin), [iosMain](./shared/src/iosMain/kotlin) and [jvmMain](./shared/src/jvmMain/kotlin).

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :androidApp:assembleDebug`
- Desktop app:
  - Hot reload: `./gradlew :desktopApp:hotRun --auto`
  - Standard run: `./gradlew :desktopApp:run`
- Web app: `./gradlew :webApp:wasmJsBrowserDevelopmentRun`
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it from there.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- Android tests: `./gradlew :shared:testAndroidHostTest`
- Desktop tests: `./gradlew :shared:jvmTest`
- iOS tests: `./gradlew :shared:iosSimulatorArm64Test`

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html).
