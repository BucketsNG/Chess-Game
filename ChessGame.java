import java.awt.*;
import javax.swing.*;

// --- ENUMS & CORE ENGINE ---
enum PieceColor {
    WHITE, BLACK;
    public PieceColor opposite() {
        return this == WHITE ? BLACK : WHITE;
    }
}

abstract class Piece {
    protected PieceColor color;
    protected boolean hasMoved = false;

    public Piece(PieceColor color) { this.color = color; }
    public PieceColor getColor() { return color; }
    public boolean hasMoved() { return hasMoved; }
    public void setMoved(boolean moved) { this.hasMoved = moved; }

    public abstract String getSymbol();
    public abstract boolean isValidMove(int startRow, int startCol, int endRow, int endCol, Board board);
    public abstract Piece clonePiece();
}

// --- PIECE IMPLEMENTATIONS ---
class Pawn extends Piece {
    public Pawn(PieceColor color) { super(color); }
    @Override public String getSymbol() { return color == PieceColor.WHITE ? "♙" : "♟"; }
    @Override public Piece clonePiece() { Pawn c = new Pawn(this.color); c.setMoved(this.hasMoved()); return c; }

    @Override
    public boolean isValidMove(int startRow, int startCol, int endRow, int endCol, Board board) {
        Piece[][] grid = board.getGrid();
        int direction = (color == PieceColor.WHITE) ? -1 : 1;
        int startRowDefault = (color == PieceColor.WHITE) ? 6 : 1;

        if (startCol == endCol && endRow == startRow + direction && grid[endRow][endCol] == null) {
            return true;
        }
        if (startCol == endCol && startRow == startRowDefault && endRow == startRow + 2 * direction) {
            if (grid[startRow + direction][endCol] == null && grid[endRow][endCol] == null) {
                return true;
            }
        }
        if (Math.abs(startCol - endCol) == 1 && endRow == startRow + direction) {
            if (grid[endRow][endCol] != null && grid[endRow][endCol].getColor() != this.color) {
                return true;
            }
            if (endRow == board.getEnPassantRow() && endCol == board.getEnPassantCol()) {
                return true;
            }
        }
        return false;
    }
}

class Rook extends Piece {
    public Rook(PieceColor color) { super(color); }
    @Override public String getSymbol() { return color == PieceColor.WHITE ? "♖" : "♜"; }
    @Override public Piece clonePiece() { Rook c = new Rook(this.color); c.setMoved(hasMoved()); return c; }

    @Override
    public boolean isValidMove(int startRow, int startCol, int endRow, int endCol, Board board) {
        if (startRow != endRow && startCol != endCol) return false;
        return board.isPathClear(startRow, startCol, endRow, endCol);
    }
}

class Knight extends Piece {
    public Knight(PieceColor color) { super(color); }
    @Override public String getSymbol() { return color == PieceColor.WHITE ? "♘" : "♞"; }
    @Override public Piece clonePiece() { Knight c = new Knight(this.color); c.setMoved(hasMoved()); return c; }

    @Override
    public boolean isValidMove(int startRow, int startCol, int endRow, int endCol, Board board) {
        int rDiff = Math.abs(startRow - endRow);
        int cDiff = Math.abs(startCol - endCol);
        return (rDiff == 2 && cDiff == 1) || (rDiff == 1 && cDiff == 2);
    }
}

class Bishop extends Piece {
    public Bishop(PieceColor color) { super(color); }
    @Override public String getSymbol() { return color == PieceColor.WHITE ? "♗" : "♝"; }
    @Override public Piece clonePiece() { Bishop c = new Bishop(this.color); c.setMoved(hasMoved()); return c; }

    @Override
    public boolean isValidMove(int startRow, int startCol, int endRow, int endCol, Board board) {
        if (Math.abs(startRow - endRow) != Math.abs(startCol - endCol)) return false;
        return board.isPathClear(startRow, startCol, endRow, endCol);
    }
}

class Queen extends Piece {
    public Queen(PieceColor color) { super(color); }
    @Override public String getSymbol() { return color == PieceColor.WHITE ? "♕" : "♛"; }
    @Override public Piece clonePiece() { Queen c = new Queen(this.color); c.setMoved(hasMoved()); return c; }

    @Override
    public boolean isValidMove(int startRow, int startCol, int endRow, int endCol, Board board) {
        if (startRow != endRow && startCol != endCol && Math.abs(startRow - endRow) != Math.abs(startCol - endCol)) return false;
        return board.isPathClear(startRow, startCol, endRow, endCol);
    }
}

class King extends Piece {
    public King(PieceColor color) { super(color); }
    @Override public String getSymbol() { return color == PieceColor.WHITE ? "♔" : "♚"; }
    @Override public Piece clonePiece() { King c = new King(this.color); c.setMoved(hasMoved()); return c; }

    @Override
    public boolean isValidMove(int startRow, int startCol, int endRow, int endCol, Board board) {
        int rDiff = Math.abs(startRow - endRow);
        int cDiff = Math.abs(startCol - endCol);
        
        if (rDiff <= 1 && cDiff <= 1) return true;

        if (!hasMoved() && rDiff == 0 && cDiff == 2) {
            if (board.isInCheck(color)) return false;

            if (endCol == 6) {
                Piece r = board.getPiece(startRow, 7);
                if (r instanceof Rook && !r.hasMoved() && board.isPathClear(startRow, 4, startRow, 7)) {
                    return !board.isSquareAttacked(startRow, 5, color.opposite());
                }
            }
            if (endCol == 2) {
                Piece r = board.getPiece(startRow, 0);
                if (r instanceof Rook && !r.hasMoved() && board.isPathClear(startRow, 4, startRow, 0)) {
                    return !board.isSquareAttacked(startRow, 3, color.opposite()) && 
                           !board.isSquareAttacked(startRow, 2, color.opposite());
                }
            }
        }
        return false;
    }
}

// --- BOARD STATE ENGINE ---
class Board {
    private Piece[][] grid;
    private int enPassantRow = -1;
    private int enPassantCol = -1;
    private ChessGame UIController; // Reference wrapper to trigger custom promotion choice UI dialog panels

    public Board() {
        grid = new Piece[8][8];
        setupBoard();
    }

    public Board(Piece[][] customGrid, int epRow, int epCol) {
        this.grid = new Piece[8][8];
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (customGrid[r][c] != null) this.grid[r][c] = customGrid[r][c].clonePiece();
            }
        }
        this.enPassantRow = epRow;
        this.enPassantCol = epCol;
    }

    public void setUIController(ChessGame ui) { this.UIController = ui; }
    public Piece[][] getGrid() { return grid; }
    public Piece getPiece(int r, int c) { return grid[r][c]; }
    public int getEnPassantRow() { return enPassantRow; }
    public int getEnPassantCol() { return enPassantCol; }

    private void setupBoard() {
        grid[0][0] = new Rook(PieceColor.BLACK);  grid[0][1] = new Knight(PieceColor.BLACK);
        grid[0][2] = new Bishop(PieceColor.BLACK);grid[0][3] = new Queen(PieceColor.BLACK);
        grid[0][4] = new King(PieceColor.BLACK);  grid[0][5] = new Bishop(PieceColor.BLACK);
        grid[0][6] = new Knight(PieceColor.BLACK);grid[0][7] = new Rook(PieceColor.BLACK);
        for(int i=0; i<8; i++) grid[1][i] = new Pawn(PieceColor.BLACK);

        for(int i=0; i<8; i++) grid[6][i] = new Pawn(PieceColor.WHITE);
        grid[7][0] = new Rook(PieceColor.WHITE);  grid[7][1] = new Knight(PieceColor.WHITE);
        grid[7][2] = new Bishop(PieceColor.WHITE);grid[7][3] = new Queen(PieceColor.WHITE);
        grid[7][4] = new King(PieceColor.WHITE);  grid[7][5] = new Bishop(PieceColor.WHITE);
        grid[7][6] = new Knight(PieceColor.WHITE);grid[7][7] = new Rook(PieceColor.WHITE);
    }

    public boolean executeMove(int sR, int sC, int eR, int eC, boolean realMove) {
        Piece actor = grid[sR][sC];
        if (actor == null) return false;

        if (!actor.isValidMove(sR, sC, eR, eC, this)) return false;
        if (grid[eR][eC] != null && grid[eR][eC].getColor() == actor.getColor()) return false;

        Board simulatedBoard = new Board(this.grid, this.enPassantRow, this.enPassantCol);
        simulatedBoard.applyRawMove(sR, sC, eR, eC);
        if (simulatedBoard.isInCheck(actor.getColor())) return false;

        if (realMove) {
            if (actor instanceof King && Math.abs(sC - eC) == 2) {
                if (eC == 6) { 
                    grid[sR][5] = grid[sR][7]; grid[sR][7] = null; grid[sR][5].setMoved(true);
                } else if (eC == 2) { 
                    grid[sR][3] = grid[sR][0]; grid[sR][0] = null; grid[sR][3].setMoved(true);
                }
            }

            if (actor instanceof Pawn && eR == enPassantRow && eC == enPassantCol) {
                int captureRow = (actor.getColor() == PieceColor.WHITE) ? eR + 1 : eR - 1;
                grid[captureRow][eC] = null;
            }

            applyRawMove(sR, sC, eR, eC);
            actor.setMoved(true);

            if (actor instanceof Pawn && Math.abs(sR - eR) == 2) {
                enPassantRow = (sR + eR) / 2;
                enPassantCol = sC;
            } else {
                enPassantRow = -1;
                enPassantCol = -1;
            }

            // Advanced Pawn Promotion Interactive Selection
            if (actor instanceof Pawn && (eR == 0 || eR == 7)) {
                if (UIController != null) {
                    grid[eR][eC] = UIController.getUserPromotionChoice(actor.getColor());
                } else {
                    grid[eR][eC] = new Queen(actor.getColor()); // Fallback fallback safety measure
                }
            }
        }
        return true;
    }

    private void applyRawMove(int sR, int sC, int eR, int eC) {
        grid[eR][eC] = grid[sR][sC];
        grid[sR][sC] = null;
    }

    public boolean isPathClear(int sR, int sC, int eR, int eC) {
        int rStep = Integer.compare(eR, sR);
        int cStep = Integer.compare(eC, sC);
        int r = sR + rStep;
        int c = sC + cStep;
        while (r != eR || c != eC) {
            if (grid[r][c] != null) return false;
            r += rStep; c += cStep;
        }
        return true;
    }

    public boolean isSquareAttacked(int targetRow, int targetCol, PieceColor attackerColor) {
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece p = grid[r][c];
                if (p != null && p.getColor() == attackerColor) {
                    if (p instanceof King) {
                        if (Math.abs(r - targetRow) <= 1 && Math.abs(c - targetCol) <= 1) return true;
                    } else if (p.isValidMove(r, c, targetRow, targetCol, this)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean isInCheck(PieceColor team) {
        int kingR = -1, kingC = -1;
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (grid[r][c] instanceof King && grid[r][c].getColor() == team) {
                    kingR = r; kingC = c; break;
                }
            }
        }
        if (kingR == -1) return false;
        return isSquareAttacked(kingR, kingC, team.opposite());
    }

    public boolean hasAnyLegalMoves(PieceColor team) {
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece p = grid[r][c];
                if (p != null && p.getColor() == team) {
                    for (int tR = 0; tR < 8; tR++) {
                        for (int tC = 0; tC < 8; tC++) {
                            if (executeMove(r, c, tR, tC, false)) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }
}

// --- MAIN GRAPHICAL INTERFACE WRAPPER ---
public class ChessGame extends JFrame {
    private Board board;
    private JButton[][] buttons;
    private PieceColor currentTurn;
    
    private JLabel statusLabel;
    private JLabel whiteTimerLabel;
    private JLabel blackTimerLabel;

    private int selectedRow = -1;
    private int selectedCol = -1;

    // Timer Variables
    private Timer gameClock;
    private int whiteTimeRemaining; // Stored in total remaining seconds
    private int blackTimeRemaining;
    private boolean useTimer = false;

    public ChessGame() {
        // Prompt user if they want a timed match before starting UI rendering
        int reply = JOptionPane.showConfirmDialog(null, "Would you like to play with a 5-Minute Timer?", "Chess Setup Menu", JOptionPane.YES_NO_OPTION);
        if (reply == JOptionPane.YES_OPTION) {
            useTimer = true;
            whiteTimeRemaining = 300; // 5 minutes * 60 seconds
            blackTimeRemaining = 300;
        }

        board = new Board();
        board.setUIController(this); // link backward tracking controller
        buttons = new JButton[8][8];
        currentTurn = PieceColor.WHITE;

        setTitle("Complete Engine Chess (Enhanced Options)");
        setSize(700, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Dynamic Header Panel managing status updates and timers side-by-side
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new Color(230, 230, 230));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        statusLabel = new JLabel("White's Turn", SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        topPanel.add(statusLabel, BorderLayout.CENTER);

        if (useTimer) {
            whiteTimerLabel = new JLabel("White Time: 05:00", SwingConstants.LEFT);
            blackTimerLabel = new JLabel("Black Time: 05:00", SwingConstants.RIGHT);
            whiteTimerLabel.setFont(new Font("Monospaced", Font.BOLD, 16));
            blackTimerLabel.setFont(new Font("Monospaced", Font.BOLD, 16));
            
            topPanel.add(whiteTimerLabel, BorderLayout.WEST);
            topPanel.add(blackTimerLabel, BorderLayout.EAST);
            
            initializeGameClock();
        }

        add(topPanel, BorderLayout.NORTH);

        JPanel boardPanel = new JPanel(new GridLayout(8, 8));
        initializeButtons(boardPanel);
        add(boardPanel, BorderLayout.CENTER);

        updateBoardUI();
        setLocationRelativeTo(null);
        setVisible(true);

        if (useTimer) {
            gameClock.start();
        }
    }

    private void initializeButtons(JPanel boardPanel) {
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                buttons[r][c] = new JButton();
                buttons[r][c].setFont(new Font("Serif", Font.PLAIN, 44));
                buttons[r][c].setFocusPainted(false);
                
                if ((r + c) % 2 == 0) {
                    buttons[r][c].setBackground(new Color(240, 217, 181));
                } else {
                    buttons[r][c].setBackground(new Color(181, 136, 99));
                }

                final int currentRow = r;
                final int currentCol = c;
                buttons[r][c].addActionListener(e -> handleSquareClick(currentRow, currentCol));
                boardPanel.add(buttons[r][c]);
            }
        }
    }

    private void initializeGameClock() {
        gameClock = new Timer(1000, e -> {
            if (currentTurn == PieceColor.WHITE) {
                whiteTimeRemaining--;
                whiteTimerLabel.setText(String.format("White Time: %02d:%02d", whiteTimeRemaining / 60, whiteTimeRemaining % 60));
                if (whiteTimeRemaining <= 0) {
                    triggerTimeOutLoseCondition(PieceColor.WHITE);
                }
            } else {
                blackTimeRemaining--;
                blackTimerLabel.setText(String.format("Black Time: %02d:%02d", blackTimeRemaining / 60, blackTimeRemaining % 60));
                if (blackTimeRemaining <= 0) {
                    triggerTimeOutLoseCondition(PieceColor.BLACK);
                }
            }
        });
    }

    private void triggerTimeOutLoseCondition(PieceColor losingTeam) {
        gameClock.stop();
        statusLabel.setText("TIME OUT! " + losingTeam.opposite() + " wins!");
        JOptionPane.showMessageDialog(this, "Game Over! " + losingTeam + " ran out of time!");
        disableBoardClicks();
    }

    // Displays alternative item prompt mapping selections cleanly
    public Piece getUserPromotionChoice(PieceColor pawnColor) {
        String[] choices = {"Queen", "Rook", "Bishop", "Knight"};
        int option = JOptionPane.showOptionDialog(this, 
                "Choose piece type to promote your Pawn into:", 
                "Pawn Promotion Option Menu", 
                JOptionPane.DEFAULT_OPTION, 
                JOptionPane.QUESTION_MESSAGE, 
                null, choices, choices[0]);

        switch (option) {
            case 1:  return new Rook(pawnColor);
            case 2:  return new Bishop(pawnColor);
            case 3:  return new Knight(pawnColor);
            default: return new Queen(pawnColor); // Default configuration mapping fallbacks back into Queen
        }
    }

    private void handleSquareClick(int r, int c) {
        if (selectedRow == -1 && selectedCol == -1) {
            Piece p = board.getPiece(r, c);
            if (p != null && p.getColor() == currentTurn) {
                selectedRow = r; selectedCol = c;
                buttons[r][c].setBorder(BorderFactory.createLineBorder(Color.RED, 4));
            }
        } else {
            Piece targetedPiece = board.getPiece(r, c);
            if (targetedPiece != null && targetedPiece.getColor() == currentTurn) {
                clearBorders();
                selectedRow = r; selectedCol = c;
                buttons[r][c].setBorder(BorderFactory.createLineBorder(Color.RED, 4));
                return;
            }

            boolean moved = board.executeMove(selectedRow, selectedCol, r, c, true);
            clearBorders();
            selectedRow = -1; selectedCol = -1;

            if (moved) {
                currentTurn = currentTurn.opposite();
                evaluateGameState();
            }
            updateBoardUI();
        }
    }

    private void evaluateGameState() {
        boolean inCheck = board.isInCheck(currentTurn);
        boolean movesAvailable = board.hasAnyLegalMoves(currentTurn);

        if (inCheck && !movesAvailable) {
            if (useTimer) gameClock.stop();
            statusLabel.setText("CHECKMATE! " + currentTurn.opposite() + " wins!");
            JOptionPane.showMessageDialog(this, "Game Over! Checkmate!");
            disableBoardClicks();
        } else if (!inCheck && !movesAvailable) {
            if (useTimer) gameClock.stop();
            statusLabel.setText("STALEMATE! The game is a draw.");
            JOptionPane.showMessageDialog(this, "Game Over! Stalemate!");
            disableBoardClicks();
        } else if (inCheck) {
            statusLabel.setText(currentTurn + "'s Turn [IN CHECK]");
        } else {
            statusLabel.setText(currentTurn + "'s Turn");
        }
    }

    private void disableBoardClicks() {
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                for (java.awt.event.ActionListener al : buttons[r][c].getActionListeners()) {
                    buttons[r][c].removeActionListener(al);
                }
            }
        }
    }

    private void clearBorders() {
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                buttons[r][c].setBorder(UIManager.getBorder("Button.border"));
            }
        }
    }

    private void updateBoardUI() {
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece p = board.getPiece(r, c);
                buttons[r][c].setText(p != null ? p.getSymbol() : "");
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ChessGame::new);
    }
}