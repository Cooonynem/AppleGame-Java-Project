import javax.swing.*;

public class GameFrame extends JFrame {
    public GameFrame() {
        GameBoard board = new GameBoard();
        GamePanel panel = new GamePanel(board);

        setTitle("사과 게임");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        add(panel);
        pack();
        setLocationRelativeTo(null); // 화면 중앙
        setVisible(true);
    }
}