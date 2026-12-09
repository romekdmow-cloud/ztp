import java.util.concurrent.TimeUnit;

class Message {
    private final String recipient;
    private final String title;
    private final String content;

    public Message(String recipient, String title, String content) {
        this.recipient = recipient;
        this.title = title;
        this.content = content;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }
}

class SendResult {
    private final boolean success;
    private final String errorMessage;

    public SendResult(boolean success, String errorMessage) {
        this.success = success;
        this.errorMessage = errorMessage;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}

interface MessageSender {
    SendResult send(Message message);
}

// Prosty serwis, który wypisuje wiadomości na konsolę.
class ConsoleMessageSender implements MessageSender {
    @Override
    public SendResult send(Message message) {
        System.out.println("To: " + message.getRecipient());
        System.out.println("Title: " + message.getTitle());
        System.out.println("Content: " + message.getContent());
        System.out.println();

        return new SendResult(true, "");
    }
}

// Symulacja serwisu, w którym wysyłanie wiadomości może się nie udać.
class UnreliableMessageSender implements MessageSender {
    private int attemptCount = 0;

    @Override
    public SendResult send(Message message) {
        attemptCount++;

        try {
            TimeUnit.MILLISECONDS.sleep(200); // Symulacja opóźnienia odpowiedzi serwisu
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new SendResult(false, "Operation interrupted");
        }

        // Co trzecie wywołanie kończy się sukcesem.
        if (attemptCount % 3 == 0) {
            System.out.println("Message sent to " + message.getRecipient());
            return new SendResult(true, "");
        }

        return new SendResult(false, "Temporary service error");
    }
}

// klasa bazowa dekoratora, sama nic nie dodaje tylko przekazuje dalej
abstract class SenderDecorator implements MessageSender {
    protected final MessageSender sender;

    protected SenderDecorator(MessageSender sender) {
        this.sender = sender;
    }

    @Override
    public SendResult send(Message message) {
        return sender.send(message);
    }
}

class AnonymizeDecorator extends SenderDecorator {
    public AnonymizeDecorator(MessageSender sender) {
        super(sender);
    }

    @Override
    public SendResult send(Message message) {
        String content = message.getContent().replaceAll("[0-9]", "*");
        return super.send(new Message(message.getRecipient(), message.getTitle(), content));
    }
}

class RetryDecorator extends SenderDecorator {
    private final int maxAttempts;

    public RetryDecorator(MessageSender sender, int maxAttempts) {
        super(sender);
        this.maxAttempts = maxAttempts;
    }

    @Override
    public SendResult send(Message message) {
        SendResult result = null;
        for (int i = 0; i < maxAttempts; i++) {
            result = super.send(message);
            if (result.isSuccess())
                break;
        }
        return result;
    }
}

class LoggingDecorator extends SenderDecorator {
    public LoggingDecorator(MessageSender sender) {
        super(sender);
    }

    @Override
    public SendResult send(Message message) {
        long start = System.currentTimeMillis();
        SendResult result = super.send(message);
        long time = System.currentTimeMillis() - start;
        System.out.println("[LOG] do " + message.getRecipient() + ", czas " + time + " ms, wynik: "
                + (result.isSuccess() ? "OK" : result.getErrorMessage()));
        return result;
    }
}

// limit liczy tylko udane wysylki - nieudane proby nie powinny zjadac limitu
class LimitDecorator extends SenderDecorator {
    private final int limit;
    private int sent = 0;

    public LimitDecorator(MessageSender sender, int limit) {
        super(sender);
        this.limit = limit;
    }

    @Override
    public SendResult send(Message message) {
        if (sent >= limit)
            return new SendResult(false, "Message limit reached");
        SendResult result = super.send(message);
        if (result.isSuccess())
            sent++;
        return result;
    }
}

// wlasne rozszerzenie: walidacja, zeby nie wysylac (i nie ponawiac) wiadomosci ze zlym adresem albo pusta trescia
class ValidationDecorator extends SenderDecorator {
    public ValidationDecorator(MessageSender sender) {
        super(sender);
    }

    @Override
    public SendResult send(Message message) {
        if (!message.getRecipient().contains("@"))
            return new SendResult(false, "Invalid recipient");
        if (message.getContent().isBlank())
            return new SendResult(false, "Empty content");
        return super.send(message);
    }
}

public class Ztp06 {
    public static void main(String[] args) {
        Message message = new Message(
            "alice@example.com",
            "Potwierdzenie zamówienia",
            "Dziękujemy za zamówienie. Telefon kontaktowy: 123-456-789."
        );

        MessageSender sender = new ConsoleMessageSender();

        System.out.println("=== Console sender ===");
        SendResult result = sender.send(message);
        System.out.println("Success: " + result.isSuccess());

        System.out.println("\n=== Unreliable sender ===");
        sender = new UnreliableMessageSender();

        for (int i = 0; i < 4; i++) {
            result = sender.send(message);
            System.out.println(
                "Attempt " + (i + 1) + ": " +
                (result.isSuccess() ? "Success" : result.getErrorMessage())
            );
        }

        System.out.println("\n=== Anonimizacja + konsola ===");
        sender = new AnonymizeDecorator(new ConsoleMessageSender());
        sender.send(message);

        // te same dekoratory, inna kolejnosc
        System.out.println("\n=== Retry(Logging(Unreliable)) - logowana kazda proba ===");
        sender = new RetryDecorator(new LoggingDecorator(new UnreliableMessageSender()), 5);
        result = sender.send(message);
        System.out.println("Success: " + result.isSuccess());

        System.out.println("\n=== Logging(Retry(Unreliable)) - logowana tylko cala wysylka ===");
        sender = new LoggingDecorator(new RetryDecorator(new UnreliableMessageSender(), 5));
        result = sender.send(message);
        System.out.println("Success: " + result.isSuccess());

        System.out.println("\n=== Retry z za malym limitem prob (2) ===");
        sender = new LoggingDecorator(new RetryDecorator(new UnreliableMessageSender(), 2));
        sender.send(message);

        System.out.println("\n=== Limit(2) + Logging + Anonimizacja + konsola, 3 wiadomosci ===");
        sender = new LimitDecorator(new LoggingDecorator(new AnonymizeDecorator(new ConsoleMessageSender())), 2);
        for (int i = 0; i < 3; i++) {
            result = sender.send(message);
            System.out.println("Wiadomosc " + (i + 1) + ": " + (result.isSuccess() ? "Success" : result.getErrorMessage()));
        }

        System.out.println("\n=== Walidacja + Retry + Logging, zly adres ===");
        sender = new ValidationDecorator(new RetryDecorator(new LoggingDecorator(new UnreliableMessageSender()), 5));
        result = sender.send(new Message("zly-adres", "Test", "Tresc 123"));
        System.out.println("Result: " + result.getErrorMessage());
    }
}
