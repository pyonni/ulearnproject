public class Address {
    private int id;
    private String fullAddress;
    private SubjectRF subjectRF;

    public Address(int id, String fullAddress, SubjectRF subjectRF) {
        this.id = id;
        this.fullAddress = fullAddress;
        this.subjectRF = subjectRF;
    }

    public int getId() {
        return id;
    }

    public String getFullAddress() {
        return fullAddress;
    }

    public SubjectRF getSubjectRF() {
        return subjectRF;
    }
}
