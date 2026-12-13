import java.util.ArrayList;
import java.util.List;

public class MerkleTree {

    public static String getMerkleRoot(List<CarTransaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            return CryptoUtil.applySha256("");
        }
        List<String> layer = new ArrayList<>();
        for (CarTransaction tx : transactions) {
            layer.add(tx.getTransactionId());
        }

        while (layer.size() > 1) {
            List<String> nextLayer = new ArrayList<>();
            for (int i = 0; i < layer.size(); i += 2) {
                String left = layer.get(i);
                String right = (i + 1 < layer.size()) ? layer.get(i + 1) : left;
                nextLayer.add(CryptoUtil.applySha256(left + right));
            }
            layer = nextLayer;
        }
        return layer.get(0);
    }
}
