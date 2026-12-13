import java.lang.reflect.Field;
import java.security.KeyPair;
import java.security.PublicKey;
import java.util.*;

public class CarBlockchain {
    private final List<Block> chain = new ArrayList<>();
    private final List<CarTransaction> pendingTransactions = new ArrayList<>();
    private final Set<PublicKey> authorizedNodes = new HashSet<>();
    private final Map<String, Integer> latestMileageByVin = new HashMap<>();
    private int difficulty = 3;

    public CarBlockchain() {
        Block genesis = new Block("0", new ArrayList<>());
        genesis.mineBlock(difficulty);
        chain.add(genesis);
    }

    public void registerAuthorizedNode(PublicKey nodeKey) {
        authorizedNodes.add(nodeKey);
    }

    public boolean addTransaction(CarTransaction tx) {
        if (!authorizedNodes.contains(tx.getIssuer())) {
            System.out.println("ОТКЛОНЕНО [Нет прав]: Узел не в белом списке -> " + tx);
            return false;
        }
        if (!tx.verifySignature()) {
            System.out.println("ОТКЛОНЕНО [Подделка]: Неверная цифровая подпись -> " + tx);
            return false;
        }
        int lastMileage = latestMileageByVin.getOrDefault(tx.getVin(), 0);
        if (tx.getMileage() < lastMileage) {
            System.out.println("ОТКЛОНЕНО [Скручен пробег]: Текущий " + tx.getMileage()
                    + " км < прошлого " + lastMileage + " км -> " + tx);
            return false;
        }

        pendingTransactions.add(tx);
        latestMileageByVin.put(tx.getVin(), tx.getMileage());
        System.out.println("ПРИНЯТО в пул: " + tx);
        return true;
    }

    public void minePendingTransactions() {
        if (pendingTransactions.isEmpty()) {
            System.out.println("Нет транзакций для майнинга.");
            return;
        }
        Block previousBlock = chain.get(chain.size() - 1);
        Block newBlock = new Block(previousBlock.getHash(), pendingTransactions);

        long elapsed = newBlock.mineBlock(difficulty);

        adjustDifficulty(elapsed);
        chain.add(newBlock);
        pendingTransactions.clear();
    }

    private void adjustDifficulty(long miningTimeMs) {
        if (miningTimeMs < 50 && difficulty < 5) {
            difficulty++;
            System.out.println("Сложность майнинга повышена до: " + difficulty);
        } else if (miningTimeMs > 1000 && difficulty > 1) {
            difficulty--;
            System.out.println("Сложность майнинга понижена до: " + difficulty);
        }
    }

    public boolean isChainValid() {
        for (int i = 1; i < chain.size(); i++) {
            Block current = chain.get(i);
            Block previous = chain.get(i - 1);

            if (!current.getHash().equals(current.calculateHash())) {
                System.out.println("ОШИБКА АУДИТА [Блок #" + i + "]: Заголовок блока был изменен (хеш не сходится)!");
                return false;
            }
            if (!current.getPreviousHash().equals(previous.getHash())) {
                System.out.println("ОШИБКА АУДИТА [Блок #" + i + "]: Нарушена связь с предыдущим блоком!");
                return false;
            }
            if (!current.getMerkleRoot().equals(MerkleTree.getMerkleRoot(current.getTransactions()))) {
                System.out.println("ОШИБКА АУДИТА [Блок #" + i + "]: Дерево Меркла не совпадает (транзакции внутри блока подменены)!");
                return false;
            }

            for (CarTransaction tx : current.getTransactions()) {
                if (!tx.verifySignature()) {
                    System.out.println("ОШИБКА АУДИТА [Блок #" + i + "]: Нарушена цифровая подпись транзакции -> " + tx);
                    return false;
                }
            }
        }
        return true;
    }

    public void printCarHistory(String vin) {
        System.out.println("\nИстория автомобиля VIN: " + vin);
        for (Block block : chain) {
            for (CarTransaction tx : block.getTransactions()) {
                if (tx.getVin().equals(vin)) {
                    System.out.println("  " + tx);
                }
            }
        }
    }

    public List<Block> getChain() {
        return chain;
    }

    public static void main(String[] args) throws Exception {
        CarBlockchain blockchain = new CarBlockchain();

        KeyPair dealerKeys = CryptoUtil.generateKeyPair();
        KeyPair serviceKeys = CryptoUtil.generateKeyPair();
        KeyPair scammerKeys = CryptoUtil.generateKeyPair();

        blockchain.registerAuthorizedNode(dealerKeys.getPublic());
        blockchain.registerAuthorizedNode(serviceKeys.getPublic());

        String vin = "XTA210990Y1234567";

        CarTransaction tx1 = new CarTransaction(vin, "ПРОДАЖА", 10, "Выдача нового авто дилером", dealerKeys.getPublic());
        tx1.generateSignature(dealerKeys.getPrivate());
        blockchain.addTransaction(tx1);

        CarTransaction tx2 = new CarTransaction(vin, "ТО-1", 15200, "Замена масла и фильтров", serviceKeys.getPublic());
        tx2.generateSignature(serviceKeys.getPrivate());
        blockchain.addTransaction(tx2);

        blockchain.minePendingTransactions();

        CarTransaction scamTx1 = new CarTransaction(vin, "ТО-2", 9000, "Попытка скрутить пробег", serviceKeys.getPublic());
        scamTx1.generateSignature(serviceKeys.getPrivate());
        blockchain.addTransaction(scamTx1);

        CarTransaction scamTx2 = new CarTransaction(vin, "ДТП", 16000, "Левый сервис без доступа", scammerKeys.getPublic());
        scamTx2.generateSignature(scammerKeys.getPrivate());
        blockchain.addTransaction(scamTx2);

        CarTransaction tx3 = new CarTransaction(vin, "ТО-2", 30450, "Плановое ТО, замена колодок", serviceKeys.getPublic());
        tx3.generateSignature(serviceKeys.getPrivate());
        blockchain.addTransaction(tx3);

        blockchain.minePendingTransactions();

        blockchain.printCarHistory(vin);
        System.out.println("\n[До взлома] Целостность всей цепочки подтверждена: " + blockchain.isChainValid());

        System.out.println("\nВНИМАНИЕ: Имитация взлома памяти Блока #1 (подмена пробега ТО-1 на 5000 км)");
        Block block1 = blockchain.getChain().get(1);
        CarTransaction hackedTx = block1.getTransactions().get(1);

        Field mileageField = CarTransaction.class.getDeclaredField("mileage");
        mileageField.setAccessible(true);
        mileageField.setInt(hackedTx, 5000);

        blockchain.printCarHistory(vin);
        System.out.println("\n[После взлома] Целостность всей цепочки подтверждена: " + blockchain.isChainValid());
    }
}