package eg.train;

/**
 * Checks the monthly person count: twelve hex characters, the same value inside one month, a
 * different value in the next month, and nothing that could be joined across months.
 *
 * The vector is pinned so a change to the hash input (adding a field, dropping the month, a
 * different truncation) fails here instead of quietly changing what the counter means.
 */
public final class UserCountTest {

    static int checks = 0;
    static int failures = 0;

    public static void main(String[] args) {
        String uid = "11111111-2222-3333-4444-555555555555";

        String december = UserCount.token(uid, "2026-12");
        String january = UserCount.token(uid, "2027-01");

        check("length is twelve", 12, december.length());
        check("only hex characters", true, december.matches("[0-9a-f]{12}"));
        check("pinned vector 2026-12", "573c171ec2c2", december);
        check("pinned vector 2027-01", "e0d02856df1f", january);
        check("same month is stable", december, UserCount.token(uid, "2026-12"));
        check("next month differs", true, !december.equals(january));
        check("another device differs", true,
                !december.equals(UserCount.token("99999999-2222-3333-4444-555555555555", "2026-12")));
        check("month is part of the input", true,
                !december.equals(UserCount.token(uid, "2026-11")));
        check("no id gives nothing", "", UserCount.token("", "2026-12"));
        check("null id gives nothing", "", UserCount.token(null, "2026-12"));
        check("no month gives nothing", "", UserCount.token(uid, ""));

        if (failures > 0) {
            System.out.println("FAILED " + failures + " of " + checks + " person-count checks");
            System.exit(1);
        }
        System.out.println("PASSED all " + checks + " person-count checks");
    }

    private static void check(String what, Object expected, Object actual) {
        checks++;
        if (!String.valueOf(expected).equals(String.valueOf(actual))) {
            failures++;
            System.out.println("  FAIL  " + what + ": expected " + expected + ", got " + actual);
        }
    }
}
