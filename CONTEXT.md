# Kontekst projektu ZTP (dla Claude'a)

Przedmiot: Zaawansowane Techniki Programistyczne (ZTP), III semestr informatyki.
Kazde cwiczenie to plik `ZtpXX.java` od prowadzacego, ktory trzeba rozbudowac
o wzorzec projektowy z wykladu. Wyklady (PDF) sa w folderze `wyklady/`.

## Jak pisac kod (ustalenia z uzytkownikiem)

- **Nie przepisywac kodu prowadzacego.** Zostawic jego klasy, metody, komentarze
  i oryginalny `main` w miare mozliwosci bez zmian - tylko dopisywac obok.
  Demo dopisywac pod oryginalnym kodem w `main`.
- Kod prosty, "studencki", poziom III semestru. Jak najmniej linijek, bez
  kombinowania. Wzorowac sie na przykladach z wykladow.
- **Wlasne komentarze:** malo, tylko tam gdzie trzeba uzasadnic decyzje
  (zadanie czesto o to prosi). Bez polskich znakow, luzny jezyk, ale bez
  przesady.
- Wlasne komunikaty w programie tez bez polskich znakow (komunikaty skopiowane
  z oryginalu zostaja jak byly).
- Po napisaniu: skompilowac i uruchomic (`javac -encoding UTF-8`), sprawdzic wynik.

## Zrobione cwiczenia

### Ztp05 - Zarzadzanie zadaniami projektu (Composite)
- `ProjectItem` (interfejs, Component), `Task` (Leaf, kod prowadzacego +
  `implements` i 3 metody), `TaskGroup` (Composite), `AlternativeGroup`.
- Grupa nie trzyma dat ani stanu - liczy z dzieci (start = min, koniec = max).
- Postep liczony z zadan elementarnych w calym poddrzewie, nie srednia z podgrup.
- Pusta grupa: `[Empty]`, 0%, brak dat, sama nie jest ukonczona, ale
  **nie blokuje ukonczenia rodzica** (puste grupy pomijane w `isCompleted`).
- Oznaczenie grupy jako wykonanej oznacza wszystkie niewykonane dzieci.
- Grupa alternatywna: ukonczona gdy jeden wariant zrobiony; oznaczenie jej
  wykonuje tylko pierwszy wariant; w postepie liczy sie jak 1 zadanie.

### Ztp06 - Rozszerzenia serwisu wiadomosci (Decorator)
- `SenderDecorator` - abstrakcyjna klasa bazowa (jak `WriterDecorator` z wykladu 4).
- `AnonymizeDecorator` (cyfry -> `*`), `RetryDecorator(sender, maxAttempts)`,
  `LoggingDecorator` (czas + wynik), `LimitDecorator` (liczy tylko **udane**
  wysylki), `ValidationDecorator` (wlasne rozszerzenie: adres z `@`, niepusta tresc).
- Demo pokazuje te same dekoratory w roznej kolejnosci:
  `Retry(Logging(...))` vs `Logging(Retry(...))`.

### Ztp07 - Zamowienie w sklepie (State) - plik w `wyklady/Ztp07.java`
- W folderze nie ma wykladu o State (`ztp_07` to Bridge i Facade), wiec State
  zrobiony klasycznie.
- `Order` deleguje kazda operacje do `state`. Stany to **prywatne klasy
  wewnetrzne** `Order` - z zewnatrz nie da sie ustawic stanu.
- `State` domyslnie odrzuca kazda operacje ("Niedozwolone: ..."), stany
  nadpisuja tylko dozwolone.
- Stany: Created, Submitted, Paid, **Packed** (rozbudowa), Shipped, Canceled.
- Anulowanie wszedzie poza Shipped/Canceled; w Paid/Packed zwrot srodkow.
  Zawartosc zostaje po anulowaniu.

## Historia rozmowy

Pelny eksport rozmowy z Claude Code jest w folderze `historia/`.
