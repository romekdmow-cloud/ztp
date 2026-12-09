import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// wspolny interfejs dla zadania i grupy (Composite)
interface ProjectItem {
    String getName();
    LocalDate getStartDate();
    LocalDate getEndDate();
    boolean isCompleted();
    boolean isLate();
    void markAsCompleted(LocalDate completionDate);
    String getStatus();
    int countTasks();
    int countDone();
    void print(String indent);

    // liczymy po zadaniach elementarnych, a nie srednia z podgrup
    default int getProgress() {
        return countTasks() == 0 ? 0 : 100 * countDone() / countTasks();
    }
}

class Task implements ProjectItem {
    private final String name;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private boolean isCompleted = false;
    private boolean isLate = false;

    // Konstruktor klasy Task, ustawiający nazwę oraz daty początku i końca zadania
    public Task(String name, LocalDate startDate, LocalDate endDate) {
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    // Oznacza zadanie jako wykonane; przyjmuje datę wykonania i sprawdza,
    // czy zadanie wykonano na czas
    public void markAsCompleted(LocalDate completionDate) {
        if (isCompleted)
            return;

        isCompleted = true;
        isLate = completionDate.isAfter(endDate);
    }

    // Zwraca status zadania: "Completed", "Completed Late" lub "Pending"
    public String getStatus() {
        if (isCompleted) {
            return isLate ? "[Completed Late]" : "[Completed]";
        }
        return "[Pending]";
    }

    // Używana do wyświetlenia szczegółów zadania wraz ze statusem
    @Override
    public String toString() {
        return name + " (" + startDate + " to " + endDate + ") - Status: " + getStatus();
    }

    // Gettery dla pól
    public String getName() {
        return name;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public boolean isCompleted() {
        return isCompleted;
    }

    public boolean isLate() {
        return isLate;
    }

    public int countTasks() {
        return 1;
    }

    public int countDone() {
        return isCompleted ? 1 : 0;
    }

    public void print(String indent) {
        System.out.println(indent + this);
    }
}

// grupa nic nie trzyma u siebie, wszystko liczy z dzieci
// pusta grupa: brak dat, status [Empty], 0%, nie blokuje ukonczenia rodzica
class TaskGroup implements ProjectItem {
    private final String name;
    protected final List<ProjectItem> children = new ArrayList<>();

    public TaskGroup(String name) {
        this.name = name;
    }

    public TaskGroup add(ProjectItem item) {
        children.add(item);
        return this;
    }

    public String getName() {
        return name;
    }

    public LocalDate getStartDate() {
        LocalDate min = null;
        for (ProjectItem c : children)
            if (c.getStartDate() != null && (min == null || c.getStartDate().isBefore(min)))
                min = c.getStartDate();
        return min;
    }

    public LocalDate getEndDate() {
        LocalDate max = null;
        for (ProjectItem c : children)
            if (c.getEndDate() != null && (max == null || c.getEndDate().isAfter(max)))
                max = c.getEndDate();
        return max;
    }

    public boolean isCompleted() {
        if (countTasks() == 0)
            return false;
        for (ProjectItem c : children)
            if (c.countTasks() > 0 && !c.isCompleted()) // puste grupy pomijamy
                return false;
        return true;
    }

    public boolean isLate() {
        for (ProjectItem c : children)
            if (c.isLate())
                return true;
        return false;
    }

    // oznaczenie grupy = oznaczenie wszystkiego co w niej jeszcze nie jest zrobione
    public void markAsCompleted(LocalDate completionDate) {
        for (ProjectItem c : children)
            c.markAsCompleted(completionDate);
    }

    public String getStatus() {
        if (countTasks() == 0)
            return "[Empty]";
        if (isCompleted())
            return isLate() ? "[Completed Late]" : "[Completed]";
        return countDone() > 0 ? "[In Progress]" : "[Pending]";
    }

    public int countTasks() {
        int sum = 0;
        for (ProjectItem c : children)
            sum += c.countTasks();
        return sum;
    }

    public int countDone() {
        int sum = 0;
        for (ProjectItem c : children)
            sum += c.countDone();
        return sum;
    }

    public void print(String indent) {
        System.out.println(indent + name + " (" + getStartDate() + " to " + getEndDate() + ") - Status: "
                + getStatus() + " " + getProgress() + "%");
        for (ProjectItem c : children)
            c.print(indent + "    ");
    }
}

// wystarczy zrobic jeden wariant. Oznaczenie calej grupy robi tylko pierwszy wariant,
// bo oznaczenie wszystkich znaczyloby ze zrobilismy kilka alternatyw naraz, co nie ma sensu.
// w postepie liczy sie jak jedno zadanie
class AlternativeGroup extends TaskGroup {
    public AlternativeGroup(String name) {
        super(name + " (alternatywa)");
    }

    public boolean isCompleted() {
        for (ProjectItem c : children)
            if (c.isCompleted())
                return true;
        return false;
    }

    public void markAsCompleted(LocalDate completionDate) {
        if (!isCompleted() && !children.isEmpty())
            children.get(0).markAsCompleted(completionDate);
    }

    public int countTasks() {
        return children.isEmpty() ? 0 : 1;
    }

    public int countDone() {
        return isCompleted() ? 1 : 0;
    }
}

public class Ztp05 {
    public static void main(String[] args) {
        // Przykładowe zadania
        Task task1 = new Task("1A - Implementacja algorytmu sortowania", LocalDate.of(2026, 10, 21),
                LocalDate.of(2026, 10, 27));
        Task task2 = new Task("1B - Analiza złożoności czasowej", LocalDate.of(2026, 10, 24),
                LocalDate.of(2026, 10, 31));
        Task task3 = new Task("2A - Projektowanie schematu bazy danych", LocalDate.of(2026, 10, 28),
                LocalDate.of(2026, 11, 3));
        Task task4 = new Task("2B - Tworzenie zapytań SQL", LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

        // Oznaczanie przykładowych zadań jako wykonane (z różnymi datami ukończenia)
        task1.markAsCompleted(LocalDate.of(2026, 10, 25)); // Wykonane na czas
        task2.markAsCompleted(LocalDate.of(2026, 11, 1)); // Wykonane z opóźnieniem
        // task3 i task4 są jeszcze niewykonane

        // Lista zadań (przykładowa organizacja wyłącznie według nazw)
        List<Task> tasks = new ArrayList<>();
        tasks.add(task1);
        tasks.add(task2);
        tasks.add(task3);
        tasks.add(task4);

        // Wyświetlanie listy zadań i ich statusów
        System.out.println("Lista zadań:");
        for (Task task : tasks) {
            System.out.println(task);
        }

        // hierarchia
        Task task5 = new Task("2C - Indeksy", LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 20));
        Task task6 = new Task("2D - Raport w PDF", LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 30));
        Task task7 = new Task("2D - Raport w HTML", LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 30));
        task5.markAsCompleted(LocalDate.of(2026, 11, 10));

        TaskGroup etap1 = new TaskGroup("Etap 1 - Algorytmy").add(task1).add(task2);
        TaskGroup raport = new AlternativeGroup("2D - Raport").add(task6).add(task7);
        TaskGroup sql = new TaskGroup("SQL").add(task4).add(task5);
        TaskGroup etap2 = new TaskGroup("Etap 2 - Bazy danych").add(task3).add(sql).add(raport);
        TaskGroup etap3 = new TaskGroup("Etap 3 - Prezentacja");
        TaskGroup projekt = new TaskGroup("Projekt semestralny").add(etap1).add(etap2).add(etap3);

        System.out.println("\nStruktura projektu:");
        projekt.print("");

        // tu widac ze srednia z podgrup dalaby zly wynik
        System.out.println("\nPostep etapu 2: " + etap2.getProgress() + "%, a srednia z dzieci: "
                + (task3.getProgress() + sql.getProgress() + raport.getProgress()) / 3 + "%");

        System.out.println("\nOznaczam raport (grupa alternatywna) jako zrobiony:");
        raport.markAsCompleted(LocalDate.of(2026, 11, 25));
        raport.print("");

        System.out.println("\nOznaczam caly etap 2 jako zrobiony:");
        etap2.markAsCompleted(LocalDate.of(2026, 12, 2));
        projekt.print("");
    }
}
