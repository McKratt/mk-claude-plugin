"""Tests of the shared-block check of check_plugin.py: python3 -m unittest discover -s tests"""

import tempfile
import unittest
from pathlib import Path

from check_plugin import shared_block_problems

BLOCK = "<!-- shared: ports -->\n{}\n<!-- /shared -->\n"


class SharedBlocksTest(unittest.TestCase):
    def problems(self, *texts):
        with tempfile.TemporaryDirectory() as directory:
            paths = [Path(directory, f"{i}.md") for i in range(len(texts))]
            for path, text in zip(paths, texts):
                path.write_text(text, encoding="utf-8")
            return [message for _, message in shared_block_problems(paths)]

    def test_should_accept_copies_when_only_the_list_number_differs(self):
        self.assertEqual([], self.problems(BLOCK.format("13. A rule."), BLOCK.format("15. A rule.")))

    def test_should_report_copies_when_a_word_differs(self):
        self.assertIn("differs between", self.problems(BLOCK.format("A rule."), BLOCK.format("One rule."))[0])

    def test_should_report_a_block_when_one_file_only_has_it(self):
        self.assertIn("this file only", self.problems(BLOCK.format("A rule."), "A rule.")[0])

    def test_should_report_a_block_when_it_is_left_open(self):
        self.assertIn("left open", self.problems("<!-- shared: ports -->\nA rule.\n")[0])


if __name__ == "__main__":
    unittest.main()
