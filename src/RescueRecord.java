import java.util.ArrayList;
import java.util.List;

public abstract class RescueRecord {
    private final String id;
    protected RescueRecord(String id) {
        this.id = checkText(id, "ID").toUpperCase();
    }
    public String getId() {
        return id;
    }

    // Each child class decides how it is written to its CSV file and how it is shown as one line in a list on screen
    public abstract String toCsvRow();
    public abstract String getSummary();

    // Commas and semicolons are blocked because they are separators in the CSV files
    protected static String checkText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
        if (value.contains(",") || value.contains(";")) {
            throw new IllegalArgumentException(fieldName + " cannot contain commas or semicolons.");
        }
        return value.trim();
    }

    // Checks that a value is one of the allowed options and returns it in capitals
    protected static String checkOption(String value, String[] allowedValues, String fieldName) {
        String cleanedValue = checkText(value, fieldName).toUpperCase();
        for (String allowed : allowedValues) {
            if (allowed.equals(cleanedValue)) {
                return cleanedValue;
            }
        }
        throw new IllegalArgumentException(fieldName + " '" + value + "' is not valid. Choose from: "
                + String.join(", ", allowedValues));
    }

    protected static List<String> checkOptionList(List<String> values, String[] allowedValues,
                                                  String fieldName) {
        List<String> cleanedValues = new ArrayList<>();
        for (String value : values) {
            cleanedValues.add(checkOption(value, allowedValues, fieldName));
        }
        return cleanedValues;
    }

    // Joins a list into one CSV cell and an empty list is saved as NONE
    protected static String joinList(List<String> values) {
        if (values.isEmpty()) {
            return "NONE";
        }
        return String.join(";", values);
    }
}