package managers;

public class DummyWaveProvider implements WaveProvider {
    private boolean allFinished = false;

    @Override
    public boolean isAllWavesFinished() {
        return allFinished;
    }

    @Override
    public void loadWavesForLevel(int levelId) {
        allFinished = false;
    }

    // Gọi hàm này khi muốn test thử trạng thái VICTORY (kết hợp sân hết quái)
    public void setAllFinished(boolean allFinished) {
        this.allFinished = allFinished;
    }
}