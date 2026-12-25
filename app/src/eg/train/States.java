package eg.train;

/**
 * The pure decision behind one line of the update banner: given the number the published
 * file carries and the number on the device, say which side is newer. A device can be
 * ahead of the published file (a test build, or a rollback on the server), and that is a
 * known answer, not an unknown one.
 */
final class States {

    /** The published file is newer than the device: an update is available. */
    static final int NEWER = 1;
    /** Both sides carry the same number. */
    static final int SAME = 0;
    /** The device is newer than the published file. */
    static final int AHEAD = -1;

    private States() {
    }

    static int compare(int published, int installed) {
        if (published > installed) return NEWER;
        if (published < installed) return AHEAD;
        return SAME;
    }

    /** True only for the state that offers an update; the other two never download. */
    static boolean offersUpdate(int state) {
        return state == NEWER;
    }
}
