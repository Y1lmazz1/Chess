package Main;

import Board.Board;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Satranç");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new BorderLayout());

            Board board = new Board();
            input mouseInput = new input(board);
            board.addMouseListener(mouseInput);
            board.addMouseMotionListener(mouseInput);

            // Gerçek ahşap çerçeveli satranç tahtası (kenar koordinatlı, yan boşluksuz)
            final int rimSize = 28;
            JPanel boardFrame = new JPanel(new BorderLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g;
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                    int w = getWidth();
                    int h = getHeight();

                    // Dış ahşap çerçeve
                    g2.setColor(board.rimColor);
                    g2.fillRect(0, 0, w, h);

                    // Kare alanının etrafında ince pirinç/altın şerit
                    g2.setColor(board.inlayColor);
                    g2.drawRect(rimSize - 2, rimSize - 2, w - rimSize * 2 + 3, h - rimSize * 2 + 3);

                    // Kenar koordinatları (A-H ve 1-8)
                    g2.setColor(board.rimTextColor);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
                    FontMetrics fm = g2.getFontMetrics();
                    int sq = board.titleSize;

                    for (int i = 0; i < 8; i++) {
                        int colIdx = board.isFlipped() ? (7 - i) : i;
                        int rowNum = board.isFlipped() ? (i + 1) : (8 - i);
                        String colLabel = String.valueOf((char) ('A' + colIdx));
                        int cx = rimSize + i * sq + (sq - fm.stringWidth(colLabel)) / 2;
                        g2.drawString(colLabel, cx, rimSize - 9);
                        g2.drawString(colLabel, cx, h - 9);

                        String rowLabel = String.valueOf(rowNum);
                        int ry = rimSize + i * sq + (sq + fm.getAscent() - fm.getDescent()) / 2;
                        int rxLeft = (rimSize - fm.stringWidth(rowLabel)) / 2;
                        int rxRight = w - rimSize + (rimSize - fm.stringWidth(rowLabel)) / 2;
                        g2.drawString(rowLabel, rxLeft, ry);
                        g2.drawString(rowLabel, rxRight, ry);
                    }
                }
            };
            boardFrame.setBorder(new EmptyBorder(rimSize, rimSize, rimSize, rimSize));
            boardFrame.add(board, BorderLayout.CENTER);
            board.setOnRimThemeChange(boardFrame::repaint);

            Runnable askSideAndStart = () -> {
                String[] options = {"Beyaz ile Oyna", "Siyah ile Oyna", "İki Kişilik"};
                int choice = JOptionPane.showOptionDialog(
                        frame,
                        "Hangi tarafla oynamak istersiniz?",
                        "Oyun Modu Seçimi",
                        JOptionPane.DEFAULT_OPTION,
                        JOptionPane.QUESTION_MESSAGE,
                        null,
                        options,
                        options[0]
                );
                if (choice == 1) {
                    board.startGame(true, false);
                } else if (choice == 2) {
                    board.startGame(false, true);
                } else {
                    board.startGame(true, true);
                }
            };

            board.setOnNewGameRequested(askSideAndStart);

            // Üst menü çubuğu (Oyun & Tema Seçimi)
            JMenuBar menuBar = new JMenuBar();
            JMenu gameMenu = new JMenu("Oyun");
            JMenuItem newGameItem = new JMenuItem("Yeni Oyun");
            newGameItem.addActionListener(e -> askSideAndStart.run());
            JMenuItem exitItem = new JMenuItem("Çıkış");
            exitItem.addActionListener(e -> System.exit(0));
            gameMenu.add(newGameItem);
            gameMenu.addSeparator();
            gameMenu.add(exitItem);

            JMenu themeMenu = new JMenu("Temalar");
            ButtonGroup themeGroup = new ButtonGroup();
            for (Board.BoardTheme theme : Board.BoardTheme.values()) {
                JRadioButtonMenuItem item = new JRadioButtonMenuItem(theme.displayName, theme == board.currentTheme);
                item.addActionListener(e -> board.setBoardTheme(theme));
                themeGroup.add(item);
                themeMenu.add(item);
            }

            JMenu viewMenu = new JMenu("Görünüm");
            ButtonGroup viewGroup = new ButtonGroup();
            JRadioButtonMenuItem view2D = new JRadioButtonMenuItem("2D Düz Görünüm", true);
            JRadioButtonMenuItem view3D = new JRadioButtonMenuItem("3D Perspektif Görünüm", false);
            view2D.addActionListener(e -> board.set3DMode(false));
            view3D.addActionListener(e -> board.set3DMode(true));
            viewGroup.add(view2D);
            viewGroup.add(view3D);
            viewMenu.add(view2D);
            viewMenu.add(view3D);

            menuBar.add(gameMenu);
            menuBar.add(themeMenu);
            menuBar.add(viewMenu);
            frame.setJMenuBar(menuBar);

            frame.add(boardFrame, BorderLayout.CENTER);
            frame.pack();
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            SwingUtilities.invokeLater(askSideAndStart);
        });
    }
}
