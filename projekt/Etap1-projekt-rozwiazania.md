# Aplikacja do planowania posiłków - Etap I: projekt rozwiązania

**Przedmiot:** Zaawansowane Techniki Programistyczne
**Zespół:** Mateusz Szarkowski, Michał Walczyk, Damian Moniuszko, Wiktor Żakowicz, Tymon Czarniawski
**Język / technologia:** Java (aplikacja konsolowa, później ewentualnie prosty interfejs)
**Diagram klas:** `diagram-klas.drawio` (otwierać w draw.io / app.diagrams.net)

---

## 1. Cel aplikacji

Aplikacja ma pomóc użytkownikowi zaplanować, co je w ciągu tygodnia, i na tej podstawie zrobić zakupy. Użytkownik trzyma w programie własną bazę przepisów, układa z nich plan na konkretne dni i pory dnia, a program sam liczy kalorie i makroskładniki oraz generuje listę zakupów.

### Najważniejsze funkcjonalności

1. **Przepisy.** Dodawanie przepisów: składniki z ilościami (w gramach), sposób przygotowania, liczba porcji. Przepis może korzystać z innego przepisu, np. „spaghetti” używa „sosu pomidorowego”.
2. **Wartości odżywcze.** Każdy produkt ma kcal, białko, tłuszcze i węglowodany na 100 g, a program liczy z nich wartości dla całego przepisu i dla jednej porcji.
3. **Plan posiłków.** Przypisywanie przepisów do dni i pór dnia (śniadanie, obiad, kolacja…) z podaną liczbą porcji.
4. **Ograniczenia żywieniowe.** Wykluczone składniki, alergeny, maksymalna liczba kalorii na porcję. Przy wyborze dania program pokazuje tylko pasujące przepisy.
5. **Lista zakupów.** Tworzy się automatycznie z planu. Te same produkty z różnych przepisów są sumowane, a ilości przeliczane przez liczbę porcji.
6. **Kopiowanie planów.** Np. skopiowanie zeszłego tygodnia na kolejny i drobne poprawki.
7. **Historia i podsumowania.** Historia posiłków, podsumowanie kalorii i makro na dzień lub cały plan, statystyki najczęściej używanych przepisów.
8. **Import i eksport.** Zapis i odczyt planu oraz przepisów (JSON).

---

## 2. Ogólny opis diagramu

Diagram podzieliliśmy na 5 części. Każda odpowiada jednej decyzji projektowej i jednej osobie z zespołu:

| Część diagramu | Wzorzec | Kto |
|---|---|---|
| Przepisy i składniki | **Composite** (strukturalny) | Michał Walczyk |
| Ograniczenia żywieniowe (filtry) | **Decorator** (strukturalny) | Damian Moniuszko |
| Kopiowanie planów | **Prototype** (kreacyjny) | Tymon Czarniawski |
| Lista zakupów, historia, kontrola kalorii | **Observer** (behawioralny) | Mateusz Szarkowski |
| Podsumowania i eksport | **Visitor** (behawioralny) | Wiktor Żakowicz |

**Główne klasy domenowe** (wspólne dla wszystkich):
- `Produkt`: nazwa, alergeny, wartości odżywcze na 100 g.
- `WartosciOdzywcze`: kcal, białko, tłuszcze, węglowodany. Ma metody `dodaj()` i `razy()`, żeby łatwo sumować i przeliczać.
- `Przepis`: nazwa, opis przygotowania, liczba porcji, lista elementów.
- `PlanPosilkow` → `DzienPlanu` → `Posilek`. Plan ma dni, dzień ma posiłki, a posiłek wskazuje na przepis, porę dnia i liczbę porcji.
- `KsiazkaPrzepisow`: baza przepisów użytkownika.

**Legenda strzałek** (tak jak w naszym projekcie z OOP):
- różowa linia z pełnym rombem: kompozycja, czyli część nie istnieje bez całości (np. dzień planu bez planu);
- linia z pustym rombem: agregacja, czyli całość trzyma referencje do obiektów, które mogą istnieć osobno;
- przerywana linia z pustym trójkątem: implementacja interfejsu;
- ciągła linia z pustym trójkątem: dziedziczenie;
- zwykła strzałka: asocjacja; przerywana strzałka: zależność (używa / tworzy).

---

## 3. Decyzje projektowe

### Decyzja 1: Przepis jako drzewo składników - **Composite** (Michał Walczyk)

**Problem.**
Przepis składa się ze składników, ale w praktyce często używa też innych przepisów: spaghetti z sosem pomidorowym, sałatka z domowym sosem, ciasto z kremem. Gdybyśmy w `Przepis` trzymali osobno `List<Skladnik>` i `List<Przepis>`, to każda operacja (liczenie kalorii, alergeny, lista zakupów, sprawdzanie czy zawiera produkt) musiałaby mieć dwie pętle i `if`-y „czy to składnik, czy przepis”. Do tego przepis w przepisie może mieć kolejny przepis, więc robi się z tego drzewo.

**Przewidywany wektor zmian.**
- dochodzą nowe operacje na przepisie (np. koszt przepisu, czas przygotowania);
- mogą dojść nowe rodzaje elementów (np. „składnik opcjonalny”, „przyprawa do smaku” bez ilości);
- przepisy będą coraz bardziej zagnieżdżone.

**Rozwiązanie.**
Wspólny interfejs `ElementPrzepisu` (komponent) z metodami `getWartosci(mnoznik)`, `getAlergeny()`, `zawiera(produkt)` i `dodajDoListy(lista, mnoznik)`.
- `PozycjaSkladnika` to **liść**: produkt + ilość w gramach. Liczy wartości z produktu.
- `Przepis` to **kompozyt**: ma `List<ElementPrzepisu>` i każdą operację deleguje do dzieci (np. sumuje ich wartości).

Dzięki temu `Przepis` nie wie, czy jego dzieckiem jest składnik, czy inny przepis. Woła po prostu `element.getWartosci(...)`.

```java
// Przepis (kompozyt)
public WartosciOdzywcze getWartosci(double mnoznik) {
    WartosciOdzywcze suma = new WartosciOdzywcze();
    for (ElementPrzepisu e : elementy)
        suma = suma.dodaj(e.getWartosci(mnoznik));
    return suma;
}
```

**Uzasadnienie.**
Klient (plan, lista zakupów, filtry) traktuje pojedynczy składnik i cały przepis tak samo. Nowy rodzaj elementu to po prostu nowa klasa implementująca `ElementPrzepisu`, bez zmian w `Przepis`. Robiliśmy to samo na ćwiczeniach z zadaniami w projekcie (Ztp05), gdzie grupa liczyła wszystko z dzieci.

**Alternatywy.**
- Dwie osobne listy w przepisie (składniki + podprzepisy). Prostsze na start, ale wszystkie operacje są pisane dwa razy i nie da się zrobić głębszego zagnieżdżenia bez kolejnych `if`-ów.
- Brak podprzepisów, tylko płaska lista składników. Najprostsze, ale użytkownik musiałby przepisywać sos do każdego dania.

**Na co uważać.** W `Przepis.dodaj()` trzeba sprawdzić, czy nie dodajemy przepisu do samego siebie (cykl). Inaczej rekurencja się nie skończy.

---

### Decyzja 2: Ograniczenia żywieniowe jako nakładane filtry - **Decorator** (Damian Moniuszko)

**Problem.**
Użytkownik może mieć dowolną kombinację ograniczeń: bez glutenu, bez laktozy, bez orzechów, bez konkretnego produktu (np. „nie lubię brokułów”), maks. 600 kcal na porcję. Jedna klasa `Filtr` z mnóstwem pól i `if`-ów rozrasta się przy każdym nowym ograniczeniu. Z kolei osobna klasa na każdą kombinację (`FiltrBezGlutenuIMax600`) to eksplozja klas.

**Przewidywany wektor zmian.**
- nowe rodzaje ograniczeń (wegetariańskie, min. białka, czas przygotowania…);
- różne kombinacje u różnych użytkowników, zmieniane w trakcie działania programu.

**Rozwiązanie.**
- Interfejs `FiltrPrzepisow` z jedną metodą `czyPasuje(przepis)`.
- `WszystkiePrzepisy` to podstawowy filtr, który przepuszcza wszystko.
- Abstrakcyjny `FiltrDekorator` trzyma `wewnetrzny` filtr i domyślnie deleguje do niego.
- Konkretne dekoratory: `BezAlergenu`, `BezSkladnika` i `MaxKaloriiNaPorcje`. Każdy najpierw pyta filtr wewnętrzny, a potem dokłada swój warunek.
- `ProfilZywieniowy` przechowuje ustawienia użytkownika i w `utworzFiltr()` składa z nich łańcuch dekoratorów.
- `KsiazkaPrzepisow.wyszukaj(filtr)` zwraca tylko pasujące przepisy.

```java
FiltrPrzepisow f = new MaxKaloriiNaPorcje(
                     new BezAlergenu(
                       new WszystkiePrzepisy(), Alergen.GLUTEN), 600);

// BezAlergenu
public boolean czyPasuje(Przepis p) {
    return super.czyPasuje(p) && !p.getAlergeny().contains(alergen);
}
```

Tu dobrze widać współpracę z Composite: `p.getAlergeny()` samo zbiera alergeny z całego drzewa przepisu.

**Uzasadnienie.**
Każde ograniczenie to osobna, mała klasa (jedna odpowiedzialność), którą można dowolnie łączyć z innymi w czasie działania programu. Nowe ograniczenie nie wymaga zmian w istniejących klasach (Open/Closed). Wzorujemy się na przykładzie z wykładu 4 (dekoratory na `Writer`) i na ćwiczeniu Ztp06.

**Alternatywy.**
- Jedna klasa z polami `wykluczone`, `alergeny`, `maxKcal`: łatwa, ale każde nowe ograniczenie oznacza zmianę tej klasy.
- Lista warunków (`List<Warunek>`) sprawdzana w pętli: też dobre i podobnie elastyczne. Wybraliśmy Decorator, bo był na wykładzie i pozwala w przyszłości, żeby dekorator nie tylko filtrował, ale też np. logował albo zliczał odrzucone przepisy.

**Na co uważać.** Dekorator nie ma sensu, jeśli zawsze używamy dokładnie tych samych filtrów w tej samej kolejności. U nas kombinacja zależy od użytkownika, więc się opłaca.

---

### Decyzja 3: Kopiowanie planów - **Prototype** (Tymon Czarniawski)

**Problem.**
Użytkownik chce skopiować np. plan z zeszłego tygodnia i trochę go zmienić. Plan to cała struktura: plan → dni → posiłki. Gdyby kopiowanie robił „ktoś z zewnątrz”, musiałby znać wszystkie pola wszystkich klas, a każde nowe pole w `DzienPlanu` czy `Posilek` psułoby kopiowanie.

**Przewidywany wektor zmian.**
- dodawanie nowych pól do planu, dnia i posiłku (np. notatka, „posiłek zjedzony”);
- inne rodzaje kopiowania: z przesunięciem dat, tylko wybrane dni, szablony planów („tydzień na masę”).

**Rozwiązanie.**
Interfejs `Kopiowalny<T>` z metodą `kopiuj()`. Implementują go `PlanPosilkow`, `DzienPlanu` i `Posilek`. Każda klasa sama wie, jak się skopiować:
- `PlanPosilkow.kopiuj()` tworzy nowy plan i woła `kopiuj()` na każdym dniu (**kopia głęboka**);
- `DzienPlanu.kopiuj()` kopiuje datę i woła `kopiuj()` na posiłkach;
- `Posilek.kopiuj()` kopiuje porę i porcje, ale **przepis zostaje tą samą referencją** (kopia płytka). Przepis jest w książce przepisów i nie chcemy go duplikować.
- Po skopiowaniu można zawołać `przesunDaty(7)`, żeby plan trafił na następny tydzień.

```java
public PlanPosilkow kopiuj() {
    PlanPosilkow kopia = new PlanPosilkow(nazwa + " (kopia)");
    for (DzienPlanu d : dni)
        kopia.dni.add(d.kopiuj());
    return kopia;   // obserwatorow celowo NIE kopiujemy
}
```

**Uzasadnienie.**
Kopiowanie jest tam, gdzie są dane, więc klasa sama odpowiada za swoje pola. Kopia głęboka dni i posiłków daje to, że zmiana w kopii nie psuje oryginału (historia zostaje nietknięta). Przepisów nie kopiujemy, bo to wspólne dane. Ważna decyzja: **nie kopiujemy listy obserwatorów** (patrz decyzja 4), bo kopia to nowy plan i nie powinna np. dopisywać się do listy zakupów starego planu.

**Alternatywy.**
- `Cloneable` i `clone()` z Javy: działa, ale domyślnie robi kopię płytką, trzeba łapać wyjątek i łatwo o błąd. Własna metoda `kopiuj()` jest czytelniejsza.
- Konstruktor kopiujący (`new PlanPosilkow(innyPlan)`): też dobre, ale nie da się go wywołać „polimorficznie” na interfejsie.
- Serializacja do JSON i z powrotem (mamy eksport): działa, ale to przesada przy zwykłym kopiowaniu.

---

### Decyzja 4: Automatyczna lista zakupów i historia - **Observer** (Mateusz Szarkowski)

**Problem.**
Po każdej zmianie planu (dodanie lub usunięcie posiłku) kilka rzeczy musi się zaktualizować:
- lista zakupów (doliczyć albo odjąć składniki),
- historia posiłków,
- kontrola dziennego limitu kalorii (ostrzeżenie, gdy dzień przekroczy limit).

Gdyby `PlanPosilkow` sam wołał `listaZakupow.dodaj(...)`, `historia.zapisz(...)`, `kontrola.sprawdz(...)`, to plan znałby wszystkie te klasy (silne sprzężenie), a każdy nowy odbiorca wymagałby zmiany w `PlanPosilkow`. Odpytywanie planu co chwilę („czy coś się zmieniło?”) też odpada, bo to marnowanie czasu (wykład 8, rozwiązania naiwne).

**Przewidywany wektor zmian.**
- nowi odbiorcy zmian: przypomnienia, automatyczny zapis do pliku, odświeżanie widoku w GUI;
- odbiorców chcemy włączać i wyłączać w trakcie działania (np. użytkownik wyłącza kontrolę kalorii).

**Rozwiązanie.**
- `PlanPosilkow` to **obiekt obserwowany** (Subject). Ma listę `obserwatorzy` oraz metody `dodajObserwatora()`, `usunObserwatora()` i prywatne `powiadom()`.
- `ObserwatorPlanu` to interfejs z metodą `planZmieniony(ZmianaPlanu z)`.
- `ZmianaPlanu` niesie informację o zmianie (**model push**): typ (`DODANO` / `USUNIETO`), datę i posiłek.
- Obserwatory:
  - `ListaZakupow` przy `DODANO` woła `posilek.getPrzepis().dodajDoListy(this, mnoznik)`, czyli korzysta z Composite. Przy `USUNIETO` robi to samo z ujemnym mnożnikiem.
  - `HistoriaPosilkow` zapisuje posiłki.
  - `KontrolaKalorii` sumuje kalorie dnia i wypisuje ostrzeżenie po przekroczeniu limitu.

```java
public void dodajPosilek(LocalDate d, PoraDnia pora, Przepis p, int porcje) {
    Posilek posilek = new Posilek(pora, p, porcje);
    znajdzDzien(d).dodaj(posilek);                        // najpierw zmiana stanu
    powiadom(new ZmianaPlanu(TypZmiany.DODANO, d, posilek)); // potem powiadomienie
}
private void powiadom(ZmianaPlanu z) {
    for (ObserwatorPlanu o : new ArrayList<>(obserwatorzy))
        o.planZmieniony(z);
}
```

**Uzasadnienie.**
Plan zna tylko interfejs `ObserwatorPlanu`, a nie konkretne klasy. Nowy odbiorca to nowa klasa plus `dodajObserwatora()`, bez zmian w planie (Open/Closed). Obserwatorów można dodawać i usuwać w trakcie działania. Wybraliśmy **push**, bo wszyscy nasi obserwatorzy potrzebują tych samych danych (jaki posiłek, kiedy, dodany czy usunięty). Przy **pull** musieliby sami grzebać w planie i znać jego API.

**Alternatywy.**
- Lista zakupów liczona „na żądanie” z całego planu (bez Observera): prostsze i też by działało, ale historia i kontrola kalorii i tak potrzebują informacji o zmianach, a przy dużym planie liczymy wszystko od nowa.
- Mediator (też z wykładu 8): ma sens, gdy wiele obiektów komunikuje się nawzajem. U nas jest jeden nadawca i wielu odbiorców, więc Observer pasuje lepiej.

**Na co uważać** (z wykładu):
- kolejność powiadamiania obserwatorów nie jest gwarantowana, więc żaden obserwator nie może zakładać, że inny już się wykonał;
- obserwator nie powinien zmieniać planu w `planZmieniony()`, bo grozi to cyklicznymi powiadomieniami;
- przy kopiowaniu planu obserwatorów nie kopiujemy (decyzja 3);
- przy pętli robimy kopię listy (`new ArrayList<>(...)`), żeby obserwator mógł się wypisać w trakcie powiadamiania.

---

### Decyzja 5: Podsumowania, statystyki i eksport - **Visitor** (Wiktor Żakowicz)

**Problem.**
Na strukturze planu (plan → dni → posiłki) chcemy robić coraz więcej różnych operacji:
- podsumowanie wartości odżywczych (na dzień i na cały plan),
- statystyki wykorzystania przepisów (który przepis najczęściej),
- eksport do JSON (a w przyszłości np. CSV albo PDF).

Gdyby każda taka operacja była metodą w `PlanPosilkow`, `DzienPlanu` i `Posilek`, to klasy domenowe puchłyby od kodu, który nie jest ich główną odpowiedzialnością (np. formatowanie JSON w klasie `Posilek`), a każda nowa operacja oznaczałaby zmianę wszystkich trzech klas.

**Przewidywany wektor zmian.**
- **dochodzą nowe operacje** (nowe raporty, formaty eksportu), co jest bardzo prawdopodobne;
- **struktura planu jest stabilna** (plan, dzień, posiłek), więc nowe rodzaje elementów raczej się nie pojawią.

Visitor opłaca się właśnie w takiej sytuacji: dużo nowych operacji, stała hierarchia klas.

**Rozwiązanie.**
- Interfejs `OdwiedzajacyPlan` z metodami `odwiedz(PlanPosilkow)`, `odwiedz(DzienPlanu)` i `odwiedz(Posilek)`.
- Każdy element ma metodę `accept(OdwiedzajacyPlan v)`, która woła `v.odwiedz(this)`. To jest **podwójne wywołanie (double dispatch)** z wykładu 9: najpierw wywołanie wirtualne `accept`, a potem przeciążenie `odwiedz` wybrane po statycznym typie `this`.
- Plan i dzień w `accept` przekazują visitora dalej do swoich dzieci, czyli przechodzenie po strukturze jest w elementach.
- Konkretne visitory:
  - `PodsumowanieWartosci` sumuje `WartosciOdzywcze` na dzień i dla całego planu;
  - `StatystykiPrzepisow` liczy, ile razy użyto każdego przepisu;
  - `EksportJson` buduje tekst JSON.
- Import (`ImportJson`) jest osobną klasą, bo Visitor tylko czyta istniejącą strukturę, a import ją tworzy.

```java
// DzienPlanu
public void accept(OdwiedzajacyPlan v) {
    v.odwiedz(this);
    for (Posilek p : posilki)
        p.accept(v);
}

// PodsumowanieWartosci
public void odwiedz(Posilek p) {
    suma = suma.dodaj(p.getPrzepis().getWartosci(p.getMnoznik()));
}
```

**Uzasadnienie.**
Każda operacja to osobna klasa, a cały jej kod jest w jednym miejscu. Klasy `PlanPosilkow`, `DzienPlanu` i `Posilek` zostają małe i zajmują się tylko danymi. Nowy raport albo format eksportu to nowa klasa, bez zmian w planie. Nie używamy też `instanceof` i rzutowań.

**Alternatywy.**
- Metody w klasach domenowych (`plan.podsumuj()`, `plan.doJson()`): proste, ale łamią pojedynczą odpowiedzialność i każda nowa operacja zmienia 3 klasy.
- `instanceof` w pętli po elementach: działa, ale łatwo zapomnieć o jakimś typie i kompilator tego nie wyłapie.
- Wersja generyczna `OdwiedzajacyPlan<T>` z wartością zwracaną (jak na wykładzie): ładniejsza, ale nasi visitorzy zbierają wynik w polach (suma, mapa, StringBuilder), więc wystarczy `void` i getter na koniec.

**Wady, o których wiemy.** Dodanie nowej klasy do struktury (np. `Tydzien`) wymaga dopisania metody we wszystkich visitorach. Uważamy, że u nas to mało prawdopodobne. Visitor potrzebuje też dostępu do danych elementów (gettery).

---

## 4. Jak wzorce ze sobą współpracują (przykładowy scenariusz)

1. Użytkownik ustawia profil: bez glutenu, maks. 600 kcal. `ProfilZywieniowy.utworzFiltr()` składa dekoratory (**Decorator**).
2. `KsiazkaPrzepisow.wyszukaj(filtr)` zwraca pasujące przepisy. Alergeny i kalorie liczy drzewo przepisu (**Composite**).
3. Użytkownik dodaje posiłek do planu. Plan powiadamia obserwatorów, a lista zakupów, historia i kontrola kalorii same się aktualizują (**Observer**). Lista zakupów zbiera składniki z drzewa przepisu (**Composite**).
4. Na koniec tygodnia użytkownik generuje podsumowanie i eksportuje plan do JSON (**Visitor**).
5. W następnym tygodniu kopiuje plan, przesuwa daty o 7 dni i podmienia dwa obiady (**Prototype**).

---

## 5. Podział pracy i co każdy musi umieć wytłumaczyć

| Osoba | Wzorzec | Typ | Klasy na diagramie | Trudność |
|---|---|---|---|---|
| **Mateusz Szarkowski** | Observer | behawioralny | `PlanPosilkow` (subject), `ObserwatorPlanu`, `ZmianaPlanu`, `ListaZakupow`, `HistoriaPosilkow`, `KontrolaKalorii` | średni |
| **Michał Walczyk** | Composite | strukturalny | `ElementPrzepisu`, `PozycjaSkladnika`, `Przepis` | średni |
| **Tymon Czarniawski** | Prototype | kreacyjny | `Kopiowalny<T>`, `kopiuj()` w `PlanPosilkow` / `DzienPlanu` / `Posilek` | najłatwiejszy |
| **Wiktor Żakowicz** | Visitor | behawioralny | `OdwiedzajacyPlan`, `accept()`, `PodsumowanieWartosci`, `StatystykiPrzepisow`, `EksportJson` | najtrudniejszy |
| **Damian Moniuszko** | Decorator | strukturalny | `FiltrPrzepisow`, `WszystkiePrzepisy`, `FiltrDekorator`, `BezAlergenu`, `BezSkladnika`, `MaxKaloriiNaPorcje`, `ProfilZywieniowy` | średni |

Każdy przy swojej decyzji powinien umieć powiedzieć w 1-2 minuty:
1. jaki był problem (co by było źle bez wzorca),
2. jaki jest wektor zmian (co się może zmienić w przyszłości),
3. jak działa wzorzec u nas (pokazać klasy na diagramie),
4. dlaczego tak, a nie inaczej (alternatywa i czemu odrzucona).

### Krótka ściąga do wzorców

**Observer (Mateusz).** Jeden obiekt (podmiot) zmienia stan, a wielu zainteresowanych (obserwatorów) dostaje o tym automatycznie informację. Podmiot zna tylko interfejs obserwatora. Role: *Subject* (`PlanPosilkow`) i *Observer* (`ObserwatorPlanu`). Push to dane w powiadomieniu, pull to obserwator sam pyta podmiot. Zalety: luźne sprzężenie, dodawanie odbiorców w locie. Wady: trudniej śledzić przepływ, ryzyko cykli, „zapomniane” subskrypcje.

**Composite (Michał).** Obiekty układamy w drzewo i pojedynczy element (liść) traktujemy tak samo jak grupę (kompozyt). Role: *Component* (`ElementPrzepisu`), *Leaf* (`PozycjaSkladnika`), *Composite* (`Przepis`). Kompozyt deleguje operacje do dzieci i łączy wyniki. Zalety: klient nie rozróżnia liścia i grupy, łatwo dodać nowy typ elementu. Wady: wspólny interfejs bywa zbyt ogólny, trzeba pilnować cykli.

**Prototype (Tymon).** Nowy obiekt tworzymy przez skopiowanie istniejącego, a nie przez budowanie od zera. Obiekt sam wie, jak się skopiować (`kopiuj()`). Ważne: kopia płytka (kopiujemy referencje) a kopia głęboka (kopiujemy też obiekty w środku). U nas dni i posiłki kopiujemy głęboko, a przepisy płytko. Zalety: klient nie musi znać szczegółów obiektu, łatwo robić warianty. Wady: przy cyklicznych referencjach i skomplikowanych obiektach głęboka kopia bywa trudna.

**Visitor (Wiktor).** Operacje na strukturze obiektów wyciągamy do osobnych klas (visitorów). Elementy mają tylko `accept(visitor)`, który woła `visitor.odwiedz(this)`, czyli double dispatch. Zalety: nowa operacja to nowa klasa, operacja w jednym miejscu. Wady: nowa klasa elementu wymaga zmiany wszystkich visitorów. Opłaca się, gdy hierarchia jest stabilna, a operacji przybywa.

**Decorator (Damian).** Obiekt „opakowujemy” w inny obiekt o tym samym interfejsie, który dokłada swoje zachowanie i deleguje resztę do środka. Dekoratory można dowolnie nakładać na siebie. Role: *Component* (`FiltrPrzepisow`), *ConcreteComponent* (`WszystkiePrzepisy`), *Decorator* (`FiltrDekorator`), *ConcreteDecorator* (`BezAlergenu` itd.). Zalety: kombinacje bez eksplozji klas, nowe zachowanie bez zmiany starego kodu. Wady: dużo małych obiektów, czasem ważna kolejność.

---

## 6. Pytania, które może zadać prowadzący (i nasze odpowiedzi)

- **Czemu lista zakupów nie jest liczona po prostu z planu?** Mogłaby być, to prostsza alternatywa. Ale i tak potrzebujemy informacji o zmianach dla historii i kontroli kalorii, więc Observer załatwia wszystkie trzy przypadki jednym mechanizmem.
- **Czemu Decorator, a nie lista warunków?** Lista warunków też by była OK. Decorator wybraliśmy, bo dekorator może w przyszłości robić coś więcej niż filtrowanie (logowanie, liczenie odrzuconych), a struktura jest ta sama co na wykładzie.
- **Co jeśli dojdzie nowy element planu, np. `Tydzien`?** Wtedy trzeba dopisać `odwiedz(Tydzien)` we wszystkich visitorach. To główna wada Visitora i świadomie ją akceptujemy, bo zakładamy, że struktura planu się nie zmieni, a raportów będzie przybywać.
- **Czy kopia planu kopiuje przepisy?** Nie. Przepisy są wspólne i siedzą w `KsiazkaPrzepisow`. Kopiujemy dni i posiłki.
- **Czy przepis może zawierać sam siebie?** Nie. `Przepis.dodaj()` sprawdza, czy dodawany element nie zawiera już tego przepisu.

---

## 7. Plany na dalsze etapy

- Szkielet kodu w Javie, zaczynając od Composite + Observer (przepis → plan → lista zakupów), żeby sprawdzić, że zależności z diagramu da się sensownie zaimplementować.
- Później: podział na warstwy z wykładu 10 (prezentacja: menu konsolowe, logika: klasy z diagramu, dane: zapis/odczyt JSON) i ewentualnie wzorzec Repository dla `KsiazkaPrzepisow`.
- Jeśli w trakcie implementacji coś okaże się za bardzo skomplikowane, zmieniamy projekt i opisujemy dlaczego (prowadzący na to pozwala).
