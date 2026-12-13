import unittest
from unittest.mock import patch

from game_test_scope import JAVA, PREFIXES, scope, select


class ScopeTests(unittest.TestCase):
    def test_single_area(self):
        for group, prefixes in PREFIXES.items():
            paths = [JAVA + prefixes[0] + ".java", JAVA + "client/" + prefixes[0] + "Renderer.java"]
            self.assertEqual(group, scope(paths + ["HANDOFF.md", "docs/visuals/capture.png"]))

    def test_expand_when_in_doubt(self):
        field = JAVA + "Rootsnout.java"
        for other in ["build.gradle", JAVA + "ExampleMod.java", JAVA + "SpecimenVolume.java",
                      JAVA + "WindwellBlock.java", "src/main/resources/data/examplemod/recipe/item.json",
                      "tools/Rootsnout.java"]:
            self.assertEqual("all", scope([field, other]))
        self.assertEqual("all", scope([JAVA + f"Rootsnout{i}.java" for i in range(9)]))
        self.assertEqual("all", scope([]))

    @patch("game_test_scope.subprocess.check_output")
    def test_full_runs_and_branch_comparison(self, diff):
        diff.return_value = (JAVA + "Rootsnout.java\0").encode()
        for event, ref in [("push", "refs/heads/main"), ("push", "refs/tags/v1"),
                           ("workflow_dispatch", "refs/heads/topic")]:
            self.assertEqual("all", select(event, ref))
        diff.assert_not_called()
        self.assertEqual("field", select("pull_request", "refs/pull/123/merge"))
        self.assertEqual("field", select("push", "refs/heads/topic"))


if __name__ == "__main__":
    unittest.main()
