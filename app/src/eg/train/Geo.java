package eg.train;

/**
 * Maps a position to the Egyptian governorate whose centre is nearest to it.
 *
 * <p>The app asks no service for this: the table below is the 27 governorate centres, and the
 * governorate is picked by plain distance. Coordinates are the city centres as OpenStreetMap
 * (Nominatim) returns them, read on 2026-12-24, and they do not change.
 *
 * <p>Nearest centre, not a polygon: near a border the answer can be the neighbouring governorate.
 * That is the trade this table makes, and it is why the value is only written when the phone
 * itself reported a position.
 */
final class Geo {

    private static final double[][] CENTRES = new double[][]{
            {30.0444, 31.2357},
            {29.9871, 31.2118},
            {31.1992, 29.8952},
            {31.0408, 31.3581},
            {30.5853, 31.5035},
            {30.4625, 31.1841},
            {30.7834, 30.9983},
            {30.5545, 31.0098},
            {31.0375, 30.4711},
            {31.3815, 30.8514},
            {31.4167, 31.8214},
            {31.2632, 32.3055},
            {30.6044, 32.2771},
            {29.9745, 32.5371},
            {31.1236, 33.7984},
            {28.2417, 33.6236},
            {29.3407, 30.6201},
            {28.8383, 30.8545},
            {28.2125, 30.9124},
            {27.1833, 31.1854},
            {26.7625, 32.091},
            {26.2408, 32.9084},
            {25.7021, 32.6472},
            {24.0911, 32.8973},
            {27.2226, 33.8307},
            {25.4523, 30.5416},
            {31.3529, 27.2395}
    };

    private static final String[] NAMES = new String[]{
            "القاهرة",
            "الجيزة",
            "الإسكندرية",
            "الدقهلية",
            "الشرقية",
            "القليوبية",
            "الغربية",
            "المنوفية",
            "البحيرة",
            "كفر الشيخ",
            "دمياط",
            "بورسعيد",
            "الإسماعيلية",
            "السويس",
            "شمال سيناء",
            "جنوب سيناء",
            "الفيوم",
            "بني سويف",
            "المنيا",
            "أسيوط",
            "سوهاج",
            "قنا",
            "الأقصر",
            "أسوان",
            "البحر الأحمر",
            "الوادي الجديد",
            "مطروح"
    };

    private Geo() {
    }

    static int count() {
        return NAMES.length;
    }

    /** The nearest governorate name, or "" when the position is not a number. */
    static String governorateFor(double lat, double lon) {
        if (Double.isNaN(lat) || Double.isNaN(lon)) return "";
        String best = "";
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < NAMES.length; i++) {
            double dLat = lat - CENTRES[i][0];
            double dLon = (lon - CENTRES[i][1]) * Math.cos(Math.toRadians(lat));
            double distance = dLat * dLat + dLon * dLon;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = NAMES[i];
            }
        }
        return best;
    }

    static String nameAt(int index) {
        return NAMES[index];
    }
}
