package logguard;

import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.image.PixelReader;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** Draws the LogGuard logo (a shield with a magnifier) so no image file is needed. */
public class AppIcon {

    public static Image create(int size) {
        if (size <= 64) {
            // Small icons: draw 8 times larger with a bolder design, then shrink smoothly.
            Image big = draw(size * 8, true);
            ImageView view = new ImageView(big);
            view.setFitWidth(size);
            view.setFitHeight(size);
            view.setPreserveRatio(true);
            view.setSmooth(true);
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            return view.snapshot(params, null);
        }
        return draw(size, false);
    }
    /** Same logo, but re-encoded as a real PNG in memory. Window title bars accept this more reliably. */
    public static Image createPortable(int size) {
        Image drawn = create(size);
        int w = (int) drawn.getWidth();
        int h = (int) drawn.getHeight();
        try {
            BufferedImage buffered = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            PixelReader reader = drawn.getPixelReader();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    buffered.setRGB(x, y, reader.getArgb(x, y));
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(buffered, "png", out);
            return new Image(new ByteArrayInputStream(out.toByteArray()));
        } catch (IOException e) {
            return drawn;   // fall back to the drawn image
        }
    }

    private static Image draw(int size, boolean small) {
        Canvas canvas = new Canvas(size, size);
        GraphicsContext g = canvas.getGraphicsContext2D();
        double s = size;

        // shield
        g.beginPath();
        g.moveTo(0.50 * s, 0.04 * s);
        g.lineTo(0.88 * s, 0.17 * s);
        g.lineTo(0.88 * s, 0.50 * s);
        g.bezierCurveTo(0.88 * s, 0.75 * s, 0.70 * s, 0.90 * s, 0.50 * s, 0.97 * s);
        g.bezierCurveTo(0.30 * s, 0.90 * s, 0.12 * s, 0.75 * s, 0.12 * s, 0.50 * s);
        g.lineTo(0.12 * s, 0.17 * s);
        g.closePath();

        // darker blues for the small version so it stands out on a light title bar
        g.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(small ? "#0284c7" : "#38bdf8")),
                new Stop(1, Color.web(small ? "#1e3a8a" : "#1d4ed8"))));
        g.fill();

        if (!small) {
            g.setStroke(Color.web("#e0f2fe"));
            g.setLineWidth(0.04 * s);
            g.stroke();
        }

        // magnifier lens (bigger and thicker when small)
        double cx = 0.46 * s;
        double cy = 0.44 * s;
        double r = (small ? 0.19 : 0.17) * s;
        if (!small) {
            g.setFill(Color.rgb(255, 255, 255, 0.25));
            g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
        }
        g.setStroke(Color.WHITE);
        g.setLineWidth((small ? 0.10 : 0.06) * s);
        g.strokeOval(cx - r, cy - r, 2 * r, 2 * r);

        // magnifier handle
        g.setLineCap(StrokeLineCap.ROUND);
        g.strokeLine(0.60 * s, 0.58 * s, 0.74 * s, 0.72 * s);

        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        WritableImage image = new WritableImage(size, size);
        canvas.snapshot(params, image);
        return image;
    }
}