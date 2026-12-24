package eg.train;

/** Checks the governorate table: 27 entries, and real city positions land in the right one. */
public final class GeoTest {

    private static int checks = 0;
    private static int failures = 0;

    public static void main(String[] args) {
        check("table size", 27, Geo.count());
        check("Mansoura", "الدقهلية", Geo.governorateFor(31.0439, 31.3785));
        check("Alexandria", "الإسكندرية", Geo.governorateFor(31.2001, 29.9187));
        check("Cairo", "القاهرة", Geo.governorateFor(30.0444, 31.2357));
        check("Giza", "الجيزة", Geo.governorateFor(29.9871, 31.2118));
        check("Tanta", "الغربية", Geo.governorateFor(30.7865, 31.0004));
        check("Zagazig", "الشرقية", Geo.governorateFor(30.5877, 31.5020));
        check("Damanhur", "البحيرة", Geo.governorateFor(31.0341, 30.4682));
        check("Aswan", "أسوان", Geo.governorateFor(24.0889, 32.8998));
        check("Luxor", "الأقصر", Geo.governorateFor(25.6872, 32.6396));
        check("Hurghada", "البحر الأحمر", Geo.governorateFor(27.2579, 33.8116));
        check("Marsa Matruh", "مطروح", Geo.governorateFor(31.3543, 27.2373));
        check("El Arish", "شمال سيناء", Geo.governorateFor(31.1316, 33.7984));
        check("Kharga", "الوادي الجديد", Geo.governorateFor(25.4514, 30.5464));
        check("no position", "", Geo.governorateFor(Double.NaN, Double.NaN));
        if (failures > 0) {
            System.out.println("FAILED " + failures + " of " + checks + " governorate checks");
            System.exit(1);
        }
        System.out.println("PASSED all " + checks + " governorate checks");
    }

    private static void check(String what, Object expected, Object actual) {
        checks++;
        if (!String.valueOf(expected).equals(String.valueOf(actual))) {
            failures++;
            System.out.println("  FAIL " + what + ": expected " + expected + ", got " + actual);
        }
    }
}
