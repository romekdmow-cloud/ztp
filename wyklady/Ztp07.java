import java.util.HashMap;
import java.util.Map;

class Order {
    private Map<String, Boolean> products = new HashMap<>(); // Produkty: nazwa -> czy spakowany
    private State state = new Created(); // aktualny stan zamowienia

    // Dodaje produkt do zamówienia
    public void addProduct(String product) {
        state.addProduct(product);
    }

    // Zatwierdza zamówienie
    public void submitOrder() {
        state.submitOrder();
    }

    // Oznacza zamówienie jako opłacone
    public void confirmPayment() {
        state.confirmPayment();
    }

    // Oznacza dany produkt jako spakowany
    public void packProduct(String product) {
        state.packProduct(product);
    }

    // Wysyła zamówienie
    public void shipOrder() {
        state.shipOrder();
    }

    // Anuluje zamówienie
    public void cancelOrder() {
        state.cancelOrder();
    }

    // Wyświetla szczegóły zamówienia
    public void showOrderDetails() {
        System.out.println("Zamówienie [" + state.name + "]:");
        for (Map.Entry<String, Boolean> product : products.entrySet()) {
            System.out.println(" - " + product.getKey() + ": " + (product.getValue() ? "Spakowany" : "Nie spakowany"));
        }
    }

    // stany sa prywatne, wiec z zewnatrz nie da sie ustawic stanu na sile
    // domyslnie kazda operacja jest niedozwolona, stany nadpisuja tylko to co moga robic
    private abstract class State {
        final String name;

        State(String name) {
            this.name = name;
        }

        void addProduct(String product) { denied("dodanie produktu"); }
        void submitOrder() { denied("zlozenie zamowienia"); }
        void confirmPayment() { denied("potwierdzenie platnosci"); }
        void packProduct(String product) { denied("pakowanie produktu"); }
        void shipOrder() { denied("wyslanie zamowienia"); }

        // anulowac mozna wszedzie poza Wyslane i Anulowane (tam jest nadpisane)
        void cancelOrder() {
            System.out.println("Zamówienie zostało anulowane.");
            state = new Canceled();
        }

        void denied(String operation) {
            System.out.println("Niedozwolone: " + operation + " w stanie " + name + ".");
        }
    }

    private class Created extends State {
        Created() { super("Nowe"); }

        void addProduct(String product) {
            if (products.containsKey(product)) {
                System.out.println("Produkt " + product + " jest juz w zamowieniu.");
                return;
            }
            products.put(product, false);
            System.out.println("Dodano produkt: " + product);
        }

        void submitOrder() {
            if (products.isEmpty()) {
                System.out.println("Nie mozna zlozyc pustego zamowienia.");
                return;
            }
            System.out.println("Zamówienie zostało złożone i oczekuje na opłatę.");
            state = new Submitted();
        }
    }

    private class Submitted extends State {
        Submitted() { super("Zlozone"); }

        void confirmPayment() {
            System.out.println("Płatność została potwierdzona.");
            state = new Paid();
        }
    }

    private class Paid extends State {
        Paid() { super("Oplacone"); }

        void packProduct(String product) {
            if (!products.containsKey(product)) {
                System.out.println("Produktu " + product + " nie ma w zamowieniu.");
                return;
            }
            if (products.get(product)) {
                System.out.println("Produkt " + product + " jest juz spakowany.");
                return;
            }
            products.put(product, true);
            System.out.println("Produkt " + product + " został spakowany.");
            if (!products.containsValue(false)) {
                System.out.println("Wszystkie produkty spakowane.");
                state = new Packed();
            }
        }

        void cancelOrder() {
            System.out.println("Środki zostały zwrócone klientowi.");
            super.cancelOrder();
        }
    }

    // rozbudowa: stan Spakowane, wyslac mozna dopiero stad
    private class Packed extends State {
        Packed() { super("Spakowane"); }

        void shipOrder() {
            System.out.println("Zamówienie zostało wysłane.");
            state = new Shipped();
        }

        void cancelOrder() {
            System.out.println("Środki zostały zwrócone klientowi.");
            super.cancelOrder();
        }
    }

    private class Shipped extends State {
        Shipped() { super("Wyslane"); }

        void cancelOrder() { denied("anulowanie"); }
    }

    private class Canceled extends State {
        Canceled() { super("Anulowane"); }

        void cancelOrder() { denied("anulowanie"); }
    }
}

public class Ztp07 {
    // Program główny
    public static void main(String[] args) {
        Order order = new Order();

        // Dodawanie produktów
        order.addProduct("Laptop");
        order.addProduct("Myszka");
        order.showOrderDetails();

        // Złożenie zamówienia
        order.submitOrder();

        // Potwierdzenie płatności
        order.confirmPayment();

        // Spakowanie produktów
        order.packProduct("Laptop");
        order.packProduct("Myszka");
        order.showOrderDetails();

        // Wysłanie zamówienia
        order.shipOrder();
        order.showOrderDetails();

        System.out.println("\n=== Operacje niedozwolone ===");
        Order order2 = new Order();
        order2.submitOrder();          // puste zamowienie
        order2.addProduct("Monitor");
        order2.addProduct("Monitor");  // duplikat
        order2.addProduct("Kabel");
        order2.confirmPayment();       // jeszcze nie zlozone
        order2.packProduct("Monitor"); // jeszcze nie oplacone
        order2.submitOrder();
        order2.addProduct("Klawiatura"); // juz zlozone
        order2.shipOrder();            // nieoplacone
        order2.confirmPayment();
        order2.packProduct("Telefon"); // nie ma go w zamowieniu
        order2.packProduct("Monitor");
        order2.packProduct("Monitor"); // juz spakowany
        order2.shipOrder();            // nie wszystko spakowane
        order2.showOrderDetails();
        order.cancelOrder();           // pierwsze zamowienie jest juz wyslane

        System.out.println("\n=== Anulowanie przed platnoscia ===");
        Order order3 = new Order();
        order3.addProduct("Sluchawki");
        order3.submitOrder();
        order3.cancelOrder();
        order3.confirmPayment();       // po anulowaniu nic nie przejdzie
        order3.cancelOrder();
        order3.showOrderDetails();     // zawartosc zostaje

        System.out.println("\n=== Anulowanie po platnosci ===");
        order2.cancelOrder();          // order2 jest oplacone, wiec bedzie zwrot
        order2.packProduct("Kabel");
        order2.showOrderDetails();
    }
}
