import unittest
from narrator import catalog, key, preserve_marks, PREVIEW


class NarratorTest(unittest.TestCase):
    def test_existing_vowels_are_not_changed(self):
        self.assertEqual(preserve_marks("عَلِمَ", "عُلِّمَ"), "عَلِمَ")
        self.assertEqual(preserve_marks("عِلْم", "عِلْمٌ"), "عِلْمٌ")
        self.assertEqual(preserve_marks("عَلِمَ", "عَمِلَ"), "عَلِمَ")

    def test_stable_text_key_matches_android(self):
        self.assertEqual(key(PREVIEW), "e48054134b0472edb3dc922d936a7dd929c912c9792eaa0528640aeaa6220fc8")
        self.assertNotEqual(key("عَلِمَ"), key("عُلِمَ"))

    def test_quran_passages_are_excluded(self):
        rows = catalog()
        self.assertGreater(len(rows), 300)
        self.assertTrue(next(row for row in rows.values() if 1 in row["ids"])["excluded"])
        self.assertFalse(next(row for row in rows.values() if 2 in row["ids"])["excluded"])


if __name__ == "__main__":
    unittest.main()
