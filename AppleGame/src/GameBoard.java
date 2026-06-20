import java.util.Random;

public class GameBoard {
    public static final int ROWS = 10;
    public static final int COLS = 17;

    private Apple[][] grid;

    public GameBoard() {
        grid = new Apple[ROWS][COLS];
        initBoard();
    }

    // 랜덤 숫자로 그리드 초기화
    private void initBoard() {
        Random rand = new Random();
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                grid[r][c] = new Apple(rand.nextInt(9) + 1); // 1~9
            }
        }
    }

    public Apple getApple(int row, int col) {
        return grid[row][col];
    }

    // 선택 범위 내 사과 숫자 합산
    public int sumInRange(int r1, int c1, int r2, int c2) {
        int sum = 0;
        for (int r = r1; r <= r2; r++) {
            for (int c = c1; c <= c2; c++) {
                if (grid[r][c].isAlive()) {
                    sum += grid[r][c].getValue();
                }
            }
        }
        return sum;
    }

    // 선택 범위 내 사과 제거, 제거된 개수 반환
    public int removeInRange(int r1, int c1, int r2, int c2) {
        int count = 0;
        for (int r = r1; r <= r2; r++) {
            for (int c = c1; c <= c2; c++) {
                if (grid[r][c].isAlive()) {
                    grid[r][c].remove();
                    count++;
                }
            }
        }
        return count;
    }
}