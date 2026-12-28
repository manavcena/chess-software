package com.chess.frontend.infrastructure.adapter.in;

import com.chess.frontend.application.service.GameSession;
import com.chess.frontend.domain.GameStateObserver;
import com.chess.frontend.domain.MoveRecord;
import com.chess.frontend.domain.RoomSnapshot;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class ChessBoardFrame extends JFrame implements GameStateObserver {

    private final GameSession session;
    private final JTextField playerField = new JTextField(10);
    private final JTextField codeField = new JTextField(7);
    private final ChessBoardPanel boardPanel;
    private final JLabel roomLabel = new JLabel("Room: -");
    private final JLabel statusLabel = new JLabel("Status: -");
    private final JLabel playersLabel = new JLabel("Players: -");
    private final JLabel turnLabel = new JLabel("Turn: -");
    private final JLabel modeLabel = new JLabel("Mode: LIVE");
    private final JLabel messageLabel = new JLabel("Ready");
    private final DefaultListModel<String> roomsModel = new DefaultListModel<>();
    private final JList<String> roomsList = new JList<>(roomsModel);
    private final DefaultListModel<String> movesModel = new DefaultListModel<>();
    private final JList<String> movesList = new JList<>(movesModel);
    private final Timer pollTimer;

    public ChessBoardFrame(GameSession session) {
        super("Chess Software");
        this.session = session;
        this.boardPanel = new ChessBoardPanel((from, to) -> session.playMove(from, to, playerField.getText()));

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        add(buildTopBar(), BorderLayout.NORTH);
        add(boardPanel, BorderLayout.CENTER);
        add(buildSideBar(), BorderLayout.EAST);
        add(buildBottomBar(), BorderLayout.SOUTH);

        session.addObserver(this);
        session.refreshRooms();

        this.pollTimer = new Timer(1500, e -> pollCurrentRoom());
        this.pollTimer.start();

        setSize(940, 640);
        setLocationRelativeTo(null);
    }

    private JPanel buildTopBar() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        JButton createButton = new JButton("Create Room");
        JButton joinButton = new JButton("Join Room");
        JButton copyButton = new JButton("Copy Code");

        createButton.addActionListener(e -> session.createRoom(playerField.getText()));
        joinButton.addActionListener(e -> session.joinRoom(codeField.getText(), playerField.getText()));
        copyButton.addActionListener(e -> {
            String code = session.currentRoomCode();
            if (!code.isEmpty()) {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(code), null);
                messageLabel.setForeground(new Color(0, 110, 0));
                messageLabel.setText("Copied room code: " + code);
            }
        });

        top.add(new JLabel("Player:"));
        top.add(playerField);
        top.add(createButton);
        top.add(new JLabel("Code:"));
        top.add(codeField);
        top.add(joinButton);
        top.add(copyButton);
        return top;
    }

    private JPanel buildSideBar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setPreferredSize(new Dimension(340, 500));
        side.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 8));

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBorder(BorderFactory.createTitledBorder("Current Room"));
        info.add(roomLabel);
        info.add(statusLabel);
        info.add(playersLabel);
        info.add(turnLabel);
        info.add(modeLabel);
        side.add(info);
        side.add(Box.createVerticalStrut(6));

        roomsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JPanel roomsPanel = new JPanel(new BorderLayout(4, 4));
        roomsPanel.setBorder(BorderFactory.createTitledBorder("Rooms & History"));
        roomsPanel.add(new JScrollPane(roomsList), BorderLayout.CENTER);
        JPanel roomButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        JButton refreshButton = new JButton("Refresh");
        JButton openButton = new JButton("Open Selected");
        refreshButton.addActionListener(e -> session.refreshRooms());
        openButton.addActionListener(e -> {
            String selected = roomsList.getSelectedValue();
            if (selected != null && selected.length() >= 6) {
                session.openRoom(selected.substring(0, 6), playerField.getText());
            }
        });
        roomButtons.add(refreshButton);
        roomButtons.add(openButton);
        roomsPanel.add(roomButtons, BorderLayout.SOUTH);
        side.add(roomsPanel);
        side.add(Box.createVerticalStrut(6));

        JPanel movesPanel = new JPanel(new BorderLayout(4, 4));
        movesPanel.setBorder(BorderFactory.createTitledBorder("Moves & Replay"));
        movesPanel.add(new JScrollPane(movesList), BorderLayout.CENTER);
        JPanel replayButtons = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 2));
        JButton startButton = new JButton("|<");
        JButton prevButton = new JButton("<");
        JButton nextButton = new JButton(">");
        JButton liveButton = new JButton("Live >|");
        startButton.addActionListener(e -> session.replayStart());
        prevButton.addActionListener(e -> session.replayPrev());
        nextButton.addActionListener(e -> session.replayNext());
        liveButton.addActionListener(e -> session.replayLive());
        replayButtons.add(startButton);
        replayButtons.add(prevButton);
        replayButtons.add(nextButton);
        replayButtons.add(liveButton);
        movesPanel.add(replayButtons, BorderLayout.SOUTH);
        side.add(movesPanel);

        return side;
    }

    private JPanel buildBottomBar() {
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        bottom.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY));
        bottom.add(messageLabel);
        return bottom;
    }

    private void pollCurrentRoom() {
        CompletableFuture.runAsync(() -> {
            try {
                RoomSnapshot snapshot = session.fetchCurrentRoom();
                if (snapshot != null) {
                    SwingUtilities.invokeLater(() -> session.applyPolledRoom(snapshot));
                }
            } catch (RuntimeException ignored) {
            }
        });
    }

    @Override
    public void onStateChanged(
            RoomSnapshot room,
            List<RoomSnapshot> rooms,
            String displayBoard,
            int replayStep,
            boolean replaying,
            String playerName,
            String lastMoveFrom,
            String lastMoveTo,
            String message,
            boolean error
    ) {
        boardPanel.updateBoard(displayBoard, lastMoveFrom, lastMoveTo);

        if (room == null) {
            roomLabel.setText("Room: -");
            statusLabel.setText("Status: -");
            playersLabel.setText("Players: -");
            turnLabel.setText("Turn: -");
            modeLabel.setText("Mode: LIVE");
            movesModel.clear();
        } else {
            roomLabel.setText("Room: " + room.code());
            String statusText = room.winner().isEmpty()
                    ? room.status()
                    : room.status() + " (Winner: " + room.winner() + ")";
            statusLabel.setText("Status: " + statusText);
            String black = room.blackPlayer().isEmpty() ? "(waiting)" : room.blackPlayer();
            playersLabel.setText("White: " + room.whitePlayer() + " | Black: " + black);
            turnLabel.setText("Turn: " + room.turn());
            modeLabel.setText(replaying
                    ? "Mode: REPLAY (" + replayStep + "/" + room.moves().size() + ")"
                    : "Mode: LIVE");

            movesModel.clear();
            for (MoveRecord move : room) {
                movesModel.addElement(move.format());
            }
            if (replayStep > 0 && replayStep <= movesModel.size()) {
                movesList.setSelectedIndex(replayStep - 1);
            } else {
                movesList.clearSelection();
            }
        }

        String previousSelected = roomsList.getSelectedValue();
        roomsModel.clear();
        int indexToRestore = -1;
        for (int i = 0; i < rooms.size(); i++) {
            String line = rooms.get(i).summary();
            roomsModel.addElement(line);
            if (previousSelected != null && previousSelected.startsWith(rooms.get(i).code())) {
                indexToRestore = i;
            }
        }
        if (indexToRestore >= 0) {
            roomsList.setSelectedIndex(indexToRestore);
        }

        messageLabel.setForeground(error ? new Color(170, 0, 0) : new Color(0, 100, 0));
        messageLabel.setText(message);
    }
}