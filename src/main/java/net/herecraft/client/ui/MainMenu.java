package net.herecraft.client.ui;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;


public class MainMenu {
    private static final int TILE_SIZE = 32;
    private static final int AIR = 0;
    private static final int GRASS = 1;
    private static final int DIRT = 2;
    private static final int STONE = 3;
    private static JFrame menuWindow;

    public static java.io.File show() {
        CountDownLatch closed = new CountDownLatch(1);
        AtomicReference<java.io.File> selectedWorld = new AtomicReference<>();

        try {
            SwingUtilities.invokeAndWait(() -> createWindow(closed, selectedWorld));
            closed.await();
            return selectedWorld.get();
        } catch(Exception exception) {
            throw new RuntimeException("Could not open the main menu", exception);
        }
    }

    private static void createWindow(CountDownLatch closed, AtomicReference<java.io.File> selectedWorld) {
        JFrame window = new JFrame("Herecraft");
        menuWindow = window;
        window.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        window.setUndecorated(true);
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        window.setBounds(0, 0, screenSize.width, screenSize.height);
        window.setAlwaysOnTop(true);

        window.setContentPane(createMainPage(window, closed, selectedWorld));
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                window.dispose();
                menuWindow = null;
                closed.countDown();
            }
        });
        window.setVisible(true);
    }

    private static JPanel createMainPage(JFrame window, CountDownLatch closed, AtomicReference<java.io.File> selectedWorld) {
        MenuPanel background = new MenuPanel();
        background.setLayout(new GridBagLayout());

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.Y_AXIS));

        JButton playButton = makeButton("Play");
        JButton quitButton = makeButton("Quit");

        playButton.addActionListener(e -> {
            window.setContentPane(WorldSelectMenu.createPanel(window, folder -> {
                selectedWorld.set(folder);
                window.setContentPane(createLoadingPage());
                window.revalidate();
                window.repaint();
                closed.countDown();
            }, () -> {
                window.setContentPane(createMainPage(window, closed, selectedWorld));
                window.revalidate();
                window.repaint();
            }));
            window.revalidate();
            window.repaint();
        });

        quitButton.addActionListener(e -> {
            window.dispose();
            menuWindow = null;
            closed.countDown();
        });

        buttons.add(playButton);
        buttons.add(Box.createVerticalStrut(14));
        buttons.add(quitButton);

        background.add(buttons);
        return background;
    }

    private static JPanel createLoadingPage() {
        MenuPanel background = new MenuPanel();
        background.setLayout(new GridBagLayout());

        JLabel loading = new JLabel("Loading world...");
        loading.setForeground(Color.WHITE);
        loading.setFont(new Font("Monospaced", Font.BOLD, 28));
        background.add(loading);
        return background;
    }

    public static void hide() {
        Runnable hideWindow = () -> {
            if(menuWindow != null) {
                menuWindow.dispose();
                menuWindow = null;
            }
        };

        if(SwingUtilities.isEventDispatchThread()) {
            hideWindow.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(hideWindow);
            } catch(Exception exception) {
                throw new RuntimeException("Could not close the loading screen", exception);
            }
        }
    }

    private static JButton makeButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("Monospaced", Font.BOLD, 26));
        button.setForeground(Color.WHITE);
        button.setBackground(new Color(92, 92, 92));
        button.setFocusPainted(false);
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setPreferredSize(new Dimension(240, 58));
        button.setMaximumSize(new Dimension(240, 58));
        button.setContentAreaFilled(true);

        Border darkBorder = BorderFactory.createLineBorder(new Color(35, 35, 35), 4);
        Border lightBorder = BorderFactory.createLineBorder(new Color(180, 180, 180), 2);
        button.setBorder(BorderFactory.createCompoundBorder(lightBorder, darkBorder));

        return button;
    }

    private static class MenuPanel extends JPanel {
        private final BufferedImage grassSide = loadTexture("/assets/herecraft/textures/block/grass_block_side.png");
        private final BufferedImage grassOverlay = tintTexture(
                loadTexture("/assets/herecraft/textures/block/grass_block_side_overlay.png"),
                getGrassTint()
        );
        private final BufferedImage dirt = loadTexture("/assets/herecraft/textures/block/dirt.png");
        private final BufferedImage stone = loadTexture("/assets/herecraft/textures/block/stone.png");

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);

            Graphics2D g = (Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

            int columns = (getWidth() + TILE_SIZE - 1) / TILE_SIZE;
            int rows = (getHeight() + TILE_SIZE - 1) / TILE_SIZE;
            int[][] tiles = makeTerrain(columns, rows);

            g.setColor(new Color(120, 185, 250));
            g.fillRect(0, 0, getWidth(), getHeight());

            for(int row = 0; row < rows; row++) {
                for(int column = 0; column < columns; column++) {
                    int x = column * TILE_SIZE;
                    int y = row * TILE_SIZE;

                    switch(tiles[row][column]) {
                        case GRASS -> {
                            drawTile(g, grassSide, x, y);
                            drawTile(g, grassOverlay, x, y);
                        }
                        case DIRT -> drawTile(g, dirt, x, y);
                        case STONE -> drawTile(g, stone, x, y);
                    }
                }
            }

            g.dispose();
        }

        private int[][] makeTerrain(int columns, int rows) {
            int[][] tiles = new  int[rows][columns];
            int baseSurface = Math.max(2, (int)(rows * 0.70));

            for(int column = 0;  column < columns; column++) {
                double hill = Math.sin(column * 0.045) * 3.0 +  Math.sin(column * 0.12) * 1.5;
                int surface = baseSurface - (int)Math.round(hill);
                surface = Math.max(1, Math.min(rows - 2, surface));

                for(int row = 0; row < rows; row++) {
                    if(row == rows - 1) {
                        tiles[row][column] = STONE;
                    } else if(row < surface) {
                        tiles[row][column] = AIR;
                    } else if(row == surface) {
                        tiles[row][column] = GRASS;
                    } else {
                        tiles[row][column] = DIRT;
                    }
                }
            }

            return tiles;
        }

        private void drawTile(Graphics2D g, BufferedImage texture, int x, int y) {
            if(texture != null) {
                g.drawImage(texture, x, y, TILE_SIZE, TILE_SIZE, null);
            }
        }

        private Color getGrassTint() {
            var tint = new net.herecraft.client.world.GrassColorMap().sample(0.8f, 0.4f);
            return new Color(tint.x, tint.y, tint.z);
        }

        private BufferedImage tintTexture(BufferedImage source, Color tint) {
            if(source == null) return null;

            BufferedImage tinted = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for(int y = 0; y < source.getHeight(); y++) {
                for(int x = 0; x < source.getWidth(); x++) {
                    int argb = source.getRGB(x, y);
                    int alpha = (argb >>> 24) & 0xFF;
                    int red = (int)(((argb >>> 16) & 0xFF) * tint.getRed() / 255.0f);
                    int green = (int)(((argb >>> 8) & 0xFF) * tint.getGreen() / 255.0f);
                    int blue = (int)((argb & 0xFF) * tint.getBlue() / 255.0f);
                    tinted.setRGB(x, y, (alpha << 24) | (red << 16) | (green << 8) | blue);
                }
            }
            return tinted;
        }

        private BufferedImage loadTexture(String path) {
            try(InputStream stream = getClass().getResourceAsStream(path)) {
                return stream == null ? null : ImageIO.read(stream);
            } catch(Exception exception) {
                return null;
            }
        }
    }
}
