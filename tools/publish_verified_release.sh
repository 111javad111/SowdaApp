#!/usr/bin/env bash
set -euo pipefail
# Invoked only after either the current tests pass or the source-matched previous run is verified.
mkdir -p app/release app/schemas/com.example.arioonefactor.data.local.db.DataBase docs/design-1.5
cp release-delivery/app-release.apk app/release/app-release.apk
sha256sum app/release/app-release.apk > app/release/app-release.apk.sha256
cp release-delivery/release-verification.txt release-delivery/release-manifest.txt app/release/
SCHEMA=$(find release-build-info -name '5.json' -print -quit)
test -n "$SCHEMA"
cp "$SCHEMA" app/schemas/com.example.arioonefactor.data.local.db.DataBase/5.json
cp delivery/app-debug.apk app/debug/app-debug.apk
sha256sum app/debug/app-debug.apk > app/debug/app-debug.apk.sha256
for image in BLUE-adminDashboard DARK-adminDashboard GRAY-adminDashboard BLUE-productList BLUE-setting DARK-customerList BLUE-addProduct BLUE-createInvoice BLUE-businessPurchases BLUE-purchaseReminders; do
  cp "visual-validation/design-review/$image.png" "docs/design-1.5/$image.png"
done
if test -d alarm-validation; then
  cp alarm-validation/alarm-proof.png alarm-validation/release-smoke.png docs/design-1.5/
  cp alarm-validation/setup.txt docs/design-1.5/closed-app-test.txt
  cp alarm-validation/release-start.txt docs/design-1.5/release-smoke.txt
fi
python3 - <<'PYMETA'
from pathlib import Path
import json, re
root = Path('app/release')
manifest = (root / 'release-manifest.txt').read_text()
package, code, version = re.search(r"package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", manifest).groups()
metadata = {"version": 3, "artifactType": {"type": "APK", "kind": "Directory"}, "applicationId": package,
    "variantName": "release", "elements": [{"type": "SINGLE", "filters": [], "attributes": [], "versionCode": int(code), "versionName": version, "outputFile": "app-release.apk"}],
    "elementType": "File", "baselineProfiles": [], "minSdkVersionForDexing": int(re.search(r"sdkVersion:'(\d+)'", manifest).group(1))}
(root / 'output-metadata.json').write_text(json.dumps(metadata, indent=2) + '\n')
PYMETA
git config user.name 'github-actions[bot]'
git config user.email '41898282+github-actions[bot]@users.noreply.github.com'
git add -f app/release/app-release.apk app/debug/app-debug.apk
git add app/release/*.txt app/release/*.sha256 app/debug/app-debug.apk.sha256 app/release/output-metadata.json app/schemas docs/design-1.5
git commit -m 'Deliver verified signed Sowda 1.5 Release, schema and Android evidence [skip ci]'
git push origin HEAD:arena/28c86c8e-sowdaapp
