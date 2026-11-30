package managers;

public interface WaveProvider {
    boolean isAllWavesFinished();
    void loadWavesForLevel(int levelId);
}
