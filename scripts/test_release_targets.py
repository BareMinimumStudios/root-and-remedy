"""Offline regression checks for the publishing workflow."""
import os
import unittest
from unittest.mock import patch

from release_targets import for_minecraft, release_tag, resolve


class ReleaseTargetsTest(unittest.TestCase):
    def test_loader_pairs_and_retries(self):
        for mc, java, second in (("1.20.1", 17, "forge"), ("1.21.1", 21, "neoforge"), ("26.4.1", 25, "neoforge")):
            self.assertEqual((java, ("fabric", second)), resolve(mc))
            for loader in ("fabric", second):
                self.assertEqual((java, (loader,)), resolve(mc, loader))
            with self.assertRaises(SystemExit):
                resolve(mc, "forge" if second == "neoforge" else "neoforge")
        with self.assertRaises(SystemExit):
            resolve("26.3")

    @patch.dict(os.environ, GITHUB_REF_TYPE="tag")
    def test_tags_must_match_the_build(self):
        for mc in ("1.20.1", "1.21.1", "26.4.1"):
            tag = f"v1.1.4+{mc}"
            os.environ["GITHUB_REF_NAME"] = tag
            self.assertEqual(tag, release_tag("1.1.4", mc))
            with self.assertRaises(SystemExit):
                release_tag("1.1.3", mc)
        os.environ["GITHUB_REF_NAME"] = "v1.1.4"
        self.assertEqual("v1.1.4", release_tag("1.1.4", "1.21.1"))
        for mc in ("1.20.1", "26.4.1"):
            with self.assertRaises(SystemExit):
                release_tag("1.1.4", mc)

    def test_notes_keep_common_sections(self):
        legacy = "### Minecraft 1.20.1\nLegacy fix\n"
        modern = "### Minecraft 1.21.1 and 26.4.1\nModern fix\n"
        notes = "### Added\nCommon\n" + legacy + modern + "### Fixed\nCommon fix"
        self.assertEqual(notes.replace(modern, ""), for_minecraft(notes, "1.20.1"))
        for mc in ("1.21.1", "26.4.1"):
            self.assertEqual(notes.replace(legacy, ""), for_minecraft(notes, mc))


if __name__ == "__main__":
    unittest.main()
