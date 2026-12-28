package com.chess.frontend.infrastructure.adapter.in;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;

public final class ChessBoardPanel extends JPanel {

    private static final Color LIGHT_SQUARE = new Color(238, 238, 210);
    private static final Color DARK_SQUARE = new Color(118, 150, 86);
    private static final Color SELECTED_COLOR = new Color(246, 246, 105, 190);
    private static final Color LAST_MOVE_COLOR = new Color(186, 202, 68, 150);
    private static final Color WHITE_OUTLINE = new Color(35, 35, 35);
    private static final Color BLACK_PIECE = new Color(28, 28, 28);

    private final char[][] board = new char[8][8];
    private final String pieceFontFamily;
    private String selectedSquare = "";
    private String lastMoveFrom = "";
    private String lastMoveTo = "";

    public ChessBoardPanel(BiConsumer<String, String> moveHandler) {
        this.pieceFontFamily = resolvePieceFont();
        setPreferredSize(new Dimension(512, 512));
        updateBoard("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR", "", "");
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int squareSize = squareSize();
                int originX = originX(squareSize);
                int originY = originY(squareSize);
                int col = (e.getX() - originX) / squareSize;
                int row = (e.getY() - originY) / squareSize;
                if (e.getX() < originX || e.getY() < originY || col < 0 || col > 7 || row < 0 || row > 7) {
                    return;
                }
                String clicked = "" + (char) ('a' + col) + (8 - row);
                if (selectedSquare.isEmpty()) {
                    if (board[row][col] != '.') {
                        selectedSquare = clicked;
                        repaint();
                    }
                } else if (selectedSquare.equals(clicked)) {
                    selectedSquare = "";
                    repaint();
                } else {
                    String from = selectedSquare;
                    selectedSquare = "";
                    repaint();
                    moveHandler.accept(from, clicked);
                }
            }
        });
    }

    public void updateBoard(String notation, String lastFrom, String lastTo) {
        this.lastMoveFrom = lastFrom == null ? "" : lastFrom;
        this.lastMoveTo = lastTo == null ? "" : lastTo;
        String[] ranks = notation.split("/");
        for (int row = 0; row < 8; row++) {
            int col = 0;
            for (int i = 0; i < ranks[row].length(); i++) {
                char c = ranks[row].charAt(i);
                if (Character.isDigit(c)) {
                    int empty = c - '0';
                    for (int k = 0; k < empty; k++) {
                        board[row][col++] = '.';
                    }
                } else {
                    board[row][col++] = c;
                }
            }
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int size = squareSize();
        int ox = originX(size);
        int oy = originY(size);

        Font pieceFont = new Font(pieceFontFamily, Font.PLAIN, Math.max(20, size * 3 / 4));
        Font labelFont = new Font("SansSerif", Font.BOLD, Math.max(11, size / 5));

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                int x = ox + col * size;
                int y = oy + row * size;
                g2.setColor((row + col) % 2 == 0 ? LIGHT_SQUARE : DARK_SQUARE);
                g2.fillRect(x, y, size, size);

                String square = "" + (char) ('a' + col) + (8 - row);
                if (square.equals(lastMoveFrom) || square.equals(lastMoveTo)) {
                    g2.setColor(LAST_MOVE_COLOR);
                    g2.fillRect(x, y, size, size);
                }
                if (square.equals(selectedSquare)) {
                    g2.setColor(SELECTED_COLOR);
                    g2.fillRect(x, y, size, size);
                }

                char piece = board[row][col];
                if (piece != '.') {
                    String glyph = solidGlyphFor(piece);
                    g2.setFont(pieceFont);
                    FontMetrics fm = g2.getFontMetrics();
                    int tx = x + (size - fm.stringWidth(glyph)) / 2;
                    int ty = y + (size - fm.getHeight()) / 2 + fm.getAscent();
                    if (Character.isUpperCase(piece)) {
                        g2.setColor(WHITE_OUTLINE);
                        g2.drawString(glyph, tx - 1, ty);
                        g2.drawString(glyph, tx + 1, ty);
                        g2.drawString(glyph, tx, ty - 1);
                        g2.drawString(glyph, tx, ty + 1);
                        g2.setColor(Color.WHITE);
                        g2.drawString(glyph, tx, ty);
                    } else {
                        g2.setColor(BLACK_PIECE);
                        g2.drawString(glyph, tx, ty);
                    }
                }

                g2.setFont(labelFont);
                g2.setColor((row + col) % 2 == 0 ? DARK_SQUARE : LIGHT_SQUARE);
                if (col == 0) {
                    g2.drawString(String.valueOf(8 - row), x + 4, y + labelFont.getSize() + 2);
                }
                if (row == 7) {
                    String file = String.valueOf((char) ('a' + col));
                    int fw = g2.getFontMetrics().stringWidth(file);
                    g2.drawString(file, x + size - fw - 4, y + size - 4);
                }
            }
        }
    }

    private int squareSize() {
        return Math.max(32, Math.min(getWidth(), getHeight()) / 8);
    }

    private int originX(int size) {
        return (getWidth() - size * 8) / 2;
    }

    private int originY(int size) {
        return (getHeight() - size * 8) / 2;
    }

    private String resolvePieceFont() {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()
        ));
        String[] preferred = {"Segoe UI Symbol", "Apple Symbols", "DejaVu Sans", "FreeSerif"};
        for (String name : preferred) {
            if (available.contains(name)) {
                return name;
            }
        }
        return "SansSerif";
    }

    private String solidGlyphFor(char piece) {
        return switch (Character.toLowerCase(piece)) {
            case 'k' -> "\u265A";
            case 'q' -> "\u265B";
            case 'r' -> "\u265C";
            case 'b' -> "\u265D";
            case 'n' -> "\u265E";
            case 'p' -> "\u265F";
            default -> "";
        };
    }
}