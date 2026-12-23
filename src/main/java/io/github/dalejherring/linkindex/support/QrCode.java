package io.github.dalejherring.linkindex.support;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.Map;

/** A QR code as inline SVG, drawn here so no outside service learns who looked at it. */
final class QrCode {

    /** Blank modules around the code; scanners need 4. */
    private static final int QUIET = 4;

    private QrCode() {
    }

    static BitMatrix matrix(String text) {
        try {
            return new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0,
                    Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, QUIET));
        } catch (WriterException e) {
            throw new IllegalStateException("Could not draw a QR code.", e);
        }
    }

    /** Always black on white, whatever the skin: many scanners can't read it the other way round. */
    static String svg(String text, String label) {
        BitMatrix m = matrix(text);
        StringBuilder path = new StringBuilder();
        for (int y = 0; y < m.getHeight(); y++) {
            for (int x = 0; x < m.getWidth(); x++) {
                if (!m.get(x, y)) continue;
                int from = x;
                while (x + 1 < m.getWidth() && m.get(x + 1, y)) x++;
                int run = x - from + 1;
                path.append('M').append(from).append(' ').append(y).append('h').append(run).append("v1h-").append(run).append('z');
            }
        }
        return "<svg class=\"qr\" viewBox=\"0 0 " + m.getWidth() + " " + m.getHeight() + "\" role=\"img\" aria-label=\""
                + label + "\" shape-rendering=\"crispEdges\"><path fill=\"#fff\" d=\"M0 0h" + m.getWidth() + "v" + m.getHeight()
                + "H0z\"/><path fill=\"#000\" d=\"" + path + "\"/></svg>";
    }
}
