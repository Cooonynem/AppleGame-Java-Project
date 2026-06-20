import javax.swing.*;
import javax.imageio.ImageIO;
import javax.sound.sampled.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.IOException;

public class GamePanel extends JPanel {
    private static final int APPLE_SIZE = 50;
    private static final int PADDING = 5;
    private static final int HEADER_HEIGHT = 55;
    private GameBoard board;
    private GameState gameState;
    private BufferedImage appleImg;
    private BufferedImage appleYellow;
    private Font pretendard;
    private Font pretendard13;
    private Font pretendard14;
    private Font pretendard15;
    private Font pretendard15bold;
    private Font pretendard20;
    private Font pretendard20bold;
    private Font pretendard22;
    private Font pretendard28;
    private Font pretendard48;
    private Font pretendard52bold;
    private static final int SOUND_POOL_SIZE = 3;
    private Clip[] soundPool;
    private int soundPoolIndex = 0;
    private Clip switchClip;
    private java.awt.Rectangle restartBtn;
    private java.awt.Rectangle helpBtn;
    private java.awt.Rectangle headerRestartBtn;
    private java.awt.Rectangle startBtn;

    // 드래그 시작/끝 픽셀 좌표 (그리드 기준, 헤더 제외)
    private int dragStartX = -1, dragStartY = -1;
    private int dragEndX = -1, dragEndY = -1;
    private boolean isDragging = false;

    public GamePanel(GameBoard board) {
        this.board = board;
        this.gameState = new GameState(this::repaint);
        setPreferredSize(new Dimension(
            GameBoard.COLS * (APPLE_SIZE + PADDING) + PADDING,
            GameBoard.ROWS * (APPLE_SIZE + PADDING) + PADDING + HEADER_HEIGHT
        ));
        setBackground(new Color(245, 245, 220));

        try {
            appleImg = ImageIO.read(GamePanel.class.getResourceAsStream("apple.png"));
            // 사과 알파 채널 그대로, 색만 노란색으로 채운 실루엣 이미지 생성
            appleYellow = new BufferedImage(APPLE_SIZE, APPLE_SIZE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D yg = appleYellow.createGraphics();
            yg.drawImage(appleImg, 0, 0, APPLE_SIZE, APPLE_SIZE, null);
            yg.setComposite(AlphaComposite.SrcIn);
            yg.setColor(Color.YELLOW);
            yg.fillRect(0, 0, APPLE_SIZE, APPLE_SIZE);
            yg.dispose();
        } catch (IOException | IllegalArgumentException e) {
            appleImg = null;
            appleYellow = null;
        }

        soundPool = new Clip[SOUND_POOL_SIZE];
        try {
            for (int i = 0; i < SOUND_POOL_SIZE; i++) {
                java.net.URL url = GamePanel.class.getResource("dialog_blip.wav");
                if (url == null) break;
                AudioInputStream ais = AudioSystem.getAudioInputStream(url);
                soundPool[i] = AudioSystem.getClip();
                soundPool[i].open(ais);
            }
        } catch (Exception ignored) {}

        try {
            java.net.URL switchUrl = GamePanel.class.getResource("switch_6.wav");
            if (switchUrl != null) {
                AudioInputStream ais = AudioSystem.getAudioInputStream(switchUrl);
                switchClip = AudioSystem.getClip();
                switchClip.open(ais);
            }
        } catch (Exception ignored) {}

        try {
            pretendard = Font.createFont(Font.TRUETYPE_FONT,
                GamePanel.class.getResourceAsStream("Pretendard-Bold.otf"))
                .deriveFont(Font.BOLD, 24f);
        } catch (FontFormatException | IOException | IllegalArgumentException e) {
            pretendard = new Font("Dialog", Font.BOLD, 18);
        }
        pretendard13     = pretendard.deriveFont(13f);
        pretendard14     = pretendard.deriveFont(14f);
        pretendard15     = pretendard.deriveFont(15f);
        pretendard15bold = pretendard.deriveFont(Font.BOLD, 15f);
        pretendard20     = pretendard.deriveFont(20f);
        pretendard20bold = pretendard.deriveFont(Font.BOLD, 20f);
        pretendard22     = pretendard.deriveFont(22f);
        pretendard28     = pretendard.deriveFont(28f);
        pretendard48     = pretendard.deriveFont(48f);
        pretendard52bold = pretendard.deriveFont(Font.BOLD, 52f);

        // 마우스 이벤트 등록
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!gameState.isGameStarted() || gameState.isGameOver() || gameState.isShowHelp()) return;
                if (helpBtn != null && helpBtn.contains(e.getX(), e.getY())) return;
                if (headerRestartBtn != null && headerRestartBtn.contains(e.getX(), e.getY())) return;
                dragStartX = e.getX();
                dragStartY = e.getY() - HEADER_HEIGHT;
                isDragging = true;
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (gameState.isShowHelp()) {
                    playButtonSound();
                    gameState.setShowHelp(false);
                    if (!gameState.isGameStarted()) {
                        gameState.startGame();
                    }
                    repaint();
                    return;
                }
                if (!gameState.isGameStarted()) {
                    if (startBtn != null && startBtn.contains(e.getX(), e.getY())) {
                        playButtonSound();
                        gameState.setShowHelp(true);
                        repaint();
                    }
                    return;
                }
                if (gameState.isGameOver()) {
                    if (restartBtn != null && restartBtn.contains(e.getX(), e.getY())) {
                        playButtonSound();
                        restartGame();
                    }
                    return;
                }
                if (helpBtn != null && helpBtn.contains(e.getX(), e.getY())) {
                    playButtonSound(); gameState.setShowHelp(true); repaint(); return;
                }
                if (headerRestartBtn != null && headerRestartBtn.contains(e.getX(), e.getY())) {
                    playButtonSound(); restartGame(); return;
                }
                dragEndX = e.getX();
                dragEndY = e.getY() - HEADER_HEIGHT;
                isDragging = false;
                handleDragRelease();
                dragStartX = dragStartY = dragEndX = dragEndY = -1;
                repaint();
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (!gameState.isGameStarted() || gameState.isGameOver() || gameState.isShowHelp()) return;
                dragEndX = e.getX();
                dragEndY = e.getY() - HEADER_HEIGHT;
                repaint();
            }
        });
    }

    // 사과 (r, c) 의 중심 픽셀 좌표
    private int appleCenterX(int c) { return PADDING + c * (APPLE_SIZE + PADDING) + APPLE_SIZE / 2; }
    private int appleCenterY(int r) { return PADDING + r * (APPLE_SIZE + PADDING) + APPLE_SIZE / 2; }

    // 드래그 끝났을 때 처리 — 중심점 기준으로 선택 범위 계산
    private void handleDragRelease() {
        if (dragStartX < 0 || dragEndX < 0) return;
        int selX1 = Math.min(dragStartX, dragEndX);
        int selX2 = Math.max(dragStartX, dragEndX);
        int selY1 = Math.min(dragStartY, dragEndY);
        int selY2 = Math.max(dragStartY, dragEndY);

        int step = APPLE_SIZE + PADDING;
        int c1 = (int) Math.ceil((double)(selX1 - PADDING - APPLE_SIZE / 2) / step);
        int c2 = (int) Math.floor((double)(selX2 - PADDING - APPLE_SIZE / 2) / step);
        int r1 = (int) Math.ceil((double)(selY1 - PADDING - APPLE_SIZE / 2) / step);
        int r2 = (int) Math.floor((double)(selY2 - PADDING - APPLE_SIZE / 2) / step);

        c1 = Math.max(0, c1); c2 = Math.min(GameBoard.COLS - 1, c2);
        r1 = Math.max(0, r1); r2 = Math.min(GameBoard.ROWS - 1, r2);

        if (c1 > c2 || r1 > r2) return;

        if (board.sumInRange(r1, c1, r2, c2) == 10) {
            gameState.addScore(board.removeInRange(r1, c1, r2, c2));
            playSound();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (!gameState.isGameStarted() && !gameState.isShowHelp()) {
            drawTitleScreen(g);
            return;
        }

        drawHeader(g);

        // 그리드는 헤더 아래에 렌더링
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.translate(0, HEADER_HEIGHT);
        drawApples(g2d);
        if (isDragging) drawSelection(g2d);
        g2d.dispose();

        if (gameState.isGameOver()) drawGameOver(g);
        if (gameState.isShowHelp()) drawHelp(g);
    }

    private void drawHeader(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 헤더 배경 (게임판 배경색과 동일)
        g2.setColor(new Color(245, 245, 220));
        g2.fillRect(0, 0, getWidth(), HEADER_HEIGHT);

        // 타이머 바: 전체 폭의 60%, 가운데 정렬
        int barW = getWidth() * 3 / 5;
        int barX = (getWidth() - barW) / 2;
        int barY = 12, barH = 26;

        // 바 트랙
        g2.setColor(new Color(200, 200, 180));
        g2.fillRoundRect(barX, barY, barW, barH, barH, barH);

        // 남은 시간 비율에 따라 채우는 바
        int timeLeft = gameState.getTimeLeft();
        double ratio = (double) timeLeft / GameState.GAME_DURATION;
        int fillW = (int)(barW * ratio);
        Color barColor = timeLeft > 30 ? new Color(80, 195, 100)
                       : timeLeft > 10 ? new Color(255, 175, 30)
                       : new Color(220, 55, 55);
        g2.setColor(barColor);
        if (fillW > barH) {
            g2.fillRoundRect(barX, barY, fillW, barH, barH, barH);
        } else if (fillW > 0) {
            g2.fillOval(barX, barY, barH, barH);
        }

        // 시간 텍스트 (바 안에 중앙)
        g2.setFont(pretendard14);
        FontMetrics fm = g2.getFontMetrics();
        String timeStr = String.format("%02d:%02d", timeLeft / 60, timeLeft % 60);
        g2.setColor(new Color(30, 30, 30));
        int textX = (getWidth() - fm.stringWidth(timeStr)) / 2;
        int textY = barY + (barH + fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(timeStr, textX, textY);

        // 왼쪽 버튼들: ? (도움말), ↺ (다시하기)
        int btnSize = 30;
        int btnY2 = (HEADER_HEIGHT - btnSize) / 2;
        int helpX = 12;
        int restartX = helpX + btnSize + 8;
        helpBtn = new java.awt.Rectangle(helpX, btnY2, btnSize, btnSize);
        headerRestartBtn = new java.awt.Rectangle(restartX, btnY2, btnSize, btnSize);

        for (int i = 0; i < 2; i++) {
            int bx = (i == 0) ? helpX : restartX;
            g2.setColor(new Color(180, 180, 160));
            g2.fillOval(bx, btnY2, btnSize, btnSize);
            g2.setFont(pretendard15bold);
            fm = g2.getFontMetrics();
            String ch = (i == 0) ? "?" : "↺";
            g2.setColor(new Color(50, 50, 50));
            g2.drawString(ch, bx + (btnSize - fm.stringWidth(ch)) / 2,
                btnY2 + (btnSize + fm.getAscent() - fm.getDescent()) / 2);
        }

        // 점수 레이블 + 숫자 (오른쪽 구역 중앙)
        int rightCx = barX + barW + (getWidth() - barX - barW) / 2;

        g2.setFont(pretendard13);
        fm = g2.getFontMetrics();
        String label = "점수";
        g2.setColor(new Color(100, 100, 100));
        g2.drawString(label, rightCx - fm.stringWidth(label) / 2, 22);

        g2.setFont(pretendard20);
        fm = g2.getFontMetrics();
        String scoreStr = String.valueOf(gameState.getScore());
        g2.setColor(new Color(30, 30, 30));
        g2.drawString(scoreStr, rightCx - fm.stringWidth(scoreStr) / 2, 44);
    }

    private void drawApples(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        for (int r = 0; r < GameBoard.ROWS; r++) {
            for (int c = 0; c < GameBoard.COLS; c++) {
                Apple apple = board.getApple(r, c);
                int x = PADDING + c * (APPLE_SIZE + PADDING);
                int y = PADDING + r * (APPLE_SIZE + PADDING);

                if (apple.isAlive()) {
                    // 선택된 사과: 노란 실루엣을 뒤에 살짝 크게 그려서 테두리 효과
                    if (isDragging && isInSelection(r, c) && appleYellow != null) {
                        int border = 4;
                        g2.drawImage(appleYellow, x - border, y - border,
                            APPLE_SIZE + border * 2, APPLE_SIZE + border * 2, null);
                    }

                    if (appleImg != null) {
                        g2.drawImage(appleImg, x, y, APPLE_SIZE, APPLE_SIZE, null);
                    } else {
                        g2.setColor(new Color(218, 52, 48));
                        g2.fillOval(x, y, APPLE_SIZE, APPLE_SIZE);
                    }

                    // 숫자 — 게임 시작 후에만 표시
                    if (gameState.isGameStarted()) {
                        g2.setFont(pretendard);
                        FontMetrics fm = g2.getFontMetrics();
                        String num = String.valueOf(apple.getValue());
                        int textX = x + (APPLE_SIZE - fm.stringWidth(num)) / 2;
                        int textY = y + (APPLE_SIZE + fm.getAscent()) / 2 + 2;
                        g2.setColor(Color.WHITE);
                        g2.drawString(num, textX, textY);
                    }
                }
            }
        }
    }

    private void playSound() {
        if (soundPool == null) return;
        Clip clip = soundPool[soundPoolIndex];
        if (clip == null) return;
        soundPoolIndex = (soundPoolIndex + 1) % SOUND_POOL_SIZE;
        clip.setFramePosition(0);
        clip.start();
    }

    private void playButtonSound() {
        if (switchClip == null) return;
        switchClip.setFramePosition(0);
        switchClip.start();
    }

    private boolean isInSelection(int r, int c) {
        if (dragStartX < 0 || dragEndX < 0) return false;
        int selX1 = Math.min(dragStartX, dragEndX);
        int selX2 = Math.max(dragStartX, dragEndX);
        int selY1 = Math.min(dragStartY, dragEndY);
        int selY2 = Math.max(dragStartY, dragEndY);
        int cx = appleCenterX(c);
        int cy = appleCenterY(r);
        return cx >= selX1 && cx <= selX2 && cy >= selY1 && cy <= selY2;
    }

    // 드래그 선택 영역 표시
    private void drawSelection(Graphics g) {
        int x = Math.min(dragStartX, dragEndX);
        int y = Math.min(dragStartY, dragEndY);
        int w = Math.abs(dragEndX - dragStartX);
        int h = Math.abs(dragEndY - dragStartY);

        g.setColor(new Color(0, 150, 255, 60));
        g.fillRect(x, y, w, h);
        g.setColor(new Color(0, 100, 255));
        g.drawRect(x, y, w, h);
    }

    private void drawGameOver(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(new Color(0, 0, 0, 160));
        g2.fillRect(0, 0, getWidth(), getHeight());

        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        // 시간 종료 타이틀
        g2.setFont(pretendard48);
        FontMetrics fm = g2.getFontMetrics();
        String msg = "시간 종료";
        g2.setColor(Color.WHITE);
        g2.drawString(msg, cx - fm.stringWidth(msg) / 2, cy - 50);

        // 점수
        g2.setFont(pretendard28);
        fm = g2.getFontMetrics();
        String scoreMsg = "점수: " + gameState.getScore();
        g2.drawString(scoreMsg, cx - fm.stringWidth(scoreMsg) / 2, cy + 5);

        // 재시작 버튼
        int btnW = 160, btnH = 46;
        int btnX = cx - btnW / 2;
        int btnY = cy + 35;
        restartBtn = new java.awt.Rectangle(btnX, btnY, btnW, btnH);

        g2.setColor(new Color(80, 195, 100));
        g2.fillRoundRect(btnX, btnY, btnW, btnH, 20, 20);

        g2.setFont(pretendard20);
        fm = g2.getFontMetrics();
        String btnText = "다시 시작";
        g2.setColor(Color.WHITE);
        g2.drawString(btnText, cx - fm.stringWidth(btnText) / 2,
            btnY + (btnH + fm.getAscent() - fm.getDescent()) / 2);
    }

    private void drawTitleScreen(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(new Color(245, 245, 220));
        g2.fillRect(0, 0, getWidth(), getHeight());

        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        // 사과 이미지
        if (appleImg != null) {
            int imgSize = 110;
            g2.drawImage(appleImg, cx - imgSize / 2, cy - 190, imgSize, imgSize, null);
        }

        // 타이틀
        g2.setFont(pretendard52bold);
        FontMetrics fm = g2.getFontMetrics();
        String title = "사과 게임";
        g2.setColor(new Color(200, 50, 50));
        g2.drawString(title, cx - fm.stringWidth(title) / 2, cy - 20);

        // 게임 시작 버튼
        int btnW = 190, btnH = 52;
        int btnX = cx - btnW / 2;
        int btnY = cy + 20;
        startBtn = new java.awt.Rectangle(btnX, btnY, btnW, btnH);

        g2.setColor(new Color(80, 195, 100));
        g2.fillRoundRect(btnX, btnY, btnW, btnH, 22, 22);

        g2.setFont(pretendard22);
        fm = g2.getFontMetrics();
        String btnText = "게임 시작";
        g2.setColor(Color.WHITE);
        g2.drawString(btnText, cx - fm.stringWidth(btnText) / 2,
            btnY + (btnH + fm.getAscent() - fm.getDescent()) / 2);
    }

    private void drawHelp(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(new Color(0, 0, 0, 150));
        g2.fillRect(0, 0, getWidth(), getHeight());

        int boxW = 420, boxH = 210;
        int boxX = (getWidth() - boxW) / 2;
        int boxY = (getHeight() - boxH) / 2;
        g2.setColor(new Color(245, 245, 220));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 20, 20);

        g2.setColor(new Color(30, 30, 30));
        g2.setFont(pretendard20bold);
        FontMetrics fm = g2.getFontMetrics();
        String title = "게임 방법";
        g2.drawString(title, (getWidth() - fm.stringWidth(title)) / 2, boxY + 42);

        g2.setFont(pretendard15);
        fm = g2.getFontMetrics();
        String[] lines = {
            "사과를 드래그해서 선택하세요.",
            "선택한 사과들의 합이 10이 되면 제거됩니다.",
            "제한 시간 안에 최대한 많이 없애세요!"
        };
        int lineY = boxY + 80;
        for (String line : lines) {
            g2.drawString(line, (getWidth() - fm.stringWidth(line)) / 2, lineY);
            lineY += 32;
        }

        g2.setFont(pretendard13);
        fm = g2.getFontMetrics();
        String close = "클릭하면 닫힙니다";
        g2.setColor(new Color(140, 140, 140));
        g2.drawString(close, (getWidth() - fm.stringWidth(close)) / 2, boxY + boxH - 16);
    }

    private void restartGame() {
        board = new GameBoard();
        gameState.reset();
        repaint();
    }
}
