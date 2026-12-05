package net.herecraft.client.ui;

import net.herecraft.client.main.Main;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.stream.Stream;
import java.util.function.Consumer;

public class WorldSelectMenu {
    private static final File WORLD_DIR = new File(System.getenv("APPDATA"), ".herecraft/saves");
    private static final DateTimeFormatter CREATED_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy, h:mm a", Locale.getDefault());

    public static JPanel createPanel(JFrame window, Consumer<File> onSelect, Runnable onBack) {
        WORLD_DIR.mkdirs();

        DirtPanel background = new DirtPanel();
        background.setLayout(new BorderLayout(12, 12));
        background.setBorder(BorderFactory.createEmptyBorder(16, 40, 18, 40));

        JLabel title = new JLabel("Select World", SwingConstants.CENTER);
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Monospaced", Font.BOLD, 22));

        JTextField search = new JTextField();
        search.setBackground(Color.BLACK);
        search.setForeground(Color.WHITE);
        search.setCaretColor(Color.WHITE);
        search.setFont(new Font("Monospaced", Font.PLAIN, 18));
        search.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(185, 185, 185), 2),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        search.setPreferredSize(new Dimension(440, 40));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        search.setAlignmentX(Component.CENTER_ALIGNMENT);
        heading.add(title);
        heading.add(Box.createVerticalStrut(10));
        heading.add(search);
        background.add(heading, BorderLayout.NORTH);

        DefaultListModel<WorldEntry> model = new DefaultListModel<>();
        List<WorldEntry> allWorlds = new ArrayList<>();
        JList<WorldEntry> list = new JList<>(model);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new WorldRenderer());
        list.setFixedCellHeight(86);
        list.setBackground(new Color(0, 0, 0, 210));
        list.setSelectionBackground(new Color(45, 45, 45));
        list.setSelectionForeground(Color.WHITE);

        JScrollPane scrollPane = new JScrollPane(list);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(30, 22, 15), 5));
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        background.add(scrollPane, BorderLayout.CENTER);

        JButton play = makeButton("Play Selected World");
        JButton create = makeButton("Create New World");
        JButton edit = makeButton("Edit");
        JButton delete = makeButton("Delete");
        JButton recreate = makeButton("Re-Create");
        JButton cancel = makeButton("Cancel");
        play.setEnabled(false);
        edit.setEnabled(false);
        delete.setEnabled(false);
        recreate.setEnabled(false);

        Runnable applyFilter = () -> {
            String query = search.getText().trim().toLowerCase(Locale.ROOT);
            model.clear();
            for(WorldEntry entry : allWorlds) {
                if(entry.name.toLowerCase(Locale.ROOT).contains(query)
                        || entry.folder.getName().toLowerCase(Locale.ROOT).contains(query)) {
                    model.addElement(entry);
                }
            }
        };

        Runnable refresh = () -> {
            allWorlds.clear();
            File[] folders = WORLD_DIR.listFiles(File::isDirectory);
            if(folders != null) {
                for(File folder : folders) {
                    if(new File(folder, "world.properties").isFile()) {
                        allWorlds.add(new WorldEntry(folder));
                    }
                }
            }
            allWorlds.sort((first, second) -> Long.compare(second.created, first.created));
            applyFilter.run();
        };

        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent event) { applyFilter.run(); }
            public void removeUpdate(DocumentEvent event) { applyFilter.run(); }
            public void changedUpdate(DocumentEvent event) { applyFilter.run(); }
        });

        list.addListSelectionListener(event -> {
            boolean hasSelection = list.getSelectedValue() != null;
            play.setEnabled(hasSelection);
            edit.setEnabled(hasSelection);
            delete.setEnabled(hasSelection);
            recreate.setEnabled(hasSelection);
        });

        play.addActionListener(event -> {
            WorldEntry entry = list.getSelectedValue();
            if(entry != null) {
                onSelect.accept(entry.folder);
            }
        });

        list.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent event) {
                if(event.getClickCount() == 2 && list.getSelectedValue() != null) play.doClick();
            }
        });

        create.addActionListener(event -> {
            String name = JOptionPane.showInputDialog(window, "World name:", "New World");
            if(name == null || name.isBlank()) return;

            String displayName = name.trim();
            File folder = uniqueFolder(safeFolderName(displayName));
            if(!folder.mkdirs() && !folder.isDirectory()) {
                JOptionPane.showMessageDialog(window, "Could not create world folder.");
                return;
            }

            Properties properties = new Properties();
            properties.setProperty("name", displayName);
            properties.setProperty("created", Long.toString(System.currentTimeMillis()));
            properties.setProperty("gameMode", "Survival");
            saveProperties(folder, properties);
            refresh.run();
        });

        edit.addActionListener(event -> {
            WorldEntry entry = list.getSelectedValue();
            if(entry == null) return;

            String name = JOptionPane.showInputDialog(window, "World name:", entry.name);
            if(name == null || name.isBlank()) return;
            entry.saveName(name.trim());
            refresh.run();
        });

        delete.addActionListener(event -> {
            WorldEntry entry = list.getSelectedValue();
            if(entry == null) return;

            int answer = JOptionPane.showConfirmDialog(window,
                    "Delete \"" + entry.name + "\"?", "Delete World", JOptionPane.YES_NO_OPTION);
            if(answer == JOptionPane.YES_OPTION) {
                deleteFolder(entry.folder);
                refresh.run();
            }
        });

        recreate.addActionListener(event -> {
            WorldEntry entry = list.getSelectedValue();
            if(entry == null) return;

            File copy = uniqueFolder(entry.folder.getName());
            try {
                copyFolder(entry.folder.toPath(), copy.toPath());
                WorldEntry copied = new WorldEntry(copy);
                Properties properties = copied.readProperties();
                properties.setProperty("created", Long.toString(System.currentTimeMillis()));
                saveProperties(copy, properties);
                refresh.run();
            } catch(Exception exception) {
                JOptionPane.showMessageDialog(window, "Could not copy world.");
            }
        });

        cancel.addActionListener(event -> {
            onBack.run();
        });

        JPanel buttonRows = new JPanel();
        buttonRows.setOpaque(false);
        buttonRows.setLayout(new BoxLayout(buttonRows, BoxLayout.Y_AXIS));

        JPanel primaryButtons = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        primaryButtons.setOpaque(false);
        primaryButtons.add(play);
        primaryButtons.add(create);

        JPanel secondaryButtons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        secondaryButtons.setOpaque(false);
        secondaryButtons.add(edit);
        secondaryButtons.add(delete);
        secondaryButtons.add(recreate);
        secondaryButtons.add(cancel);

        buttonRows.add(primaryButtons);
        buttonRows.add(Box.createVerticalStrut(8));
        buttonRows.add(secondaryButtons);
        background.add(buttonRows, BorderLayout.SOUTH);
        refresh.run();
        return background;
    }

    private static JButton makeButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("Monospaced", Font.BOLD, 15));
        button.setForeground(Color.WHITE);
        button.setBackground(new Color(100, 100, 100));
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(190, 42));
        Border outer = BorderFactory.createLineBorder(new Color(205, 205, 205), 2);
        Border inner = BorderFactory.createLineBorder(new Color(38, 38, 38), 3);
        button.setBorder(BorderFactory.createCompoundBorder(outer, inner));
        return button;
    }

    private static String safeFolderName(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
    }

    private static File uniqueFolder(String name) {
        File folder = new File(WORLD_DIR, name);
        for(int suffix = 1; folder.exists(); suffix++) {
            folder = new File(WORLD_DIR, name + " (" + suffix + ")");
        }
        return folder;
    }

    private static void saveProperties(File folder, Properties properties) {
        try(FileOutputStream output = new FileOutputStream(new File(folder, "world.properties"))) {
            properties.store(output, "Herecraft world");
        } catch(Exception exception) {
            throw new RuntimeException("Could not save world metadata", exception);
        }
    }

    private static void copyFolder(Path source, Path target) throws Exception {
        try(Stream<Path> paths = Files.walk(source)) {
            for(Path path : paths.toList()) {
                Path destination = target.resolve(source.relativize(path));
                if(Files.isDirectory(path)) {
                    Files.createDirectories(destination);
                } else {
                    Files.copy(path, destination);
                }
            }
        }
    }

    private static void deleteFolder(File folder) {
        File[] children = folder.listFiles();
        if(children != null) {
            for(File child : children) {
                if(child.isDirectory()) deleteFolder(child);
                else child.delete();
            }
        }
        folder.delete();
    }

    private static String formatCreated(long timestamp) {
        if(timestamp <= 0) return "Unknown date";
        return CREATED_FORMAT.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()));
    }

    private static class WorldEntry {
        final File folder;
        final String name;
        final long created;
        final String gameMode;

        WorldEntry(File folder) {
            this.folder = folder;
            Properties properties = readProperties();
            name = properties.getProperty("name", folder.getName());
            created = parseCreated(properties.getProperty("created", "0"));
            gameMode = properties.getProperty("gameMode", "Survival");
        }

        Properties readProperties() {
            Properties properties = new Properties();
            File metadata = new File(folder, "world.properties");
            try(FileInputStream input = new FileInputStream(metadata)) {
                properties.load(input);
            } catch(Exception ignored) {}
            return properties;
        }

        void saveName(String newName) {
            Properties properties = readProperties();
            properties.setProperty("name", newName);
            saveProperties(folder, properties);
        }

        private long parseCreated(String value) {
            try {
                return Long.parseLong(value);
            } catch(NumberFormatException ignored) {
                return 0L;
            }
        }
    }

    private static class WorldRenderer extends JPanel implements ListCellRenderer<WorldEntry> {
        private final JLabel nameLabel = new JLabel();
        private final JLabel detailsLabel = new JLabel();
        private final JPanel emptyImage = new JPanel();

        WorldRenderer() {
            setLayout(new BorderLayout(10, 0));
            setBorder(BorderFactory.createEmptyBorder(5, 7, 5, 7));
            setOpaque(true);

            emptyImage.setPreferredSize(new Dimension(66, 66));
            emptyImage.setBackground(new Color(105, 105, 105));
            add(emptyImage, BorderLayout.WEST);

            JPanel text = new JPanel(new GridLayout(2, 1, 0, 2));
            text.setOpaque(false);
            nameLabel.setFont(new Font("Monospaced", Font.BOLD, 16));
            nameLabel.setForeground(Color.WHITE);
            detailsLabel.setFont(new Font("Monospaced", Font.PLAIN, 13));
            detailsLabel.setForeground(new Color(190, 190, 190));
            text.add(nameLabel);
            text.add(detailsLabel);
            add(text, BorderLayout.CENTER);
        }

        public Component getListCellRendererComponent(JList<? extends WorldEntry> list, WorldEntry entry,
                                                       int index, boolean selected, boolean focused) {
            nameLabel.setText(entry.name);
            detailsLabel.setText("<html>" + entry.folder.getName() + " (" + formatCreated(entry.created) + ")<br>"
                    + entry.gameMode + " Mode, Version: " + Main.GAME_VERSION + "</html>");
            setBackground(selected ? new Color(45, 45, 45) : new Color(0, 0, 0, 190));
            return this;
        }
    }

    private static class DirtPanel extends JPanel {
        private final BufferedImage dirt = loadDirt();

        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if(dirt == null) {
                graphics.setColor(new Color(65, 48, 35));
                graphics.fillRect(0, 0, getWidth(), getHeight());
                return;
            }

            for(int y = 0; y < getHeight(); y += 32) {
                for(int x = 0; x < getWidth(); x += 32) {
                    graphics.drawImage(dirt, x, y, 32, 32, null);
                }
            }
        }

        private static BufferedImage loadDirt() {
            try(InputStream input = WorldSelectMenu.class.getResourceAsStream(
                    "/assets/herecraft/textures/block/dirt.png")) {
                return input == null ? null : ImageIO.read(input);
            } catch(Exception ignored) {
                return null;
            }
        }
    }
}
