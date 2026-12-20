# Verified graphics/queue Release 2.2.0

- Tested game source: `cae0f08c1d6724656310ef67496304de1e0d42f2`.
- Successful build, Android and delivery workflow: https://github.com/111javad111/SowdaApp/actions/runs/50588985915
- Delivery/evidence commit: `5fa28c3`.
- APK: `delivery/skyport-2.2.0-release.apk`, **28,954,249 bytes**, `com.sowda.skyport`, versionCode **4**.
- SHA-256: `cdd248a1b62f53e75db7ce51a702dd05b5b29e71c22ed23d57160fe81955225e`.
- Signed non-debug Release; no INTERNET permission. CI compared its signer with the archived 1.0 Release and found the same certificate. Existing-app data is retained when updating, rather than uninstalling.

## Gates passed

- Simulation: **82 assertions, 0 failures**.
- Transport: **39 assertions, 0 failures** — all four capacities, FIFO despite shuffled arrays, split groups, conservation, no duplicate exits, metro lock, frame partitioning, live manifest persistence, legacy migration and atomic corrupt-save rejection.
- Walking math: **18 assertions, 0 failures**.
- Real UI integration: **0 failures**, including smooth geometry, quality settings, queue expansion/spacing, visible boarding followed by removal inside vehicles, movement, look and Back.
- Android **15**, x86_64 payload-matched signed Release, software ANGLE/SwiftShader, **960×540 display**, high quality (4× MSAA + shadows): real touch menu purchases, automatic flights/services/revenue, taxi/minibus/bus/metro arrivals, first-person movement/look/checkpoint/Back, HOME then confirmed process force-stop and explicit relaunch, `SAVE_LOADED=true`. No script/shader-link/fatal errors.
- **52** game resources and arm64 engine files byte-identical between phone and emulator APKs. Phone output contains arm64 only. Local post-download ZIP integrity and SHA-256 checks passed.

## Actual images, not concept art

`../screenshots/skyport-queue-portraits.png`, `skyport-queue-eye-level.png`, `skyport-city-queues.png`, `skyport-gameplay.png` and `android-*.png` are engine captures. Desktop captures are 1440×810; the final Android captures use the 960×540 emulator display. The cinematic title cover is separate AI-generated promotional artwork.

Visual review caught and corrected overexposure, furniture crossing queues, floor self-shadow acne, bevel normals extending across whole flat faces and facade windows outliving culled building shells. The result is still stylized 3D, not photorealism or a measurable tenfold visual-quality claim.

## Work reduction is not a phone benchmark

- Added architectural detail: **945** separate tagged mesh nodes grouped into **112** shared spatial MultiMesh batches.
- Math fixture: **3,600** obstacles, at most **4** local candidates; **3,600 → 1,338** modeled instance writes with distance tiers.
- Axis-aligned floor materials use two texture samples (albedo + normal) rather than six triplanar projections. Lighting state changes only when day/night changes. Ground receives shadows but does not cast them onto itself.
- Physical ARM phone FPS/battery/thermals are **not measured**. Software-emulator high quality was slow and required frame-spanning touch holds; these tests do not establish smooth performance on physical devices. Light mode disables shadows and reduces MSAA to 2× while preserving curved models/materials.

Earlier unsuccessful CI attempts are visible in GitHub history. An earlier touch test timed out waiting for the transit tab after an early menu tap; shader warmup/tutorial input timing was a suspected contributor, not a proven engine defect. The final test waits for actual gameplay and holds touches across slow software-rendered frames. The earlier restart test used `am kill` without confirming death; the final test guarantees termination with `force-stop` after backgrounding, then explicitly launches and verifies loading. These changes do not imply force-stop recovery without an explicit user launch.

Current `android-engine.txt` is the filtered structured game-event stream from the successful run, not the entire system log. The definitive raw logs/artifacts remain attached to the workflow; delivery reports are in `../../delivery/`.
