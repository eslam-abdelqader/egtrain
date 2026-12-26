#!/usr/bin/env python3
"""Station id resolution for the harvester.

The site's station list has two different stations whose names collide with our
display names: «المطريه» (a Cairo station, id 606534779596177499) next to
«المطريه دقهليه» (id 606535390282645562), and «العصافره» (Alexandria,
606535385199149118) next to «العصافره دقهليه» (606535390282645561).

Our published data calls the Dakahlia stations «المطريه» and «العصافره», so the
display alias has to win over the plain name lookup. It did not once: the reader
took the map key first, queried the Cairo station, and every pair with
«المطريه» came back «لا توجد رحلات».

Run: python3 test_station_ids.py
"""
import json
import os
import sys
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)


def load():
    stations = json.load(open(os.path.join(HERE, 'stations_map.json'), encoding='utf-8'))
    sm = {name: sid for name, sid in stations}
    alias = {}
    path = os.path.join(HERE, 'station-display-aliases.tsv')
    if os.path.exists(path):
        for line in open(path, encoding='utf-8'):
            parts = line.rstrip('\n').split('\t')
            if len(parts) == 2 and parts[0].strip():
                alias[parts[0].strip()] = parts[1].strip()
    return sm, alias


SM, ALIAS = load()


def station_id(name):
    """Exactly what harvest_enr.py does."""
    return SM.get(ALIAS.get(name, name)) or SM.get(name)


class StationIdTest(unittest.TestCase):
    def test_display_name_resolves_to_the_dakahlia_station(self):
        self.assertEqual(station_id('المطريه'), '606535390282645562')
        self.assertEqual(station_id('العصافره'), '606535390282645561')

    def test_site_names_still_resolve(self):
        self.assertEqual(station_id('المطريه دقهليه'), '606535390282645562')
        self.assertEqual(station_id('العصافره دقهليه'), '606535390282645561')

    def test_other_stations_are_untouched(self):
        self.assertEqual(station_id('القاهره'), '606534187276566625')
        self.assertNotEqual(station_id('المنصوره'), station_id('القاهره'))

    def test_display_name_never_returns_the_cairo_station(self):
        self.assertNotEqual(station_id('المطريه'), '606534779596177499')
        self.assertNotEqual(station_id('العصافره'), '606535385199149118')

    def test_unknown_name_is_none(self):
        self.assertIsNone(station_id('محطة مش موجودة'))


if __name__ == '__main__':
    unittest.main(verbosity=2)
