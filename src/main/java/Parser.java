import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class Parser {
    private List<SubjectRF> subjects = new ArrayList<>();
    private List<Address> addresses = new ArrayList<>();
    private List<SportObject> sportObjects = new ArrayList<>();

    public void parse(Path path) throws IOException {
        var lines = Files.readAllLines(path);

        var subjectsMap = new LinkedHashMap<String, SubjectRF>();
        var addressesMap = new LinkedHashMap<String, Address>();
        sportObjects.clear();

        var dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy");

        for (var i = 1; i < lines.size(); i++) {
            var line = lines.get(i).trim();
            if (line.isEmpty()) continue;

            var parts = parseCsvLine(line);

            var number = Integer.parseInt(parts[0]);
            var name = parts[1];
            var subjectName = parts[2];
            var fullAddressText = parts[3];
            var regDate = parts[4].isEmpty() ? null : LocalDate.parse(parts[4], dateFormatter);

            var subject = subjectsMap.computeIfAbsent(
                    subjectName,
                    k -> new SubjectRF(subjectsMap.size() + 1, k)
            );

            var addressKey = subjectName + "|" + fullAddressText;
            var address = addressesMap.computeIfAbsent(
                    addressKey,
                    k -> new Address(addressesMap.size() + 1, fullAddressText, subject)
            );

            sportObjects.add(new SportObject(number, name, address, regDate));
        }

        this.subjects = new ArrayList<>(subjectsMap.values());
        this.addresses = new ArrayList<>(addressesMap.values());
    }

    public List<SubjectRF> getSubjects() {
        return subjects;
    }

    public List<Address> getAddresses() {
        return addresses;
    }

    public List<SportObject> getSportObjects() {
        return sportObjects;
    }

    private String[] parseCsvLine(String line) {
        var firstComma = line.indexOf(',');
        var number = line.substring(0, firstComma).replace("\"", "").trim();

        var lastComma = line.lastIndexOf(',');
        var date = line.substring(lastComma + 1).replace("\"", "").trim();

        var middle = line.substring(firstComma + 1, lastComma).trim();

        var addrStartQuote = middle.lastIndexOf(",\"");
        String address;
        String beforeAddress;

        if (addrStartQuote != -1) {
            address = middle.substring(addrStartQuote + 2).replaceAll("^\"|\"$", "").trim();
            beforeAddress = middle.substring(0, addrStartQuote).trim();
        } else {
            var prevComma = middle.lastIndexOf(',');
            address = middle.substring(prevComma + 1).trim();
            beforeAddress = middle.substring(0, prevComma).trim();
        }

        var subjStartQuote = beforeAddress.lastIndexOf(",\"");
        String subject;
        String name;

        if (subjStartQuote != -1) {
            subject = beforeAddress.substring(subjStartQuote + 2).replaceAll("^\"|\"$", "").trim();
            name = beforeAddress.substring(0, subjStartQuote).replaceAll("^\"|\"$", "").trim();
        } else {
            var prevComma = beforeAddress.lastIndexOf(',');
            subject = beforeAddress.substring(prevComma + 1).replace("\"", "").trim();
            name = beforeAddress.substring(0, prevComma).replaceAll("^\"|\"$", "").trim();
        }

        return new String[]{number, name, subject, address, date};
    }

}
