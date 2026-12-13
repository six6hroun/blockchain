import java.security.PrivateKey;
import java.security.PublicKey;

public class CarTransaction {
    private final String transactionId;
    private final String vin;
    private final String eventType;
    private final int mileage;
    private final String details;
    private final PublicKey issuer;
    private byte[] signature;

    public CarTransaction(String vin, String eventType, int mileage, String details, PublicKey issuer) {
        this.vin = vin;
        this.eventType = eventType;
        this.mileage = mileage;
        this.details = details;
        this.issuer = issuer;
        this.transactionId = CryptoUtil.applySha256(getRawData());
    }

    private String getRawData() {
        return vin + eventType + mileage + details + CryptoUtil.getStringFromKey(issuer);
    }

    public void generateSignature(PrivateKey privateKey) {
        this.signature = CryptoUtil.signData(privateKey, getRawData());
    }

    public boolean verifySignature() {
        if (signature == null) return false;
        return CryptoUtil.verifySignature(issuer, getRawData(), signature);
    }

    public String getTransactionId() { return transactionId; }
    public String getVin() { return vin; }
    public String getEventType() { return eventType; }
    public int getMileage() { return mileage; }
    public String getDetails() { return details; }
    public PublicKey getIssuer() { return issuer; }

    @Override
    public String toString() {
        return String.format("[%s] VIN: %s | Пробег: %d км | %s", eventType, vin, mileage, details);
    }
}
