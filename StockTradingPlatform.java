package task2;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class StockTradingPlatform {

    // ================= STOCK CLASS =================
    static class Stock {
        String symbol;
        String companyName;
        double price;

        Stock(String symbol, String companyName, double price) {
            this.symbol = symbol;
            this.companyName = companyName;
            this.price = price;
        }

        // Simulates random market fluctuation of +/- 5%
        void updatePrice() {
            double changePercent = (Math.random() * 10) - 5; // -5% to +5%
            price = price * (1 + changePercent / 100);
            if (price < 1)
                price = 1; // floor price so it never goes to 0/negative
        }
    }

    // ================= TRANSACTION CLASS =================
    static class Transaction {
        String type; // BUY or SELL
        String symbol;
        int quantity;
        double pricePerShare;
        Date timestamp;

        Transaction(String type, String symbol, int quantity, double pricePerShare) {
            this.type = type;
            this.symbol = symbol;
            this.quantity = quantity;
            this.pricePerShare = pricePerShare;
            this.timestamp = new Date();
        }

        double totalValue() {
            return quantity * pricePerShare;
        }

        @Override
        public String toString() {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            return String.format("[%s] %-4s %4d x %-6s @ $%.2f = $%.2f",
                    sdf.format(timestamp), type, quantity, symbol, pricePerShare, totalValue());
        }

        // Format for saving to file
        String toFileString() {
            return type + "," + symbol + "," + quantity + "," + pricePerShare + "," + timestamp.getTime();
        }

        static Transaction fromFileString(String line) {
            String[] parts = line.split(",");
            Transaction t = new Transaction(parts[0], parts[1], Integer.parseInt(parts[2]),
                    Double.parseDouble(parts[3]));
            t.timestamp = new Date(Long.parseLong(parts[4]));
            return t;
        }
    }

    // ================= MARKET CLASS =================
    static class Market {
        Map<String, Stock> stocks = new LinkedHashMap<>();

        Market() {
            // Seed some initial stocks
            addStock("AAPL", "Apple Inc.", 190.00);
            addStock("GOOG", "Alphabet Inc.", 140.00);
            addStock("AMZN", "Amazon.com Inc.", 135.00);
            addStock("TSLA", "Tesla Inc.", 245.00);
            addStock("MSFT", "Microsoft Corp.", 410.00);
        }

        void addStock(String symbol, String name, double price) {
            stocks.put(symbol.toUpperCase(), new Stock(symbol.toUpperCase(), name, price));
        }

        Stock getStock(String symbol) {
            return stocks.get(symbol.toUpperCase());
        }

        void tick() {
            for (Stock s : stocks.values()) {
                s.updatePrice();
            }
        }

        void displayMarket() {
            System.out.println("\n--- Market Data ---");
            System.out.printf("%-8s %-20s %-10s%n", "Symbol", "Company", "Price");
            for (Stock s : stocks.values()) {
                System.out.printf("%-8s %-20s $%-10.2f%n", s.symbol, s.companyName, s.price);
            }
        }
    }

    // ================= PORTFOLIO CLASS =================
    static class Portfolio {
        double cashBalance;
        double initialInvestment;
        Map<String, Integer> holdings = new LinkedHashMap<>(); // symbol -> quantity
        List<Transaction> history = new ArrayList<>();

        Portfolio(double startingCash) {
            this.cashBalance = startingCash;
            this.initialInvestment = startingCash;
        }

        boolean buy(Stock stock, int quantity) {
            double cost = stock.price * quantity;
            if (cost > cashBalance) {
                System.out.println("Insufficient funds. You need $" + String.format("%.2f", cost)
                        + " but only have $" + String.format("%.2f", cashBalance));
                return false;
            }
            cashBalance -= cost;
            holdings.merge(stock.symbol, quantity, Integer::sum);
            history.add(new Transaction("BUY", stock.symbol, quantity, stock.price));
            return true;
        }

        boolean sell(Stock stock, int quantity) {
            int owned = holdings.getOrDefault(stock.symbol, 0);
            if (quantity > owned) {
                System.out.println("You only own " + owned + " shares of " + stock.symbol + ".");
                return false;
            }
            double proceeds = stock.price * quantity;
            cashBalance += proceeds;
            int remaining = owned - quantity;
            if (remaining == 0) {
                holdings.remove(stock.symbol);
            } else {
                holdings.put(stock.symbol, remaining);
            }
            history.add(new Transaction("SELL", stock.symbol, quantity, stock.price));
            return true;
        }

        double getHoldingsValue(Market market) {
            double total = 0;
            for (Map.Entry<String, Integer> entry : holdings.entrySet()) {
                Stock s = market.getStock(entry.getKey());
                if (s != null) {
                    total += s.price * entry.getValue();
                }
            }
            return total;
        }

        double getNetWorth(Market market) {
            return cashBalance + getHoldingsValue(market);
        }

        void displayHoldings(Market market) {
            if (holdings.isEmpty()) {
                System.out.println("No stocks held.");
                return;
            }
            System.out.println("\n--- Your Holdings ---");
            System.out.printf("%-8s %-10s %-12s %-12s%n", "Symbol", "Qty", "Price", "Value");
            for (Map.Entry<String, Integer> entry : holdings.entrySet()) {
                Stock s = market.getStock(entry.getKey());
                double price = (s != null) ? s.price : 0;
                double value = price * entry.getValue();
                System.out.printf("%-8s %-10d $%-11.2f $%-11.2f%n", entry.getKey(), entry.getValue(), price, value);
            }
        }

        void displayPerformance(Market market) {
            double netWorth = getNetWorth(market);
            double profitLoss = netWorth - initialInvestment;
            double percentChange = (profitLoss / initialInvestment) * 100;

            System.out.println("\n===== PORTFOLIO PERFORMANCE =====");
            System.out.printf("Initial Investment : $%.2f%n", initialInvestment);
            System.out.printf("Cash Balance        : $%.2f%n", cashBalance);
            System.out.printf("Holdings Value       : $%.2f%n", getHoldingsValue(market));
            System.out.printf("Net Worth            : $%.2f%n", netWorth);
            System.out.printf("Profit / Loss         : $%.2f (%.2f%%)%n", profitLoss, percentChange);
            System.out.println("==================================");
        }

        void displayHistory() {
            if (history.isEmpty()) {
                System.out.println("No transactions yet.");
                return;
            }
            System.out.println("\n--- Transaction History ---");
            for (Transaction t : history) {
                System.out.println(t);
            }
        }
    }

    // ================= USER CLASS =================
    static class User {
        String name;
        Portfolio portfolio;

        User(String name, Portfolio portfolio) {
            this.name = name;
            this.portfolio = portfolio;
        }
    }

    // ================= FILE MANAGER (Persistence) =================
    static class FileManager {
        static final String FILE_NAME = "portfolio_data.txt";

        static void save(User user) {
            try (PrintWriter writer = new PrintWriter(new FileWriter(FILE_NAME))) {
                writer.println("USER," + user.name);
                writer.println("CASH," + user.portfolio.cashBalance);
                writer.println("INITIAL," + user.portfolio.initialInvestment);
                for (Map.Entry<String, Integer> entry : user.portfolio.holdings.entrySet()) {
                    writer.println("HOLDING," + entry.getKey() + "," + entry.getValue());
                }
                for (Transaction t : user.portfolio.history) {
                    writer.println("TXN," + t.toFileString());
                }
                System.out.println("Portfolio saved to " + FILE_NAME);
            } catch (IOException e) {
                System.out.println("Error saving portfolio: " + e.getMessage());
            }
        }

        static User load() {
            File file = new File(FILE_NAME);
            if (!file.exists()) {
                return null;
            }

            String userName = "Trader";
            double cash = 10000;
            double initial = 10000;
            Map<String, Integer> holdings = new LinkedHashMap<>();
            List<Transaction> history = new ArrayList<>();

            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("USER,")) {
                        userName = line.substring(5);
                    } else if (line.startsWith("CASH,")) {
                        cash = Double.parseDouble(line.substring(5));
                    } else if (line.startsWith("INITIAL,")) {
                        initial = Double.parseDouble(line.substring(8));
                    } else if (line.startsWith("HOLDING,")) {
                        String[] parts = line.substring(8).split(",");
                        holdings.put(parts[0], Integer.parseInt(parts[1]));
                    } else if (line.startsWith("TXN,")) {
                        history.add(Transaction.fromFileString(line.substring(4)));
                    }
                }
            } catch (IOException e) {
                System.out.println("Error loading portfolio: " + e.getMessage());
                return null;
            }

            Portfolio portfolio = new Portfolio(initial);
            portfolio.cashBalance = cash;
            portfolio.holdings = holdings;
            portfolio.history = history;
            return new User(userName, portfolio);
        }
    }

    // ================= MAIN PROGRAM =================
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        Market market = new Market();

        System.out.println("=========================================");
        System.out.println("      STOCK TRADING PLATFORM SIMULATOR");
        System.out.println("=========================================");

        User user = FileManager.load();
        if (user != null) {
            System.out.println("Welcome back, " + user.name + "! Portfolio loaded from file.");
        } else {
            System.out.print("Enter your name: ");
            String name = scanner.nextLine();
            System.out.print("Enter starting cash balance (e.g., 10000): $");
            double startingCash = readDouble(scanner);
            user = new User(name, new Portfolio(startingCash));
        }

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt(scanner);

            switch (choice) {
                case 1:
                    market.displayMarket();
                    break;
                case 2:
                    buyStock(scanner, market, user);
                    break;
                case 3:
                    sellStock(scanner, market, user);
                    break;
                case 4:
                    user.portfolio.displayHoldings(market);
                    break;
                case 5:
                    user.portfolio.displayPerformance(market);
                    break;
                case 6:
                    user.portfolio.displayHistory();
                    break;
                case 7:
                    market.tick();
                    System.out.println("Market prices updated!");
                    break;
                case 8:
                    FileManager.save(user);
                    break;
                case 9:
                    FileManager.save(user);
                    running = false;
                    System.out.println("Portfolio saved. Goodbye, " + user.name + "!");
                    break;
                default:
                    System.out.println("Invalid choice. Try again.");
            }
        }

        scanner.close();
    }

    private static void printMenu() {
        System.out.println("\n-----------------------------------------");
        System.out.println("1. View Market Data");
        System.out.println("2. Buy Stock");
        System.out.println("3. Sell Stock");
        System.out.println("4. View Holdings");
        System.out.println("5. View Portfolio Performance");
        System.out.println("6. View Transaction History");
        System.out.println("7. Simulate Market Movement (next tick)");
        System.out.println("8. Save Portfolio");
        System.out.println("9. Save & Exit");
        System.out.println("-----------------------------------------");
        System.out.print("Enter your choice: ");
    }

    private static void buyStock(Scanner scanner, Market market, User user) {
        market.displayMarket();
        System.out.print("Enter stock symbol to buy: ");
        String symbol = scanner.nextLine().toUpperCase();
        Stock stock = market.getStock(symbol);
        if (stock == null) {
            System.out.println("Stock not found.");
            return;
        }
        System.out.print("Enter quantity to buy: ");
        int quantity = readInt(scanner);
        if (quantity <= 0) {
            System.out.println("Quantity must be positive.");
            return;
        }
        if (user.portfolio.buy(stock, quantity)) {
            System.out.printf("Bought %d shares of %s at $%.2f each.%n", quantity, symbol, stock.price);
        }
    }

    private static void sellStock(Scanner scanner, Market market, User user) {
        user.portfolio.displayHoldings(market);
        System.out.print("Enter stock symbol to sell: ");
        String symbol = scanner.nextLine().toUpperCase();
        Stock stock = market.getStock(symbol);
        if (stock == null) {
            System.out.println("Stock not found.");
            return;
        }
        System.out.print("Enter quantity to sell: ");
        int quantity = readInt(scanner);
        if (quantity <= 0) {
            System.out.println("Quantity must be positive.");
            return;
        }
        if (user.portfolio.sell(stock, quantity)) {
            System.out.printf("Sold %d shares of %s at $%.2f each.%n", quantity, symbol, stock.price);
        }
    }

    // Helper: safely read an integer from input
    private static int readInt(Scanner scanner) {
        while (true) {
            String input = scanner.nextLine();
            try {
                return Integer.parseInt(input.trim());
            } catch (NumberFormatException e) {
                System.out.print("Invalid input. Enter a whole number: ");
            }
        }
    }

    // Helper: safely read a double from input
    private static double readDouble(Scanner scanner) {
        while (true) {
            String input = scanner.nextLine();
            try {
                return Double.parseDouble(input.trim());
            } catch (NumberFormatException e) {
                System.out.print("Invalid input. Enter a valid number: ");
            }
        }
    }
}
