package com.awfs.backend.user.service;

/**
 * Converts a yearly sequence number into the letter-series part of a person code.
 * <pre>
 *   Series 1: A001 .. Z999  (26 x 999  = 25,974)
 *   Series 2: AA01 .. ZZ99  (676 x 99  = 66,924)
 * </pre>
 * Zero suffixes (A000 / AA00) are never produced. Full code = YY + series, e.g. 26A001.
 */
public final class PersonCodeFormat {

    static final int SERIES1_PER_LETTER = 999;
    static final int SERIES1_MAX = 26 * SERIES1_PER_LETTER;          // 25,974
    static final int SERIES2_PER_LETTERS = 99;
    static final int SERIES2_MAX = 26 * 26 * SERIES2_PER_LETTERS;    // 66,924
    public static final int MAX_PER_YEAR = SERIES1_MAX + SERIES2_MAX; // 92,898

    private PersonCodeFormat() {
    }

    public static String format(int year, int sequence) {
        if (sequence < 1 || sequence > MAX_PER_YEAR) {
            throw new IllegalStateException(
                    "Person code limit reached for year " + year + " (max " + MAX_PER_YEAR + ")");
        }
        String yy = String.format("%02d", year % 100);
        int n = sequence - 1;
        if (sequence <= SERIES1_MAX) {
            char letter = (char) ('A' + n / SERIES1_PER_LETTER);
            int number = n % SERIES1_PER_LETTER + 1;
            return yy + letter + String.format("%03d", number);
        }
        n -= SERIES1_MAX;
        int letterIndex = n / SERIES2_PER_LETTERS;
        char first = (char) ('A' + letterIndex / 26);
        char second = (char) ('A' + letterIndex % 26);
        int number = n % SERIES2_PER_LETTERS + 1;
        return yy + first + second + String.format("%02d", number);
    }
}
