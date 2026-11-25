import java.util.Scanner;

public class Main {

    // One Scanner is shared by the whole program for reading keyboard input
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("==============================================");
        System.out.println("   Urban Wildlife Rescue Coordination System");
        System.out.println("==============================================");

        boolean running = true;

        while (running) {
            printMenu();
            int choice = readInt("Enter your choice (0-10): ", 0, 10);

            switch (choice) {
                case 1:
                    notReadyYet("Report Incident");
                    break;
                case 2:
                    notReadyYet("View Incident");
                    break;
                case 3:
                    notReadyYet("List Incidents");
                    break;
                case 4:
                    notReadyYet("Re-assess Priority");
                    break;
                case 5:
                    notReadyYet("Register Team");
                    break;
                case 6:
                    notReadyYet("Search Suitable Teams");
                    break;
                case 7:
                    notReadyYet("Assign Team");
                    break;
                case 8:
                    notReadyYet("Update Incident Status");
                    break;
                case 9:
                    notReadyYet("Generate Report");
                    break;
                case 10:
                    notReadyYet("Process Incoming Reports");
                    break;
                case 0:
                    running = false;
                    System.out.println("Exiting the system. Goodbye.");
                    break;
            }
        }

        scanner.close();
    }

    //Prints the main menu options
    private static void printMenu() {
        System.out.println();
        System.out.println("---------------- MAIN MENU ----------------");
        System.out.println(" 1. Report Incident");
        System.out.println(" 2. View Incident");
        System.out.println(" 3. List Incidents");
        System.out.println(" 4. Re-assess Priority");
        System.out.println(" 5. Register Rescue Team");
        System.out.println(" 6. Search Suitable Teams");
        System.out.println(" 7. Assign Rescue Team");
        System.out.println(" 8. Update Incident Status");
        System.out.println(" 9. Generate Rescue Report");
        System.out.println("10. Process Incoming Reports (threads)");
        System.out.println(" 0. Exit");
        System.out.println("-------------------------------------------");
    }

    // Reads a number and checks whether it is within the allowed range
    private static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();

            try {
                int value = Integer.parseInt(input);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("Please enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("\"" + input + "\" is not a whole number. Please try again.");
            }
        }
    }

    private static void notReadyYet(String featureName) {
        System.out.println(featureName + " will be added in a later.");
    }
}