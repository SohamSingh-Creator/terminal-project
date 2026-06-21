import java.util.*;
import java.io.*;

public class Main {

    static class Job {
        int number;
        Process process;
        String command;

        Job(int number, Process process, String command) {
            this.number = number;
            this.process = process;
            this.command = command;
        }
    }

    private static List<Job> jobs = new ArrayList<>();

    
private static List<String> parseCommand(String input) {
    List<String> parts = new ArrayList<>();
    StringBuilder current = new StringBuilder();

    boolean inSingleQuote = false;
    boolean inDoubleQuote = false;

    for (int i = 0; i < input.length(); i++) {
        char c = input.charAt(i);

        if (c == '\\' && inDoubleQuote) {
            if (i + 1 < input.length()) {
                char next = input.charAt(i + 1);

                if (next == '\\' || next == '"') {
                    current.append(next);
                    i++;
                } else {
                    current.append('\\');
                }
            } else {
                current.append('\\');
            }
        } else if (c == '\\' && !inSingleQuote && !inDoubleQuote) {
            if (i + 1 < input.length()) {
                current.append(input.charAt(i + 1));
                i++;
            }
        } else if (c == '\'' && !inDoubleQuote) {
            inSingleQuote = !inSingleQuote;
        } else if (c == '"' && !inSingleQuote) {
            inDoubleQuote = !inDoubleQuote;
        } else if (Character.isWhitespace(c) &&
                   !inSingleQuote &&
                   !inDoubleQuote) {

            if (current.length() > 0) {
                parts.add(current.toString());
                current.setLength(0);
            }
        } else {
            current.append(c);
        }
    }

    if (current.length() > 0) {
        parts.add(current.toString());
    }

    return parts;
}



    private static String findExecutable(String cmd) {
        String path = System.getenv("PATH");

        if (path == null) {
            return null;
        }

        String[] dirs = path.split(File.pathSeparator);

        for (String dir : dirs) {
            File file = new File(dir, cmd);

            if (file.exists() && file.canExecute()) {
                return file.getAbsolutePath();
            }
        }

        return null;
    }

    
    private static void reapJobs() {
        List<Job> completedJobs = new ArrayList<>();

        for (int i = 0; i < jobs.size(); i++) {
            Job job = jobs.get(i);

            if (!job.process.isAlive()) {

                String marker = " ";
                if (i == jobs.size() - 1) {
                    marker = "+";
                } else if (i == jobs.size() - 2) {
                    marker = "-";
                }

                String cmd = job.command;
                if (cmd.endsWith(" &")) {
                    cmd = cmd.substring(0, cmd.length() - 2);
                }

                System.out.printf("[%d]%s  %-24s %s%n",
                        job.number,
                        marker,
                        "Done",
                        cmd);

                completedJobs.add(job);
            }
        }

        jobs.removeAll(completedJobs);
    }


    private static int getNextJobNumber() {
        int max = 0;

        for (Job job : jobs) {
            max = Math.max(max, job.number);
        }

        return max + 1;
    }

public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        File currentDirectory = new File(System.getProperty("user.dir"));

        while (true) {
            reapJobs();

            System.out.print("$ ");
            System.out.flush();

            if (!sc.hasNextLine()) {
                break;
            }

            String input = sc.nextLine();

            // exit builtin
            if (input.equals("exit")) {
                break;
            }

            // echo builtin
            else if (input.startsWith("echo ") && !input.contains("|")) {
                List<String> parts = parseCommand(input);

                int redirectIndex = -1;
                for (int i = 0; i < parts.size(); i++) {
                    if (parts.get(i).equals(">") ||
                        parts.get(i).equals("1>") ||
                        parts.get(i).equals(">>") ||
                        parts.get(i).equals("1>>") ||
                        parts.get(i).equals("2>") ||
                        parts.get(i).equals("2>>")) {
                        redirectIndex = i;
                        break;
                    }
                }

                StringBuilder output = new StringBuilder();

                int end = (redirectIndex == -1) ? parts.size() : redirectIndex;

                for (int i = 1; i < end; i++) {
                    if (i > 1) output.append(" ");
                    output.append(parts.get(i));
                }

                if (redirectIndex != -1 &&
                    (parts.get(redirectIndex).equals(">") ||
                     parts.get(redirectIndex).equals("1>"))) {

                    java.nio.file.Files.writeString(
                        java.nio.file.Paths.get(parts.get(redirectIndex + 1)),
                        output.toString() + System.lineSeparator()
                    );
                } else if (redirectIndex != -1 &&
                          (parts.get(redirectIndex).equals(">>") ||
                           parts.get(redirectIndex).equals("1>>"))) {

                    java.nio.file.Files.writeString(
                        java.nio.file.Paths.get(parts.get(redirectIndex + 1)),
                        output.toString() + System.lineSeparator(),
                        java.nio.file.StandardOpenOption.CREATE,
                        java.nio.file.StandardOpenOption.APPEND
                    );
                } else if (redirectIndex != -1 &&
                           (parts.get(redirectIndex).equals("2>") ||
                            parts.get(redirectIndex).equals("2>>"))) {

                    java.nio.file.Files.writeString(
                        java.nio.file.Paths.get(parts.get(redirectIndex + 1)),
                        ""
                    );

                    System.out.println(output);
                } else {
                    System.out.println(output);
                }
            }

            // pwd builtin
            else if (input.equals("pwd")) {
                System.out.println(currentDirectory.getAbsolutePath());
            }

                        // jobs builtin
            else if (input.equals("jobs")) {

                List<Job> completedJobs = new ArrayList<>();

                for (int i = 0; i < jobs.size(); i++) {
                    Job job = jobs.get(i);

                    String marker = " ";
                    if (i == jobs.size() - 1) {
                        marker = "+";
                    } else if (i == jobs.size() - 2) {
                        marker = "-";
                    }

                    if (job.process.isAlive()) {
                        System.out.printf("[%d]%s  %-24s %s%n",
                                job.number,
                                marker,
                                "Running",
                                job.command);
                    } else {
                        String cmd = job.command;
                        if (cmd.endsWith(" &")) {
                            cmd = cmd.substring(0, cmd.length() - 2);
                        }

                        System.out.printf("[%d]%s  %-24s %s%n",
                                job.number,
                                marker,
                                "Done",
                                cmd);

                        completedJobs.add(job);
                    }
                }

                jobs.removeAll(completedJobs);
            }

// cd builtin
            else if (input.startsWith("cd ")) {
                String path = input.substring(3).trim();

                File targetDir;

                if (path.equals("~")) {
                    targetDir = new File(System.getenv("HOME"));
                } else if (path.startsWith("/")) {
                    targetDir = new File(path);
                } else {
                    targetDir = new File(currentDirectory, path);
                }

                targetDir = targetDir.getCanonicalFile();

                if (targetDir.exists() && targetDir.isDirectory()) {
                    currentDirectory = targetDir;
                } else {
                    System.out.println("cd: " + path + ": No such file or directory");
                }
            }

            // type builtin
            else if (input.startsWith("type ")) {
                String cmd = input.substring(5).trim();

                if (cmd.equals("echo") ||
                    cmd.equals("exit") ||
                    cmd.equals("type") ||
                    cmd.equals("pwd") ||
                    cmd.equals("cd") ||
                    cmd.equals("jobs")) {

                    System.out.println(cmd + " is a shell builtin");
                } else {
                    String executable = findExecutable(cmd);

                    if (executable != null) {
                        System.out.println(cmd + " is " + executable);
                    } else {
                        System.out.println(cmd + ": not found");
                    }
                }
            }

            // external commands
            else {

                if (input.contains("|")) {
                    String[] cmds = input.split("\\|", 2);

                    List<String> left = parseCommand(cmds[0].trim());
                    List<String> right = parseCommand(cmds[1].trim());

                    if (!left.isEmpty() && left.get(0).equals("echo")) {

                        StringBuilder echoOutput = new StringBuilder();

                        for (int i = 1; i < left.size(); i++) {
                            if (i > 1) echoOutput.append(" ");
                            echoOutput.append(left.get(i));
                        }

                        ProcessBuilder pb = new ProcessBuilder(right);
                        pb.directory(currentDirectory);
                        pb.redirectError(ProcessBuilder.Redirect.INHERIT);

                        Process p = pb.start();

                        try (OutputStream out = p.getOutputStream()) {
                            out.write((echoOutput.toString() + System.lineSeparator()).getBytes());
                        }

                        try (InputStream in = p.getInputStream()) {
                            in.transferTo(System.out);
                        }

                        p.waitFor();
                        continue;
                    }

                    if (!right.isEmpty() && right.get(0).equals("type")) {
                        String cmdName = right.size() > 1 ? right.get(1) : "";

                        if (cmdName.equals("echo") ||
                            cmdName.equals("exit") ||
                            cmdName.equals("type") ||
                            cmdName.equals("pwd") ||
                            cmdName.equals("cd") ||
                            cmdName.equals("jobs")) {

                            System.out.println(cmdName + " is a shell builtin");
                        } else {
                            String executable = findExecutable(cmdName);

                            if (executable != null) {
                                System.out.println(cmdName + " is " + executable);
                            } else {
                                System.out.println(cmdName + ": not found");
                            }
                        }

                        continue;
                    }

                    String[] pipelineCommands = input.split("\\|");

                    List<Process> processes = new ArrayList<>();
                    List<Thread> pipeThreads = new ArrayList<>();

                    for (int i = 0; i < pipelineCommands.length; i++) {
                        List<String> cmdParts =
                            parseCommand(pipelineCommands[i].trim());

                        ProcessBuilder pb = new ProcessBuilder(cmdParts);
                        pb.directory(currentDirectory);

                        if (i == pipelineCommands.length - 1) {
                            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                        }

                        processes.add(pb.start());
                    }

                    for (int i = 0; i < processes.size() - 1; i++) {
                        Process from = processes.get(i);
                        Process to = processes.get(i + 1);

                        Thread t = new Thread(() -> {
                            try (
                                InputStream in = from.getInputStream();
                                OutputStream out = to.getOutputStream()
                            ) {
                                byte[] buffer = new byte[8192];
                                int n;

                                while ((n = in.read(buffer)) != -1) {
                                    out.write(buffer, 0, n);
                                    out.flush();
                                }

                                out.close();
                            } catch (Exception e) {
                            }
                        });

                        t.start();
                        pipeThreads.add(t);
                    }

                    Process last = processes.get(processes.size() - 1);
                    last.waitFor();

                    for (int i = 0; i < processes.size() - 1; i++) {
                        try {
                            processes.get(i).destroy();
                        } catch (Exception e) {
                        }
                    }

                    for (Thread t : pipeThreads) {
                        t.join();
                    }

                    continue;
                }

                List<String> parts = parseCommand(input);

                boolean backgroundJob = false;
                if (!parts.isEmpty() && parts.get(parts.size() - 1).equals("&")) {
                    backgroundJob = true;
                    parts.remove(parts.size() - 1);
                }

                String cmd = parts.get(0);

                String executable = findExecutable(cmd);

                if (executable == null) {
                    System.out.println(cmd + ": command not found");
                    continue;
                }

                File outputFile = null;
                File errorFile = null;
                boolean appendOutput = false;
                boolean appendError = false;

                int redirectIndex = -1;

                for (int i = 0; i < parts.size(); i++) {
                    String token = parts.get(i);

                    if (token.equals(">") || token.equals("1>")) {
        outputFile = new File(parts.get(i + 1));
        redirectIndex = i;
        break;
    }

    if (token.equals(">>") || token.equals("1>>")) {
        outputFile = new File(parts.get(i + 1));
        appendOutput = true;
        redirectIndex = i;
        break;
    }

                    if (parts.get(i).equals("2>")) {
                        errorFile = new File(parts.get(i + 1));
                        redirectIndex = i;
                        break;
                    }

                    if (parts.get(i).equals("2>>")) {
                        errorFile = new File(parts.get(i + 1));
                        appendError = true;
                        redirectIndex = i;
                        break;
                    }
                }

                List<String> command = new ArrayList<>();
                command.add(cmd);

                if (redirectIndex != -1) {
                    for (int i = 1; i < redirectIndex; i++) {
                        command.add(parts.get(i));
                    }
                } else {
                    for (int i = 1; i < parts.size(); i++) {
                        command.add(parts.get(i));
                    }
                }

                ProcessBuilder pb = new ProcessBuilder(command);
                pb.directory(currentDirectory);

                if (outputFile != null) {
                    if (appendOutput) {
                        pb.redirectOutput(ProcessBuilder.Redirect.appendTo(outputFile));
                    } else {
                        pb.redirectOutput(outputFile);
                    }
                    pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                } else if (errorFile != null) {

                    if (appendError) {
                        pb.redirectError(ProcessBuilder.Redirect.appendTo(errorFile));
                    } else {
                        pb.redirectError(errorFile);
                    }

                    pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                } else {
                    pb.inheritIO();
                }

                Process p = pb.start();

                if (backgroundJob) {
                    int jobNumber = getNextJobNumber();

                    jobs.add(new Job(jobNumber, p, input));
                    System.out.println("[" + jobNumber + "] " + p.pid());
                } else {
                    p.waitFor();
                }
            }
        }

        sc.close();
    }
}