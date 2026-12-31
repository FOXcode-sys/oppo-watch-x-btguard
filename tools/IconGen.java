import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Builds circular launcher icons from the user-provided NekoWear artwork. */
public class IconGen {
    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            System.err.println("usage: IconGen <resDir> <previewPng> <sourceImage>");
            System.exit(1);
        }
        String resDir = args[0];
        String preview = args[1];
        String sourcePath = args[2];

        BufferedImage source = ImageIO.read(new File(sourcePath));
        if (source == null) {
            throw new IllegalStateException("cannot read image: " + sourcePath);
        }
        int cropSize = Math.min(source.getWidth(), source.getHeight());
        int cropX = (source.getWidth() - cropSize) / 2;
        int cropY = 0;

        String[] dirs = {"mipmap-mdpi", "mipmap-hdpi", "mipmap-xhdpi", "mipmap-xxhdpi", "mipmap-xxxhdpi"};
        int[] sizes = {48, 72, 96, 144, 192};
        for (int i = 0; i < dirs.length; i++) {
            File dir = new File(resDir, dirs[i]);
            if (!dir.mkdirs() && !dir.isDirectory()) {
                throw new IllegalStateException("cannot create " + dir);
            }
            BufferedImage image = render(source, cropX, cropY, cropSize, sizes[i]);
            ImageIO.write(image, "png", new File(dir, "ic_launcher.png"));
            ImageIO.write(image, "png", new File(dir, "ic_launcher_round.png"));
        }

        File previewFile = new File(preview);
        if (previewFile.getParentFile() != null) {
            previewFile.getParentFile().mkdirs();
        }
        ImageIO.write(render(source, cropX, cropY, cropSize, 384), "png", previewFile);
    }

    private static BufferedImage render(
            BufferedImage source, int cropX, int cropY, int cropSize, int outputSize) {
        BufferedImage output = new BufferedImage(
                outputSize, outputSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = output.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        g.drawImage(
                source,
                0, 0, outputSize, outputSize,
                cropX, cropY, cropX + cropSize, cropY + cropSize,
                null);

        BufferedImage mask = new BufferedImage(
                outputSize, outputSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D maskGraphics = mask.createGraphics();
        maskGraphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        maskGraphics.setColor(Color.WHITE);
        maskGraphics.fill(new Ellipse2D.Float(0, 0, outputSize, outputSize));
        maskGraphics.dispose();

        g.setComposite(AlphaComposite.getInstance(AlphaComposite.DST_IN));
        g.drawImage(mask, 0, 0, null);
        g.dispose();
        return output;
    }
}
