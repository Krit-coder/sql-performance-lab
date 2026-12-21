import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class DataGenerator {

    static final long SEED = 42;
    static final int CUSTOMERS = 500_000, PRODUCTS = 50_000, ORDERS = 3_000_000;
    static final LocalDate START = LocalDate.of(2024, 1, 1), END = LocalDate.of(2026, 12, 20);
    static final Path OUT = Path.of("data");
    static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    static final Random rnd = new Random(SEED);

    static final String[] FIRST = {"Aarav","Vivaan","Aditya","Krishna","Rohan","Ananya","Diya","Isha","Priya","Sneha",
            "Rahul","Amit","Neha","Pooja","Karan","Riya","Arjun","Meera","Vikram","Nisha"};
    static final String[] LAST = {"Sharma","Verma","Gupta","Singh","Kumar","Patel","Reddy","Iyer","Nair","Das",
            "Joshi","Mehta","Shah","Rao","Mishra","Yadav","Jain","Bose","Pillai","Chopra"};
    static final String[][] CITIES = {{"Mumbai","Maharashtra"},{"Delhi","Delhi"},{"Bengaluru","Karnataka"},
            {"Hyderabad","Telangana"},{"Pune","Maharashtra"},{"Chennai","Tamil Nadu"},{"Kolkata","West Bengal"},
            {"Ahmedabad","Gujarat"},{"Jaipur","Rajasthan"},{"Lucknow","Uttar Pradesh"},{"Patna","Bihar"},
            {"Bhopal","Madhya Pradesh"},{"Kochi","Kerala"},{"Chandigarh","Punjab"},{"Indore","Madhya Pradesh"},
            {"Nagpur","Maharashtra"}};
    static final String[] CATEGORIES = {"Electronics","Mobiles","Fashion","Footwear","Home","Kitchen",
            "Beauty","Books","Sports","Toys","Grocery","Furniture"};
    static final String[] BRANDS = {"Acme","Nova","Zenith","Orbit","Pixel","Urban","Vista","Prime","Aero","Bolt","Crest","Delta"};

    static final byte[] customerCity = new byte[CUSTOMERS + 1];
    static final long[] productPrice = new long[PRODUCTS + 1];   // paise
    static LocalDate[] days;
    static double[] cumWeight;

    public static void main(String[] args) throws IOException {
        Files.createDirectories(OUT);
        long t0 = System.currentTimeMillis();
        buildDayWeights();
        customers();
        products();
        ordersItemsInvoices();
        System.out.printf("Done in %ds%n", (System.currentTimeMillis() - t0) / 1000);
    }

    // ---------- customers ----------
    static void customers() throws IOException {
        try (var w = writer("customers.csv")) {
            for (int id = 1; id <= CUSTOMERS; id++) {
                String f = pick(FIRST), l = pick(LAST);
                int c = pickCity();
                customerCity[id] = (byte) c;
                String phone = rnd.nextDouble() < 0.05 ? "\\N"
                        : String.valueOf(6_000_000_000L + (long) (rnd.nextDouble() * 3_999_999_999L));
                double t = rnd.nextDouble();
                String tier = t < 0.70 ? "BRONZE" : t < 0.92 ? "SILVER" : "GOLD";
                row(w, id, f + " " + l, (f + "." + l + id + "@mail.com").toLowerCase(), phone,
                        CITIES[c][0], CITIES[c][1], tier, rnd.nextDouble() < 0.9 ? 1 : 0,
                        randomDateTime(START.minusYears(2), START));
            }
        }
        System.out.println("customers.csv written");
    }

    // ---------- products ----------
    static void products() throws IOException {
        try (var w = writer("products.csv")) {
            for (int id = 1; id <= PRODUCTS; id++) {
                String cat = pick(CATEGORIES), brand = pick(BRANDS);
                long rupees = (long) Math.exp(4.6 + rnd.nextDouble() * 6.9);   // ~₹99 to ~₹99,000, skewed low
                productPrice[id] = rupees * 100;
                row(w, id, String.format("SKU%07d", id), brand + " " + cat + " " + id, cat, brand,
                        money(productPrice[id]), rnd.nextDouble() < 0.95 ? 1 : 0,
                        randomDateTime(START.minusYears(1), END));
            }
        }
        System.out.println("products.csv written");
    }

    // ---------- orders + order_items + invoices (one pass) ----------
    static void ordersItemsInvoices() throws IOException {
        long itemId = 1, invoiceId = 1;
        int[] invoiceSeqByYear = new int[4];
        try (var wo = writer("orders.csv"); var wi = writer("order_items.csv"); var wv = writer("invoices.csv")) {
            for (long id = 1; id <= ORDERS; id++) {
                int cust = pickCustomer();
                LocalDateTime orderDate = pickDay().atTime(rnd.nextInt(24), rnd.nextInt(60), rnd.nextInt(60));
                String status = pickStatus();

                long total = 0;
                int n = pickItemCount();
                for (int k = 0; k < n; k++) {
                    int p = pickProduct();
                    int qty = rnd.nextDouble() < 0.8 ? 1 : 2 + rnd.nextInt(3);
                    long price = productPrice[p];
                    long discount = rnd.nextDouble() < 0.7 ? 0 : price * (5 + rnd.nextInt(16)) / 100;
                    total += qty * (price - discount);
                    row(wi, itemId++, id, p, qty, money(price), money(discount));
                }

                int c = customerCity[cust];
                row(wo, id, cust, orderDate.format(DT), status, pickPayment(), CITIES[c][0], CITIES[c][1],
                        money(total), orderDate.plusHours(rnd.nextInt(240)).format(DT));

                if (status.equals("DELIVERED")) {
                    LocalDate invDate = orderDate.toLocalDate().plusDays(rnd.nextInt(4));
                    LocalDate due = invDate.plusDays(30);
                    int y = invDate.getYear();
                    String invoiceNo = String.valueOf(y * 1_000_000L + (++invoiceSeqByYear[y - 2024]));
                    String invStatus, paidAt;
                    LocalDate paidDay = invDate.plusDays(rnd.nextInt(46));
                    if (rnd.nextDouble() < 0.85 && !paidDay.isAfter(END)) {
                        invStatus = "PAID";
                        paidAt = paidDay.atTime(rnd.nextInt(24), rnd.nextInt(60)).format(DT);
                    } else {
                        invStatus = due.isBefore(END) ? "OVERDUE" : "UNPAID";
                        paidAt = "\\N";
                    }
                    row(wv, invoiceId++, id, invoiceNo, invDate, due, money(total), money(total * 18 / 100),
                            invStatus, paidAt);
                }
                if (id % 500_000 == 0) System.out.println("orders: " + id);
            }
        }
        System.out.println("order_items: " + (itemId - 1) + ", invoices: " + (invoiceId - 1));
    }

    // ---------- distributions ----------
    // 80% of orders come from 20% of customers (ids divisible by 5)
    static int pickCustomer() {
        if (rnd.nextDouble() < 0.8) return 5 * (1 + rnd.nextInt(CUSTOMERS / 5));
        return rnd.nextInt(CUSTOMERS / 5) * 5 + 1 + rnd.nextInt(4);
    }

    // Bestsellers: 50% of picks from top 1% of products, 30% from next 9%, 20% from the rest
    static int pickProduct() {
        double r = rnd.nextDouble();
        if (r < 0.5) return 1 + rnd.nextInt(PRODUCTS / 100);
        if (r < 0.8) return 1 + PRODUCTS / 100 + rnd.nextInt(PRODUCTS * 9 / 100);
        return 1 + PRODUCTS / 10 + rnd.nextInt(PRODUCTS * 9 / 10);
    }

    static String pickStatus() {
        double r = rnd.nextDouble();
        return r < 0.80 ? "DELIVERED" : r < 0.90 ? "SHIPPED" : r < 0.98 ? "CANCELLED" : "PENDING";
    }

    static String pickPayment() {
        double r = rnd.nextDouble();
        return r < 0.50 ? "UPI" : r < 0.75 ? "CARD" : r < 0.90 ? "COD" : "NETBANKING";
    }

    static int pickItemCount() {           // avg ~2.8
        double r = rnd.nextDouble();
        return r < 0.20 ? 1 : r < 0.45 ? 2 : r < 0.70 ? 3 : r < 0.85 ? 4 : 5;
    }

    static int pickCity() {                // metros get half of all customers
        return rnd.nextDouble() < 0.5 ? rnd.nextInt(4) : rnd.nextInt(CITIES.length);
    }

    // Volume grows ~2x over 3 years; Oct–Nov festive sale = 2.5x
    static void buildDayWeights() {
        int n = (int) ChronoUnit.DAYS.between(START, END) + 1;
        days = new LocalDate[n];
        cumWeight = new double[n];
        double total = 0;
        for (int i = 0; i < n; i++) {
            LocalDate d = START.plusDays(i);
            double w = 1.0 + (double) i / n;
            if (d.getMonthValue() == 10 || d.getMonthValue() == 11) w *= 2.5;
            total += w;
            days[i] = d;
            cumWeight[i] = total;
        }
        for (int i = 0; i < n; i++) cumWeight[i] /= total;
    }

    static LocalDate pickDay() {
        int i = Arrays.binarySearch(cumWeight, rnd.nextDouble());
        if (i < 0) i = -i - 1;
        return days[Math.min(i, days.length - 1)];
    }

    // ---------- helpers ----------
    static String randomDateTime(LocalDate from, LocalDate to) {
        long span = ChronoUnit.SECONDS.between(from.atStartOfDay(), to.atStartOfDay());
        return from.atStartOfDay().plusSeconds((long) (rnd.nextDouble() * span)).format(DT);
    }

    static String money(long paise) {
        return (paise / 100) + "." + String.format("%02d", paise % 100);
    }

    static String pick(String[] arr) { return arr[rnd.nextInt(arr.length)]; }

    static BufferedWriter writer(String name) throws IOException {
        return new BufferedWriter(new OutputStreamWriter(
                Files.newOutputStream(OUT.resolve(name)), StandardCharsets.UTF_8), 1 << 20);
    }

    static void row(BufferedWriter w, Object... cols) throws IOException {
        StringBuilder sb = new StringBuilder(128);
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(cols[i]);
        }
        sb.append('\n');                    // NOT newLine(): that writes \r\n on Windows
        w.write(sb.toString());
    }
}