"""Guard the whole-app migration, not just one redesigned screen."""
from pathlib import Path
import re
import json
import hashlib
import subprocess
import unittest

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "app/src/main/java/com/example/arioonefactor"
PRIMITIVES = r"\b(?:Card|ElevatedCard|Surface|Button|OutlinedButton|TextButton|IconButton|OutlinedTextField|TopAppBar|CenterAlignedTopAppBar|AlertDialog|FilterChip|FloatingActionButton|ExtendedFloatingActionButton)\s*\("
UTILITIES = ["DailySalesCollapsibleCard.kt", "GuideDialog.kt", "columnChart.kt", "dayLineChart.kt", "monthLineChart.kt", "selectCalendar.kt", "utils.kt"]

def code(path):
    text = path.read_text()
    return re.sub(r"/\*.*?\*/|//[^\n]*", "", text, flags=re.S)

class DesignSystemTests(unittest.TestCase):
    def test_every_screen_uses_shared_visuals(self):
        screens = list((SRC / "ui/screans").glob("*.kt"))
        self.assertEqual(22, len(screens))
        for path in screens:
            with self.subTest(screen=path.name):
                text = code(path)
                self.assertTrue("Sowda" in text or "sowdaRelief" in text, path.name)
                self.assertIsNone(re.search(PRIMITIVES, text), path.name)
                self.assertNotRegex(text, r"return@(?:Button|IconButton|Card|Surface)\b")
                self.assertNotRegex(text, r"\.(?:surfaceVariant|onSurfaceVariant|primaryVariant|outlineVariant)\b")

    def test_dialogs_charts_and_bottom_navigation_also_migrated(self):
        for name in UTILITIES:
            with self.subTest(utility=name):
                self.assertIsNone(re.search(PRIMITIVES, code(SRC / "utils" / name)))

    def test_thermal_and_accounting_boundary_unchanged(self):
        # Baseline is the APK delivered immediately before the whole-app redesign.
        protected = ["utils/ThermalReceipt.kt", "utils/ThermalLedger.kt", "utils/utils1.kt",
                     "utils/signPadUtil.kt", "accounting/AccountingRules.kt", "utils/backupLocal.kt"]
        for folder in ["repository", "data/local/db", "viewModel"]:
            protected += [str(p.relative_to(SRC)) for p in (SRC / folder).rglob("*.kt")]
        for name in protected:
            path = SRC / name
            before = subprocess.check_output(["git", "show", f"4a07f8b:{path.relative_to(ROOT)}"], cwd=ROOT)
            # Only additive workflow tables / migration registration may cross this boundary.
            if name == "utils/backupLocal.kt":
                before = before.replace(b"sqlite.version in 1..3", b"sqlite.version in 1..5").replace(
                    b".addMigrations(MIGRATION_1_2, MIGRATION_2_3)",
                    b".addMigrations(MIGRATION_1_2, MIGRATION_2_3, com.example.arioonefactor.business.MIGRATION_3_4, com.example.arioonefactor.business.MIGRATION_4_5)")
            if name == "data/local/db/DataBase.kt":
                before = before.replace(b"        Amount::class", b"        com.example.arioonefactor.business.BusinessPurchase::class,\n        com.example.arioonefactor.business.ShoppingReminder::class,\n        Amount::class").replace(
                    b"version = 3", b"version = 5").replace(b"    abstract fun cashEntryDao()", b"    abstract fun businessWorkDao(): com.example.arioonefactor.business.BusinessWorkDao\n\n    abstract fun cashEntryDao()")
            self.assertEqual(before, path.read_bytes(), name)

    def test_all_uploaded_stitch_states_are_mapped(self):
        index = json.loads((ROOT / "docs/stitch/source-index.json").read_text())
        self.assertEqual(36, len(index["screens"]))
        self.assertEqual(index["sha256"], hashlib.sha256((ROOT / index["archive"]).read_bytes()).hexdigest())
        mapping = (ROOT / "docs/stitch/IMPLEMENTATION-fa.md").read_text()
        for screen in index["screens"]:
            self.assertIn(screen["source"], mapping)

    def test_stitch_depth_and_native_navigation(self):
        text = (SRC / "ui/components/SowdaDesignSystem.kt").read_text()
        self.assertIn(".dropShadow(", text)
        self.assertNotIn("createInnerShadowPainter", text)
        self.assertNotIn("innerShadow(", text)
        self.assertIn("0xFF64748B", text)
        theme = (SRC / "ui/theme/Theme.kt").read_text()
        self.assertIn("0xFFE6ECF5", theme)
        nav = (SRC / "navigation/navGraph.kt").read_text()
        self.assertIn("BusinessPurchases(", nav)
        self.assertIn("PurchaseReminders(", nav)
        self.assertNotIn("WebView", nav)

    def test_theme_keeps_original_color_definitions(self):
        path = SRC / "ui/theme/Color.kt"
        before = subprocess.check_output(["git", "show", f"4a07f8b:{path.relative_to(ROOT)}"], cwd=ROOT)
        self.assertEqual(before, path.read_bytes())

if __name__ == "__main__":
    unittest.main(verbosity=2)
