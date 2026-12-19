# اسکای‌پورت ۲.۱ — مدیریت و قدم‌زدن در فرودگاه سه‌بعدی

An original offline airport management game built with Godot **4.5.1**, independent of the Sowda accounting application. No Sowda application code, database or signing identity is changed.

## New in 2.1: first person and mathematical work reduction

**قدم‌زدن** opens a fullscreen eye-height perspective camera in the same live airport. Use left virtual stick + right touch-drag simultaneously on Android, or WASD/arrows + mouse-drag on desktop. **محل بعدی** moves between terminal, passport, baggage, apron, transport and the unlocked metro platform. Android Back restores management without quitting.

Analytic circle/AABB collision uses an 8 m uniform grid, bounded substeps and axis sliding, with piecewise floor/ramp heights. No per-object rigid bodies or per-frame mesh raycasts are added. Pedestrians use squared-distance LOD (full / simplified / omitted) with transform updates capped at 20 Hz first-person / 12 Hz overview, while their logical passenger simulation stays exact. Static geometry uses material batches for overview and spatial batches for perspective frustum culling. Decorative ground motion updates at 10 Hz. These are work-reduction strategies, not a measured FPS promise; static batching trades additional small immutable buffers for culling granularity.

See [Persian controls, formulas, limitations and tests](docs/FIRST_PERSON_AND_MATH.md). You can inspect the open terminal and grounds, not enter airliner cabins or solid hangar/tower models. This is not a jumping/falling simulator or dynamic vehicle-collision system.

## Features introduced in 2.0

- Persian interface throughout, inherited **RTL** layout, Persian digit formatting, **Vazirmatn Regular/Bold** with proper Persian text shaping. Technical aircraft models/flight IDs and verbatim open-source license text retain their original spelling.
- **Actual 3D geometry** in a `SubViewport`: orthographic camera, open-roof/cutaway terminal, coastal terrain, hangar, control tower, aprons, jet bridges, passport desks, baggage carousels, access roads and elevated metro.
- Camera presets for airport, arrivals, transport and runways; drag to pan, wheel/magnify gesture to zoom.
- Automatic arrivals, runway allocation, shared-capacity ground services and departures by default. Toggle automatic operations off for manual control.
- Passenger lifecycle: deplane → passport queue → bounded processing desks → wait for luggage unloading → claim luggage → curb → taxi / minibus / metro. A passenger cannot claim a bag before baggage service completes. All passenger totals are conserved and restored from saves.
- Baggage tractor and trailers drive out to the aircraft; baggage belts, road vehicles and metro animate. Metro is built/unlocked through the development menu, not merely a decorative always-on route.
- Five progression chapters, daily missions, day progression, widebodies from day three.
- Aircraft-wide **engine** (faster runway movements) and **cabin** (higher revenue) upgrades. Building upgrades for terminal revenue, passport queue capacity, baggage speed and metro access. Six stands, service fleet and runway equipment upgrades.
- Purchasable **second independent runway** from day two or after six successful flights. Each aircraft reserves one specific runway, and conflicting movements on that runway are rejected. Stand occupancy remains exclusive.
- Version-one airport saves migrate with defaults for new state. New upgrades, per-runway reservations, passenger stages and transport totals persist. Menus/backgrounding pause simulation; no offline time penalties.

## Scope / honesty

This is a stylized low-poly management game, **not a photorealistic airport or individual pedestrian physics simulation**. Each rendered pedestrian represents a group; exact passenger counts live in the simulation. Upgrades affect all aircraft of the airport, not a separately owned airline fleet. The arrivals terminal uses a deliberately open roof so the process is visible. Vehicle motion is visual route animation, not a traffic pathfinding system. The cinematic title image is AI-generated artwork and differs from actual rendered gameplay. There is no copied commercial game's code, art or map.

Static scenery and people are batched with MultiMesh; no real-time shadows are required. Performance on physical ARM phones must still be measured; a software-rendered x86 emulator does not establish real-device frame rate.

## Build and test

Import `project.godot` with Godot **4.5.1 stable** (standard build, not .NET).

```sh
godot --headless --path airport-game --editor --import --quit
godot --headless --path airport-game --script tests/test_simulation.gd
godot --headless --path airport-game --script tests/test_ui.gd
godot --headless --path airport-game --script tests/test_walk_math.gd
```

`.github/workflows/airport-game.yml` installs official Godot/templates, imports/parses all scripts, runs simulation and UI tests, captures actual 3D gameplay with Xvfb/Mesa, exports signed non-debug Android Release, verifies signature and no INTERNET permission, and tests a payload-matched x86_64 Release on Android 15. Android playtesting uses real touches: start, dismiss tutorial with Android Back, purchase metro through the Persian menus, inspect camera presets, verify automatic flight and passenger lifecycle through all three transport routes, then kill/relaunch to verify persistence.

The shipped APK is **arm64**, Android **7+**, OpenGL ES **3.0+**. The x86_64 test Release contains byte-identical game resources and arm64 engine, with an extra emulator engine. Physical-device testing is not implied by emulator tests. Final verified APK, test reports and screenshots are recorded only after CI gates pass; check their recorded version, not an earlier report.

Package ID stays `com.sowda.skyport` and version code increases to 3 so the new release can update versions 1/2 without replacing Sowda. The independent signing key is held outside Git in the existing CI cache. **Before public distribution, migrate it to secure secrets with an offline backup**; Actions cache is not permanent key custody. Never commit private keys.

## Credits

- [Godot 4.5.1](https://github.com/godotengine/godot), MIT — `assets/ENGINE-LICENSE.txt`.
- [Vazirmatn](https://github.com/rastikerdar/vazirmatn) by Saber Rastikerdar, SIL OFL 1.1 — `assets/VAZIRMATN-LICENSE.txt`.
- All airport/aircraft/passenger/vehicle geometry and gameplay code are original procedural work in this project.
- Original AI-generated title artwork. No affiliation with Arrivals, an airline or an airport operator.
