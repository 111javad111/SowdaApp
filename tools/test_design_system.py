"""Guard the whole-app migration, not just one redesigned screen."""
from pathlib import Path
import re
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
        self.assertEqual(20, len(screens))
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
            self.assertEqual(before, path.read_bytes(), name)

    def test_theme_keeps_original_color_definitions(self):
        path = SRC / "ui/theme/Color.kt"
        before = subprocess.check_output(["git", "show", f"4a07f8b:{path.relative_to(ROOT)}"], cwd=ROOT)
        self.assertEqual(before, path.read_bytes())

if __name__ == "__main__":
    unittest.main(verbosity=2)
