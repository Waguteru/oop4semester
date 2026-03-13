import java.io.*;
import java.util.*;

public class calculator {
    public static void main(String[] args) {
        Model model = new Model();
        View view = new View();
        Controller controller = new Controller(model, view);
        controller.run();
    }
}

// Model: хранит историю и логические операции
class Model {
    private List<String> history = new ArrayList<>();
    private Map<String, Double> cacheResults = new HashMap<>();

    public void addToHistory(String expression, double result) {
        history.add(expression + " = " + result);
    }

    public List<String> getHistory() {
        return history;
    }

    public void saveHistoryToFile(String filePath) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            for (String record : history) {
                writer.write(record);
                writer.newLine();
            }
        }
    }
    
}

// View: взаимодействие с пользователем через консоль
class View {
    private Scanner scanner = new Scanner(System.in);

    public void printMessage(String message) {
        System.out.println(message);
    }

    public String getInput(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine();
    }

    public void displayHistory(List<String> history) {
        for (String record : history) {
            System.out.println(record);
        }
    }
}

// Controller: логика обработки команд и вычислений
class Controller {
    private Model model;
    private View view;

    public Controller(Model model, View view) {
        this.model = model;
        this.view = view;
    }

    public void run() {
        boolean running = true;
        while (running) {
            view.printMessage("\nВыберите действие:");
            view.printMessage("1. Ввести выражение");
            view.printMessage("2. Посмотреть историю");
            view.printMessage("3. Сохранить историю в файл");
            view.printMessage("4. Выйти");
            String choice = view.getInput("Введите номер действия: ");

            switch (choice) {
                case "1":
                    handleExpression();
                    break;
                case "2":
                    view.displayHistory(model.getHistory());
                    break;
                case "3":
                    handleSaveHistory();
                    break;
                case "4":
                    running = false;
                    break;
                default:
                    view.printMessage("Некорректный выбор");
            }
        }
        view.printMessage("Программа завершена");
    }

    private void handleExpression() {
        String expression = view.getInput("Введите выражение: ");
        try {
            double result = evaluateExpression(expression);
            view.printMessage("Результат: " + result);
            model.addToHistory(expression, result);
        } catch (Exception e) {
            view.printMessage("Ошибка при вычислении выражения: " + e.getMessage());
        }
    }

    private void handleSaveHistory() {
        String pathInput = view.getInput("Введите путь для сохранения файла (или оставьте пустым для стандартного): ");
        String filePath;
        if (pathInput.trim().isEmpty()) {
            filePath = "history.txt";
        } else {
            if (pathInput.matches("^[a-zA-Z]:\\\\.*") || pathInput.startsWith("/")) {
                // Абсолютный путь
                filePath = pathInput;
            } else if (pathInput.matches(".*\\.(txt|log|md)$")) {
                // Имя файла с расширением
                filePath = new File(".").getAbsolutePath() + File.separator + pathInput;
            } else {
                // Путь без имени файла, добавляем log.log
                filePath = pathInput + File.separator + "log.log";
            }
        }
        try {
            model.saveHistoryToFile(filePath);
            view.printMessage("История сохранена в файл: " + filePath);
        } catch (IOException e) {
            view.printMessage("Ошибка при сохранении файла: " + e.getMessage());
        }
    }

    // Простая реализация парсера и вычислителя
    private double evaluateExpression(String expression) throws Exception {
        String parsedExpression = expression.replaceAll("\\^|\\*\\*", "^");
        // Можно расширить парсер для поддержки скобок и приоритета
        return eval(parsedExpression);
    }

    // Пример простого рекурсивного парсера
    private double eval(String expr) throws Exception {
        // Реализация простого вычисления с приоритетом
        return new ExpressionParser().evaluate(expr);
    }
}

// Парсер выражений
class ExpressionParser {
    private String input;
    private int pos;

    public double evaluate(String expr) throws Exception {
        this.input = expr.replaceAll("\\s+", "");
        this.pos = 0;
        double result = parseExpression();
        if (pos != input.length()) {
            throw new Exception("Некорректное выражение");
        }
        return result;
    }

    // parseExpression: + и -
    private double parseExpression() throws Exception {
        double result = parseTerm();
        while (true) {
            if (match('+')) {
                result += parseTerm();
            } else if (match('-')) {
                result -= parseTerm();
            } else {
                break;
            }
        }
        return result;
    }

    // parseTerm: *, /, %, // (деление без остатка)
    private double parseTerm() throws Exception {
        double result = parseFactor();

        while (true) {
            if (match('*')) {
                result *= parseFactor();
            } else if (match('/')) {
                if (peek() == '/') {
                    // Обработка //
                    consume(); // пропускаем второй /
                    double divisor = parseFactor();
                    result = Math.floor(result / divisor); // деление без остатка
                } else {
                    // /
                    double divisor = parseFactor();
                    result /= divisor;
                }
            } else if (match('%')) {
                double divisor = parseFactor();
                result %= divisor;
            } else if (match('^')) {
                double exponent = parseFactor();
                result = Math.pow(result, exponent);
            } else {
                break;
            }
        }

        return result;
    }

    private boolean match(char expected) {
        if (pos < input.length() && input.charAt(pos) == expected) {
            pos++;
            return true;
        }
        return false;
    }

    private char peek() {
        if (pos < input.length()) {
            return input.charAt(pos);
        }
        return '\0';
    }

    private void consume() {
        if (pos < input.length()) {
            pos++;
        }
    }

    // parseFactor: числа, скобки
    private double parseFactor() throws Exception {
        if (match('(')) {
            double result = parseExpression();
            if (!match(')')) {
                throw new Exception("Ожидалась закрывающая скобка");
            }
            return result;
        } else {
            return parseNumber();
        }
    }

    private double parseNumber() throws Exception {
        if (pos >= input.length() || !Character.isDigit(input.charAt(pos))) {
            throw new Exception("Ожидалось число");
        }
        int start = pos;
        while (pos < input.length() && (Character.isDigit(input.charAt(pos)) || input.charAt(pos) == '.')) {
            pos++;
        }
        String numberStr = input.substring(start, pos);
        return Double.parseDouble(numberStr);
    }
}