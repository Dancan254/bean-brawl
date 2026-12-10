package com.yourjavaguy.beanbrawl.card;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;

import javax.imageio.ImageIO;

import com.yourjavaguy.beanbrawl.game.Verdict;
import com.yourjavaguy.beanbrawl.match.InvalidMatchStateException;
import com.yourjavaguy.beanbrawl.match.RevealView;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Draws the 1200x630 result card shared on LinkedIn, in the arena's palette and fonts. */
@Component
public class ResultCardRenderer {

    private static final int WIDTH = 1200;
    private static final int HEIGHT = 630;
    private static final Color INK = new Color(0x12121F);
    private static final Color PINK = new Color(0xF0196A);
    private static final Color RED = new Color(0xFF3B4E);
    private static final Color BLUE = new Color(0x2E8BFF);
    private static final Color MUTED = new Color(0x9A9AB8);

    private final Font display = font("static/fonts/Anton-Regular.ttf");
    private final Font text = font("static/fonts/SpaceGrotesk.ttf");
    private final Font mono = font("static/fonts/JetBrainsMono.ttf");

    public byte[] render(RevealView view) {
        if (!view.revealed()) {
            throw new InvalidMatchStateException("The result card is available after the reveal");
        }
        var image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            drawBackground(graphics, view.winner());
            drawHeader(graphics, view);
            drawCorner(graphics, view.red(), "RED CORNER", RED, 70, view.winner() == Verdict.RED);
            drawCorner(graphics, view.blue(), "BLUE CORNER", BLUE, 650, view.winner() == Verdict.BLUE);
            drawScore(graphics, view);
            drawFooter(graphics, view);
        } finally {
            graphics.dispose();
        }
        return png(image);
    }

    private void drawBackground(Graphics2D graphics, Verdict winner) {
        graphics.setColor(INK);
        graphics.fillRect(0, 0, WIDTH, HEIGHT);
        var glow = winner == Verdict.RED ? RED : winner == Verdict.BLUE ? BLUE : PINK;
        float centerX = winner == Verdict.RED ? 300 : winner == Verdict.BLUE ? 900 : 600;
        graphics.setPaint(new RadialGradientPaint(centerX, 360, 520, new float[] {0f, 1f},
                new Color[] {withAlpha(glow, 90), withAlpha(INK, 0)}));
        graphics.fillRect(0, 0, WIDTH, HEIGHT);
        graphics.setColor(new Color(255, 255, 255, 14));
        for (int y = 0; y < HEIGHT; y += 6) {
            graphics.fillRect(0, y, WIDTH, 1);
        }
        graphics.setPaint(new GradientPaint(0, 0, PINK, WIDTH, 0, new Color(0xFF7A3D)));
        graphics.fillRect(0, 0, WIDTH, 10);
    }

    private void drawHeader(Graphics2D graphics, RevealView view) {
        drawBean(graphics, 70, 52);
        graphics.setColor(Color.WHITE);
        graphics.setFont(display.deriveFont(44f));
        graphics.drawString("BEAN BRAWL", 130, 92);
        graphics.setFont(text.deriveFont(Font.BOLD, 22f));
        graphics.setColor(PINK);
        var mode = view.modeLabel().toUpperCase(Locale.ROOT);
        int modeWidth = graphics.getFontMetrics().stringWidth(mode);
        graphics.drawString(mode, WIDTH - 70 - modeWidth, 72);
        graphics.setColor(MUTED);
        graphics.setFont(text.deriveFont(20f));
        int titleWidth = graphics.getFontMetrics().stringWidth(view.challengeTitle());
        graphics.drawString(view.challengeTitle(), WIDTH - 70 - titleWidth, 100);
    }

    private void drawCorner(Graphics2D graphics, RevealView.Corner corner, String label, Color color, int x,
            boolean winner) {
        var card = new RoundRectangle2D.Float(x, 150, 480, 300, 28, 28);
        graphics.setColor(withAlpha(color, winner ? 60 : 26));
        graphics.fill(card);
        graphics.setStroke(new BasicStroke(winner ? 5f : 2f));
        graphics.setColor(withAlpha(color, winner ? 255 : 120));
        graphics.draw(card);
        graphics.setFont(text.deriveFont(Font.BOLD, 18f));
        graphics.setColor(color);
        graphics.drawString(label + (winner ? "  ·  WINNER" : ""), x + 32, 192);
        graphics.setColor(Color.WHITE);
        graphics.setFont(fit(graphics, display, corner.name(), 416, 78f));
        graphics.drawString(corner.name(), x + 32, 290);
        graphics.setFont(mono.deriveFont(20f));
        graphics.setColor(new Color(0xD8D8EC));
        graphics.drawString(String.format(Locale.US, "avg %.1fs / turn", corner.averageLatencyMs() / 1000.0), x + 32, 350);
        graphics.drawString(String.format(Locale.US, "$%.4f · %,d tokens", corner.costUsd(), corner.tokens()), x + 32, 382);
        if (corner.greenRuns() > 0) {
            graphics.drawString(corner.greenRuns() + " green test run" + (corner.greenRuns() == 1 ? "" : "s"), x + 32, 414);
        }
    }

    private void drawScore(Graphics2D graphics, RevealView view) {
        var disc = new Ellipse2D.Float(540, 240, 120, 120);
        graphics.setColor(INK);
        graphics.fill(disc);
        graphics.setColor(PINK);
        graphics.setStroke(new BasicStroke(4f));
        graphics.draw(disc);
        graphics.setFont(display.deriveFont(46f));
        graphics.setColor(Color.WHITE);
        var score = view.redRounds() + "–" + view.blueRounds();
        int width = graphics.getFontMetrics().stringWidth(score);
        graphics.drawString(score, 600 - width / 2, 318);
    }

    private void drawFooter(Graphics2D graphics, RevealView view) {
        var headline = view.callouts().isEmpty() ? verdictLine(view) : view.callouts().getFirst();
        graphics.setFont(fit(graphics, text.deriveFont(Font.BOLD, 30f), headline, 1060, 30f));
        graphics.setColor(Color.WHITE);
        graphics.drawString(headline, 70, 525);
        graphics.setFont(text.deriveFont(20f));
        graphics.setColor(MUTED);
        graphics.drawString("Blind until the bell · judged by real JUnit runs and blind votes", 70, 575);
        graphics.setColor(PINK);
        var handle = "@your_javaguy";
        graphics.setFont(text.deriveFont(Font.BOLD, 22f));
        graphics.drawString(handle, WIDTH - 70 - graphics.getFontMetrics().stringWidth(handle), 575);
    }

    private static String verdictLine(RevealView view) {
        return switch (view.winner() == null ? Verdict.DRAW : view.winner()) {
            case RED -> view.red().name() + " takes it " + view.redRounds() + "–" + view.blueRounds();
            case BLUE -> view.blue().name() + " takes it " + view.blueRounds() + "–" + view.redRounds();
            case DRAW -> "A draw: nobody blinked";
        };
    }

    private void drawBean(Graphics2D graphics, int x, int y) {
        graphics.setColor(new Color(0x6B3A1F));
        graphics.fill(new Ellipse2D.Float(x, y, 42, 52));
        graphics.setColor(new Color(0x3A1D0D));
        graphics.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.drawArc(x + 10, y + 6, 22, 40, 70, 220);
    }

    private static Font fit(Graphics2D graphics, Font font, String value, int maxWidth, float size) {
        var sized = font.deriveFont(size);
        while (graphics.getFontMetrics(sized).stringWidth(value) > maxWidth && sized.getSize2D() > 14) {
            sized = sized.deriveFont(sized.getSize2D() - 2);
        }
        return sized;
    }

    private static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    private static byte[] png(BufferedImage image) {
        var output = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "png", output);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return output.toByteArray();
    }

    private static Font font(String path) {
        try (InputStream input = new ClassPathResource(path).getInputStream()) {
            return Font.createFont(Font.TRUETYPE_FONT, input);
        } catch (IOException | FontFormatException exception) {
            throw new IllegalStateException("Cannot load font " + path, exception);
        }
    }
}
