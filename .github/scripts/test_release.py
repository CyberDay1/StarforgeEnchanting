import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

import release


class ReleaseTests(unittest.TestCase):
    def test_preview_needs_no_tag_or_credentials(self):
        with patch.dict(os.environ, {}, clear=True), tempfile.TemporaryDirectory() as tmp:
            output = Path(tmp) / "outputs"
            os.environ["GITHUB_OUTPUT"] = str(output)
            release.plan()
            values = dict(line.split("=", 1) for line in output.read_text().splitlines())
            self.assertEqual(values["github"], "false")
            self.assertEqual(values["recovery"], "false")
            self.assertEqual(values["matrix"], "")

    def test_requires_exact_primary_tag(self):
        for tag in ("", "1.2.3", "v1.2.4", "v1.2.3-1.21.1", "v1.2.3+26.4"):
            with self.subTest(tag=tag), self.assertRaises(ValueError):
                release.release_tag("1.2.3", tag, False)

    @patch("release.git", side_effect=["tagged", "different"])
    def test_rejects_moved_tag(self, _git):
        with self.assertRaises(ValueError):
            release.release_tag("1.2.3", "v1.2.3", False)

    @patch("release.git", return_value="commit")
    def test_lightweight_tag_needs_explicit_notes(self, _git):
        with self.assertRaises(ValueError):
            release.changelog("v1.2.3", "")
        markdown = "## Title\n\nKeep `code`, $PATH and $(echo text) intact."
        self.assertEqual(release.changelog("v1.2.3", markdown), markdown)

    @patch("release.git", side_effect=["tag", "Changes\n\n- Item\n-----BEGIN PGP SIGNATURE-----\nsignature"])
    def test_strips_signature(self, _git):
        self.assertEqual(release.changelog("v1.2.3", ""), "Changes\n\n- Item")

    def test_release_writes_github_and_modrinth_outputs(self):
        with tempfile.TemporaryDirectory() as tmp:
            output = Path(tmp) / "outputs"
            version = release.properties(Path("gradle.properties"))["mod_version"]
            env = {
                "GITHUB_OUTPUT": str(output), "OPERATION": "release",
                "GITHUB_REF": f"refs/tags/v{version}", "INPUT_CHANGELOG": "Notes",
                "MODRINTH_PROJECT_ID": "abc",
            }
            with patch.dict(os.environ, env, clear=True), patch("release.OUTPUT", Path(tmp)), patch("release.git", return_value="same"):
                release.plan()
            values = dict(line.split("=", 1) for line in output.read_text().splitlines())
            self.assertEqual(values["github"], "true")
            self.assertEqual(values["tag_object"], "same")
            self.assertEqual((Path(tmp) / "CHANGELOG.md").read_text(), "Notes\n")
            rows = json.loads(values["matrix"])["include"]
            self.assertEqual(len(rows), 5)
            self.assertEqual({r["platform"] for r in rows}, {"modrinth"})
            builds = {r["mc"]: r for r in rows}
            self.assertEqual(builds["1.21.1"]["java"], "21")
            self.assertEqual(builds["26.1.2"]["games"].splitlines(), ["26.1", "26.1.1", "26.1.2"])
            self.assertEqual(builds["26.4.1"]["games"].splitlines(), ["26.4", "26.4.1"])
            self.assertTrue(builds["26.4.1"]["file"].endswith("+26.4.1.jar"))

    def test_manual_curseforge_launch_is_never_duplicated(self):
        builds = list(release.builds())
        rows = release.uploads("release", "automatic", release.PLATFORMS, builds, tag="v1.0.0")
        self.assertEqual([(r["platform"], r["mc"]) for r in rows], [("modrinth", mc) for mc in release.TARGETS])
        self.assertEqual(release.uploads("release", "all", ["curseforge"], builds, tag="v1.0.0"), [])
        for choice in ("all", *release.TARGETS):
            with self.subTest(choice=choice), self.assertRaisesRegex(ValueError, "already submitted"):
                release.uploads("curseforge", choice, release.PLATFORMS, builds, tag="v1.0.0")

    def test_later_versions_publish_all_five_jars_to_both_platforms(self):
        rows = release.uploads("release", "automatic", release.PLATFORMS, list(release.builds()), tag="v1.0.1")
        self.assertEqual(len(rows), 10)
        self.assertEqual(len({(r["platform"], r["file"]) for r in rows}), 10)

    def test_github_only_without_project_ids(self):
        builds = list(release.builds())
        self.assertEqual(release.uploads("release", "all", [], builds, tag="v1.0.1"), [])
        self.assertEqual(release.uploads("github", "all", release.PLATFORMS, builds, tag="v1.0.1"), [])

    def test_invalid_jar_stops_staging_before_copy(self):
        with tempfile.TemporaryDirectory() as tmp, patch("release.OUTPUT", Path(tmp)):
            with patch("release.verify_jar", side_effect=[None, ValueError("Wrong version")]):
                with self.assertRaisesRegex(ValueError, "Wrong version"):
                    release.stage()
            self.assertFalse(list(Path(tmp).iterdir()))

    def test_recovery_preserves_github_notes(self):
        env = {
            "OPERATION": "modrinth", "MODRINTH_PROJECT_ID": "abc",
            "MINECRAFT": "1.21.1", "INPUT_CHANGELOG": "Replace notes",
        }
        with patch.dict(os.environ, env, clear=True), patch("release.release_tag", return_value="v1.2.3"):
            with self.assertRaisesRegex(ValueError, "existing GitHub release notes"):
                release.plan()

    def test_recovery_selects_one_jar_including_legacy(self):
        for platform in release.PLATFORMS:
            for mc in release.TARGETS:
                row, = release.uploads(platform, mc, release.PLATFORMS, list(release.builds()), tag="v1.0.1")
                self.assertEqual((row["platform"], row["mc"]), (platform, mc))

    def test_invalid_destination_or_version_fails(self):
        cases = (("modrinth", "26.3"), ("curseforge", "unknown"), ("curseforge", "automatic"), ("release", "26.2"))
        for operation, mc in cases:
            with self.subTest(operation=operation, mc=mc), self.assertRaises(ValueError):
                release.uploads(operation, mc, ["curseforge"], list(release.builds()), tag="v1.0.1")
