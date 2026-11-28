import pathlib, re, unittest
ROOT = pathlib.Path(__file__).resolve().parents[1] / "www" / "live-all-v3.m3u"

def pairs(text):
    out, group, name = [], "", None
    for line in text.splitlines():
        s = line.strip()
        if s.startswith("#EXTINF"):
            name = s.split(",", 1)[-1]
            m = re.search(r'group-title="([^"]*)"', s)
            group = m.group(1) if m else ""
        elif s.startswith("http") and name:
            out.append((group, name))
            name = None
    return out

class LivePlaylistTest(unittest.TestCase):
    def test_cctv_order_and_hd(self):
        rows = pairs(ROOT.read_text(encoding="utf-8"))
        self.assertGreater(len(rows), 20)
        self.assertFalse(any("600p" in n or "Not 24/7" in n or "576" in n for _, n in rows))
        numbered = []
        for group, name in rows:
            m = re.match(r"CCTV-(\d+)(\+)?", name)
            if group == "央视" and m:
                numbered.append((int(m.group(1)), 1 if m.group(2) else 0, name))
        self.assertEqual([n[0] for n in numbered if n[1] == 0], list(range(1, 18)))
        plus = [i for i, row in enumerate(numbered) if row[1]]
        five = [i for i, row in enumerate(numbered) if row[0] == 5 and row[1] == 0]
        six = [i for i, row in enumerate(numbered) if row[0] == 6]
        self.assertTrue(five and plus and six)
        self.assertLess(five[0], plus[0])
        self.assertLess(plus[0], six[0])
        sats = [name for group, name in rows if group == "卫视"]
        self.assertEqual(sats[0].split(" ")[0], "湖南卫视")
        self.assertLess(sats.index(next(s for s in sats if s.startswith("湖南"))), sats.index(next(s for s in sats if s.startswith("重庆"))))
        self.assertTrue(rows[0][1].startswith("CCTV-1"))
        self.assertIn("1080p", rows[0][1])
        abroad = {}
        for group, name in rows:
            if group in ("台湾", "日本", "韩国", "英国", "美国"):
                abroad.setdefault(group, []).append(name)
        self.assertGreaterEqual(len(abroad["台湾"]), 7)
        self.assertGreaterEqual(len(abroad["日本"]), 4)
        self.assertGreaterEqual(len(abroad["韩国"]), 40)
        self.assertTrue(any(name.startswith("YTN") for name in abroad["韩国"]))
        self.assertTrue(any(name.startswith("CGNTV") for name in abroad["日本"]))
        self.assertGreaterEqual(len(abroad["英国"]), 40)
        self.assertGreaterEqual(len(abroad["美国"]), 50)
        self.assertTrue(all(re.search(r"\(\d+p\)$", name) for names in abroad.values() for name in names))

if __name__ == "__main__":
    unittest.main()
