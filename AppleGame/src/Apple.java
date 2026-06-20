public class Apple {
    private int value;      // 사과에 적힌 숫자 (1~9)
    private boolean alive;  // 아직 살아있는지 (제거됐으면 false)

    public Apple(int value) {
        this.value = value;
        this.alive = true;
    }

    public int getValue() { return value; }
    public boolean isAlive() { return alive; }
    public void remove() { this.alive = false; }
}