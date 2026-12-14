import java.time.LocalDate;

public class SportObject {
    private int number;
    private String name;
    private Address address;
    private LocalDate registrationDate;

    public SportObject(int number, String name, Address address, LocalDate registrationDate) {
        this.number = number;
        this.name = name;
        this.address = address;
        this.registrationDate = registrationDate;
    }

    public int getNumber() {
        return number;
    }

    public String getName() {
        return name;
    }

    public Address getAddress() {
        return address;
    }

    public LocalDate getRegistrationDate() {
        return registrationDate;
    }
}