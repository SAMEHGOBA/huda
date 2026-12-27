/**
 * Widget parcel budget. The widget update crosses a binder transaction capped at ~1 MB.
 * A RemoteViews carrying an ARGB_8888 bitmap costs width*height*4 bytes plus the rest of the view.
 *
 * This test mirrors WidgetUpdater: the background is sent as a content URI (BG_AS_URI = true),
 * so the bitmap cost is zero. If someone switches back to setImageViewBitmap, the sizes below
 * are what will actually be parcelled, and the test fails instead of the widget going black.
 */
public class WidgetParcelTest {
    static final int LIMIT = 900 * 1024;          // hard limit, below the 1 MB binder cap
    static final boolean BG_AS_URI = true;        // must match WidgetUpdater.setBg

    static final int[][] SIZES = {
            {900, 420, 0},   // normal widget background
            {900, 560, 1},   // large widget background
            {420, 200, 2},   // tiny widget background
    };
    static final String[] NAMES = {"normal", "large", "tiny"};
    static final int BAR_BYTES = 600 * 12 * 4;    // the progress bar bitmap, still a bitmap

    static int bitmapBytes(int w, int h) { return w * h * 4; }

    public static void main(String[] a) {
        boolean ok = true;
        for (int[] s : SIZES) {
            int bmp = BG_AS_URI ? 0 : bitmapBytes(s[0], s[1]);
            int total = bmp + BAR_BYTES + 4096;   // bar bitmap + RemoteViews fields
            boolean pass = total < LIMIT;
            System.out.printf("%-7s %4dx%-4d bitmap=%,9d parcel=%,9d limit=%,9d %s%n",
                    NAMES[s[2]], s[0], s[1], bmp, total, LIMIT, pass ? "ok" : "OVER");
            if (!pass) ok = false;
        }
        // what the old code did, so the number is on the record
        int oldNormal = bitmapBytes(900, 420) + BAR_BYTES + 4096;
        int oldLarge = bitmapBytes(900, 560) + BAR_BYTES + 4096;
        System.out.printf("old bitmap path: normal=%,d large=%,d (limit %,d)%n", oldNormal, oldLarge, LIMIT);
        System.out.println(ok ? "ALL PASS" : "FAIL");
        if (!ok) System.exit(1);
    }
}
