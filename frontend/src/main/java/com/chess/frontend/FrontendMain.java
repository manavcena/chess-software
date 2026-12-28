package com.chess.frontend;

import com.chess.frontend.application.service.GameSession;
import com.chess.frontend.infrastructure.adapter.in.ChessBoardFrame;
import com.chess.frontend.infrastructure.adapter.out.HttpChessClientAdapter;
import com.chess.frontend.infrastructure.config.ClientConfig;

import javax.swing.SwingUtilities;

public final class FrontendMain {

    public static void main(String[] args) {
        ClientConfig config = ClientConfig.getInstance();
        HttpChessClientAdapter adapter = new HttpChessClientAdapter(config.serverUrl());
        GameSession session = new GameSession(adapter);
        SwingUtilities.invokeLater(() -> new ChessBoardFrame(session).setVisible(true));
    }
}