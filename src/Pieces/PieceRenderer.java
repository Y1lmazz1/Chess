package Pieces;

import Board.Board.BoardTheme;

import java.awt.*;
import java.awt.geom.*;

public class PieceRenderer {

    public static void drawPiece(Graphics2D g2, Piece piece, BoardTheme theme, int size) {
        drawPieceAt(g2, piece, theme, piece.xPos, piece.yPos, size, false);
    }

    public static void drawPieceAt(Graphics2D g2, Piece piece, BoardTheme theme,
                                   int drawX, int drawY, int size, boolean is3D) {
        if (is3D) {
            java.awt.image.BufferedImage stlImg = StlRenderer.getRenderedPiece(piece.name, piece.isWhite, theme);
            if (stlImg != null) {
                g2.drawImage(stlImg, drawX, drawY, size, size, null);
                return;
            }
        }
        if (!is3D && theme == BoardTheme.CLASSIC_WOOD && piece.sprite != null) {
            g2.drawImage(piece.sprite, drawX, drawY, size, size, null);
            return;
        }

        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(drawX, drawY);

        double s = size;
        boolean w = piece.isWhite;

        Color fillTop, fillBot, strokeCol, accentCol;
        switch (theme) {
            case OTTOMAN:
                fillTop = w ? new Color(255, 248, 231) : new Color(92, 26, 33);
                fillBot = w ? new Color(224, 198, 148) : new Color(38, 10, 14);
                strokeCol = w ? new Color(110, 72, 28) : new Color(218, 168, 78);
                accentCol = new Color(212, 165, 58);
                break;
            case KNIGHT_MEDIEVAL:
                fillTop = w ? new Color(248, 250, 252) : new Color(62, 74, 92);
                fillBot = w ? new Color(195, 206, 220) : new Color(20, 27, 38);
                strokeCol = w ? new Color(40, 52, 70) : new Color(226, 184, 62);
                accentCol = w ? new Color(37, 99, 235) : new Color(234, 179, 8);
                break;
            case DIAMOND:
                fillTop = w ? new Color(255, 255, 255) : new Color(67, 56, 148);
                fillBot = w ? new Color(165, 224, 250) : new Color(18, 22, 54);
                strokeCol = w ? new Color(14, 116, 144) : new Color(196, 181, 253);
                accentCol = w ? new Color(224, 242, 254) : new Color(139, 92, 246);
                break;
            case KNITTED:
                fillTop = w ? new Color(252, 244, 224) : new Color(102, 78, 68);
                fillBot = w ? new Color(228, 210, 176) : new Color(56, 40, 34);
                strokeCol = w ? new Color(145, 118, 78) : new Color(214, 188, 166);
                accentCol = w ? new Color(185, 150, 102) : new Color(168, 138, 118);
                break;
            case WOOD_CARVED:
            default:
                fillTop = w ? new Color(246, 222, 179) : new Color(112, 76, 48);
                fillBot = w ? new Color(214, 176, 122) : new Color(62, 38, 22);
                strokeCol = w ? new Color(88, 52, 26) : new Color(222, 190, 142);
                accentCol = strokeCol;
                break;
        }

        // Gölge
        if (is3D) {
            g.setColor(new Color(0, 0, 0, 75));
            g.fill(new Ellipse2D.Double(s * 0.22, s * 0.78, s * 0.68, s * 0.16));
            // 3D kaide (alt silindir kalınlığı)
            g.setColor(fillBot.darker());
            g.fill(new Ellipse2D.Double(s * 0.20, s * 0.77, s * 0.60, s * 0.14));
            g.setColor(strokeCol);
            g.setStroke(new BasicStroke((float) (s * 0.025)));
            g.draw(new Ellipse2D.Double(s * 0.20, s * 0.77, s * 0.60, s * 0.14));
        } else {
            g.setColor(new Color(0, 0, 0, 50));
            g.fill(new Ellipse2D.Double(s * 0.18, s * 0.80, s * 0.64, s * 0.12));
        }

        Shape body = buildPieceShape(piece.name, s, theme);

        // Gövde dolgusu (3D modda hacimli soldan-sağa ışıklandırma)
        Paint gp = is3D
                ? new GradientPaint((float) (s * 0.22), (float) (s * 0.20), fillTop.brighter(),
                        (float) (s * 0.78), (float) (s * 0.82), fillBot.darker())
                : new GradientPaint(0, (float) (s * 0.12), fillTop, 0, (float) (s * 0.86), fillBot);
        g.setPaint(gp);
        g.fill(body);

        // Temaya özel iç doku/süsleme
        drawThemeDetails(g, piece.name, s, theme, accentCol, strokeCol, w);

        // Dış çerçeve
        if (theme == BoardTheme.KNITTED) {
            g.setColor(strokeCol);
            g.setStroke(new BasicStroke((float) (s * 0.03), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(body);
            // Örgü dikiş çizgisi
            g.setStroke(new BasicStroke((float) (s * 0.022), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1f, new float[]{(float) (s * 0.05), (float) (s * 0.05)}, 0f));
            g.setColor(accentCol);
            g.draw(body);
        } else {
            g.setColor(strokeCol);
            g.setStroke(new BasicStroke((float) (s * 0.032), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(body);
        }

        g.dispose();
    }

    private static Shape buildPieceShape(String name, double s, BoardTheme theme) {
        Path2D p = new Path2D.Double();
        if (name == null) return p;

        switch (name) {
            case "Pawn":
                // Taban + gövde + baş
                p.moveTo(s * 0.25, s * 0.84);
                p.lineTo(s * 0.75, s * 0.84);
                p.lineTo(s * 0.70, s * 0.74);
                p.quadTo(s * 0.58, s * 0.62, s * 0.58, s * 0.48);
                p.curveTo(s * 0.68, s * 0.44, s * 0.68, s * 0.24, s * 0.50, s * 0.22);
                p.curveTo(s * 0.32, s * 0.24, s * 0.32, s * 0.44, s * 0.42, s * 0.48);
                p.quadTo(s * 0.42, s * 0.62, s * 0.30, s * 0.74);
                p.closePath();
                return p;

            case "Rook":
                // Kale burçlu kule
                p.moveTo(s * 0.22, s * 0.84);
                p.lineTo(s * 0.78, s * 0.84);
                p.lineTo(s * 0.72, s * 0.74);
                p.lineTo(s * 0.66, s * 0.36);
                p.lineTo(s * 0.72, s * 0.30);
                p.lineTo(s * 0.72, s * 0.16);
                p.lineTo(s * 0.61, s * 0.16);
                p.lineTo(s * 0.61, s * 0.24);
                p.lineTo(s * 0.55, s * 0.24);
                p.lineTo(s * 0.55, s * 0.16);
                p.lineTo(s * 0.45, s * 0.16);
                p.lineTo(s * 0.45, s * 0.24);
                p.lineTo(s * 0.39, s * 0.24);
                p.lineTo(s * 0.39, s * 0.16);
                p.lineTo(s * 0.28, s * 0.16);
                p.lineTo(s * 0.28, s * 0.30);
                p.lineTo(s * 0.34, s * 0.36);
                p.lineTo(s * 0.28, s * 0.74);
                p.closePath();
                return p;

            case "Bishop":
                // Fil: sivri kubbeli/kavuklu gövde
                p.moveTo(s * 0.22, s * 0.84);
                p.lineTo(s * 0.78, s * 0.84);
                p.lineTo(s * 0.70, s * 0.74);
                p.quadTo(s * 0.64, s * 0.58, s * 0.62, s * 0.44);
                p.curveTo(s * 0.70, s * 0.32, s * 0.58, s * 0.18, s * 0.50, s * 0.12);
                p.curveTo(s * 0.42, s * 0.18, s * 0.30, s * 0.32, s * 0.38, s * 0.44);
                p.quadTo(s * 0.36, s * 0.58, s * 0.30, s * 0.74);
                p.closePath();
                return p;

            case "Knight":
                // At silüeti
                p.moveTo(s * 0.22, s * 0.84);
                p.lineTo(s * 0.78, s * 0.84);
                p.lineTo(s * 0.72, s * 0.72);
                p.curveTo(s * 0.76, s * 0.44, s * 0.72, s * 0.20, s * 0.48, s * 0.14);
                p.lineTo(s * 0.44, s * 0.22);
                p.lineTo(s * 0.24, s * 0.34);
                p.lineTo(s * 0.26, s * 0.46);
                p.lineTo(s * 0.44, s * 0.44);
                p.quadTo(s * 0.44, s * 0.60, s * 0.28, s * 0.74);
                p.closePath();
                return p;

            case "Queen":
                // Vezir: 5 uçlu taç
                p.moveTo(s * 0.20, s * 0.84);
                p.lineTo(s * 0.80, s * 0.84);
                p.lineTo(s * 0.72, s * 0.72);
                p.lineTo(s * 0.82, s * 0.26);
                p.lineTo(s * 0.66, s * 0.42);
                p.lineTo(s * 0.64, s * 0.18);
                p.lineTo(s * 0.54, s * 0.38);
                p.lineTo(s * 0.50, s * 0.13);
                p.lineTo(s * 0.46, s * 0.38);
                p.lineTo(s * 0.36, s * 0.18);
                p.lineTo(s * 0.34, s * 0.42);
                p.lineTo(s * 0.18, s * 0.26);
                p.lineTo(s * 0.28, s * 0.72);
                p.closePath();
                return p;

            case "King":
            default:
                // Şah: görkemli taç + tepe sembolü
                p.moveTo(s * 0.20, s * 0.84);
                p.lineTo(s * 0.80, s * 0.84);
                p.lineTo(s * 0.73, s * 0.72);
                p.curveTo(s * 0.82, s * 0.48, s * 0.76, s * 0.32, s * 0.60, s * 0.34);
                p.lineTo(s * 0.54, s * 0.26);
                p.lineTo(s * 0.54, s * 0.12);
                p.lineTo(s * 0.46, s * 0.12);
                p.lineTo(s * 0.46, s * 0.26);
                p.lineTo(s * 0.40, s * 0.34);
                p.curveTo(s * 0.24, s * 0.32, s * 0.18, s * 0.48, s * 0.27, s * 0.72);
                p.closePath();
                return p;
        }
    }

    private static void drawThemeDetails(Graphics2D g, String name, double s, BoardTheme theme,
                                         Color accentCol, Color strokeCol, boolean isWhite) {
        g.setStroke(new BasicStroke((float) (s * 0.024), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        if (theme == BoardTheme.OTTOMAN) {
            // Osmanlı hilal ve altın kemer detayı
            g.setColor(accentCol);
            g.drawLine((int) (s * 0.30), (int) (s * 0.74), (int) (s * 0.70), (int) (s * 0.74));
            if ("King".equals(name) || "Bishop".equals(name)) {
                g.drawArc((int) (s * 0.43), (int) (s * 0.05), (int) (s * 0.14), (int) (s * 0.14), 45, 250);
            }
        } else if (theme == BoardTheme.DIAMOND) {
            // Elmas faset çizgileri ve parlama
            g.setColor(isWhite ? new Color(255, 255, 255, 200) : new Color(196, 181, 253, 150));
            g.drawLine((int) (s * 0.50), (int) (s * 0.22), (int) (s * 0.36), (int) (s * 0.72));
            g.drawLine((int) (s * 0.50), (int) (s * 0.22), (int) (s * 0.64), (int) (s * 0.72));
            g.drawLine((int) (s * 0.34), (int) (s * 0.52), (int) (s * 0.66), (int) (s * 0.52));
        } else if (theme == BoardTheme.KNIGHT_MEDIEVAL) {
            // Şövalye zırh/kalkan çizgisi
            g.setColor(accentCol);
            g.drawLine((int) (s * 0.50), (int) (s * 0.36), (int) (s * 0.50), (int) (s * 0.72));
            g.drawLine((int) (s * 0.38), (int) (s * 0.54), (int) (s * 0.62), (int) (s * 0.54));
        } else if (theme == BoardTheme.WOOD_CARVED) {
            // Ağaç oyma iç hatları
            g.setColor(new Color(strokeCol.getRed(), strokeCol.getGreen(), strokeCol.getBlue(), 110));
            g.drawLine((int) (s * 0.32), (int) (s * 0.74), (int) (s * 0.68), (int) (s * 0.74));
            g.drawLine((int) (s * 0.40), (int) (s * 0.52), (int) (s * 0.60), (int) (s * 0.52));
        }
    }
}
