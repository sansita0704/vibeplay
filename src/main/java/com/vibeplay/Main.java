package com.vibeplay;

import uk.co.caprica.vlcj.player.base.MediaPlayer;
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter;
import uk.co.caprica.vlcj.player.component.CallbackMediaPlayerComponent;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.util.ArrayList;

public final class Main extends JFrame {
    private static final Color BG = new Color(18, 18, 24), PANEL = new Color(29, 29, 39);
    private static final Color ACCENT = new Color(125, 90, 255), TEXT = new Color(240, 240, 245);
    private final ArrayList<File> playlist = new ArrayList<>();
    private final DefaultListModel<String> playlistModel = new DefaultListModel<>();
    /* Callback rendering works with modern macOS Java, where heavyweight
       embedded AWT surfaces can play audio but fail to paint video. */
    private final CallbackMediaPlayerComponent media = new CallbackMediaPlayerComponent();
    private final JList<String> playlistView = new JList<>(playlistModel);
    private final JSlider progress = new JSlider(0, 1000), volume = new JSlider(0, 100, 70);
    private final JLabel current = new JLabel("00:00"), duration = new JLabel("00:00"), status = new JLabel("Ready to play");
    private final JButton play = button("▶");
    private final Timer timer;
    private int currentIndex = -1;
    private boolean playing, seeking, fullScreen;
    private GraphicsDevice device;

    public Main() {
        super("VibePlay - Desktop Video Player");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE); setSize(1200, 750); setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null); getContentPane().setBackground(BG); setIconImage(createIcon());
        buildUi();
        media.mediaPlayer().events().addMediaPlayerEventListener(new MediaPlayerEventAdapter() {
            @Override public void finished(MediaPlayer player) { SwingUtilities.invokeLater(Main.this::nextVideo); }
            @Override public void error(MediaPlayer player) { SwingUtilities.invokeLater(() -> status.setText("Playback error")); }
        });
        timer = new Timer(500, e -> updateProgress()); timer.start();
        addWindowListener(new WindowAdapter() { @Override public void windowClosing(WindowEvent e) { shutdown(); } });
        shortcuts(); setVisible(true);
    }

    private void buildUi() {
        setLayout(new BorderLayout());
        JPanel header = panel(new BorderLayout(18, 0), 16, 22, 16, 22);
        JLabel title = new JLabel("▶  VibePlay"); title.setFont(new Font("SansSerif", Font.BOLD, 25)); title.setForeground(TEXT);
        JPanel identity = panel(new BorderLayout(0, 2), 0, 0, 0, 0); identity.add(title, BorderLayout.NORTH);
        JLabel tagline = new JLabel("YOUR VIDEO. YOUR VIBE."); tagline.setFont(new Font("SansSerif", Font.BOLD, 10)); tagline.setForeground(new Color(166, 157, 215)); identity.add(tagline, BorderLayout.SOUTH);
        JLabel hint = new JLabel("A calm place for your watchlist"); hint.setForeground(new Color(145, 145, 160)); hint.setFont(new Font("SansSerif", Font.PLAIN, 12));
        JButton open = button("＋  Open Video"); open.addActionListener(e -> openVideo()); header.add(identity, BorderLayout.WEST); header.add(hint, BorderLayout.CENTER); header.add(open, BorderLayout.EAST); add(header, BorderLayout.NORTH);
        JPanel content = panel(new BorderLayout(10, 10), 15, 15, 15, 15); JPanel video = new JPanel(new BorderLayout()); video.setBackground(Color.BLACK); video.add(media.videoSurfaceComponent(), BorderLayout.CENTER); content.add(video, BorderLayout.CENTER); content.add(playlistPanel(), BorderLayout.EAST); add(content, BorderLayout.CENTER); add(controlPanel(), BorderLayout.SOUTH);
    }

    private JPanel playlistPanel() {
        JPanel p = panel(new BorderLayout(5, 10), 16, 14, 16, 14); p.setPreferredSize(new Dimension(286, 0)); p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(55, 55, 72)), new EmptyBorder(16, 14, 16, 14)));
        JLabel label = new JLabel("YOUR PLAYLIST"); label.setForeground(TEXT); label.setFont(new Font("SansSerif", Font.BOLD, 14));
        playlistView.setBackground(PANEL); playlistView.setForeground(TEXT); playlistView.setSelectionBackground(ACCENT); playlistView.setFixedCellHeight(40); playlistView.setFont(new Font("SansSerif", Font.PLAIN, 13));
        JScrollPane scroll = new JScrollPane(playlistView); scroll.setBorder(null); scroll.getViewport().setBackground(PANEL); scroll.getVerticalScrollBar().setUnitIncrement(12);
        JButton add = button("+ Add"), remove = button("Remove"); add.addActionListener(e -> openVideo()); remove.addActionListener(e -> removeVideo());
        JPanel actions = panel(new GridLayout(1, 2, 8, 0), 0, 0, 0, 0); actions.add(add); actions.add(remove); p.add(label, BorderLayout.NORTH); p.add(scroll, BorderLayout.CENTER); p.add(actions, BorderLayout.SOUTH);
        playlistView.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) playVideo(playlistView.getSelectedIndex()); } }); return p;
    }

    private JPanel controlPanel() {
        JPanel outer = panel(new BorderLayout(10, 10), 13, 22, 16, 22); outer.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(52, 52, 68)), new EmptyBorder(13, 22, 16, 22))); current.setForeground(new Color(184, 181, 202)); duration.setForeground(new Color(184, 181, 202)); progress.setBackground(PANEL); progress.setForeground(ACCENT); progress.setBorder(null); progress.addMouseListener(new MouseAdapter() { @Override public void mousePressed(MouseEvent e) { seeking = true; } @Override public void mouseReleased(MouseEvent e) { seek(); seeking = false; } });
        JPanel seek = panel(new BorderLayout(10, 0), 0, 0, 0, 0); seek.add(current, BorderLayout.WEST); seek.add(progress, BorderLayout.CENTER); seek.add(duration, BorderLayout.EAST);
        JPanel buttons = panel(new FlowLayout(FlowLayout.CENTER, 12, 5), 0, 0, 0, 0); JButton previous = button("⏮"), stop = button("■"), next = button("⏭"), full = button("⛶"); previous.addActionListener(e -> previousVideo()); stop.addActionListener(e -> stopVideo()); play.addActionListener(e -> togglePlayPause()); next.addActionListener(e -> nextVideo()); full.addActionListener(e -> toggleFullScreen()); buttons.add(previous); buttons.add(stop); buttons.add(play); buttons.add(next); buttons.add(full);
        JPanel vol = panel(new FlowLayout(FlowLayout.RIGHT, 8, 5), 0, 0, 0, 0); JLabel vl = new JLabel("Volume"); vl.setForeground(TEXT); volume.setPreferredSize(new Dimension(110, 25)); volume.setBackground(PANEL); volume.addChangeListener(e -> media.mediaPlayer().audio().setVolume(volume.getValue())); vol.add(vl); vol.add(volume); JPanel row = panel(new BorderLayout(), 0, 0, 0, 0); row.add(buttons, BorderLayout.CENTER); row.add(vol, BorderLayout.EAST); status.setForeground(Color.LIGHT_GRAY); status.setFont(new Font("SansSerif", Font.PLAIN, 11)); outer.add(seek, BorderLayout.NORTH); outer.add(row, BorderLayout.CENTER); outer.add(status, BorderLayout.SOUTH); return outer;
    }

    private void openVideo() { JFileChooser chooser = new JFileChooser(); chooser.setMultiSelectionEnabled(true); chooser.setFileFilter(new FileNameExtensionFilter("Video Files", "mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "mpeg", "mpg")); if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return; for (File f : chooser.getSelectedFiles()) if (f.isFile() && !playlist.contains(f)) { playlist.add(f); playlistModel.addElement(f.getName()); } if (currentIndex < 0 && !playlist.isEmpty()) playVideo(0); }
    private void playVideo(int index) { if (index < 0 || index >= playlist.size()) return; File f = playlist.get(index); if (!f.isFile()) { error("The selected video file is unavailable."); return; } if (!media.mediaPlayer().media().play(f.getAbsolutePath())) { error("VLC could not start this video."); return; } currentIndex = index; playlistView.setSelectedIndex(index); playing = true; play.setText("Ⅱ"); status.setText("Playing: " + f.getName()); }
    private void togglePlayPause() { if (currentIndex < 0) { if (!playlist.isEmpty()) playVideo(0); return; } if (playing) { media.mediaPlayer().controls().pause(); playing = false; play.setText("▶"); status.setText("Paused"); } else { media.mediaPlayer().controls().play(); playing = true; play.setText("Ⅱ"); status.setText("Playing"); } }
    private void stopVideo() { media.mediaPlayer().controls().stop(); playing = false; play.setText("▶"); progress.setValue(0); current.setText("00:00"); status.setText("Stopped"); }
    private void nextVideo() { if (!playlist.isEmpty()) playVideo((currentIndex + 1 + playlist.size()) % playlist.size()); }
    private void previousVideo() { if (!playlist.isEmpty()) playVideo((currentIndex - 1 + playlist.size()) % playlist.size()); }
    private void removeVideo() { int i = playlistView.getSelectedIndex(); if (i < 0) return; if (i == currentIndex) { stopVideo(); currentIndex = -1; } else if (i < currentIndex) currentIndex--; playlist.remove(i); playlistModel.remove(i); if (playlist.isEmpty()) status.setText("Playlist is empty"); }
    private void updateProgress() { if (!seeking) { long len = media.mediaPlayer().status().length(), time = media.mediaPlayer().status().time(); if (len > 0) { progress.setValue((int) (media.mediaPlayer().status().position() * 1000)); current.setText(format(time)); duration.setText(format(len)); } } }
    private void seek() { if (currentIndex >= 0) media.mediaPlayer().controls().setPosition(progress.getValue() / 1000f); }
    private String format(long ms) { long s = Math.max(0, ms / 1000), m = s / 60; return m >= 60 ? String.format("%02d:%02d:%02d", m / 60, m % 60, s % 60) : String.format("%02d:%02d", m, s % 60); }
    private void toggleFullScreen() { device = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice(); if (!fullScreen) { dispose(); setUndecorated(true); device.setFullScreenWindow(this); fullScreen = true; setVisible(true); } else { device.setFullScreenWindow(null); dispose(); setUndecorated(false); setVisible(true); fullScreen = false; } }
    private void shortcuts() { getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("SPACE"), "toggle"); getRootPane().getActionMap().put("toggle", new AbstractAction() { public void actionPerformed(ActionEvent e) { togglePlayPause(); } }); getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("control O"), "open"); getRootPane().getActionMap().put("open", new AbstractAction() { public void actionPerformed(ActionEvent e) { openVideo(); } }); getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "escape"); getRootPane().getActionMap().put("escape", new AbstractAction() { public void actionPerformed(ActionEvent e) { if (fullScreen) toggleFullScreen(); } }); }
    private void error(String message) { JOptionPane.showMessageDialog(this, message, "VibePlay Error", JOptionPane.ERROR_MESSAGE); }
    private void shutdown() { timer.stop(); media.release(); dispose(); System.exit(0); }
    private static JPanel panel(LayoutManager layout, int top, int left, int bottom, int right) { JPanel p = new JPanel(layout); p.setBackground(PANEL); p.setBorder(new EmptyBorder(top, left, bottom, right)); return p; }
    private static JButton button(String text) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(getBackground());
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g.dispose();
                super.paintComponent(graphics);
            }
            @Override protected void paintBorder(Graphics graphics) { }
        };
        b.setForeground(Color.WHITE); b.setBackground(ACCENT); b.setFocusPainted(false); b.setContentAreaFilled(false); b.setBorderPainted(false);
        b.setFont(new Font("SansSerif", Font.BOLD, 13)); b.setBorder(new EmptyBorder(9, 15, 9, 15));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() { @Override public void mouseEntered(MouseEvent e) { b.setBackground(new Color(147, 116, 255)); } @Override public void mouseExited(MouseEvent e) { b.setBackground(ACCENT); } });
        return b;
    }
    private Image createIcon() { java.awt.image.BufferedImage i = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_ARGB); Graphics2D g = i.createGraphics(); g.setColor(ACCENT); g.fillRoundRect(2, 2, 60, 60, 16, 16); g.setColor(Color.WHITE); g.fillPolygon(new int[]{25,25,45}, new int[]{18,46,32}, 3); g.dispose(); return i; }
    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("VibePlay requires a graphical desktop session. No display was detected.");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                new Main();
            } catch (Exception e) {
                String message = "Unable to initialize VLC. Install VLC Media Player and restart VibePlay.\n\n" + e.getMessage();
                if (GraphicsEnvironment.isHeadless()) System.err.println(message); else JOptionPane.showMessageDialog(null, message, "VLC Initialization Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
