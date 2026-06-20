import javax.swing.Timer;

public class GameState {
    public static final int GAME_DURATION = 120;

    private int score = 0;
    private int timeLeft = GAME_DURATION;
    private boolean gameOver = false;
    private boolean gameStarted = false;
    private boolean showHelp = false;
    private Timer gameTimer;

    public GameState(Runnable onTick) {
        gameTimer = new Timer(1000, e -> {
            timeLeft--;
            if (timeLeft <= 0) {
                timeLeft = 0;
                gameOver = true;
                gameTimer.stop();
            }
            onTick.run();
        });
    }

    public void startGame() {
        gameStarted = true;
        gameTimer.start();
    }

    public void reset() {
        score = 0;
        timeLeft = GAME_DURATION;
        gameOver = false;
        gameTimer.start();
    }

    public int getScore() { return score; }
    public void addScore(int points) { score += points; }

    public int getTimeLeft() { return timeLeft; }

    public boolean isGameOver() { return gameOver; }
    public boolean isGameStarted() { return gameStarted; }

    public boolean isShowHelp() { return showHelp; }
    public void setShowHelp(boolean showHelp) { this.showHelp = showHelp; }
}
