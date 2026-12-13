import java.util.ArrayList;
import java.util.List;

public class Block {
    private String hash;
    private final String previousHash;
    private final String merkleRoot;
    private final long timeStamp;
    private int nonce;
    private final List<CarTransaction> transactions;

    public Block(String previousHash, List<CarTransaction> transactions) {
        this.previousHash = previousHash;
        this.transactions = new ArrayList<>(transactions);
        this.timeStamp = System.currentTimeMillis();
        this.merkleRoot = MerkleTree.getMerkleRoot(this.transactions);
        this.hash = calculateHash();
    }

    public String calculateHash() {
        String dataToHash = previousHash + timeStamp + nonce + merkleRoot;
        return CryptoUtil.applySha256(dataToHash);
    }

    public long mineBlock(int difficulty) {
        long startTime = System.currentTimeMillis();
        String target = "0".repeat(difficulty);
        while (!hash.substring(0, difficulty).equals(target)) {
            nonce++;
            hash = calculateHash();
        }
        long elapsedMs = System.currentTimeMillis() - startTime;
        System.out.println("Блок смайнен (сложность " + difficulty
                + " | попыток nonce: " + nonce
                + " | время: " + elapsedMs + " мс): " + hash);
        return elapsedMs;
    }

    public String getHash() { return hash; }
    public String getPreviousHash() { return previousHash; }
    public String getMerkleRoot() { return merkleRoot; }
    public List<CarTransaction> getTransactions() { return transactions; }
}