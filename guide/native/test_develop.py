import csv
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from develop import candidates, read_progress, queue


class DevelopmentTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        path = Path(__file__).with_name("pockets.csv")
        cls.plan = queue.load_plan(path)
        with path.open() as f:
            cls.rows = {r["id"]: r for r in csv.DictReader(f)}

    def test_phone_deferral_leaves_rebuild_layout_and_terrain_open(self):
        reviewed = {f"N001.{n:02}" for n in range(1, 28)}
        original = reviewed.copy()
        choices = list(candidates(self.rows, reviewed, {}))
        for key in ("N001.29", "N013.01", "N014.01", "N015.01"):
            self.assertIn(key, choices)
        self.assertTrue(set(choices).isdisjoint({"N001.28", "N001.30", "N002.01"}))
        self.assertEqual(original, reviewed)
        self.assertEqual("N001.28", queue.ready_by_owner(self.plan, reviewed)["Codex"])

    def test_partial_work_does_not_block_next_step_or_get_review_credit(self):
        first = {"N013.01": "partial"}
        choices = list(candidates(self.rows, set(), first))
        self.assertIn("N013.02", choices)
        self.assertNotIn("N013.01", choices)
        self.assertNotIn("N013.30", choices)

    def test_progress_rejects_duplicates_wrong_owners_and_fake_passes(self):
        item = "N013.01,checked,18d2b941,GeometryTest,phone"
        for bad in (item + "\n" + item, item.replace("N013", "N002"), item.replace("checked", "PASS"),
                    item.replace("GeometryTest", ""), item.replace("N013.01", "N001.28")):
            with TemporaryDirectory() as tmp, self.subTest(bad=bad):
                p = Path(tmp) / "status.csv"
                p.write_text("id,state,build,check,remaining\n" + bad + "\n")
                with self.assertRaises(ValueError):
                    read_progress(p, self.rows)


if __name__ == "__main__":
    unittest.main()
