import java.util.Scanner;

class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            System.out.flush();   // Similar to flush=True in Python

            if (!sc.hasNextLine()) {
                break; // Exit on EOF
            }

            String command = sc.nextLine();

            System.out.println(command + ": command not found");
        }
    }
}