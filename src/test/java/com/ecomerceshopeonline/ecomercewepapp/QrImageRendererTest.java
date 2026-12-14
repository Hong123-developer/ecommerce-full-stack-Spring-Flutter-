package com.ecomerceshopeonline.ecomercewepapp;

import com.ecomerceshopeonline.ecomercewepapp.util.QrImageRenderer;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.NotFoundException;
import com.google.zxing.ReaderException;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The PNG the payment page shows inside the KHQR card: the bare code, and one that still
 * scans with the card's currency badge drawn over its middle.
 */
class QrImageRendererTest {

    /** A dynamic KHQR of the length the shop really issues (account, amount, bill number, expiry). */
    private static final String PAYLOAD =
            "00020101021229220018prol_menghong@bkrt52045999530384054051250.005802KH"
                    + "5913Prol MengHong6010Phnom Penh62230119ORD-20261113-ABC123"
                    + "993400131794488169000011317944899690006304ABCD";

    private static final Color KHQR_RED = new Color(0xE2, 0x1A, 0x1A);

    private final QrImageRenderer renderer = new QrImageRenderer();

    @Test
    void imageIsTheBareCodeWithEveryModuleAWholeNumberOfPixels() throws Exception {
        BufferedImage image = decodePng(renderer.toDataUri(PAYLOAD));

        assertThat(image.getWidth()).isEqualTo(image.getHeight());
        assertThat(image.getWidth()).isBetween(320, 640);

        // No white border: the finder patterns start in the very corners.
        assertThat(isDark(image, 0, 0)).isTrue();
        assertThat(isDark(image, image.getWidth() - 1, 0)).isTrue();
        assertThat(isDark(image, 0, image.getHeight() - 1)).isTrue();

        // A finder pattern is 7 dark modules wide, then a light one: that gives the module size.
        int finder = 0;
        while (isDark(image, finder, 0)) {
            finder++;
        }
        assertThat(finder % 7).isZero();
        int module = finder / 7;
        assertThat(image.getWidth() % module).isZero();
        // Versions are 21, 25, 29... modules across.
        assertThat((image.getWidth() / module - 21) % 4).isZero();

        assertThat(scan(onWhite(image))).isEqualTo(PAYLOAD);
    }

    @Test
    void sizeIsAnUpperBoundNotAPromise() throws Exception {
        BufferedImage image = decodePng(renderer.toDataUri(PAYLOAD, 200));

        assertThat(image.getWidth()).isLessThanOrEqualTo(200);
        assertThat(scan(onWhite(image))).isEqualTo(PAYLOAD);
    }

    /** The card covers 18% of the code's width with a white-ringed red disc. */
    @Test
    void codeStillScansUnderTheCurrencyBadge() throws Exception {
        BufferedImage card = onWhite(decodePng(renderer.toDataUri(PAYLOAD)));
        drawBadge(card, 0.18);

        assertThat(scan(card)).isEqualTo(PAYLOAD);
    }

    /** Headroom: a badge half as wide again must not be what breaks it. */
    @Test
    void codeToleratesABadgeLargerThanTheCardDraws() throws Exception {
        BufferedImage card = onWhite(decodePng(renderer.toDataUri(PAYLOAD)));
        drawBadge(card, 0.27);

        assertThat(scan(card)).isEqualTo(PAYLOAD);
    }

    // ------------------------------------------------------------------ helpers

    private static BufferedImage decodePng(String dataUri) throws IOException {
        assertThat(dataUri).startsWith("data:image/png;base64,");
        byte[] png = Base64.getDecoder().decode(dataUri.substring(dataUri.indexOf(',') + 1));
        return ImageIO.read(new ByteArrayInputStream(png));
    }

    private static boolean isDark(BufferedImage image, int x, int y) {
        return (image.getRGB(x, y) & 0xFF) < 128;
    }

    /** The code as the card shows it: on white, with room all round. */
    private static BufferedImage onWhite(BufferedImage code) {
        int margin = code.getWidth() / 5;
        BufferedImage canvas = new BufferedImage(
                code.getWidth() + margin * 2, code.getHeight() + margin * 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = canvas.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        graphics.drawImage(code, margin, margin, null);
        graphics.dispose();
        return canvas;
    }

    /** A white disc {@code share} of the code's width, with the red one inside it. */
    private static void drawBadge(BufferedImage card, double share) {
        int margin = card.getWidth() / 7;
        int code = card.getWidth() - margin * 2;
        int outer = (int) Math.round(code * share);
        int inner = (int) Math.round(code * share * 8 / 9);
        int centre = card.getWidth() / 2;

        Graphics2D graphics = card.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(Color.WHITE);
        graphics.fillOval(centre - outer / 2, centre - outer / 2, outer, outer);
        graphics.setColor(KHQR_RED);
        graphics.fillOval(centre - inner / 2, centre - inner / 2, inner, inner);
        graphics.dispose();
    }

    /**
     * Reads the code straight off its grid ({@code PURE_BARCODE}): the image is upright and
     * exact, so what is being tested is whether the error correction can rebuild what the
     * badge hides. Looking for the code first would add nothing here, and zxing's finder
     * search is occasionally fooled by a finder-like run inside the data.
     */
    private static String scan(BufferedImage image) throws ReaderException {
        try {
            return new QRCodeReader().decode(
                    new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image))),
                    Map.of(DecodeHintType.PURE_BARCODE, Boolean.TRUE)).getText();
        } catch (NotFoundException ex) {
            throw new AssertionError("No QR code could be found in the image", ex);
        }
    }
}
