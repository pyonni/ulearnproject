import org.knowm.xchart.BitmapEncoder;
import org.knowm.xchart.CategoryChartBuilder;
import org.knowm.xchart.SwingWrapper;
import org.knowm.xchart.style.Styler;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import java.sql.Connection;

public class Main {
    private static Connection connection;
    static void main() throws IOException {
        var csvPath = Path.of("src/main/resources/sport_objects.csv");

        var parser = new Parser();
        parser.parse(csvPath);

        connectToDb();
        createTables();

        saveToDb(
                parser.getSubjects(),
                parser.getAddresses(),
                parser.getSportObjects()
        );

//        getSOCountByRegion();
//        getAvgObjectsPerRegion();
        getTopRegions();


    }

    // создаем базу данных
    private static void connectToDb() {
        var url = "jdbc:sqlite:src/main/resources/sport_objects.db";
        try {
            connection = DriverManager.getConnection(url);
            try (var s = connection.createStatement()) {
                s.execute("PRAGMA foreign_keys = ON;");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка подключения к БД", e);
        }
    }

    private static void createTables() {
        String[] sqlQueries = {
                "DROP TABLE IF EXISTS SportObjects;",
                "DROP TABLE IF EXISTS Addresses;",
                "DROP TABLE IF EXISTS SubjectsRF;",

                """
            CREATE TABLE SubjectsRF (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE
            );
            """,

                """
            CREATE TABLE Addresses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                full_address TEXT NOT NULL,
                subject_id INTEGER NOT NULL,
                FOREIGN KEY (subject_id) REFERENCES SubjectsRF(id)
            );
            """,

                """
            CREATE TABLE SportObjects (
                number INTEGER PRIMARY KEY,
                name TEXT NOT NULL,
                address_id INTEGER NOT NULL,
                registration_date TEXT,
                FOREIGN KEY (address_id) REFERENCES Addresses(id)
            );
            """
        };

        try (var statement = connection.createStatement()) {
            for (var sql : sqlQueries) {
                statement.execute(sql);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при создании таблиц", e);
        }
    }

    private static void saveToDb(List<SubjectRF> subjects, List<Address> addresses, List<SportObject> sportObjects) {
        var insertSubjectSql = "INSERT INTO SubjectsRF (id, name) VALUES (?, ?)";
        var insertAddressSql = "INSERT INTO Addresses (id, full_address, subject_id) VALUES (?, ?, ?)";
        var insertSportObjectSql = "INSERT INTO SportObjects (number, name, address_id, registration_date) VALUES (?, ?, ?, ?)";

        try {
            connection.setAutoCommit(false);

            try (var stmt = connection.prepareStatement(insertSubjectSql)) {
                for (var subject : subjects) {
                    stmt.setInt(1, subject.getId());
                    stmt.setString(2, subject.getName());
                    stmt.addBatch();
                }
                stmt.executeBatch();
            }

            try (var stmt = connection.prepareStatement(insertAddressSql)) {
                for (var address : addresses) {
                    stmt.setInt(1, address.getId());
                    stmt.setString(2, address.getFullAddress());
                    stmt.setInt(3, address.getSubjectRF().getId());
                    stmt.addBatch();
                }
                stmt.executeBatch();
            }

            try (var stmt = connection.prepareStatement(insertSportObjectSql)) {
                for (var obj : sportObjects) {
                    stmt.setInt(1, obj.getNumber());
                    stmt.setString(2, obj.getName());
                    stmt.setInt(3, obj.getAddress().getId());
                    var dateStr = obj.getRegistrationDate() != null ? obj.getRegistrationDate().toString() : null;
                    stmt.setString(4, dateStr);
                    stmt.addBatch();
                }
                stmt.executeBatch();
            }

            connection.commit();
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException rollbackEx) {
                e.addSuppressed(rollbackEx);
            }
            throw new RuntimeException("Ошибка при сохранении данных в БД", e);
        }
    }

    private static void getSOCountByRegion() {
        var sql = """
            
                SELECT 
                CASE 
                    WHEN TRIM(s.name) LIKE '%Моск%' THEN 'Москва и Московская область'
                    WHEN s.name IS NULL OR TRIM(s.name) = '' THEN 'Не указан'
                    ELSE s.name 
                END AS region,
                COUNT(so.number) AS object_count
            FROM SportObjects so
            JOIN Addresses a ON so.address_id = a.id
            JOIN SubjectsRF s ON a.subject_id = s.id
            GROUP BY region
            """;

        var regions = new ArrayList<String>();
        var counts = new ArrayList<Integer>();

        try (var statement = connection.createStatement();
             var resultSet = statement.executeQuery(sql)) {

            System.out.println("Количество объектов спорта по регионам:");
            while (resultSet.next()) {
                var region = resultSet.getString("region");
                var count = resultSet.getInt("object_count");

                System.out.printf("%s: %d%n", region, count);

                if (count > 20) {
                    regions.add(region);
                    counts.add(count);
                }
            }

            var chart = new CategoryChartBuilder()
                    .width(1300)
                    .height(700)
                    .title("Количество спортивных объектов по регионам (> 20 объектов)")
                    .xAxisTitle("Регион")
                    .yAxisTitle("Количество объектов")
                    .build();

            chart.getStyler().setXAxisLabelRotation(90);
            chart.addSeries("Объекты спорта", regions, counts);

            new SwingWrapper<>(chart).displayChart();
            BitmapEncoder.saveBitmap(chart, "./sport_objects_chart", BitmapEncoder.BitmapFormat.PNG);

        } catch (SQLException | IOException e) {
            throw new RuntimeException("Ошибка при получении статистики и построении графика", e);
        }
    }

    private static void getAvgObjectsPerRegion() {
        var sql = """
            SELECT AVG(object_count) AS avg_count
            FROM (
                SELECT 
                    CASE 
                        WHEN TRIM(s.name) LIKE '%Моск%' THEN 'Москва и Московская область'
                        ELSE s.name 
                    END AS region,
                    COUNT(so.number) AS object_count
                FROM SportObjects so
                JOIN Addresses a ON so.address_id = a.id
                JOIN SubjectsRF s ON a.subject_id = s.id
                GROUP BY region
            );
            """;

        try (var statement = connection.createStatement();
             var resultSet = statement.executeQuery(sql)) {

            if (resultSet.next()) {
                var average = resultSet.getDouble("avg_count");
                System.out.printf("Среднее количество объектов спорта в регионах: %.2f%n", average);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при расчете", e);
        }
    }

    private static void getTopRegions() {
        var sql = """
            SELECT 
                CASE 
                    WHEN TRIM(s.name) LIKE '%Моск%' THEN 'Москва и Московская область'
                    ELSE s.name 
                END AS region,
                COUNT(so.number) AS object_count
            FROM SportObjects so
            JOIN Addresses a ON so.address_id = a.id
            JOIN SubjectsRF s ON a.subject_id = s.id
            WHERE s.name IS NOT NULL AND TRIM(s.name) != ''
            GROUP BY region
            ORDER BY object_count DESC
            LIMIT 3;
            """;

        try (var statement = connection.createStatement();
             var resultSet = statement.executeQuery(sql)) {

            System.out.println("Топ регионов по количеству объектов спорта:");
            var rank = 1;
            while (resultSet.next()) {
                var region = resultSet.getString("region");
                var count = resultSet.getInt("object_count");
                System.out.printf("%d. %s: %d%n", rank++, region, count);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при получении регионов", e);
        }
    }
}


