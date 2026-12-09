import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

// Klasa reprezentująca punkt
class Point {
    // Współrzędne punktu
    private int x;
    private int y;

    public Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    // Gettery do pobierania wartości współrzędnych
    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}

// Klasa reprezentująca figurę
class Figure {
    // Punkty, które tworzą figurę
    private List<Point> points;

    public Figure(List<Point> points) {
        this.points = points;
    }

    @Override
    public String toString() {
        return "Figura: " + points.toString();
    }
}

// Klasa reprezentująca rysunek
class Drawing {
    // Lista figur tworzących rysunek
    private List<Figure> figures;

    public Drawing(List<Figure> figures) {
        this.figures = figures;
    }

    @Override
    public String toString() {
        return "Rysunek: \n" + figures.stream().map(figure -> figure.toString()).collect(Collectors.joining("\n"));
    }
}

class DrawingBuilder {
    private List<Figure> figures = new ArrayList<>();
    private List<Point> currentPoints = null;

    public DrawingBuilder moveTo(int x, int y) {
        finishFigure();
        currentPoints = new ArrayList<>();
        currentPoints.add(new Point(x, y));
        return this;
    }

    public DrawingBuilder lineTo(int x, int y) {
        if (currentPoints == null)
            throw new IllegalStateException("Nie można dodać punktu - najpierw wywołaj moveTo!");
        currentPoints.add(new Point(x, y));
        return this;
    }

    public DrawingBuilder close() {
        if (currentPoints == null)
            throw new IllegalStateException("Nie można zamknąć figury, która nie została rozpoczęta!");
        currentPoints.add(currentPoints.get(0));
        finishFigure();
        return this;
    }

    public Drawing build() {
        finishFigure();
        Drawing drawing = new Drawing(figures);
        figures = new ArrayList<>();
        return drawing;
    }

    private void finishFigure() {
        if (currentPoints != null) {
            figures.add(new Figure(currentPoints));
            currentPoints = null;
        }
    }
}

public class Ztp03 {
    public static void main(String[] args) {
        DrawingBuilder builder = new DrawingBuilder();
        Drawing rysunek = builder
                .moveTo(100, 400)
                .lineTo(200, 50)
                .lineTo(450, 300)
                .lineTo(250, 250)
                .close()
                .moveTo(300, 350)
                .lineTo(350, 100)
                .lineTo(50, 200)
                .build();
        System.out.println(rysunek);

        Drawing rysunek2 = builder
                .moveTo(0, 0)
                .lineTo(10, 10)
                .build();
        System.out.println("\nDrugi rysunek z tego samego buildera:");
        System.out.println(rysunek2);
        System.out.println("\nPierwszy rysunek po zbudowaniu drugiego:");
        System.out.println(rysunek);

        System.out.println("\nBłędy:");
        try {
            new DrawingBuilder().lineTo(10, 10);
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }

        try {
            new DrawingBuilder().close();
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }

        try {
            new DrawingBuilder().moveTo(1, 1).lineTo(2, 2).close().lineTo(3, 3);
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }
}
