import java.awt.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import javax.swing.*;

/**
 * Tic-Tac-Toe (offline 2-player) using Java Swing.
 *
 * Structure (matches the workflow in your presentation):
 *   TicTacToe  -> entry point (also starts the server: java TicTacToe server [port])
 *   MainMenu   -> Start + Player Setup (names) + Exit
 *   GameWindow -> GUI, event handling, score tracking
 *   Board      -> game state + win/draw logic (encapsulated, no GUI code)
 */
public class TicTacToe {
    public static void main(String[] args) throws IOException {
        // "java TicTacToe server [port]" -> run the game server (online mode)
        // "java TicTacToe"         -> run the game (menu)
        if (args.length > 0 && args[0].equalsIgnoreCase("server")) {
            int port = GameServer.DEFAULT_PORT;
            if (args.length > 1) port = Integer.parseInt(args[1]);
            else if (System.getenv("PORT") != null) port = Integer.parseInt(System.getenv("PORT"));
            GameServer.start(port);
            return;
        }
        SwingUtilities.invokeLater(() -> new MainMenu().setVisible(true));
    }
}

/* ------------------------------------------------------------------ */
/*  BOARD / GAME STATE  (pure logic - no Swing here)                  */
/* ------------------------------------------------------------------ */
class Board {
    private static final int SIZE = 3;
    private static final int[][][] LINES = {
        {{0,0},{0,1},{0,2}}, {{1,0},{1,1},{1,2}}, {{2,0},{2,1},{2,2}}, // rows
        {{0,0},{1,0},{2,0}}, {{0,1},{1,1},{2,1}}, {{0,2},{1,2},{2,2}}, // columns
        {{0,0},{1,1},{2,2}}, {{0,2},{1,1},{2,0}}                        // diagonals
    };

    private final char[][] cells = new char[SIZE][SIZE];
    private int moves;

    Board() { reset(); }

    void reset() {
        for (char[] row : cells) Arrays.fill(row, ' ');
        moves = 0;
    }

    /** Validate Move + Update Board. Returns false if the cell is already taken. */
    boolean place(int r, int c, char mark) {
        if (r < 0 || r >= SIZE || c < 0 || c >= SIZE) {
            throw new IllegalArgumentException("Cell out of range: " + r + "," + c);
        }
        if (cells[r][c] != ' ') return false;
        cells[r][c] = mark;
        moves++;
        return true;
    }

    /** Returns the 3 winning cells for this mark, or null if no win. */
    int[][] winningLine(char mark) {
        for (int[][] line : LINES) {
            if (cells[line[0][0]][line[0][1]] == mark
             && cells[line[1][0]][line[1][1]] == mark
             && cells[line[2][0]][line[2][1]] == mark) {
                return line;
            }
        }
        return null;
    }

    boolean isFull() { return moves == SIZE * SIZE; }

    char get(int r, int c) { return cells[r][c]; }

    /** Take a move back (used by the AI while it looks ahead). */
    void undo(int r, int c) {
        if (cells[r][c] != ' ') { cells[r][c] = ' '; moves--; }
    }
}

/* ------------------------------------------------------------------ */
/*  AI OPPONENT  (Easy = random, Medium = win/block, Hard = minimax) */
/* ------------------------------------------------------------------ */
class AIPlayer {
    private static final Random RND = new Random();

    /** level: 0 = Easy, 1 = Medium, 2 = Hard. Returns {row, col}. */
    static int[] chooseMove(Board b, char me, int level) {
        char opp = (me == 'X') ? 'O' : 'X';
        if (level == 0) return randomMove(b);
        if (level == 1) {
            int[] m = findWinningMove(b, me);          // 1. win if I can
            if (m == null) m = findWinningMove(b, opp); // 2. otherwise block the opponent
            if (m != null) return m;
            if (b.get(1, 1) == ' ') return new int[]{1, 1}; // 3. take the centre
            return randomMove(b);                       // 4. anything else
        }
        return bestMove(b, me, opp);                    // Hard: minimax, never loses
    }

    private static ArrayList<int[]> emptyCells(Board b) {
        ArrayList<int[]> cells = new ArrayList<>();
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 3; c++)
                if (b.get(r, c) == ' ') cells.add(new int[]{r, c});
        return cells;
    }

    private static int[] randomMove(Board b) {
        ArrayList<int[]> e = emptyCells(b);
        return e.get(RND.nextInt(e.size()));
    }

    private static int[] findWinningMove(Board b, char mark) {
        for (int[] cell : emptyCells(b)) {
            b.place(cell[0], cell[1], mark);
            boolean wins = b.winningLine(mark) != null;
            b.undo(cell[0], cell[1]);
            if (wins) return cell;
        }
        return null;
    }

    /** Minimax: try every move, assume both sides play perfectly, pick the best. */
    private static int[] bestMove(Board b, char me, char opp) {
        int bestScore = Integer.MIN_VALUE;
        ArrayList<int[]> best = new ArrayList<>();
        for (int[] cell : emptyCells(b)) {
            b.place(cell[0], cell[1], me);
            int score = minimax(b, false, me, opp, 1);
            b.undo(cell[0], cell[1]);
            if (score > bestScore) { bestScore = score; best.clear(); best.add(cell); }
            else if (score == bestScore) best.add(cell);
        }
        return best.get(RND.nextInt(best.size()));
    }

    private static int minimax(Board b, boolean aiTurn, char me, char opp, int depth) {
        if (b.winningLine(me) != null) return 10 - depth;    // faster wins score higher
        if (b.winningLine(opp) != null) return depth - 10;   // slower losses score higher
        if (b.isFull()) return 0;
        int best = aiTurn ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        for (int[] cell : emptyCells(b)) {
            b.place(cell[0], cell[1], aiTurn ? me : opp);
            int score = minimax(b, !aiTurn, me, opp, depth + 1);
            b.undo(cell[0], cell[1]);
            best = aiTurn ? Math.max(best, score) : Math.min(best, score);
        }
        return best;
    }
}

/* ------------------------------------------------------------------ */
/*  MAIN MENU + PLAYER SETUP                                          */
/* ------------------------------------------------------------------ */
class MainMenu extends JFrame {
    MainMenu() {
        super("Tic-Tac-Toe");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(GameWindow.BG);
        root.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        JLabel title = new JLabel("TIC-TAC-TOE");
        title.setFont(new Font("SansSerif", Font.BOLD, 36));
        title.setForeground(GameWindow.O_COL);
        title.setAlignmentX(CENTER_ALIGNMENT);

        JTextField nameX = new JTextField("Player X", 14);
        JTextField nameO = new JTextField("Player O", 14);

        JButton start = new JButton("Play with Friend (Offline)");
        JButton vsAi = new JButton("Play vs Computer");
        JButton online = new JButton("Play Online");
        JButton exit = new JButton("Exit");
        start.setAlignmentX(CENTER_ALIGNMENT);
        online.setAlignmentX(CENTER_ALIGNMENT);
        vsAi.setAlignmentX(CENTER_ALIGNMENT);
        exit.setAlignmentX(CENTER_ALIGNMENT);
        vsAi.addActionListener(e -> openVsComputer(
                nameX.getText().trim().isEmpty() ? "Player" : nameX.getText().trim()));
        online.addActionListener(e -> openOnline());

        start.addActionListener(e -> {
            String x = nameX.getText().trim().isEmpty() ? "Player X" : nameX.getText().trim();
            String o = nameO.getText().trim().isEmpty() ? "Player O" : nameO.getText().trim();
            new GameWindow(x, o).setVisible(true);
            dispose();
        });
        exit.addActionListener(e -> System.exit(0));

        root.add(title);
        root.add(Box.createVerticalStrut(20));
        root.add(labelled("Player X name:", nameX));
        root.add(Box.createVerticalStrut(8));
        root.add(labelled("Player O name:", nameO));
        root.add(Box.createVerticalStrut(20));
        root.add(start);
        root.add(Box.createVerticalStrut(8));
        root.add(vsAi);
        root.add(Box.createVerticalStrut(8));
        root.add(online);
        root.add(Box.createVerticalStrut(8));
        root.add(exit);

        setContentPane(root);
        pack();
        setLocationRelativeTo(null);
    }

    private void openVsComputer(String playerName) {
        String[] levels = {"Easy", "Medium", "Hard (unbeatable)"};
        int pick = JOptionPane.showOptionDialog(this, "Choose difficulty", "Play vs Computer",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, levels, levels[1]);
        if (pick < 0) return;
        new GameWindow(playerName, pick).setVisible(true);
        dispose();
    }

    /** Create Room (empty code) or Join Room (paste a friend's invite code). */
    private void openOnline() {
        JTextField code = new JTextField();
        JTextField server = new JTextField(
                OnlineWindow.DEFAULT_SERVER.isEmpty() ? "localhost:5000" : OnlineWindow.DEFAULT_SERVER);
        Object[] msg = {
            "Friend's invite code (paste it) - or leave empty to create a room:", code,
            "Server address host:port (only needed when creating a room):", server
        };
        int choice = JOptionPane.showConfirmDialog(this, msg, "Play Online",
                JOptionPane.OK_CANCEL_OPTION);
        if (choice != JOptionPane.OK_OPTION) return;
        try {
            String c = code.getText().trim();
            new OnlineWindow(server.getText().trim(), c.isEmpty() ? null : c).setVisible(true);
            dispose();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not connect: " + ex.getMessage());
        }
    }

    private JPanel labelled(String text, JTextField field) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        p.setOpaque(false);
        JLabel l = new JLabel(text);
        l.setForeground(Color.WHITE);
        p.add(l);
        p.add(field);
        return p;
    }
}

/* ------------------------------------------------------------------ */
/*  GAME WINDOW  (GUI + event handling + score tracking)              */
/* ------------------------------------------------------------------ */
class GameWindow extends JFrame {
    static final Color BG    = new Color(10, 10, 25);
    static final Color CELL  = new Color(20, 20, 45);
    static final Color X_COL = new Color(168, 85, 247);
    static final Color O_COL = new Color(34, 211, 238);
    static final Color WIN   = new Color(34, 120, 70);

    private final Board board = new Board();
    private final JButton[][] buttons = new JButton[3][3];
    private final JLabel status = new JLabel("", SwingConstants.CENTER);
    private final JLabel scoreLabel = new JLabel("", SwingConstants.CENTER);
    private final String nameX, nameO;

    private char current = 'X';
    private boolean gameOver = false;
    private int scoreX = 0, scoreO = 0, draws = 0;
    private int aiLevel = -1;   // -1 = two humans, 0/1/2 = Easy/Medium/Hard computer (plays O)

    /** Play against the computer: the human is X, the computer is O. */
    GameWindow(String playerName, int aiLevel) {
        this(playerName, "Computer");
        this.aiLevel = aiLevel;
    }

    GameWindow(String nameX, String nameO) {
        super("Tic-Tac-Toe");
        this.nameX = nameX;
        this.nameO = nameO;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(BG);

        // ---- top: status + score ----
        JPanel top = new JPanel(new GridLayout(2, 1));
        top.setOpaque(false);
        status.setFont(new Font("SansSerif", Font.BOLD, 22));
        status.setForeground(Color.WHITE);
        scoreLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        scoreLabel.setForeground(Color.LIGHT_GRAY);
        top.add(status);
        top.add(scoreLabel);
        top.setBorder(BorderFactory.createEmptyBorder(12, 10, 0, 10));
        add(top, BorderLayout.NORTH);

        // ---- center: 3x3 grid ----
        JPanel grid = new JPanel(new GridLayout(3, 3, 6, 6));
        grid.setBackground(BG);
        grid.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                final int row = r, col = c;
                JButton b = new JButton("");
                b.setFont(new Font("SansSerif", Font.BOLD, 64));
                b.setFocusPainted(false);
                b.setOpaque(true);
                b.setContentAreaFilled(true);
                b.setBackground(CELL);
                b.setBorder(BorderFactory.createLineBorder(O_COL, 1));
                b.setPreferredSize(new Dimension(110, 110));
                b.addActionListener(e -> onCellClick(row, col));
                buttons[r][c] = b;
                grid.add(b);
            }
        }
        add(grid, BorderLayout.CENTER);

        // ---- bottom: controls ----
        JButton newRound = new JButton("New Round");
        JButton resetScore = new JButton("Reset Scores");
        JButton menu = new JButton("Main Menu");
        JButton exit = new JButton("Exit");
        newRound.addActionListener(e -> newRound());
        resetScore.addActionListener(e -> { scoreX = scoreO = draws = 0; newRound(); });
        menu.addActionListener(e -> { new MainMenu().setVisible(true); dispose(); });
        exit.addActionListener(e -> System.exit(0));

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 6));
        bottom.setOpaque(false);
        bottom.add(newRound);
        bottom.add(resetScore);
        bottom.add(menu);
        bottom.add(exit);
        add(bottom, BorderLayout.SOUTH);

        updateLabels();
        pack();
        setLocationRelativeTo(null);
    }

    /** Called on every cell click: Select Cell -> Validate -> Update -> Check -> Continue/Result */
    private void handleMove(int r, int c) {
        if (gameOver) return;

        try {
            if (!board.place(r, c, current)) {
                status.setText("Cell taken! " + currentName() + " try again");
                return;
            }
        } catch (IllegalArgumentException ex) {
            status.setText("Invalid move");
            return;
        }

        JButton b = buttons[r][c];
        b.setText(String.valueOf(current));
        b.setForeground(current == 'X' ? X_COL : O_COL);

        int[][] line = board.winningLine(current);
        if (line != null) {
            for (int[] cell : line) buttons[cell[0]][cell[1]].setBackground(WIN);
            if (current == 'X') scoreX++; else scoreO++;
            gameOver = true;
            updateLabels();
            status.setText(currentName() + " wins!");
            JOptionPane.showMessageDialog(this, currentName() + " wins this round!");
        } else if (board.isFull()) {
            draws++;
            gameOver = true;
            updateLabels();
            status.setText("It's a draw!");
            JOptionPane.showMessageDialog(this, "It's a draw!");
        } else {
            current = (current == 'X') ? 'O' : 'X';
            updateLabels();
            scheduleAiMove();
        }
    }

    /** Human clicks are ignored while it is the computer's turn. */
    private void onCellClick(int r, int c) {
        if (aiLevel >= 0 && current == 'O') return;
        handleMove(r, c);
    }

    /** Let the computer think for a moment, then play its move. */
    private void scheduleAiMove() {
        if (aiLevel < 0 || current != 'O' || gameOver) return;
        status.setText("Computer is thinking...");
        javax.swing.Timer t = new javax.swing.Timer(450, e -> {
            if (gameOver || current != 'O') return;
            int[] mv = AIPlayer.chooseMove(board, 'O', aiLevel);
            handleMove(mv[0], mv[1]);
        });
        t.setRepeats(false);
        t.start();
    }

    private void newRound() {
        board.reset();
        for (JButton[] row : buttons) {
            for (JButton b : row) {
                b.setText("");
                b.setBackground(CELL);
            }
        }
        gameOver = false;
        current = 'X';
        updateLabels();
    }

    private String currentName() { return current == 'X' ? nameX : nameO; }

    private void updateLabels() {
        if (!gameOver) status.setText(currentName() + "'s turn (" + current + ")");
        scoreLabel.setText(nameX + " (X): " + scoreX + "   |   "
                         + nameO + " (O): " + scoreO + "   |   Draws: " + draws);
    }
}

/* ------------------------------------------------------------------ */
/*  ONLINE MODE - CLIENT WINDOW  */
/* ------------------------------------------------------------------ */
/**
 * Online game window. Talks to GameServer over a socket.
 * A background thread reads server messages; every GUI update is pushed to
 * the Swing thread with SwingUtilities.invokeLater (Swing is not thread-safe).
 */
class OnlineWindow extends JFrame {
    private final Board board = new Board();   // local copy, only used to highlight the win line
    private final JButton[][] buttons = new JButton[3][3];
    private final JLabel status = new JLabel("Connecting...", SwingConstants.CENTER);
    private final JLabel roomLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JButton newRound = new JButton("New Round");
    private final JButton copyBtn = new JButton("Copy Invite");

    /**
     * OPTIONAL: put your public server here as "host:port" (e.g. "203.0.113.7:5000").
     * If set, invite codes are short (just the 6 letters) and players never type an address.
     * If empty, the invite code carries the server address, e.g. A1B2C3@host:5000
     */
    static final String DEFAULT_SERVER = "";

    private String serverAddr = "";
    private String inviteCode = "";

    private final Socket socket;
    private final PrintWriter out;
    private char myMark = ' ';
    private char current = 'X';
    private boolean active = false;
    private boolean leaving = false;

    /** joinCode == null -> create a new room; otherwise join that room. */
    OnlineWindow(String serverField, String joinCode) throws IOException {
        super("Tic-Tac-Toe Online");

        // An invite like  A1B2C3@host:port  carries the server address with it.
        String room = joinCode;
        String addr = serverField;
        if (room != null && room.contains("@")) {
            int at = room.indexOf('@');
            addr = room.substring(at + 1).trim();
            room = room.substring(0, at).trim();
        }
        if (addr == null || addr.isEmpty()) {
            addr = DEFAULT_SERVER.isEmpty() ? "localhost" : DEFAULT_SERVER;
        }
        String hostName = addr;
        int port = GameServer.DEFAULT_PORT;
        int colon = addr.lastIndexOf(':');
        if (colon > 0) {
            hostName = addr.substring(0, colon);
            try {
                port = Integer.parseInt(addr.substring(colon + 1).trim());
            } catch (NumberFormatException e) {
                throw new IOException("Bad server address: " + addr);
            }
        }
        serverAddr = hostName + ":" + port;

        socket = new Socket();
        socket.setKeepAlive(true);
        socket.connect(new InetSocketAddress(hostName, port), 5000);
        out = new PrintWriter(socket.getOutputStream(), true);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(GameWindow.BG);

        // ---- top ----
        JPanel top = new JPanel(new GridLayout(2, 1));
        top.setOpaque(false);
        top.setBorder(BorderFactory.createEmptyBorder(12, 10, 0, 10));
        status.setFont(new Font("SansSerif", Font.BOLD, 20));
        status.setForeground(Color.WHITE);
        roomLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        roomLabel.setForeground(GameWindow.O_COL);
        top.add(status);
        top.add(roomLabel);
        add(top, BorderLayout.NORTH);

        // ---- grid ----
        JPanel grid = new JPanel(new GridLayout(3, 3, 6, 6));
        grid.setBackground(GameWindow.BG);
        grid.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                final int row = r, col = c;
                JButton b = new JButton("");
                b.setFont(new Font("SansSerif", Font.BOLD, 64));
                b.setFocusPainted(false);
                b.setOpaque(true);
                b.setContentAreaFilled(true);
                b.setBackground(GameWindow.CELL);
                b.setBorder(BorderFactory.createLineBorder(GameWindow.O_COL, 1));
                b.setPreferredSize(new Dimension(110, 110));
                b.addActionListener(e -> onCellClicked(row, col));
                buttons[r][c] = b;
                grid.add(b);
            }
        }
        add(grid, BorderLayout.CENTER);

        // ---- bottom ----
        newRound.setEnabled(false);
        newRound.addActionListener(e -> out.println("NEWROUND"));
        copyBtn.setEnabled(false);
        copyBtn.addActionListener(e -> {
            copyInvite();
            status.setText("Invite copied - send it to your friend");
        });
        JButton leave = new JButton("Leave");
        leave.addActionListener(e -> leaveToMenu());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 6));
        bottom.setOpaque(false);
        bottom.add(newRound);
        bottom.add(copyBtn);
        bottom.add(leave);
        add(bottom, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);

        // ---- start talking to the server ----
        out.println(room == null || room.isEmpty() ? "CREATE" : "JOIN " + room.trim().toUpperCase());
        Thread reader = new Thread(this::listen);
        reader.setDaemon(true);
        reader.start();
    }

    /* ---------------- network -> GUI ---------------- */
    private void listen() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
            String line;
            while ((line = in.readLine()) != null) {
                final String msg = line;
                SwingUtilities.invokeLater(() -> handle(msg));
            }
        } catch (IOException ignored) {
            // socket closed
        }
        SwingUtilities.invokeLater(() -> {
            if (!leaving) {
                active = false;
                newRound.setEnabled(false);
                status.setText("Disconnected from server");
            }
        });
    }

    private void handle(String msg) {
        String[] p = msg.split(" ");
        switch (p[0]) {
            case "ROOM":
                inviteCode = DEFAULT_SERVER.equals(serverAddr) ? p[1] : p[1] + "@" + serverAddr;
                roomLabel.setText("Invite code: " + inviteCode);
                copyBtn.setEnabled(true);
                copyInvite();
                status.setText("Invite copied! Send it to your friend...");
                break;

            case "START":
                myMark = p[1].charAt(0);
                if (roomLabel.getText().trim().isEmpty()) roomLabel.setText("You are " + myMark);
                resetBoard();
                break;

            case "MOVE": {
                int r = Integer.parseInt(p[1]);
                int c = Integer.parseInt(p[2]);
                char mark = p[3].charAt(0);
                board.place(r, c, mark);
                buttons[r][c].setText(String.valueOf(mark));
                buttons[r][c].setForeground(mark == 'X' ? GameWindow.X_COL : GameWindow.O_COL);
                current = (mark == 'X') ? 'O' : 'X';
                updateTurnText();
                break;
            }

            case "WIN": {
                char mark = p[1].charAt(0);
                int[][] line = board.winningLine(mark);
                if (line != null) {
                    for (int[] cell : line) buttons[cell[0]][cell[1]].setBackground(GameWindow.WIN);
                }
                active = false;
                newRound.setEnabled(true);
                status.setText(mark == myMark ? "You win!" : "Opponent wins!");
                break;
            }

            case "DRAW":
                active = false;
                newRound.setEnabled(true);
                status.setText("It's a draw!");
                break;

            case "NEWROUND":
                resetBoard();
                break;

            case "LEFT":
                active = false;
                newRound.setEnabled(false);
                status.setText("Opponent left the game");
                break;

            case "ERROR":
                status.setText(msg.substring(6));
                break;
        }
    }

    /* ---------------- GUI -> network ---------------- */
    private void onCellClicked(int r, int c) {
        if (!active) return;
        if (myMark != current) {
            status.setText("Wait for your turn");
            return;
        }
        out.println("MOVE " + r + " " + c);   // server validates, then echoes MOVE back to both
    }

    private void resetBoard() {
        board.reset();
        for (JButton[] row : buttons) {
            for (JButton b : row) {
                b.setText("");
                b.setBackground(GameWindow.CELL);
            }
        }
        current = 'X';
        active = true;
        newRound.setEnabled(false);
        updateTurnText();
    }

    private void updateTurnText() {
        status.setText(current == myMark
                ? "Your turn (" + myMark + ")"
                : "Opponent's turn (" + current + ")");
    }

    private void copyInvite() {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                    new java.awt.datatransfer.StringSelection(inviteCode), null);
        } catch (Exception ignored) {
            // clipboard not available - the code is still shown on screen
        }
    }

    private void leaveToMenu() {
        leaving = true;
        try { socket.close(); } catch (IOException ignored) { }
        new MainMenu().setVisible(true);
        dispose();
    }
}

/* ------------------------------------------------------------------ */
/*  ONLINE MODE - SERVER  */
/* ------------------------------------------------------------------ */
/**
 * Tic-Tac-Toe server. Run this on ONE machine, then both players connect to it.
 *
 * Protocol (one text line per message):
 *   client -> server:  CREATE | JOIN <code> | MOVE <r> <c> | NEWROUND
 *   server -> client:  ROOM <code> | START <X|O> | MOVE <r> <c> <mark>
 *                      WIN <mark> | DRAW | NEWROUND | LEFT | ERROR <text>
 *
 * The server is the referee: it validates turns and cells using the same
 * Board class as the offline game (from TicTacToe.java).
 */
class GameServer {
    static final int DEFAULT_PORT = 5000;
    private static final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Random RND = new Random();

    static void start(int port) throws IOException {
        System.out.println("Tic-Tac-Toe server listening on port " + port);
        try (ServerSocket server = new ServerSocket(port)) {
            while (true) {
                Socket s = server.accept();
                s.setKeepAlive(true);
                new Thread(new Handler(s)).start();
            }
        }
    }

    private static synchronized Room createRoom(Handler creator) {
        String code;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6; i++) sb.append(CHARS.charAt(RND.nextInt(CHARS.length())));
            code = sb.toString();
        } while (rooms.containsKey(code));
        Room room = new Room(code);
        room.x = creator;
        rooms.put(code, room);
        return room;
    }

    /* ---------------- one game between two players ---------------- */
    static class Room {
        final String code;
        final Board board = new Board();
        Handler x, o;
        char turn = 'X';
        boolean over = false;

        Room(String code) { this.code = code; }

        synchronized void move(Handler h, int r, int c) {
            if (x == null || o == null) { h.send("ERROR Waiting for opponent"); return; }
            if (over) return;
            char mark = (h == x) ? 'X' : 'O';
            if (mark != turn) { h.send("ERROR Not your turn"); return; }
            try {
                if (!board.place(r, c, mark)) { h.send("ERROR Cell taken"); return; }
            } catch (IllegalArgumentException e) {
                h.send("ERROR Invalid cell");
                return;
            }
            broadcast("MOVE " + r + " " + c + " " + mark);
            if (board.winningLine(mark) != null) {
                over = true;
                broadcast("WIN " + mark);
            } else if (board.isFull()) {
                over = true;
                broadcast("DRAW");
            } else {
                turn = (turn == 'X') ? 'O' : 'X';
            }
        }

        synchronized void newRound() {
            if (!over) return;
            board.reset();
            turn = 'X';
            over = false;
            broadcast("NEWROUND");
        }

        void broadcast(String msg) {
            if (x != null) x.send(msg);
            if (o != null) o.send(msg);
        }
    }

    /* ---------------- one connected player ---------------- */
    static class Handler implements Runnable {
        private final Socket socket;
        private PrintWriter out;
        private Room room;

        Handler(Socket socket) { this.socket = socket; }

        synchronized void send(String msg) {
            if (out != null) out.println(msg);
        }

        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                out = new PrintWriter(socket.getOutputStream(), true);
                String line;
                while ((line = in.readLine()) != null) {
                    handle(line.trim().split("\\s+"));
                }
            } catch (IOException ignored) {
                // connection dropped
            } finally {
                disconnect();
            }
        }

        private void handle(String[] p) {
            switch (p[0]) {
                case "CREATE":
                    if (room != null) return;
                    room = createRoom(this);
                    send("ROOM " + room.code);
                    System.out.println("Room created: " + room.code);
                    break;

                case "JOIN": {
                    if (room != null) return;
                    if (p.length < 2) { send("ERROR Missing room code"); return; }
                    Room r = rooms.get(p[1].toUpperCase());
                    if (r == null) { send("ERROR Room not found"); return; }
                    synchronized (r) {
                        if (r.o != null) { send("ERROR Room is full"); return; }
                        r.o = this;
                        room = r;
                        r.x.send("START X");
                        send("START O");
                    }
                    System.out.println("Room " + r.code + " is full - game started");
                    break;
                }

                case "MOVE":
                    if (room == null || p.length < 3) return;
                    try {
                        room.move(this, Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                    } catch (NumberFormatException e) {
                        send("ERROR Bad move");
                    }
                    break;

                case "NEWROUND":
                    if (room != null) room.newRound();
                    break;

                default:
                    send("ERROR Unknown command");
            }
        }

        private void disconnect() {
            if (room != null) {
                rooms.remove(room.code);
                Handler other = (room.x == this) ? room.o : room.x;
                if (other != null) other.send("LEFT");
                room = null;
            }
            try { socket.close(); } catch (IOException ignored) { }
        }
    }
}
