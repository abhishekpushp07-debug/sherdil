import csv
import importlib.util
from pathlib import Path
import tempfile
import unittest

spec = importlib.util.spec_from_file_location("native_pocket_queue", Path(__file__).with_name("queue.py"))
native_queue = importlib.util.module_from_spec(spec)
spec.loader.exec_module(native_queue)
load_plan = native_queue.load_plan
check_review = native_queue.check_review
load_reviewed = native_queue.load_reviewed
ready_by_owner = native_queue.ready_by_owner


HEADER = ("id", "owner", "phase", "requires", "mode", "evidence", "title", "action", "check")


def plan_rows():
    for phase in range(1, 151):
        for pocket in range(1, 31):
            dependency = f"N{phase:03}.{pocket - 1:02}" if pocket > 1 else ""
            if phase > 50 and pocket == 1:
                dependency = f"N{phase - 1:03}.30"
            yield [
                f"N{phase:03}.{pocket:02}", "Codex" if phase % 2 else "Claude",
                f"Phase {phase}", dependency, "STD", "TEST",
                "Exercise fixture", "Run the fixture", "Compare the actual result",
            ]


class QueueTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        self.plan = self.root / "pockets.csv"
        self.ledger = self.root / "ledger"

    def write_plan(self, rows=None, header=HEADER):
        with self.plan.open("w", newline="", encoding="utf-8") as stream:
            writer = csv.writer(stream)
            writer.writerow(header)
            writer.writerows(plan_rows() if rows is None else rows)

    def review(self, owner="Codex", pocket="N001.01", **overrides):
        fields = {
            "Build": "git 62b41ed",
            "Check": "JVM replay check, 8 passed",
            "Result": "PASS",
            "Reviewer": "Review fixture",
            "Review": "review record 14",
        }
        fields.update(overrides)
        target = self.ledger / owner / f"{pocket}.md"
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text("".join(f"{key}: {value}\n" for key, value in fields.items()), encoding="utf-8")
        return target

    def test_parallel_starts_and_balanced_owners(self):
        self.write_plan()
        pockets = load_plan(self.plan)
        self.assertEqual(sum(p.owner == "Codex" for p in pockets.values()), 2250)
        self.assertEqual(sum(p.owner == "Claude" for p in pockets.values()), 2250)
        self.assertEqual(ready_by_owner(pockets, set()), {"Codex": "N001.01", "Claude": "N002.01"})
        self.review()
        self.assertEqual(load_reviewed(self.ledger, pockets), {"N001.01"})
        self.assertEqual(ready_by_owner(pockets, {"N001.01"}), {"Codex": "N001.02", "Claude": "N002.01"})

    def test_blocked_phase_does_not_hide_ready_work(self):
        rows = list(plan_rows())
        rows[0][3] = "N002.30 N004.30"
        self.write_plan(rows)
        pockets = load_plan(self.plan)
        self.assertEqual(ready_by_owner(pockets, set()), {"Codex": "N003.01", "Claude": "N002.01"})
        self.assertEqual(ready_by_owner(pockets, {"N002.30"})["Codex"], "N003.01")
        self.assertEqual(ready_by_owner(pockets, {"N002.30", "N004.30"})["Codex"], "N001.01")

    def test_rejects_invalid_plan(self):
        cases = [
            ((0, 1, "Claude"), "owner"),
            ((1, 0, "N001.01"), "Duplicate"),
            ((1, 3, "N001.03"), "previous"),
            ((0, 3, "N002.01"), "gate"),
            ((0, 3, "N002.30 N002.30"), "duplicate dependency"),
            ((0, 3, "N001.30"), "cycle"),
            ((0, 4, "YOU"), "mode"),
            ((0, 5, "APPROVED"), "evidence"),
        ]
        for (row, col, value), match in cases:
            with self.subTest(match=match):
                rows = list(plan_rows())
                rows[row][col] = value
                self.write_plan(rows)
                with self.assertRaisesRegex(ValueError, match):
                    load_plan(self.plan)
        self.write_plan(list(plan_rows())[:-1])
        with self.assertRaisesRegex(ValueError, "4500"):
            load_plan(self.plan)
        self.write_plan(header=HEADER[:-1])
        with self.assertRaisesRegex(ValueError, "header"):
            load_plan(self.plan)

    def test_file_alone_and_false_review_do_not_count(self):
        self.write_plan()
        pockets = load_plan(self.plan)
        for overrides in [
            {"Build": "TBD"}, {"Check": ""}, {"Result": "FAIL"}, {"Review": "TODO add review"},
            {"Reviewer": "Pending"}, {"Reviewer": ""}, {"Reviewer": "placeholder"},
            {"Review": "git 62b41ed"}, {"Review": "JVM replay check, 8 passed"},
        ]:
            with self.subTest(overrides=overrides):
                self.review(**overrides)
                with self.assertRaises(ValueError):
                    load_reviewed(self.ledger, pockets)
        self.review().write_text("Build: git 62b41ed\n", encoding="utf-8")
        with self.assertRaisesRegex(ValueError, "missing"):
            load_reviewed(self.ledger, pockets)

    def test_later_phases_cannot_bypass_the_owner_gate(self):
        for phase, dependency in [(51, ""), (51, "N049.30"), (150, "N001.30 N049.30")]:
            with self.subTest(phase=phase, dependency=dependency):
                rows = list(plan_rows())
                rows[(phase - 1) * 30][3] = dependency
                self.write_plan(rows)
                with self.assertRaisesRegex(ValueError, rf"N{phase:03}\.01.*N050\.30"):
                    load_plan(self.plan)

    def test_owner_decision_gate(self):
        for values in ({}, {"Decision":"nahi", "OwnerEvidence":"test review"},
                       {"Decision":"haan", "OwnerEvidence":"pending"}):
            with self.assertRaises(ValueError):
                check_review(self.review("Codex", "N050.23", **values))
        check_review(self.review("Codex", "N050.23", Decision="haan", OwnerEvidence="synthetic test only"))

    def test_rejects_out_of_order_and_cross_owner_records(self):
        self.write_plan()
        pockets = load_plan(self.plan)
        record = self.review(pocket="N001.02")
        with self.assertRaisesRegex(ValueError, "out of order"):
            load_reviewed(self.ledger, pockets)
        record.unlink()
        bad_owner = self.review(owner="Claude")
        with self.assertRaisesRegex(ValueError, "owner"):
            load_reviewed(self.ledger, pockets)
        bad_owner.unlink()
        record = self.review()
        with record.open("a", encoding="utf-8") as stream:
            stream.write("Review: another review record\n")
        with self.assertRaisesRegex(ValueError, "duplicate"):
            load_reviewed(self.ledger, pockets)

    def test_rejects_evidence_before_cross_phase_gate(self):
        rows = list(plan_rows())
        rows[0][3] = "N002.30"
        self.write_plan(rows)
        pockets = load_plan(self.plan)
        self.review()
        with self.assertRaisesRegex(ValueError, "out of order.*N002.30"):
            load_reviewed(self.ledger, pockets)


if __name__ == "__main__":
    unittest.main()
