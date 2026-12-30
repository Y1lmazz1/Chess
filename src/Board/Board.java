package Board;

import Main.Move;
import Pieces.*;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Point2D;
import java.util.ArrayList;

public class Board extends JPanel {
    public int cols = 8;
    public int rows = 8;
    public int titleSize = 80;
    public boolean whiteTurn = true;
    public int selectedCol = -1;
    public int selectedRow = -1;
    public boolean promotionPending = false;
    public int promotionCol = -1;
    public int promotionRow = -1;

    public int lastMoveFromCol = -1;
    public int lastMoveFromRow = -1;
    public int lastMoveToCol = -1;
    public int lastMoveToRow = -1;
    public int enPassantCol = -1;
    public int enPassantRow = -1;

    public java.util.List<int[]> validMoves = new ArrayList<>();
    public java.util.List<Piece> capturedByWhite = new ArrayList<>();
    public java.util.List<Piece> capturedByBlack = new ArrayList<>();
    public java.util.List<String> moveHistory = new ArrayList<>();

    public Piece selectPiece;
    ArrayList<Piece> pieceList = new ArrayList<>();
    public boolean vsAI = true;
    public boolean humanIsWhite = true;
    public boolean aiThinking = false;
    public boolean gameOver = false;
    public boolean isAnimating = false;
    public boolean is3DMode = false;
    private int gameGeneration = 0;

    private javax.swing.Timer animTimer;
    private Piece animatingPiece;
    private Piece animatingRook;
    private Piece fadingCapture;
    private float captureAlpha = 1.0f;

    private Runnable onStateChange;
    private Runnable onNewGameRequested;

    public enum BoardTheme {
        CLASSIC_WOOD("Klasik Ceviz (Ahşap)",
                new Color(240, 217, 181), new Color(168, 114, 72),
                new Color(74, 46, 27), new Color(238, 217, 183),
                new Color(200, 164, 100, 190)),
        OTTOMAN("Osmanlı Satranç Takımı",
                new Color(245, 232, 206), new Color(138, 36, 44),
                new Color(64, 18, 22), new Color(242, 212, 152),
                new Color(218, 168, 78, 210)),
        KNIGHT_MEDIEVAL("Şövalye Satranç Takımı",
                new Color(224, 232, 242), new Color(56, 86, 128),
                new Color(24, 38, 62), new Color(226, 202, 130),
                new Color(212, 175, 55, 200)),
        DIAMOND("Elmas Satranç Takımı",
                new Color(232, 244, 252), new Color(48, 54, 104),
                new Color(18, 20, 44), new Color(196, 232, 255),
                new Color(147, 197, 253, 200)),
        KNITTED("Örgüden Yapılma Takım",
                new Color(248, 238, 218), new Color(182, 112, 82),
                new Color(104, 58, 42), new Color(248, 236, 214),
                new Color(226, 194, 148, 190)),
        WOOD_CARVED("Ağaç Oyma Takım",
                new Color(238, 214, 172), new Color(134, 92, 56),
                new Color(68, 42, 22), new Color(235, 210, 168),
                new Color(196, 154, 96, 180));

        public final String displayName;
        public final Color light;
        public final Color dark;
        public final Color rim;
        public final Color rimText;
        public final Color inlay;

        BoardTheme(String displayName, Color light, Color dark, Color rim, Color rimText, Color inlay) {
            this.displayName = displayName;
            this.light = light;
            this.dark = dark;
            this.rim = rim;
            this.rimText = rimText;
            this.inlay = inlay;
        }
    }

    public BoardTheme currentTheme = BoardTheme.CLASSIC_WOOD;
    Color lightSquareColor = currentTheme.light;
    Color darkSquareColor = currentTheme.dark;
    public Color rimColor = currentTheme.rim;
    public Color rimTextColor = currentTheme.rimText;
    public Color inlayColor = currentTheme.inlay;
    private Runnable onRimThemeChange;

    public Board() {
        setPreferredSize(new Dimension(cols * titleSize, rows * titleSize));
        setupPieces();
    }

    public void setOnStateChange(Runnable onStateChange) {
        this.onStateChange = onStateChange;
    }

    public void setOnNewGameRequested(Runnable onNewGameRequested) {
        this.onNewGameRequested = onNewGameRequested;
    }

    public boolean isHumanTurn() {
        return !gameOver && !isAnimating && (!vsAI || whiteTurn == humanIsWhite);
    }

    public void startGame(boolean vsAI, boolean humanIsWhite) {
        this.vsAI = vsAI;
        this.humanIsWhite = humanIsWhite;
        resetGame();
    }

    public void setOnRimThemeChange(Runnable onRimThemeChange) {
        this.onRimThemeChange = onRimThemeChange;
    }

    public boolean isFlipped() {
        return vsAI && !humanIsWhite;
    }

    public int toViewCol(int col) {
        return isFlipped() ? (cols - 1 - col) : col;
    }

    public int toViewRow(int row) {
        return isFlipped() ? (rows - 1 - row) : row;
    }

    public int gridToPixelX(int col) {
        return toViewCol(col) * titleSize;
    }

    public int gridToPixelY(int row) {
        return toViewRow(row) * titleSize;
    }

    public void set3DMode(boolean is3D) {
        this.is3DMode = is3D;
        if (onRimThemeChange != null) {
            onRimThemeChange.run();
        }
        repaint();
    }

    public int[] pixelToSquare(int mx, int my) {
        int viewCol, viewRow;
        if (!is3DMode) {
            viewCol = mx / titleSize;
            viewRow = my / titleSize;
            if (viewCol < 0 || viewCol >= cols || viewRow < 0 || viewRow >= rows) return null;
        } else {
            double w = cols * titleSize;
            double h = rows * titleSize;
            double topInset = w * 0.14;
            double topY = 46.0;
            double bottomY = h - 48.0;

            double v = (my - topY) / (bottomY - topY);
            if (v < 0.0 || v >= 1.0) return null;
            double lx = topInset * (1.0 - v);
            double rx = w - topInset * (1.0 - v);
            double u = (mx - lx) / (rx - lx);
            if (u < 0.0 || u >= 1.0) return null;
            viewCol = (int) Math.floor(u * cols);
            viewRow = (int) Math.floor(v * rows);
        }
        return new int[]{toViewCol(viewCol), toViewRow(viewRow)};
    }

    private Point2D.Double project3D(double col, double row) {
        double w = cols * titleSize;
        double h = rows * titleSize;
        double topInset = w * 0.14;
        double topY = 46.0;
        double bottomY = h - 48.0;

        double u = col / (double) cols;
        double v = row / (double) rows;
        double y = topY + v * (bottomY - topY);
        double lx = topInset * (1.0 - v);
        double rx = w - topInset * (1.0 - v);
        double x = lx + u * (rx - lx);
        return new Point2D.Double(x, y);
    }

    private Polygon get3DSquarePolygon(int col, int row) {
        Point2D.Double p1 = project3D(col, row);
        Point2D.Double p2 = project3D(col + 1, row);
        Point2D.Double p3 = project3D(col + 1, row + 1);
        Point2D.Double p4 = project3D(col, row + 1);
        return new Polygon(
                new int[]{(int) Math.round(p1.x), (int) Math.round(p2.x), (int) Math.round(p3.x), (int) Math.round(p4.x)},
                new int[]{(int) Math.round(p1.y), (int) Math.round(p2.y), (int) Math.round(p3.y), (int) Math.round(p4.y)},
                4
        );
    }

    public void setBoardTheme(BoardTheme theme) {
        this.currentTheme = theme;
        this.lightSquareColor = theme.light;
        this.darkSquareColor = theme.dark;
        this.rimColor = theme.rim;
        this.rimTextColor = theme.rimText;
        this.inlayColor = theme.inlay;
        if (onRimThemeChange != null) {
            onRimThemeChange.run();
        }
        repaint();
    }

    public void resetGame() {
        if (animTimer != null && animTimer.isRunning()) {
            animTimer.stop();
        }
        isAnimating = false;
        animatingPiece = null;
        animatingRook = null;
        fadingCapture = null;
        gameGeneration++;
        aiThinking = false;
        gameOver = false;
        pieceList.clear();
        capturedByWhite.clear();
        capturedByBlack.clear();
        moveHistory.clear();
        validMoves.clear();
        selectPiece = null;
        selectedCol = -1;
        selectedRow = -1;
        lastMoveFromCol = -1;
        lastMoveFromRow = -1;
        lastMoveToCol = -1;
        lastMoveToRow = -1;
        enPassantCol = -1;
        enPassantRow = -1;
        promotionPending = false;
        promotionCol = -1;
        promotionRow = -1;
        whiteTurn = true;
        setupPieces();
        if (onRimThemeChange != null) {
            onRimThemeChange.run();
        }
        notifyStateChange();
        repaint();
        triggerAIMoveIfNeeded();
    }

    private void notifyStateChange() {
        if (onStateChange != null) {
            onStateChange.run();
        }
    }

    private void setupPieces() {
        // Siyah taşlar
        addPiece(new Rook(this, 0, 0, false));
        addPiece(new Knight(this, 1, 0, false));
        addPiece(new Bishop(this, 2, 0, false));
        addPiece(new Queen(this, 3, 0, false));
        addPiece(new King(this, 4, 0, false));
        addPiece(new Bishop(this, 5, 0, false));
        addPiece(new Knight(this, 6, 0, false));
        addPiece(new Rook(this, 7, 0, false));
        for (int i = 0; i < cols; i++) {
            addPiece(new Pawn(this, i, 1, false));
        }

        // Beyaz taşlar
        addPiece(new Rook(this, 0, 7, true));
        addPiece(new Knight(this, 1, 7, true));
        addPiece(new Bishop(this, 2, 7, true));
        addPiece(new Queen(this, 3, 7, true));
        addPiece(new King(this, 4, 7, true));
        addPiece(new Bishop(this, 5, 7, true));
        addPiece(new Knight(this, 6, 7, true));
        addPiece(new Rook(this, 7, 7, true));
        for (int i = 0; i < cols; i++) {
            addPiece(new Pawn(this, i, 6, true));
        }

        for (Piece p : pieceList) {
            p.xPos = gridToPixelX(p.col);
            p.yPos = gridToPixelY(p.row);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        if (is3DMode) {
            paintBoard3D(g2d);
            return;
        }

        // 1. Kareler (seçilen temaya özel el yapımı doku efekti)
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                boolean isLight = (col + row) % 2 == 0;
                Color baseColor = isLight ? lightSquareColor : darkSquareColor;
                int x = toViewCol(col) * titleSize;
                int y = toViewRow(row) * titleSize;

                g2d.setColor(baseColor);
                g2d.fillRect(x, y, titleSize, titleSize);

                paintSquareTexture(g2d, col, row, x, y, isLight);
            }
        }

        // 2. Son hamle vurgusu
        if (lastMoveFromCol >= 0 && lastMoveFromRow >= 0) {
            g2d.setColor(new Color(246, 246, 105, 130));
            g2d.fillRect(toViewCol(lastMoveFromCol) * titleSize, toViewRow(lastMoveFromRow) * titleSize, titleSize, titleSize);
            g2d.fillRect(toViewCol(lastMoveToCol) * titleSize, toViewRow(lastMoveToRow) * titleSize, titleSize, titleSize);
        }

        // 3. Seçili kare vurgusu
        if (selectedCol >= 0 && selectedRow >= 0) {
            g2d.setColor(new Color(255, 215, 0, 140));
            g2d.fillRect(toViewCol(selectedCol) * titleSize, toViewRow(selectedRow) * titleSize, titleSize, titleSize);
        }

        // 4. Şah durumu vurgusu
        if (isKingInCheck(whiteTurn)) {
            int[] kingPos = getKingPosition(whiteTurn);
            if (kingPos != null) {
                g2d.setColor(new Color(220, 38, 38, 150));
                g2d.fillRect(toViewCol(kingPos[0]) * titleSize, toViewRow(kingPos[1]) * titleSize, titleSize, titleSize);
            }
        }

        // 5. Taşlar (sürüklenen veya animasyondaki taş hariç)
        for (Piece piece : pieceList) {
            if (piece != selectPiece && piece != animatingPiece && piece != animatingRook) {
                piece.draw(g2d);
            }
        }

        // Alınan taşın yumuşak solma animasyonu
        if (fadingCapture != null && captureAlpha > 0.01f) {
            Composite oldComp = g2d.getComposite();
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, captureAlpha));
            fadingCapture.draw(g2d);
            g2d.setComposite(oldComp);
        }

        if (animatingRook != null) {
            animatingRook.draw(g2d);
        }

        // 7. Geçerli hamle göstergeleri (nokta veya halka)
        for (int[] pos : validMoves) {
            int c = pos[0];
            int r = pos[1];
            int vc = toViewCol(c);
            int vr = toViewRow(r);
            Piece target = getPiece(c, r);
            if (target != null) {
                g2d.setColor(new Color(30, 41, 59, 95));
                g2d.setStroke(new BasicStroke(4f));
                int pad = 6;
                g2d.drawOval(vc * titleSize + pad, vr * titleSize + pad, titleSize - pad * 2, titleSize - pad * 2);
            } else {
                g2d.setColor(new Color(30, 41, 59, 80));
                int dotSize = titleSize / 4;
                int offset = (titleSize - dotSize) / 2;
                g2d.fillOval(vc * titleSize + offset, vr * titleSize + offset, dotSize, dotSize);
            }
        }

        // 7. Sürüklenen/seçili veya animasyondaki taş en üstte çizilir
        if (animatingPiece != null) {
            animatingPiece.draw(g2d);
        } else if (selectPiece != null) {
            selectPiece.draw(g2d);
        }
    }

    private void paintBoard3D(Graphics2D g2d) {
        int w = cols * titleSize;
        int h = rows * titleSize;

        // Masa yüzeyi arka planı
        GradientPaint bg = new GradientPaint(0, 0, new Color(28, 32, 38), 0, h, new Color(46, 52, 62));
        g2d.setPaint(bg);
        g2d.fillRect(0, 0, w, h);

        // Dış 3D çerçeve köşeleri (8x8 alandan dışa taşan perspektif çerçeve)
        double rimPad = 0.42;
        Point2D.Double fTL = project3D(-rimPad, -rimPad);
        Point2D.Double fTR = project3D(8 + rimPad, -rimPad);
        Point2D.Double fBR = project3D(8 + rimPad, 8 + rimPad);
        Point2D.Double fBL = project3D(-rimPad, 8 + rimPad);
        int slabH = 22;

        // Masa üzerindeki yumuşak gölge
        Polygon shadowPoly = new Polygon(
                new int[]{(int) fBL.x - 6, (int) fBR.x + 12, (int) fBR.x + 14, (int) fBL.x - 4},
                new int[]{(int) fBL.y + slabH + 2, (int) fBR.y + slabH + 2, (int) fBR.y + slabH + 10, (int) fBL.y + slabH + 10},
                4
        );
        g2d.setColor(new Color(0, 0, 0, 110));
        g2d.fill(shadowPoly);

        // 3D tahta ön kalınlık bloğu
        Polygon frontSlab = new Polygon(
                new int[]{(int) fBL.x, (int) fBR.x, (int) fBR.x, (int) fBL.x},
                new int[]{(int) fBL.y, (int) fBR.y, (int) fBR.y + slabH, (int) fBL.y + slabH},
                4
        );
        GradientPaint slabGrad = new GradientPaint(0, (float) fBL.y, rimColor.darker(),
                0, (float) (fBL.y + slabH), rimColor.darker().darker());
        g2d.setPaint(slabGrad);
        g2d.fill(frontSlab);
        g2d.setColor(new Color(0, 0, 0, 90));
        g2d.draw(frontSlab);

        // 3D üst çerçeve yüzeyi
        Polygon outerRim = new Polygon(
                new int[]{(int) fTL.x, (int) fTR.x, (int) fBR.x, (int) fBL.x},
                new int[]{(int) fTL.y, (int) fTR.y, (int) fBR.y, (int) fBL.y},
                4
        );
        GradientPaint rimGrad = new GradientPaint(0, (float) fTL.y, rimColor.brighter(),
                0, (float) fBL.y, rimColor.darker());
        g2d.setPaint(rimGrad);
        g2d.fill(outerRim);
        g2d.setColor(new Color(255, 255, 255, 45));
        g2d.drawLine((int) fTL.x, (int) fTL.y, (int) fTR.x, (int) fTR.y);

        // 8x8 oyun alanı pirinç/altın iç çerçeve
        Point2D.Double iTL = project3D(0, 0);
        Point2D.Double iTR = project3D(8, 0);
        Point2D.Double iBR = project3D(8, 8);
        Point2D.Double iBL = project3D(0, 8);
        Polygon innerBorder = new Polygon(
                new int[]{(int) iTL.x - 2, (int) iTR.x + 2, (int) iBR.x + 2, (int) iBL.x - 2},
                new int[]{(int) iTL.y - 2, (int) iTR.y - 2, (int) iBR.y + 2, (int) iBL.y + 2},
                4
        );
        g2d.setColor(inlayColor);
        g2d.setStroke(new BasicStroke(2f));
        g2d.draw(innerBorder);

        // 3D çerçeve üzerinde koordinatlar (A-H, 1-8)
        g2d.setColor(rimTextColor);
        g2d.setFont(new Font("Segoe UI", Font.BOLD, 12));
        FontMetrics fm = g2d.getFontMetrics();
        for (int i = 0; i < 8; i++) {
            int colIdx = isFlipped() ? (7 - i) : i;
            int rowNum = isFlipped() ? (i + 1) : (8 - i);
            String cLbl = String.valueOf((char) ('A' + colIdx));
            Point2D.Double botPt = project3D(i + 0.5, 8.23);
            g2d.drawString(cLbl, (int) botPt.x - fm.stringWidth(cLbl) / 2, (int) botPt.y + 4);

            String rLbl = String.valueOf(rowNum);
            Point2D.Double leftPt = project3D(-0.24, i + 0.55);
            g2d.drawString(rLbl, (int) leftPt.x - fm.stringWidth(rLbl) / 2, (int) leftPt.y + 4);
        }

        // Kareler (3D eğim + ince kabartma çizgisi)
        g2d.setStroke(new BasicStroke(1f));
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                boolean isLight = (col + row) % 2 == 0;
                Polygon sqPoly = get3DSquarePolygon(toViewCol(col), toViewRow(row));
                g2d.setColor(isLight ? lightSquareColor : darkSquareColor);
                g2d.fill(sqPoly);
                g2d.setColor(new Color(0, 0, 0, 28));
                g2d.draw(sqPoly);
            }
        }

        // Son hamle vurgusu
        if (lastMoveFromCol >= 0 && lastMoveFromRow >= 0) {
            g2d.setColor(new Color(246, 246, 105, 130));
            g2d.fill(get3DSquarePolygon(toViewCol(lastMoveFromCol), toViewRow(lastMoveFromRow)));
            g2d.fill(get3DSquarePolygon(toViewCol(lastMoveToCol), toViewRow(lastMoveToRow)));
        }

        // Seçili kare
        if (selectedCol >= 0 && selectedRow >= 0) {
            g2d.setColor(new Color(255, 215, 0, 145));
            g2d.fill(get3DSquarePolygon(toViewCol(selectedCol), toViewRow(selectedRow)));
        }

        // Şah vurgusu
        if (isKingInCheck(whiteTurn)) {
            int[] kp = getKingPosition(whiteTurn);
            if (kp != null) {
                g2d.setColor(new Color(220, 38, 38, 155));
                g2d.fill(get3DSquarePolygon(toViewCol(kp[0]), toViewRow(kp[1])));
            }
        }

        // Geçerli hamle göstergeleri
        for (int[] pos : validMoves) {
            int c = pos[0];
            int r = pos[1];
            int vc = toViewCol(c);
            int vr = toViewRow(r);
            Point2D.Double center = project3D(vc + 0.5, vr + 0.5);
            double scale = 0.78 + (vr / 8.0) * 0.22;
            Piece target = getPiece(c, r);
            if (target != null) {
                g2d.setColor(new Color(30, 41, 59, 110));
                g2d.setStroke(new BasicStroke(3.5f));
                int rw = (int) (titleSize * 0.75 * scale);
                int rh = (int) (titleSize * 0.52 * scale);
                g2d.drawOval((int) center.x - rw / 2, (int) center.y - rh / 2, rw, rh);
            } else {
                g2d.setColor(new Color(30, 41, 59, 95));
                int dw = (int) (titleSize * 0.24 * scale);
                int dh = (int) (titleSize * 0.17 * scale);
                g2d.fillOval((int) center.x - dw / 2, (int) center.y - dh / 2, dw, dh);
            }
        }

        // Taşları arkadan öne doğru (row 0 -> 7) çiz
        java.util.List<Piece> sorted = new ArrayList<>(pieceList);
        sorted.sort((a, b) -> Integer.compare(a.yPos, b.yPos));
        for (Piece piece : sorted) {
            if (piece == selectPiece || piece == animatingPiece) continue;
            drawPiece3D(g2d, piece);
        }

        if (fadingCapture != null && captureAlpha > 0.01f) {
            Composite oldComp = g2d.getComposite();
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, captureAlpha));
            drawPiece3D(g2d, fadingCapture);
            g2d.setComposite(oldComp);
        }

        if (animatingPiece != null) {
            drawPiece3D(g2d, animatingPiece);
        } else if (selectPiece != null) {
            // Sürükleniyorsa imleç konumuna göre çiz
            if (selectPiece.xPos != gridToPixelX(selectPiece.col) || selectPiece.yPos != gridToPixelY(selectPiece.row)) {
                int pSize = (int) (titleSize * 0.96);
                PieceRenderer.drawPieceAt(g2d, selectPiece, currentTheme,
                        selectPiece.xPos + (titleSize - pSize) / 2,
                        selectPiece.yPos + (titleSize - pSize) / 2, pSize, true);
            } else {
                drawPiece3D(g2d, selectPiece);
            }
        }
    }

    private void drawPiece3D(Graphics2D g2d, Piece piece) {
        double fCol = piece.xPos / (double) titleSize;
        double fRow = piece.yPos / (double) titleSize;
        Point2D.Double center = project3D(fCol + 0.5, fRow + 0.58);
        double depthScale = 1.05 + Math.max(0.0, Math.min(1.0, fRow / 7.0)) * 0.28;
        int pSize = (int) Math.round(titleSize * depthScale);
        int drawX = (int) Math.round(center.x - pSize / 2.0);
        int drawY = (int) Math.round(center.y - pSize * 0.86);
        PieceRenderer.drawPieceAt(g2d, piece, currentTheme, drawX, drawY, pSize, true);
    }

    private void paintSquareTexture(Graphics2D g2d, int col, int row, int x, int y, boolean isLight) {
        switch (currentTheme) {
            case CLASSIC_WOOD:
            case WOOD_CARVED:
                g2d.setColor(isLight ? new Color(160, 120, 75, 16) : new Color(35, 20, 10, 20));
                for (int gy = 6; gy < titleSize; gy += 9) {
                    int wave = ((col * 7 + row * 13 + gy) % 5) - 2;
                    g2d.drawLine(x + 2, y + gy, x + titleSize - 3, y + gy + wave);
                }
                break;
            case OTTOMAN:
                g2d.setColor(isLight ? new Color(180, 130, 60, 18) : new Color(240, 200, 120, 18));
                g2d.drawRect(x + 4, y + 4, titleSize - 9, titleSize - 9);
                break;
            case KNIGHT_MEDIEVAL:
                g2d.setColor(isLight ? new Color(140, 150, 165, 20) : new Color(220, 230, 245, 18));
                int offset = ((col * 17 + row * 23) % 24);
                g2d.drawLine(x + offset, y, x + titleSize, y + titleSize - offset);
                break;
            case DIAMOND:
                g2d.setColor(isLight ? new Color(100, 170, 230, 16) : new Color(190, 210, 255, 16));
                g2d.drawLine(x + titleSize / 2, y + 6, x + titleSize - 6, y + titleSize / 2);
                g2d.drawLine(x + titleSize - 6, y + titleSize / 2, x + titleSize / 2, y + titleSize - 6);
                g2d.drawLine(x + titleSize / 2, y + titleSize - 6, x + 6, y + titleSize / 2);
                g2d.drawLine(x + 6, y + titleSize / 2, x + titleSize / 2, y + 6);
                break;
            case KNITTED:
                g2d.setColor(isLight ? new Color(180, 145, 100, 22) : new Color(255, 240, 220, 20));
                for (int gy = 8; gy < titleSize; gy += 12) {
                    for (int gx = 6; gx < titleSize - 8; gx += 12) {
                        g2d.drawLine(x + gx, y + gy, x + gx + 5, y + gy + 4);
                        g2d.drawLine(x + gx + 5, y + gy, x + gx, y + gy + 4);
                    }
                }
                break;
        }
    }

    public void addPiece(Piece piece) {
        pieceList.add(piece);
    }

    public Piece getPiece(int col, int row) {
        for (Piece piece : pieceList) {
            if (piece.col == col && piece.row == row) {
                return piece;
            }
        }
        return null;
    }

    public boolean isKingInCheck(boolean isWhite) {
        int[] kingPos = getKingPosition(isWhite);
        if (kingPos == null) return false;
        return isSquareAttacked(kingPos[0], kingPos[1], !isWhite);
    }

    public boolean isValidMove(Move move) {
        if (move.piece == null || move.newCol < 0 || move.newCol >= cols || move.newRow < 0 || move.newRow >= rows) {
            return false;
        }

        if (move.piece.isWhite != whiteTurn) {
            return false;
        }

        if (!move.piece.canMoveTo(move.newCol, move.newRow)) {
            return false;
        }

        Piece target = getPiece(move.newCol, move.newRow);
        if (target != null && target.isWhite == move.piece.isWhite) {
            return false;
        }

        if (!(move.piece instanceof Knight)) {
            if (!isPathClear(move)) {
                return false;
            }
        }

        if (move.piece instanceof King) {
            int colDiff = move.newCol - move.piece.col;
            if (Math.abs(colDiff) == 2) {
                if (colDiff == 2) {
                    if (!((King) move.piece).canCastleShort()) return false;
                } else if (colDiff == -2) {
                    if (!((King) move.piece).canCastleLong()) return false;
                }
            }
        }

        int oldCol = move.piece.col;
        int oldRow = move.piece.row;
        Piece capturedPiece = target;
        boolean isEnPassant = (move.piece instanceof Pawn)
                && target == null
                && move.newCol == enPassantCol
                && move.newRow == enPassantRow
                && Math.abs(move.newCol - oldCol) == 1;
        if (isEnPassant) {
            capturedPiece = getPiece(move.newCol, oldRow);
        }

        move.piece.col = move.newCol;
        move.piece.row = move.newRow;
        if (capturedPiece != null) {
            pieceList.remove(capturedPiece);
        }

        boolean kingInCheck = false;
        int[] kingPos = getKingPosition(move.piece.isWhite);
        if (kingPos != null) {
            kingInCheck = isSquareAttacked(kingPos[0], kingPos[1], !move.piece.isWhite);
        }

        move.piece.col = oldCol;
        move.piece.row = oldRow;
        if (capturedPiece != null) {
            pieceList.add(capturedPiece);
        }

        return !kingInCheck;
    }

    public int[] getKingPosition(boolean isWhite) {
        for (Piece p : pieceList) {
            if (p instanceof King && p.isWhite == isWhite) {
                return new int[]{p.col, p.row};
            }
        }
        return null;
    }

    public boolean isPathClear(Move move) {
        int startCol = move.piece.col;
        int startRow = move.piece.row;
        int endCol = move.newCol;
        int endRow = move.newRow;

        int colStep = Integer.compare(endCol, startCol);
        int rowStep = Integer.compare(endRow, startRow);

        int currentCol = startCol + colStep;
        int currentRow = startRow + rowStep;

        while (currentCol != endCol || currentRow != endRow) {
            if (getPiece(currentCol, currentRow) != null) {
                return false;
            }
            currentCol += colStep;
            currentRow += rowStep;
        }
        return true;
    }

    public void makeMove(Move move) {
        move.capture = getPiece(move.newCol, move.newRow);

        if (move.capture != null && move.capture.isWhite == move.piece.isWhite) {
            move.piece.xPos = gridToPixelX(move.piece.col);
            move.piece.yPos = gridToPixelY(move.piece.row);
            return;
        }

        lastMoveFromCol = move.piece.col;
        lastMoveFromRow = move.piece.row;
        lastMoveToCol = move.newCol;
        lastMoveToRow = move.newRow;

        boolean isEnPassantCapture = (move.piece instanceof Pawn)
                && move.capture == null
                && move.newCol == enPassantCol
                && move.newRow == enPassantRow
                && Math.abs(move.newCol - lastMoveFromCol) == 1;
        if (isEnPassantCapture) {
            move.capture = getPiece(move.newCol, lastMoveFromRow);
        }

        // En passant hedef karesini güncelle
        if (move.piece instanceof Pawn && Math.abs(move.newRow - lastMoveFromRow) == 2) {
            enPassantCol = move.newCol;
            enPassantRow = (lastMoveFromRow + move.newRow) / 2;
        } else {
            enPassantCol = -1;
            enPassantRow = -1;
        }

        Piece castledRook = null;
        int rookStartX = 0, rookStartY = 0, rookEndX = 0, rookEndY = 0;

        if (move.piece instanceof King) {
            int colDiff = move.newCol - move.piece.col;
            if (Math.abs(colDiff) == 2) {
                if (colDiff == 2) {
                    Piece rook = getPiece(7, move.piece.row);
                    if (rook != null) {
                        rookStartX = rook.xPos;
                        rookStartY = rook.yPos;
                        rook.col = 5;
                        rookEndX = gridToPixelX(5);
                        rookEndY = gridToPixelY(move.piece.row);
                        rook.hasMoved = true;
                        castledRook = rook;
                    }
                } else if (colDiff == -2) {
                    Piece rook = getPiece(0, move.piece.row);
                    if (rook != null) {
                        rookStartX = rook.xPos;
                        rookStartY = rook.yPos;
                        rook.col = 3;
                        rookEndX = gridToPixelX(3);
                        rookEndY = gridToPixelY(move.piece.row);
                        rook.hasMoved = true;
                        castledRook = rook;
                    }
                }
            }
        }

        if (move.capture != null) {
            capture(move);
        }

        int startX = move.piece.xPos;
        int startY = move.piece.yPos;
        int targetX = gridToPixelX(move.newCol);
        int targetY = gridToPixelY(move.newRow);

        move.piece.col = move.newCol;
        move.piece.row = move.newRow;
        move.piece.hasMoved = true;

        String fromSq = "" + (char) ('a' + lastMoveFromCol) + (8 - lastMoveFromRow);
        String toSq = "" + (char) ('a' + lastMoveToCol) + (8 - lastMoveToRow);
        moveHistory.add(fromSq + (move.capture != null ? "x" : "-") + toSq);

        boolean moverIsWhite = move.piece.isWhite;
        boolean needsHumanPromo = false;
        if (move.piece instanceof Pawn) {
            if ((move.piece.isWhite && move.newRow == 0) || (!move.piece.isWhite && move.newRow == 7)) {
                promotionPending = true;
                promotionCol = move.newCol;
                promotionRow = move.newRow;
                if (vsAI && moverIsWhite != humanIsWhite) {
                    promotePawn(0);
                } else {
                    needsHumanPromo = true;
                }
            }
        }

        final boolean finalNeedsHumanPromo = needsHumanPromo;
        final Piece capturedForAnim = move.capture;
        final Piece movingPiece = move.piece;
        final Piece finalRook = castledRook;
        final int fRookSX = rookStartX, fRookSY = rookStartY, fRookEX = rookEndX, fRookEY = rookEndY;

        Runnable afterMoveAnim = () -> {
            if (finalNeedsHumanPromo) {
                askPromotion();
            }
            whiteTurn = !whiteTurn;
            notifyStateChange();
            repaint();
            checkGameEnd();
            triggerAIMoveIfNeeded();
        };

        if (startX != targetX || startY != targetY) {
            animateMove(movingPiece, startX, startY, targetX, targetY,
                    finalRook, fRookSX, fRookSY, fRookEX, fRookEY,
                    capturedForAnim, 440, afterMoveAnim);
        } else {
            movingPiece.xPos = targetX;
            movingPiece.yPos = targetY;
            afterMoveAnim.run();
        }
    }

    public void animatePieceReturn(Piece piece) {
        if (piece == null) return;
        int startX = piece.xPos;
        int startY = piece.yPos;
        int targetX = gridToPixelX(piece.col);
        int targetY = gridToPixelY(piece.row);
        if (startX == targetX && startY == targetY) return;
        animateMove(piece, startX, startY, targetX, targetY, null, 0, 0, 0, 0, null, 300, null);
    }

    private void animateMove(Piece piece, int sx, int sy, int tx, int ty,
                             Piece rook, int rsx, int rsy, int rtx, int rty,
                             Piece captured, int durationMs, Runnable onComplete) {
        if (animTimer != null && animTimer.isRunning()) {
            animTimer.stop();
        }
        isAnimating = true;
        animatingPiece = piece;
        animatingRook = rook;
        fadingCapture = captured;
        captureAlpha = 1.0f;

        final int gen = gameGeneration;
        final long startTime = System.currentTimeMillis();

        animTimer = new javax.swing.Timer(16, e -> {
            if (gen != gameGeneration) {
                ((javax.swing.Timer) e.getSource()).stop();
                isAnimating = false;
                animatingPiece = null;
                animatingRook = null;
                fadingCapture = null;
                return;
            }
            float t = Math.min(1.0f, (float) (System.currentTimeMillis() - startTime) / durationMs);
            // Ease-in-out cubic: yumuşak başlangıç ve bitiş
            float ease = (t < 0.5f)
                    ? 4f * t * t * t
                    : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;

            piece.xPos = Math.round(sx + (tx - sx) * ease);
            piece.yPos = Math.round(sy + (ty - sy) * ease);

            if (rook != null) {
                rook.xPos = Math.round(rsx + (rtx - rsx) * ease);
                rook.yPos = Math.round(rsy + (rty - rsy) * ease);
            }

            if (fadingCapture != null) {
                captureAlpha = Math.max(0f, 1.0f - ease);
            }

            repaint();

            if (t >= 1.0f) {
                ((javax.swing.Timer) e.getSource()).stop();
                piece.xPos = tx;
                piece.yPos = ty;
                if (rook != null) {
                    rook.xPos = rtx;
                    rook.yPos = rty;
                }
                isAnimating = false;
                animatingPiece = null;
                animatingRook = null;
                fadingCapture = null;
                repaint();
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });
        animTimer.start();
    }

    public java.util.List<int[]> getAllValidMoves(boolean forWhite) {
        java.util.List<int[]> allMoves = new ArrayList<>();
        for (Piece piece : new ArrayList<>(pieceList)) {
            if (piece.isWhite == forWhite) {
                for (int c = 0; c < cols; c++) {
                    for (int r = 0; r < rows; r++) {
                        Move m = new Move(piece, c, r);
                        if (isValidMove(m)) {
                            allMoves.add(new int[]{piece.col, piece.row, c, r});
                        }
                    }
                }
            }
        }
        return allMoves;
    }

    public void triggerAIMoveIfNeeded() {
        if (gameOver || !vsAI || whiteTurn == humanIsWhite || aiThinking) {
            return;
        }
        final boolean aiColor = whiteTurn;
        final int currentGen = gameGeneration;
        final int[][] snapshot = Main.ChessAI.snapshotBoard(this);
        final java.util.List<int[]> rootMoves = getAllValidMoves(aiColor);

        if (rootMoves.isEmpty()) {
            return;
        }

        aiThinking = true;
        notifyStateChange();

        new SwingWorker<int[], Void>() {
            @Override
            protected int[] doInBackground() {
                long start = System.currentTimeMillis();
                int[] best = Main.ChessAI.chooseBestMove(snapshot, rootMoves, aiColor, 3);
                long elapsed = System.currentTimeMillis() - start;
                if (elapsed < 280) {
                    try {
                        Thread.sleep(280 - elapsed);
                    } catch (InterruptedException ignored) {
                    }
                }
                return best;
            }

            @Override
            protected void done() {
                if (currentGen != gameGeneration || gameOver) {
                    aiThinking = false;
                    return;
                }
                aiThinking = false;
                try {
                    int[] best = get();
                    if (best != null) {
                        Piece p = getPiece(best[0], best[1]);
                        if (p != null && p.isWhite == aiColor) {
                            makeMove(new Move(p, best[2], best[3]));
                        }
                    }
                } catch (Exception ignored) {
                }
                notifyStateChange();
            }
        }.execute();
    }

    public void capture(Move move) {
        pieceList.remove(move.capture);
        if (move.capture.isWhite) {
            capturedByBlack.add(move.capture);
        } else {
            capturedByWhite.add(move.capture);
        }
    }

    public void askPromotion() {
        String[] options = {"Vezir", "Kale", "Fil", "At"};
        int choice = JOptionPane.showOptionDialog(this, "Terfi ettirilecek taşı seçin:",
                "Piyon Terfisi",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                options,
                options[0]);

        if (choice >= 0) {
            promotePawn(choice);
        } else {
            promotePawn(0);
        }
    }

    public void promotePawn(int choice) {
        Piece pawn = getPiece(promotionCol, promotionRow);
        if (pawn != null && pawn instanceof Pawn) {
            pieceList.remove(pawn);

            boolean isWhite = pawn.isWhite;
            Piece newPiece = null;

            switch (choice) {
                case 0: newPiece = new Queen(this, promotionCol, promotionRow, isWhite); break;
                case 1: newPiece = new Rook(this, promotionCol, promotionRow, isWhite); break;
                case 2: newPiece = new Bishop(this, promotionCol, promotionRow, isWhite); break;
                case 3: newPiece = new Knight(this, promotionCol, promotionRow, isWhite); break;
            }

            if (newPiece != null) {
                newPiece.xPos = gridToPixelX(promotionCol);
                newPiece.yPos = gridToPixelY(promotionRow);
                addPiece(newPiece);
            }

            promotionPending = false;
            promotionCol = -1;
            promotionRow = -1;
            notifyStateChange();
            repaint();
        }
    }

    public boolean isSquareAttacked(int col, int row, boolean byWhite) {
        for (Piece piece : new ArrayList<>(pieceList)) {
            if (piece.isWhite != byWhite) continue;

            if (piece instanceof Pawn) {
                int dir = piece.isWhite ? -1 : 1;
                if (Math.abs(col - piece.col) == 1 && row == piece.row + dir) {
                    return true;
                }
            } else if (piece instanceof King) {
                int cd = Math.abs(col - piece.col);
                int rd = Math.abs(row - piece.row);
                if (cd <= 1 && rd <= 1 && !(cd == 0 && rd == 0)) {
                    return true;
                }
            } else if (piece instanceof Knight) {
                if (piece.canMoveTo(col, row)) {
                    return true;
                }
            } else {
                // Rook, Bishop, Queen: hem geometri hem yol açıklığı kontrol edilir
                if (piece.canMoveTo(col, row) && isPathClear(new Move(piece, col, row))) {
                    return true;
                }
            }
        }
        return false;
    }

    public void checkGameEnd() {
        boolean isWhiteTurn = whiteTurn;
        boolean anyValidMove = false;

        for (Piece piece : new ArrayList<>(pieceList)) {
            if (piece.isWhite == isWhiteTurn) {
                for (int col = 0; col < cols; col++) {
                    for (int row = 0; row < rows; row++) {
                        Move move = new Move(piece.col, piece.row, col, row, piece);
                        if (isValidMove(move)) {
                            anyValidMove = true;
                            break;
                        }
                    }
                    if (anyValidMove) break;
                }
            }
            if (anyValidMove) break;
        }

        boolean kingInCheck = isKingInCheck(isWhiteTurn);

        if (!anyValidMove) {
            if (kingInCheck) {
                showGameOver(isWhiteTurn ? "Siyah Kazandı (Şah Mat)" : "Beyaz Kazandı (Şah Mat)");
            } else {
                showGameOver("Berabere (Pat)");
            }
        } else if (isInsufficientMaterial()) {
            showGameOver("Berabere (Yetersiz Materyal)");
        }
    }

    private boolean isInsufficientMaterial() {
        int whiteMinors = 0;
        int blackMinors = 0;
        for (Piece p : pieceList) {
            if (p instanceof Pawn || p instanceof Rook || p instanceof Queen) {
                return false;
            }
            if (p instanceof Knight || p instanceof Bishop) {
                if (p.isWhite) whiteMinors++;
                else blackMinors++;
            }
        }
        return whiteMinors <= 1 && blackMinors <= 1;
    }

    public void showGameOver(String message) {
        gameOver = true;
        String[] options = {"Yeni Oyun", "Kapat"};
        int choice = JOptionPane.showOptionDialog(this, message, "Oyun Bitti",
                JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, options, options[0]);
        if (choice == 0) {
            if (onNewGameRequested != null) {
                onNewGameRequested.run();
            } else {
                resetGame();
            }
        }
    }
}
