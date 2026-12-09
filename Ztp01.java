import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

interface DatabaseConnection {
    int addRecord(String name, int age);
    void updateRecord(int id, String newName, int newAge);
    void deleteRecord(int id);
    Optional<Record> getRecord(int id);
    void showAllRecords();
}

class Record {
    private int id;
    private String name;
    private int age;

    public Record(int id, String name, int age) {
        this.id = id;
        this.name = name;
        this.age = age;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    @Override
    public String toString() {
        return "Record [ID=" + id + ", Name=" + name + ", Age=" + age + "]";
    }
}

class Database {
    private static Map<String, Database> instances = new HashMap<>(); // multiton
    private List<Record> records; // Lista przechowująca rekordy
    private int nextId = 1; // Licznik do generowania unikalnych ID
    private List<DatabaseConnection> connections = new ArrayList<>(); // pula połączeń
    private int counter = 0;

    private Database() {
        this.records = new ArrayList<>();
    }

    // Multiton - jedna baza dla danej nazwy
    public static Database getInstance(String name) {
        if (!instances.containsKey(name))
            instances.put(name, new Database());
        return instances.get(name);
    }

    // Pula - maksymalnie 3 połączenia, udostępniane cyklicznie
    public DatabaseConnection getConnection() {
        if (connections.size() < 3)
            connections.add(new DatabaseConnectionImpl());
        return connections.get(counter++ % 3);
    }

    // Prywatna klasa wewnętrzna implementująca interfejs DatabaseConnection
    private class DatabaseConnectionImpl implements DatabaseConnection {

        // Dodawanie nowego rekordu
        @Override
        public int addRecord(String name, int age) {
            Record newRecord = new Record(nextId++, name, age);
            records.add(newRecord);
            System.out.println("Inserted: " + newRecord);
            return nextId - 1; // zwracamy id dodanego rekordu
        }

        // Pobieranie rekordu po ID
        @Override
        public Optional<Record> getRecord(int id) {
            return records.stream()
                    .filter(record -> record.getId() == id)
                    .findFirst();
        }

        // Aktualizowanie rekordu po ID
        @Override
        public void updateRecord(int id, String newName, int newAge) {
            Optional<Record> optionalRecord = getRecord(id);

            if (optionalRecord.isPresent()) {
                Record record = optionalRecord.get();
                record.setName(newName);
                record.setAge(newAge);
                System.out.println("Updated: " + record);
            } else {
                System.out.println("Record with ID " + id + " not found.");
            }
        }

        // Usuwanie rekordu po ID
        @Override
        public void deleteRecord(int id) {
            Optional<Record> optionalRecord = getRecord(id);

            if (optionalRecord.isPresent()) {
                records.remove(optionalRecord.get());
                System.out.println("Deleted record with ID " + id);
            } else {
                System.out.println("Record with ID " + id + " not found.");
            }
        }

        // Wyświetlanie wszystkich rekordów
        @Override
        public void showAllRecords() {
            if (records.isEmpty()) {
                System.out.println("No records in the database.");
            } else {
                System.out.println("All records:");
                records.forEach(System.out::println);
            }
        }
    }
}

// Singleton - menedżer połączeń
class ConnectionManager {
    private static final ConnectionManager instance = new ConnectionManager();

    private ConnectionManager() {
    }

    public static ConnectionManager getInstance() {
        return instance;
    }

    public DatabaseConnection getConnection(String databaseName) {
        return Database.getInstance(databaseName).getConnection();
    }
}

public class Ztp01 {

    public static void main(String[] args) {
        ConnectionManager connectionManager = ConnectionManager.getInstance();

        DatabaseConnection c1 = connectionManager.getConnection("DB1");
        DatabaseConnection c2 = connectionManager.getConnection("DB1");
        DatabaseConnection c3 = connectionManager.getConnection("DB1");
        DatabaseConnection c4 = connectionManager.getConnection("DB1");
        DatabaseConnection d1 = connectionManager.getConnection("DB2");

        c1.addRecord("Karol", 23);
        c2.addRecord("Anna", 31);
        c3.showAllRecords(); // rekordy z c1 i c2 - ta sama baza

        d1.addRecord("Ewa", 40);
        d1.showAllRecords(); // tylko Ewa - inna baza

        System.out.println(c1 == c4); // true - czwarte połączenie to pierwsze
        System.out.println(c1 == c2); // false
        System.out.println(Database.getInstance("DB1") == Database.getInstance("DB1")); // true
    }
}
