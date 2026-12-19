# SKYPORT — Airport Operations

An original offline airport management game for Android, built with **Godot 4.5.1**. This folder is a standalone project, not a replacement for the Sowda accounting app. It shares no application ID, database, source files or build system with Sowda.

## Play

1. Select an inbound aircraft in the flight strip board.
2. Choose an available stand and **Clear to land**. The runway/taxi reservation prevents conflicting movements.
3. At the stand, dispatch **fuel, baggage and catering** crews. Fleet capacity is shared between aircraft.
4. Once ready, **Clear departure**. Collect revenue after takeoff.
5. Claim contracts and buy new stands, more crews, terminal improvements and airfield efficiency upgrades.
6. Finish the shift and open the next day. Widebody aircraft arrive from day 3.

Long holding times cause diversions; slow turnarounds reduce revenue and reputation. Menus and backgrounding pause the simulation. Progress autosaves and can continue after process death. A new airport requires explicit confirmation.

## Features and scope

- Original procedural coastal airfield with animated aircraft, jet bridges, lights and service vehicles.
- Day/night airfield lighting, 1×/2×/3× simulation speed, optional UI audio and reduced-motion mode.
- Six expandable stands, shared service crews, runway interlocks and per-flight timeliness.
- Shift goals, one-time contract rewards, financial ledger and persistent upgrades.
- Landscape touch UI. No advertisements, payments, network permission or account requirements.
- First playable release: not a claim of feature parity or superior graphics to an unidentified commercial reference. The cinematic title artwork is separate from the actual procedural gameplay graphics. There is no 3D free-flight simulation, live air traffic or automatic route planning.

## Open locally

Import `project.godot` in Godot **4.5.1 stable** (standard build, not .NET). Run the main scene.

```sh
godot --headless --path airport-game --editor --import --quit
godot --headless --path airport-game --script tests/test_simulation.gd
godot --headless --path airport-game --script tests/test_ui.gd
```

## Android Release

`.github/workflows/airport-game.yml` installs the official engine and Android export templates, runs the simulation and real UI tests, captures rendered gameplay, exports using `--export-release`, verifies the APK signature and absence of `debuggable`/INTERNET, and tests the payload-matched x86_64 Release on an Android 15 emulator before delivery. The delivered APK contains arm64 only to reduce download size; every game resource and its arm64 engine binary are verified byte-identical to those in the emulator Release. Physical arm64 device performance is not established by an x86_64 emulator test.

The phone build requires a 64-bit ARM Android device with OpenGL ES 3.0. The game has an independent package ID: `com.sowda.skyport`. It can be installed beside Sowda. A standalone RSA release key is cached **outside Git**. Before public distribution, maintain the signing key in secure CI secrets with an offline backup; Actions cache alone is not permanent signing-key storage. Never place private keys in this repository.

## Credits / licensing

- Engine: [Godot](https://github.com/godotengine/godot), MIT. License included in `assets/ENGINE-LICENSE.txt` and the in-game settings.
- Engine binaries/templates: [official godot-builds 4.5.1](https://github.com/godotengine/godot-builds/releases/tag/4.5.1-stable).
- Fonts: Barlow and Barlow Condensed, SIL Open Font License; included in `assets/FONT-LICENSE.txt`.
- Airfield, planes and vehicles: original procedural vector graphics.
- Title illustration: original AI-generated artwork.

Not affiliated with Arrivals, any airline, airport operator or other airport game. No commercial game's code, map, trademarks or art were copied.
