import java.io.*;
import java.sql.*;
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        String dburl = "jdbc:mysql://localhost:3306/CrimeManagementSystem";
        String dbusername = "root";
        String dbpassword = "";
        String driverName = "com.mysql.cj.jdbc.Driver";
        Connection conn ;
        try {
            Class.forName(driverName);
            conn = DriverManager.getConnection(dburl, dbusername, dbpassword);
            if(conn==null){
                System.out.println("Connection failed!");
                System.exit(0);
            }

            Methods methods = new Methods();
            Admin admin = new Admin(methods);
            Officer officer = new Officer(methods);
            Viewer viewer = new Viewer(methods);

            methods.loadAllFeedback(conn);

            while (true) {
                System.out.println("\n\n-----------------CRIME RECORDS MANAGEMENT SYSTEM-----------------");
                System.out.println("\nSelect your role:");
                System.out.println("1. Admin\n2. Officer\n3. Viewer\n4. Exit");
                int roleChoice = methods.getIntInput("Enter choice: ");
                String role = null;
                switch (roleChoice) {
                    case 1:
                        role = "Admin";
                        break;
                    case 2:
                        role = "Officer";
                        break;
                    case 3:
                        role = "Viewer";
                        break;
                    case 4:
                        System.out.println("Exiting system.");
                        System.exit(0);
                        break;
                    default:
                        System.out.println("Invalid choice.");
                        continue;
                }

                System.out.print("Enter Username: ");
                String username = scanner.nextLine();
                System.out.print("Enter Password: ");
                String password = scanner.nextLine();

                if (methods.authenticateUser(conn, username, password, role)) {
                    System.out.println("\nLogin successful. Welcome " + username + " (" + role + ")");
                    methods.logLoginTime(conn, username, "LOGIN");

                    switch (role) {
                        case "Admin":
                            admin.adminPanel(conn, username);
                            break;
                        case "Officer":
                            officer.officerPanel(conn, username);
                            break;
                        case "Viewer":
                            viewer.viewerPanel(conn, username);
                            break;
                        default:
                            System.out.println("Invalid role.");
                            break;
                    }
                } else {
                    System.out.println("Login failed.");
                }
            }

        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        } catch (Exception e) {
//            System.out.println("Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

class Methods{
    Stack actionStack = new Stack(50);
    ArrayDeque<String> undoQueue = new ArrayDeque<>();
    ArrayList<String> recentCrimes = new ArrayList<>();
    Queue recentUserActions = new Queue(50);
    LinkedList feedbackList = new LinkedList();
    Scanner scanner = new Scanner(System.in);

    public void loadAllFeedback(Connection conn) {
        feedbackList.clear();

        String sql = "SELECT user_identity, rating ,feedback_type, message, timestamp FROM feedback ORDER BY timestamp DESC";

        try{
            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String user = rs.getString("user_identity");
                int rating = rs.getInt("rating");
                String type = rs.getString("feedback_type");
                String msg = rs.getString("message");
                //String time = rs.getString("timestamp");

                String formatted = "[ " + user + " ] [ Rating : "+rating+" ] ( " + type + " ) : " + msg;
                feedbackList.add(formatted);
            }
            System.out.println("Feedback loaded into list.");
        } catch (SQLException e) {
            System.out.println("Error loading feedbacks: " + e.getMessage());
        }
    }
    public void collectFeedback(String role, String username, Connection conn) {
        System.out.println("\n========== Feedback Form ==========");
        System.out.println("1. Suggestion\n2. Complaint\n3. Bug Report\n4. Appreciation");
        int typeChoice;
        while(true){
            typeChoice = getIntInput("Select feedback type (1-4): ");
            scanner.nextLine();
            if(typeChoice>=1 && typeChoice<=4){
                break;
            }
            else{
                System.out.println("Enter choice between 1 to 4 only!");
            }
        }
        String feedbackType;
        switch (typeChoice) {
            case 1:
                feedbackType = "Suggestion";
                break;
            case 2:
                feedbackType = "Complaint";
                break;
            case 3:
                feedbackType = "Bug Report";
                break;
            case 4:
                feedbackType = "Appreciation";
                break;
            default:
                feedbackType = "General";
                break;
        }
        int rating ;
        while(true){
            rating = getIntInput("Rate the system (1 to 5): ");
            scanner.nextLine();
            if(rating>=1 && rating<=5){
                break;
            }
            else{
                System.out.println("Give rating between 1 to 5 only!");
            }
        }
        String anon ;
        while(true){
            System.out.print("Submit anonymously? (yes/no): ");
            anon = scanner.nextLine().trim().toLowerCase();
            if(anon.equals("yes") || anon.equals("no")){
                break;
            }
            else{
                System.out.println("Enter valid input!");
            }
        }
        String userIdentity = anon.equals("yes") ? "Anonymous" : role + " | " + username;

        System.out.print("Enter your feedback: ");
        String message = scanner.nextLine().trim();

        String formatted = "[ " + userIdentity + " ] [ Rating : "+rating+" ] ( " + feedbackType + " ) : " + message;
        if(!message.isEmpty()){
            feedbackList.addFirst(formatted);
        }
        try{
            PreparedStatement ps = conn.prepareStatement("INSERT INTO feedback (user_identity, rating, feedback_type, message) VALUES (?, ?, ?, ?)");
            ps.setString(1, userIdentity);
            ps.setInt(2, rating);
            ps.setString(3, feedbackType);
            ps.setString(4, message);
            ps.executeUpdate();
            System.out.println("Feedback with rating recorded successfully.");
        } catch (SQLException e) {
            System.out.println("DB error while saving feedback: " + e.getMessage());
        }
    }
    public int getIntInput(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(scanner.next());
            } catch (Exception e) {
                System.out.println("Invalid input. Please enter a valid number.");
                scanner.nextLine();
            }
        }
    }
    public void viewCriminalStatistics(Connection conn) {
        try {
            while (true){
                System.out.println("\n=== Criminal Statistics Menu ===");
                System.out.println("1. View ALL criminals statistics");
                System.out.println("2. View ONE criminal details");
                System.out.println("3. Exit");
                int choice ;
                while (true) {
                    choice = getIntInput("Choose Option (1 or 3): ");
                    if (choice == 1 || choice == 2 || choice==3) {
                        break;
                    } else {
                        System.out.println("Enter choice between 1 or 3 only!");
                    }
                }
                scanner.nextLine();

                CallableStatement stmt;
                ResultSet rs;

                if (choice == 1) {
                    stmt = conn.prepareCall("{CALL GetCriminalStatistics(?, ?)}");
                    stmt.setString(1, "ALL");
                    stmt.setString(2,"");

                    rs = stmt.executeQuery();
                    System.out.println("\n=== All Criminals Summary ===");
                    while (rs.next()) {
                        try {
                            String msg = rs.getString("message");
                            System.out.println(msg);
                        } catch (Exception e) {
                            System.out.println("Criminal: " + rs.getString("name") +
                                    " | Total Crimes: " + rs.getInt("total_crimes"));
                        }
                    }
                    String yn;
                    while (true) {
                        System.out.print("\nDo you want to generate report file for ALL criminals? (Yes/No): ");
                        yn = scanner.nextLine().trim().toLowerCase();
                        if (yn.equals("yes") || yn.equals("no")) break;
                        else System.out.println("Enter valid input! (Yes/No)");
                    }
                    if (yn.equals("yes")) {
                        Statement st  = conn.createStatement();
                        ResultSet rsFile = st.executeQuery("SELECT * FROM crimerecords");
                        generateAndSaveCrimeReport(conn, "AllCriminalsReport", "ALL CRIMINALS SUMMARY", rsFile);
                    }
                }
                else if (choice == 2) {
                    System.out.print("Enter Criminal Name: ");
                    String criminalName = scanner.nextLine();

                    stmt = conn.prepareCall("{CALL GetCriminalStatistics(?, ?)}");
                    stmt.setString(1, "ONE");
                    stmt.setString(2, criminalName);

                    rs = stmt.executeQuery();
                    System.out.println("\n=== Criminal Details for " + criminalName + " ===");
                    boolean found = false;
                    while (rs.next()) {
                        try {
                            String msg = rs.getString("message");
                            System.out.println(msg);
                        } catch (Exception e) {
                            found = true;
                            System.out.println("Crime ID: " + rs.getInt("crime_id"));
                            System.out.println("Date: " + rs.getDate("date"));
                            System.out.println("Type: " + rs.getString("type"));
                            System.out.println("Location: " + rs.getString("location"));
                            System.out.println("Status: " + rs.getString("status"));
                            System.out.println("Description: " + rs.getString("description"));
                            System.out.println("Officer id : "+rs.getString("officer_id"));
                            System.out.println("Criminal Info: " + rs.getString("criminal_name") +
                                    " | Age: " + rs.getInt("age") +
                                    " | Address: " + rs.getString("address") +
                                    " | Mobile: " + rs.getString("mobile"));
                            System.out.println("-----------------------------------");
                        }
                    }
                    if (!found) {
                        System.out.println("No records found for " + criminalName);
                    }
                    String yn;
                    while (true) {
                        System.out.print("\nDo you want to generate report file for " + criminalName + "? (Yes/No): ");
                        yn = scanner.nextLine().trim().toLowerCase();
                        if (yn.equals("yes") || yn.equals("no")) break;
                        else System.out.println("Enter valid input! (Yes/No)");
                    }
                    if (yn.equals("yes")) {
                        PreparedStatement psFile = conn.prepareStatement(
                                "SELECT * FROM crimerecords c JOIN criminals cr ON c.criminal_id = cr.criminal_id WHERE cr.name = ?");
                        psFile.setString(1, criminalName);
                        ResultSet rsFile = psFile.executeQuery();

                        generateAndSaveCrimeReport(conn, "CriminalReport_" + criminalName.replace(" ", "_"), "CRIMINAL DETAILS FOR: " + criminalName.toUpperCase(), rsFile);
                    }
                }
                if(choice==3) break;
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
    public void undoLastAction(Connection conn) {
        if (actionStack.isEmpty()) {
            System.out.println("Nothing to undo.");
            return;
        }

        String action = actionStack.pop();
        undoQueue.push(action); // For redo

        try {
            // ========== UNDO ADD ==========
            if (action.startsWith("ADD")) {
                String[] fields = action.split("\\|");
                int crimeId = Integer.parseInt(fields[0].split(":")[2].trim());

                // Delete FIR (FK safety)
                try (PreparedStatement psFIR = conn.prepareStatement("DELETE FROM fir WHERE crime_id=?")) {
                    psFIR.setInt(1, crimeId);
                    psFIR.executeUpdate();
                }

                // Delete criminals
                try (PreparedStatement psCrim = conn.prepareStatement("DELETE FROM criminals WHERE crime_id=?")) {
                    psCrim.setInt(1, crimeId);
                    psCrim.executeUpdate();
                }

                // Delete crime
                try (PreparedStatement psCrime = conn.prepareStatement("DELETE FROM crimerecords WHERE crime_id=?")) {
                    psCrime.setInt(1, crimeId);
                    psCrime.executeUpdate();
                }

                System.out.println("Undo: Crime and linked data removed.");
            }

            // ========== UNDO DELETE ==========
            else if (action.startsWith("DELETE")) {
                String[] mainParts = action.split("::");
                String[] crimeFields = mainParts[0].split("\\|");

                int crimeId = Integer.parseInt(crimeFields[0].split("Crime ID :")[1].trim());
                String type = crimeFields[1].split(":")[1].trim();
                String date = crimeFields[2].split(":")[1].trim();
                String location = crimeFields[3].split(":")[1].trim();
                String description = crimeFields[4].split(":")[1].trim();
                String suspects = crimeFields[5].split(":")[1].trim();
                String victims = crimeFields[6].split(":")[1].trim();
                String status = crimeFields[7].split(":")[1].trim();

                // Restore crime first
                PreparedStatement psCrime = conn.prepareStatement(
                        "INSERT INTO crimerecords (crime_id, type, date, location, description, suspect_name, victim_name, status) VALUES (?,?,?,?,?,?,?,?)"
                );
                psCrime.setInt(1, crimeId);
                psCrime.setString(2, type);
                psCrime.setString(3, date);
                psCrime.setString(4, location);
                psCrime.setString(5, description);
                psCrime.setString(6, suspects);
                psCrime.setString(7, victims);
                psCrime.setString(8, status);
                psCrime.executeUpdate();

                // Restore suspects
                for (String part : mainParts) {
                    if (part.trim().startsWith("Suspect")) {
                        String[] sFields = part.split("\\|");
                        String suspectName = sFields[0].split("\\(")[1].replace(")", "").trim();
                        int age = Integer.parseInt(sFields[1].split(":")[1].trim());
                        String sAddress = sFields[2].split(":")[1].trim();
                        String sMobile = sFields[3].split(":")[1].trim();
                        String history = sFields[4].split(":")[1].trim();
                        String associates = sFields[5].split(":")[1].trim();

                        PreparedStatement psSuspect = conn.prepareStatement(
                                "INSERT IGNORE INTO suspectinfo (suspect_name, age, address, mobile, criminal_history, known_associates) VALUES (?, ?, ?, ?, ?, ?)"
                        );
                        psSuspect.setString(1, suspectName);
                        psSuspect.setInt(2, age);
                        psSuspect.setString(3, sAddress);
                        psSuspect.setString(4, sMobile);
                        psSuspect.setString(5, history);
                        psSuspect.setString(6, associates);
                        psSuspect.executeUpdate();
                    }
                }

                // Restore victims
                for (String part : mainParts) {
                    if (part.trim().startsWith("Victim")) {
                        String[] vFields = part.split("\\|");
                        String victimName = vFields[0].split("\\(")[1].replace(")", "").trim();
                        int age = Integer.parseInt(vFields[1].split(":")[1].trim());
                        String vAddress = vFields[2].split(":")[1].trim();
                        String vMobile = vFields[3].split(":")[1].trim();

                        PreparedStatement psVictim = conn.prepareStatement(
                                "INSERT IGNORE INTO victiminfo (victim_name, age, address, mobile) VALUES (?, ?, ?, ?)"
                        );
                        psVictim.setString(1, victimName);
                        psVictim.setInt(2, age);
                        psVictim.setString(3, vAddress);
                        psVictim.setString(4, vMobile);
                        psVictim.executeUpdate();
                    }
                }

                // Restore criminals
                for (String part : mainParts) {
                    if (part.trim().startsWith("Criminal")) {
                        String[] cFields = part.split("\\|");
                        String name = cFields[0].split("\\(")[1].replace(")", "").trim();
                        int age = Integer.parseInt(cFields[1].split(":")[1].trim());
                        String cAddress = cFields[2].split(":")[1].trim();
                        String cMobile = cFields[3].split(":")[1].trim();
                        String arrestDate = cFields[4].split(":")[1].trim();
                        String cStatus = cFields[5].split(":")[1].trim();

                        PreparedStatement psCriminal = conn.prepareStatement(
                                "INSERT INTO criminals (crime_id, name, age, address, mobile, arrest_date, status) VALUES (?, ?, ?, ?, ?, ?, ?)"
                        );
                        psCriminal.setInt(1, crimeId);
                        psCriminal.setString(2, name);
                        psCriminal.setInt(3, age);
                        psCriminal.setString(4, cAddress);
                        psCriminal.setString(5, cMobile);
                        psCriminal.setString(6, arrestDate);
                        psCriminal.setString(7, cStatus);
                        psCriminal.executeUpdate();
                    }
                }

                // Restore FIR
                for (String part : mainParts) {
                    if (part.trim().startsWith("FIR")) {
                        String[] fFields = part.split("\\|");
                        String firText = fFields[1].split(":")[1].trim();
                        int officerId = Integer.parseInt(fFields[3].split(":")[1].trim());

                        PreparedStatement psFIR = conn.prepareStatement(
                                "INSERT INTO fir (crime_id, fir_text, officer_id) VALUES (?, ?, ?)"
                        );
                        psFIR.setInt(1, crimeId);
                        psFIR.setString(2, firText);
                        psFIR.setInt(3, officerId);
                        psFIR.executeUpdate();
                    }
                }

                System.out.println("Undo: Crime and all linked data restored.");
            }

            // ========== UNDO UPDATE ==========
            else if (action.startsWith("UPDATE")) {
                String[] parts = action.split("::");
                if (parts.length < 2) {
                    System.out.println("[Undo Error] Malformed UPDATE action.");
                    return;
                }

                String oldData = parts[1];
                String[] oldFields = oldData.split("\\|");

                int crimeId = Integer.parseInt(oldFields[0].split(":")[1].trim());
                String type = oldFields[1].split(":")[1].trim();
                String date = oldFields[2].split(":")[1].trim();
                String location = oldFields[3].split(":")[1].trim();
                String description = oldFields[4].split(":")[1].trim();
                String suspect = oldFields[5].split(":")[1].trim();
                String victim = oldFields[6].split(":")[1].trim();
                String status = oldFields[7].split(":")[1].trim();

                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE crimerecords SET type=?, date=?, location=?, description=?, suspect_name=?, victim_name=?, status=? WHERE crime_id=?"
                );
                ps.setString(1, type);
                ps.setString(2, date);
                ps.setString(3, location);
                ps.setString(4, description);
                ps.setString(5, suspect);
                ps.setString(6, victim);
                ps.setString(7, status);
                ps.setInt(8, crimeId);
                ps.executeUpdate();

                System.out.println("Undo: Crime record reverted to old values.");
            }

            else {
                System.out.println("Unknown undo operation.");
            }

        } catch (Exception e) {
            System.out.println("[Undo Error] " + e.getMessage());
        }
    }
    public void redoLastAction(Connection conn, String username) {
        if (undoQueue.isEmpty()) {
            System.out.println("Nothing to redo.");
            return;
        }

        String action = undoQueue.pop(); // pop from undo
        actionStack.push(action); // push to actionStack for future undo

        try {
            // ========== REDO ADD ==========
            if (action.startsWith("ADD")) {
                String[] fields = action.split("\\|");
                int crimeId = Integer.parseInt(fields[0].split(":")[2].trim());
                String type = fields[1].split(":")[1].trim();
                String date = fields[2].split(":")[1].trim();
                String location = fields[3].split(":")[1].trim();
                String description = fields[4].split(":")[1].trim();
                String suspects = fields[5].split(":")[1].trim();
                String victims = fields[6].split(":")[1].trim();
                String status = fields[7].split(":")[1].trim();

                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO crimerecords (crime_id, type, date, location, description, suspect_name, victim_name, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
                );
                ps.setInt(1, crimeId);
                ps.setString(2, type);
                ps.setString(3, date);
                ps.setString(4, location);
                ps.setString(5, description);
                ps.setString(6, suspects);
                ps.setString(7, victims);
                ps.setString(8, status);
                ps.executeUpdate();

                // suspects ki criminal_history update karo
                if (suspects != null && !suspects.isEmpty()) {
                    String[] suspectArr = suspects.split(",");
                    for (String s : suspectArr) {
                        String suspectName = s.trim();
                        if (suspectName.isEmpty()) continue;

                        PreparedStatement psSel = conn.prepareStatement(
                                "SELECT suspect_id, criminal_history FROM suspectinfo WHERE suspect_name=?"
                        );
                        psSel.setString(1, suspectName);
                        ResultSet rs = psSel.executeQuery();
                        if (rs.next()) {
                            int suspectId = rs.getInt("suspect_id");
                            String oldHistory = rs.getString("criminal_history");
                            String entry = "Involved in " + type + " on " + date;

                            String newHistory = (oldHistory == null || oldHistory.isEmpty())
                                    ? entry
                                    : oldHistory + "; " + entry;

                            PreparedStatement ups = conn.prepareStatement(
                                    "UPDATE suspectinfo SET criminal_history=? WHERE suspect_id=?"
                            );
                            ups.setString(1, newHistory);
                            ups.setInt(2, suspectId);
                            ups.executeUpdate();
                        }
                    }
                }

                System.out.println("Redo: Crime added again and suspect history updated.");
                logAction(conn, username, "ADD", crimeId, "REDO");
            }

            // ========== REDO DELETE ==========
            else if (action.startsWith("DELETE")) {
                String[] parts = action.split("::");
                String[] crimeFields = parts[0].split("\\|");
                int crimeId = Integer.parseInt(crimeFields[0].split("Crime ID :")[1].trim());

                // delete FIR first
                PreparedStatement delFIR = conn.prepareStatement("DELETE FROM fir WHERE crime_id = ?");
                delFIR.setInt(1, crimeId);
                delFIR.executeUpdate();

                // delete crime record
                PreparedStatement delCrime = conn.prepareStatement("DELETE FROM crimerecords WHERE crime_id = ?");
                delCrime.setInt(1, crimeId);
                delCrime.executeUpdate();

                System.out.println("Redo: Crime and related FIR deleted again.");
                logAction(conn, username, "DELETE", crimeId, "REDO");
            }

            // ========== REDO UPDATE ==========
            else if (action.startsWith("UPDATE")) {
                String[] parts = action.split("::");
                if (parts.length < 2) {
                    System.out.println("[Redo Error] UPDATE action.");
                    return;
                }

                String header = parts[0];
                String newData = parts[1];

                // extract crimeId
                String[] headerParts = header.split(":");
                int crimeId = -1;
                for (String token : headerParts) {
                    try { crimeId = Integer.parseInt(token.trim()); break; }
                    catch (Exception ignored) {}
                }
                if (crimeId == -1) {
                    System.out.println("[Redo Error] Could not extract Crime ID.");
                    return;
                }

                // parse newData fields
                String[] newFields = newData.split("\\|");
                String type = newFields[0].split(":")[1].trim();
                String date = newFields[1].split(":")[1].trim();
                String location = newFields[2].split(":")[1].trim();
                String description = newFields[3].split(":")[1].trim();
                String suspect = newFields[4].split(":")[1].trim();
                String victim = newFields[5].split(":")[1].trim();
                String status = newFields[6].split(":")[1].trim();

                PreparedStatement ps = conn.prepareStatement(
                        "UPDATE crimerecords SET type=?, date=?, location=?, description=?, suspect_name=?, victim_name=?, status=? WHERE crime_id=?"
                );
                ps.setString(1, type);
                ps.setString(2, date);
                ps.setString(3, location);
                ps.setString(4, description);
                ps.setString(5, suspect);
                ps.setString(6, victim);
                ps.setString(7, status);
                ps.setInt(8, crimeId);
                ps.executeUpdate();

                System.out.println("Redo: Crime updated to new values.");
                logAction(conn, username, "UPDATE", crimeId, "REDO");
            }

            else {
                System.out.println("Unknown redo operation.");
            }
        } catch (Exception e) {
            System.out.println("[Redo Error] " + e.getMessage());
        }
    }
    public void logAction(Connection conn, String username, String action, int crimeId, String operationType) {
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO audit_logs (user_id, crime_id, action, operation_type) " +
                            "VALUES (?, ?, ?, ?)"
            );
            ps.setInt(1, getUserId(conn, username));
            ps.setInt(2, crimeId);
            ps.setString(3, action);
            ps.setString(4, operationType);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("[Audit Log Error] " + e.getMessage());
        }
    }
    public boolean authenticateUser(Connection conn, String username, String password, String role) throws SQLException {
        String checkUserQuery = "SELECT * FROM users WHERE username = ? AND role = ?";
        try{
            PreparedStatement checkStmt = conn.prepareStatement(checkUserQuery);
            checkStmt.setString(1, username);
            checkStmt.setString(2, role);

            try{
                ResultSet rs = checkStmt.executeQuery();
                if (rs.next()) {
                    // User exists, now check password with 3 attempts
                    String correctPassword = rs.getString("password");
                    int attempts = 3;
                    scanner.nextLine();
                    while (!correctPassword.equals(password) && attempts > 1) {
                        attempts--;
                        System.out.println("Incorrect password. Attempts left: " + attempts);
                        System.out.print("Re-enter Password: ");
                        password = scanner.nextLine();
                    }

                    if (correctPassword.equals(password)) {
                        return true;
                    } else {
                        System.out.println("Login failed. Too many incorrect attempts.");
                        return false;
                    }
                } else {
                    System.out.println("Invalid credentials. User not found with this role.");
                    return false;
                }
            }catch (Exception e) {
                System.out.println("[Error] : "+e);
            }
        }catch (Exception e) {
            System.out.println("[Error] : "+e);
        }
        return false;
    }
    public int getUserId(Connection conn, String username) throws SQLException {
        try {
            PreparedStatement stmt = conn.prepareStatement("SELECT user_id FROM users WHERE username = ?");
            stmt.setString(1, username);
            try{
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) return rs.getInt("user_id");
            }catch (Exception e) {
                System.out.println("[Error] : "+e);
            }
        }catch (Exception e) {
            System.out.println("[Error] : "+e);
        }
        return -1;
    }
    public void logLoginTime(Connection conn, String username, String action) {
        try {
            int userId = getUserId(conn, username);

            String sql = "INSERT INTO login_logs (user_id, action) VALUES (?, ?)";
            try {
                PreparedStatement stmt = conn.prepareStatement(sql);
                stmt.setInt(1, userId);
                stmt.setString(2, action.toUpperCase()); // LOGIN or LOGOUT
                stmt.executeUpdate();
            }catch (Exception e) {
                System.out.println("[Error] : "+e);
            }
            recentUserActions.enqueue(username + " performed " + action);
            if (recentUserActions.size() > 10)
                recentUserActions.dequeue();

        } catch (SQLException e) {
            System.out.println("[LOGIN LOG ERROR] " + e.getMessage());
        }
    }
    public void addCrime(Connection conn, String username){
        System.out.println("\n============================================");
        System.out.println("              ENTER CRIME DETAILS            ");
        System.out.println("============================================");

        ArrayList<String> crimeTypes = new ArrayList<>(Arrays.asList(
                "Murder", "Assault", "Robbery", "Kidnapping", "Child Abuse",
                "Burglary", "Theft", "Fraud", "Cybercrime", "Drug Possession",
                "Drug Trafficking", "Public Disturbance", "Prostitution", "Hacking",
                "Phishing", "Drunk Driving", "Hit and Run", "Animal Cruelty",
                "Stalking", "Harassment"
        ));

        System.out.println("\n----------- Select Crime Type -----------\n");
        for (int i = 0; i < crimeTypes.size(); i++) {
            System.out.println((i + 1) + ". " + crimeTypes.get(i));
        }

        int crimeChoice;
        while (true) {
            crimeChoice = getIntInput("Enter choice (1-" + crimeTypes.size() + "): ");
            if (crimeChoice >= 1 && crimeChoice <= crimeTypes.size()) break;
            System.out.println("Invalid choice. Please select a valid crime type number.");
        }
        String type = crimeTypes.get(crimeChoice - 1);
        String date = getDate("Date (YYYY-MM-DD): ");
        String location = getValidStringInput("Enter location: ");
        String description = getValidStringInput("Enter description: ");

        int officerId = -1;
        try{
            PreparedStatement ps = conn.prepareStatement("SELECT user_id, role FROM users WHERE username = ?");
            ps.setString(1, username);
            try{
                ResultSet rs = ps.executeQuery();
                if (rs.next() && "Officer".equalsIgnoreCase(rs.getString("role"))) {
                    officerId = rs.getInt("user_id");
                }
            }catch (Exception e) {
                System.out.println("[Error] : "+e);
            }
        }catch (Exception e) {
            System.out.println("[Error] : "+e);
        }

        // --- Suspect Info ---
        System.out.println("\n--------------Enter Suspect information------------\n");
        int suspectCount = getIntInput("How many suspects to add? : ");
        scanner.nextLine();
        List<String> suspectNames = new ArrayList<>();

        for (int i = 0; i < suspectCount; i++) {
            System.out.println("\n-- Suspect #" + (i + 1) + " --");
            String suspectName = getValidStringInput("Enter suspect name: ").trim();
            suspectNames.add(suspectName);

            boolean exists = false;
            int suspectId;

            try {
                PreparedStatement ps = conn.prepareStatement("SELECT suspect_id, criminal_history FROM suspectinfo WHERE suspect_name=?");
                ps.setString(1, suspectName);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    exists = true;
                    suspectId = rs.getInt("suspect_id");
                    String oldHistory = rs.getString("criminal_history");
                    String newHistory = (oldHistory == null ? "" : oldHistory + "; ") +
                            "Involved in " + type + " on " + date;

                    PreparedStatement ups = conn.prepareStatement("UPDATE suspectinfo SET criminal_history=? WHERE suspect_id=?");
                    ups.setString(1, newHistory);
                    ups.setInt(2, suspectId);
                    ups.executeUpdate();
                    System.out.println("Updated history for suspect: " + suspectName);
                }
            } catch (Exception e) {
                System.out.println("[Error] : " + e.getMessage());
            }

            if (!exists) {
                System.out.println("(New suspect — collecting details)");
                int age;
                while (true) {
                    age = getIntInput("Enter age for suspect " + suspectName + ": ");
                    if (age <= 0) {
                        System.out.println("Enter valid age!");
                    } else {
                        break;
                    }
                }
                scanner.nextLine();
                String address = getValidStringInput("Enter address: ");
                System.out.print("Enter Mobile no:");
                String mobile = checkMobileNo();
                scanner.nextLine();
                String criminalHistory = "Involved in " + type + " on " + date;
                String knownAssociates;
                while (true) {
                    System.out.print("Enter known associates (comma separated) : ");
                    knownAssociates = scanner.nextLine();

                    boolean valid = true;
                    if (knownAssociates.isEmpty()) {
                        valid = false;
                    } else {
                        for (char c : knownAssociates.toCharArray()) {
                            if (!(Character.isLetter(c) || c == ' ' || c == ',')) {
                                valid = false;
                                break;
                            }
                        }
                    }

                    if (valid) {
                        break;
                    } else {
                        System.out.println("Invalid input! Only letters, commas, and spaces are allowed.");
                    }
                }
                try {
                    PreparedStatement ins = conn.prepareStatement(
                            "INSERT INTO suspectinfo (suspect_name, age, address, mobile, criminal_history, known_associates) VALUES (?,?,?,?,?,?)");
                    ins.setString(1, suspectName);
                    ins.setInt(2, age);
                    ins.setString(3, address);
                    ins.setString(4, mobile);
                    ins.setString(5, criminalHistory);
                    ins.setString(6, knownAssociates);
                    ins.executeUpdate();
                    System.out.println("Inserted new suspect: " + suspectName);
                } catch (Exception e) {
                    System.out.println("[Error] : " + e.getMessage());
                }
            }
        }
        String suspects = "";
        for (int i = 0; i < suspectNames.size(); i++) {
            suspects += suspectNames.get(i);
            if (i < suspectNames.size() - 1) {
                suspects += ", ";
            }
        }
        // --- Victim Info ---
        System.out.println("\n--------------Enter Victim information------------\n");
        int victimCount = getIntInput("How many victims to add? : ");
        scanner.nextLine();
        List<String> victimNames = new ArrayList<>();

        for (int i = 0; i < victimCount; i++) {
            System.out.println("\n-- Victim #" + (i + 1) + " --");
            String victimName = getValidStringInput("Enter victim name: ").trim();
            victimNames.add(victimName);

            boolean exists = false;
            try {
                PreparedStatement ps = conn.prepareStatement("SELECT victim_id FROM victiminfo WHERE victim_name=?");
                ps.setString(1, victimName);
                try {
                    ResultSet rs = ps.executeQuery();
                    if (rs.next()) {
                        exists = true;
                    }
                } catch (Exception e) {
                    System.out.println("[Error] : " + e);
                }
            } catch (Exception e) {
                System.out.println("[Error] : " + e);
            }

            if (!exists) {
                System.out.println("(New victim — collecting details)");
                int age;
                while (true) {
                    age = getIntInput("Enter age for victim " + victimName + ": ");
                    if (age <= 0) {
                        System.out.println("Enter valid age!");
                    } else {
                        break;
                    }
                }
                scanner.nextLine();
                String address = getValidStringInput("Enter address: ");
                System.out.print("Enter Mobile no:");
                String mobile = checkMobileNo();

                try {
                    PreparedStatement ins = conn.prepareStatement("INSERT INTO victiminfo (victim_name, age, address, mobile) VALUES (?,?,?,?)");
                    ins.setString(1, victimName);
                    ins.setInt(2, age);
                    ins.setString(3, address);
                    ins.setString(4, mobile);
                    ins.executeUpdate();
                } catch (Exception e) {
                    System.out.println("[Error] : " + e);
                }
            }
        }
        String victims = "";
        for (int i = 0; i < victimNames.size(); i++) {
            victims += victimNames.get(i);
            if (i < victimNames.size() - 1) {
                victims += ", ";
            }
        }
        scanner.nextLine();
        // --- Status ---
        String status;
        while (true) {
            status = getValidStringInput("Enter crime status (Open / Closed): ");
            if (status.equalsIgnoreCase("Open") || status.equalsIgnoreCase("Closed")) break;
            System.out.println("Invalid status. Please enter: Open or Closed.");
        }

        // --- Insert Crime Record ---
        String query = "INSERT INTO crimerecords (type, date, location, description, suspect_name, victim_name, status, officer_id) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try{
            PreparedStatement stmt = conn.prepareStatement(query, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, type);
            stmt.setString(2, date);
            stmt.setString(3, location);
            stmt.setString(4, description);
            stmt.setString(5, suspects);
            stmt.setString(6, victims);
            stmt.setString(7, status);
            stmt.setInt(8, officerId);
            stmt.executeUpdate();

            try {
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) {
                    int crimeId = rs.getInt(1);
                    String value = "Type : " + type + " | Date : " + date + " | Location : " + location +
                            " | Description : " + description + " | Suspects : " + suspects +
                            " | Victims : " + victims + " | Status : " + status +
                            " | OfficerID : " + officerId;

                    recentCrimes.add("Crime ID : " + crimeId + " | " + value);
                    actionStack.push("ADD : Crime ID : " + crimeId + " | " + value);
                    System.out.println("Crime Added, ID : " + crimeId);
                }
            }catch (Exception e) {
                System.out.println("[Error] : "+e);
            }
        }catch (Exception e) {
            System.out.println("[Error] : "+e);
        }
    }

    public void updateCrime(Connection conn, String username){
        int id = getIntInput("Enter Crime ID to update: ");
        scanner.nextLine();
        String fetchQuery = "SELECT * FROM crimerecords WHERE crime_id = ?";
        try{
            PreparedStatement pst = conn.prepareStatement(fetchQuery);
            pst.setInt(1, id);
            try{
                ResultSet rs = pst.executeQuery();
                if (!rs.next()) {
                    System.out.println("Crime ID not found.");
                    return;
                }

                int recordOfficerId = rs.getInt("officer_id");
                if (getUserId(conn,username) != recordOfficerId) {
                    System.out.println("Access Denied! Only the officer who filed this case can update it.");
                    return;
                }

                String type = rs.getString("type");
                String date = rs.getString("date");
                String location = rs.getString("location");
                String description = rs.getString("description");
                String suspect = rs.getString("suspect_name");
                String victim = rs.getString("victim_name");
                String status = rs.getString("status");

                String oldData = "Type : " + type + " | Date : " + date + " | Location : " + location +
                        " | Description : " + description + " | Suspect name : " + suspect +
                        " | Victim name : " + victim + " | Status : " + status;

                System.out.println("\n--- Current Crime Details ---");
                System.out.println("Crime ID     : " + id);
                System.out.println("Type         : " + type);
                System.out.println("Date         : " + date);
                System.out.println("Location     : " + location);
                System.out.println("Description  : " + description);
                System.out.println("Suspect Name : " + suspect);
                System.out.println("Victim Name  : " + victim);
                System.out.println("Status       : " + status);
                System.out.println("------------------------------\n");

                boolean updated = false;
                while (true) {
                    System.out.println("\nWhich field do you want to update?");
                    System.out.println("1. Type");
                    System.out.println("2. Date");
                    System.out.println("3. Location");
                    System.out.println("4. Description");
                    System.out.println("5. Suspect Name");
                    System.out.println("6. Victim Name");
                    System.out.println("7. Status");
                    System.out.println("8. Exit Update");

                    int choice;
                    while (true) {
                        choice = getIntInput("Enter your choice (1-8): ");
                        scanner.nextLine();
                        if (choice >= 1 && choice <= 8) break;
                        else System.out.println("Enter choice between 1 to 8 only!");
                    }

                    switch (choice) {
                        case 1:
                            type = getValidStringInput("Enter new crime type: ");
                            updated = true;
                            break;
                        case 2:
                            date = getDate("Enter new date (yyyy-mm-dd): ");
                            updated = true;
                            break;
                        case 3:
                            location = getValidStringInput("Enter new location: ");
                            updated = true;
                            break;
                        case 4:
                            description = getValidStringInput("Enter new description: ");
                            updated = true;
                            break;
                        case 5:
                            String newSuspects = getValidStringInput("Enter new suspect names (comma separated): ");
                            String[] suspectsArr = newSuspects.split(",");
                            for (String s : suspectsArr) {
                                String suspectName = s.trim();
                                if (suspectName.isEmpty()) continue;

                                boolean exists = false;
                                try{
                                    PreparedStatement ps = conn.prepareStatement("SELECT suspect_id, history FROM suspect WHERE name=?");
                                    ps.setString(1, suspectName);
                                    try{ResultSet rs2 = ps.executeQuery();
                                        if (rs2.next()) {
                                            exists = true;
                                            int suspectId = rs2.getInt("suspect_id");
                                            String oldHistory = rs2.getString("history");
                                            String newHistory = (oldHistory == null ? "" : oldHistory + "; ") +
                                                    "Involved in " + type + " on " + date;
                                            try{PreparedStatement ups = conn.prepareStatement("UPDATE suspect SET history=? WHERE suspect_id=?");
                                                ups.setString(1, newHistory);
                                                ups.setInt(2, suspectId);
                                                ups.executeUpdate();
                                            }catch (Exception e) {
                                                System.out.println("[Error] : "+e);
                                            }
                                        }
                                    }catch (Exception e) {
                                        System.out.println("[Error] : "+e);
                                    }
                                }catch (Exception e) {
                                    System.out.println("[Error] : "+e);
                                }
                                if (!exists) {
                                    int age = getIntInput("Enter age for suspect " + suspectName + ": ");
                                    scanner.nextLine();
                                    String address = getValidStringInput("Enter address: ");
                                    String history = "Involved in " + type + " on " + date;

                                    try{
                                        PreparedStatement ins = conn.prepareStatement(
                                                "INSERT INTO suspect (name, age, address, history) VALUES (?,?,?,?,?)");
                                        ins.setString(1, suspectName);
                                        ins.setInt(2, age);
                                        ins.setString(4, address);
                                        ins.setString(5, history);
                                        ins.executeUpdate();
                                    }catch (Exception e) {
                                        System.out.println("[Error] : "+e);
                                    }
                                }
                            }
                            suspect = newSuspects;
                            updated = true;
                            break;
                        case 6:
                            String newVictims = getValidStringInput("Enter new victim names (comma separated): ");
                            String[] victimsArr = newVictims.split(",");
                            for (String v : victimsArr) {
                                String victimName = v.trim();
                                if (victimName.isEmpty()) continue;

                                boolean exists = false;
                                try{
                                    PreparedStatement ps = conn.prepareStatement("SELECT victim_id FROM victim WHERE name=?");
                                    ps.setString(1, victimName);
                                    try{
                                        ResultSet rs2 = ps.executeQuery();
                                        exists = rs2.next();
                                    }catch (Exception e) {
                                        System.out.println("[Error] : "+e);
                                    }
                                }catch (Exception e) {
                                    System.out.println("[Error] : "+e);
                                }
                                if (!exists) {
                                    int age = getIntInput("Enter age for victim " + victimName + ": ");
                                    scanner.nextLine();
                                    String address = getValidStringInput("Enter address: ");
                                    try{
                                        PreparedStatement ins = conn.prepareStatement("INSERT INTO victim (name, age, address) VALUES (?,?,?)");
                                        ins.setString(1, victimName);
                                        ins.setInt(2, age);
                                        ins.setString(3, address);
                                        ins.executeUpdate();
                                    }catch (Exception e) {
                                        System.out.println("[Error] : "+e);
                                    }
                                }
                            }
                            victim = newVictims;
                            updated = true;
                            break;
                        case 7:
                            while (true) {
                                String inputStatus = getValidStringInput("Enter new status (Open / Closed): ");
                                if (inputStatus.equalsIgnoreCase("Open") || inputStatus.equalsIgnoreCase("Closed")) {
                                    status = inputStatus;
                                    updated = true;

                                    // If closed, move suspects to criminal
                                    if (status.equalsIgnoreCase("Closed") && suspect != null && !suspect.isEmpty()) {
                                        String[] closeSuspects = suspect.split(",");
                                        for (String s : closeSuspects) {
                                            String suspectName = s.trim();
                                            if (suspectName.isEmpty()) continue;

                                            boolean exists = false;
                                            try{
                                                PreparedStatement ps = conn.prepareStatement("SELECT criminal_id, history FROM criminal WHERE name=?");
                                                ps.setString(1, suspectName);
                                                try{
                                                    ResultSet rs2 = ps.executeQuery();
                                                    if (rs2.next()) {
                                                        exists = true;
                                                        int criminalId = rs2.getInt("criminal_id");
                                                        String oldHistory = rs2.getString("history");
                                                        String newHistory = (oldHistory == null ? "" : oldHistory + "; ") +
                                                                "Convicted in " + type + " on " + date;
                                                        try{PreparedStatement ups = conn.prepareStatement("UPDATE criminal SET history=? WHERE criminal_id=?");
                                                            ups.setString(1, newHistory);
                                                            ups.setInt(2, criminalId);
                                                            ups.executeUpdate();
                                                        }catch (Exception e) {
                                                            System.out.println("[Error] : "+e);
                                                        }
                                                        System.out.println("Updated criminal history for " + suspectName);
                                                    }
                                                }catch (Exception e) {
                                                    System.out.println("[Error] : "+e);
                                                }
                                            }catch (Exception e) {
                                                System.out.println("[Error] : "+e);
                                            }
                                            if (!exists) {
                                                // fetch suspect details
                                                try{
                                                    PreparedStatement ps2 = conn.prepareStatement("SELECT * FROM suspect WHERE name=?");
                                                    ps2.setString(1, suspectName);
                                                    try{
                                                        ResultSet rs2 = ps2.executeQuery();
                                                        if (rs2.next()) {
                                                            int age = rs2.getInt("age");
                                                            String address = rs2.getString("address");
                                                            String history = "Convicted in " + type + " on " + date;
                                                            String punishment = getValidStringInput("Enter punishment for " + suspectName + ": ");

                                                            try {
                                                                PreparedStatement ins = conn.prepareStatement("INSERT INTO criminal (name, age, address, crime_id, punishment, history) VALUES (?,?,?,?,?,?)");
                                                                ins.setString(1, suspectName);
                                                                ins.setInt(2, age);
                                                                ins.setString(3, address);
                                                                ins.setInt(4, id);
                                                                ins.setString(5, punishment);
                                                                ins.setString(6, history);
                                                                ins.executeUpdate();
                                                            }catch (Exception e) {
                                                                System.out.println("[Error] : "+e);
                                                            }
                                                            System.out.println("Added new criminal: " + suspectName);
                                                        }
                                                    }catch (Exception e) {
                                                        System.out.println("[Error] : "+e);
                                                    }
                                                }catch (Exception e) {
                                                    System.out.println("[Error] : "+e);
                                                }
                                            }
                                        }
                                    }
                                    break;
                                } else {
                                    System.out.println("Invalid status. Try again.");
                                }
                            }
                            break;
                        case 8:
                            if (!updated) {
                                System.out.println("No changes made.");
                                return;
                            }
                            break;
                    }
                    if (choice == 8) break;
                }

                // Update DB
                String updateQuery = "UPDATE crimerecords SET type=?, date=?, location=?, description=?, suspect_name=?, victim_name=?, status=? WHERE crime_id=?";
                try {
                    PreparedStatement stmt = conn.prepareStatement(updateQuery);
                    stmt.setString(1, type);
                    stmt.setString(2, date);
                    stmt.setString(3, location);
                    stmt.setString(4, description);
                    stmt.setString(5, suspect);
                    stmt.setString(6, victim);
                    stmt.setString(7, status);
                    stmt.setInt(8, id);

                    int rows = stmt.executeUpdate();
                    if (rows > 0) {
                        System.out.println("Crime record updated successfully.");
                        String newData = "Type : " + type + " | Date : " + date + " | Location : " + location +
                                " | Description : " + description + " | Suspect name : " + suspect +
                                " | Victim name : " + victim + " | Status : " + status;
                        actionStack.push("UPDATE: Crime ID : " + id + " : " + oldData + " :: " + newData);

                    } else {
                        System.out.println("Failed to update crime.");
                    }
                }catch (Exception e) {
                    System.out.println("[Error] : "+e);
                }
            }catch (Exception e) {
                System.out.println("[Error] : "+e);
            }
        }catch (Exception e) {
            System.out.println("[Error] : "+e);
        }
    }
    public String getDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine();

            if (input.length() == 10 && input.charAt(4) == '-' && input.charAt(7) == '-') {
                try {
                    int year = Integer.parseInt(input.substring(0, 4));
                    int month = Integer.parseInt(input.substring(5, 7));
                    int day = Integer.parseInt(input.substring(8, 10));

                    if (month < 1 || month > 12) {
                        System.out.println("Invalid month. Please enter between 01 and 12.");
                        continue;
                    }

                    int maxDays;
                    switch (month) {
                        case 2:
                            boolean isLeap = (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0);
                            maxDays = isLeap ? 29 : 28;
                            break;
                        case 4:
                        case 6:
                        case 9:
                        case 11:
                            maxDays = 30;
                            break;
                        default:
                            maxDays = 31;
                    }

                    if (day >= 1 && day <= maxDays) {
                        return input;
                    } else {
                        System.out.println("Invalid day for the selected month. Allowed upto : " + maxDays);
                    }

                } catch (NumberFormatException e) {
                    System.out.println("Date contains non-numeric parts. Please enter valid numbers.");
                }
            } else {
                System.out.println("Wrong format! Please use YYYY-MM-DD.");
            }
        }
    }
    public String getValidStringInput(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                System.out.println("Invalid input. Input cannot be empty.");
                continue;
            }

            boolean containsDigit = false;
            boolean containsSpecialChar = false;

            for (char ch : input.toCharArray()) {
                if (Character.isDigit(ch)) {
                    containsDigit = true;
                    break;
                } else if (!Character.isLetter(ch) && !Character.isWhitespace(ch)) {
                    containsSpecialChar = true;
                    break;
                }
            }

            if (containsDigit) {
                System.out.println("Invalid input. Input should not contain numbers.");
            } else if (containsSpecialChar) {
                System.out.println("Invalid input. Input should not contain special characters.");
            } else {
                return input;
            }
        }
    }
    public void viewRecentActions(String role, String username) {
        System.out.println("\n--- Recent Actions ---");
        if(actionStack.isEmpty()){
            System.out.println("No action performed recently!");
        }
        else{
            if(role.equalsIgnoreCase("admin")) {
                    for (int i = 0; i < actionStack.size(); i++) {
                        System.out.println(actionStack.get(i));
                    }
                } else {
                    for (int i = 0; i < actionStack.size(); i++) {
                        String action = actionStack.get(i);
                        if (action.contains(username)) {
                            System.out.println(action);
                        }
                    }
                }
            }
    }
    public void exportCrimeReportById(Connection conn) {
        int crimeId = getIntInput("Enter Crime ID to export: ");
        scanner.nextLine();
        try {
            // Fetch crime record
            String crimeSql = "SELECT * FROM crimerecords join users on users.user_id = crimerecords.officer_id WHERE crime_id = ?";
            try{
                PreparedStatement stmt = conn.prepareStatement(crimeSql);
                stmt.setInt(1, crimeId);
                ResultSet rs = stmt.executeQuery();

                if (!rs.next()) {
                    System.out.println("No crime found with ID: " + crimeId);
                    return;
                }

                String status = rs.getString("status");
                String suspectStr = rs.getString("suspect_name");
                String victimStr = rs.getString("victim_name");
                String fileName;

                // Decide file name based on status
                if ("Closed".equalsIgnoreCase(status)) {
                    fileName = "Final_Crime_Report_" + crimeId + ".txt";
                } else {
                    fileName = "Crime_Report_" + crimeId + ".txt";
                }
                String filePath = "Crime_Reports_By_Id/" + fileName;

                File dir = new File("Crime_Reports_By_Id");
                if (!dir.exists()) {
                    dir.mkdir();
                }
                FileWriter writer = new FileWriter(filePath);
                // Header
                writer.write("============================================\n");
                if ("Closed".equalsIgnoreCase(status) && suspectStr != null && !suspectStr.isEmpty()) {
                    writer.write("            FINAL CRIME REPORT\n");
                } else {
                    writer.write("        CRIME INVESTIGATION REPORT\n");
                }
                writer.write("============================================\n\n");

                // 1. Crime Details
                writer.write("1. CRIME DETAILS\n");
                writer.write("----------------\n");
                writer.write("Crime ID: " + rs.getInt("crime_id") + "\n");
                writer.write("Date: " + rs.getDate("date") + "\n");
                writer.write("Location: " + rs.getString("location") + "\n");
                writer.write("Type: " + rs.getString("type") + "\n");
                writer.write("Status: " + status + "\n");
                writer.write("Description: " + rs.getString("description") + "\n");
                writer.write("Officer: " + rs.getString("fullname") + "\n\n");

                // 2. Suspect Details
                writer.write("2. SUSPECT DETAILS\n");
                writer.write("------------------\n");
                if (suspectStr != null && !suspectStr.isEmpty()) {
                    String[] suspects = suspectStr.split(",");
                    for (String s : suspects) {
                        s = s.trim();
                        PreparedStatement psSus = conn.prepareStatement("SELECT * FROM suspectinfo WHERE suspect_name = ?");
                        psSus.setString(1, s);
                        ResultSet rsSus = psSus.executeQuery();
                        if (rsSus.next()) {
                            writer.write("Name: " + s + "\n");
                            writer.write("Age: " + rsSus.getInt("age") + "\n");
                            writer.write("Address: " + rsSus.getString("address") + "\n");
                            writer.write("Mobile: " + rsSus.getString("mobile") + "\n");
                            writer.write("Criminal History: " + rsSus.getString("criminal_history") + "\n");
                            writer.write("Known Associates: " + rsSus.getString("known_associates") + "\n");
                            writer.write("--------------------------------------------\n");
                        }
                        rsSus.close();
                        psSus.close();
                    }
                } else {
                    writer.write("No suspect information available\n");
                }
                writer.write("\n");

                // 3. Victim Details
                writer.write("3. VICTIM DETAILS\n");
                writer.write("-----------------\n");
                if (victimStr != null && !victimStr.isEmpty()) {
                    String[] victims = victimStr.split(",");
                    for (String v : victims) {
                        v = v.trim();
                        PreparedStatement psVic = conn.prepareStatement("SELECT * FROM victiminfo WHERE victim_name = ?");
                        psVic.setString(1, v);
                        ResultSet rsVic = psVic.executeQuery();
                        if (rsVic.next()) {
                            writer.write("Name: " + v + "\n");
                            writer.write("Age: " + rsVic.getInt("age") + "\n");
                            writer.write("Address: " + rsVic.getString("address") + "\n");
                            writer.write("Mobile: " + rsVic.getString("mobile") + "\n");
                            writer.write("--------------------------------------------\n");
                        }
                        rsVic.close();
                        psVic.close();
                    }
                } else {
                    writer.write("No victim information available\n");
                }
                writer.write("\n");
                // 4. Criminal Details (Only if status is Closed)
                if ("Closed".equalsIgnoreCase(status)) {
                    writer.write("4. CRIMINAL DETAILS\n");
                    writer.write("-------------------\n");

                    PreparedStatement psCrim = conn.prepareStatement(
                            "SELECT * FROM criminals WHERE crime_id = ?"
                    );
                    psCrim.setInt(1, crimeId);
                    ResultSet rsCrim = psCrim.executeQuery();

                    boolean found = false;
                    while (rsCrim.next()) {
                        found = true;
                        writer.write("Name       : " + rsCrim.getString("name") + "\n");
                        writer.write("Age        : " + rsCrim.getInt("age") + "\n");
                        writer.write("Address    : " + rsCrim.getString("address") + "\n");
                        writer.write("Mobile     : " + rsCrim.getString("mobile") + "\n");
                        writer.write("Arrest Date: " + rsCrim.getDate("arrest_date") + "\n");
                        writer.write("Status     : " + rsCrim.getString("status") + "\n");
                        writer.write("--------------------------------------------\n");
                    }

                    if (!found) {
                        writer.write("No criminal information available for this crime\n");
                    }

                    rsCrim.close();
                    psCrim.close();
                    writer.write("\n");
                }

                // Footer
                writer.write("============================================\n");
                writer.write("                 END OF REPORT\n");
                writer.write("============================================\n");

                writer.close();
                System.out.println("Report successfully generated as: " + fileName);

                // Store in DB as CLOB
                String insertSql = "INSERT INTO exported_crimereports (crime_id, file_name, file_data) VALUES (?, ?, ?)";
                try {
                    PreparedStatement pst = conn.prepareStatement(insertSql);
                    pst.setInt(1, crimeId);
                    pst.setString(2, fileName);
                    File f = new File(fileName);
                    FileReader fr = new FileReader(f);
                    pst.setCharacterStream(3, fr, (int) f.length());
                    pst.executeUpdate();
                    fr.close();
                    System.out.println("Report also stored in database.");
                }catch (Exception e) {
                    System.out.println("[Error] : "+e);
                }
            }catch (Exception e) {
                System.out.println("[Error] : "+e);
            }
        } catch (Exception e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
    }

    public void viewCrimes(Connection conn){
        System.out.println("Filter Crimes by:");
        System.out.println("1. Type");
        System.out.println("2. Location");
        System.out.println("3. Date Range");
        System.out.println("4. Victim");
        System.out.println("5. View All\n");
        String filter ;
        String errorMsg ;

        switch (getIntInput("Enter choice: ")) {
            case 1:
                scanner.nextLine();
                String type = getValidStringInput("Type : ");
                filter = "WHERE type = '" + type + "'";
                errorMsg = "No crimes found for type: " + type;
                break;
            case 2:
                scanner.nextLine();
                String location = getValidStringInput("Location : ");
                filter = "WHERE location = '" + location + "'";
                errorMsg = "No crimes found for location: " + location;
                break;
            case 3:
                scanner.nextLine();
                String start = getDate("Enter Start Date (YYYY-MM-DD): ");
                String end = getDate("Enter End Date (YYYY-MM-DD): ");
                filter = "WHERE date BETWEEN '" + start + "' AND '" + end + "'";
                errorMsg = "No crimes found between " + start + " and " + end;
                break;
            case 4:
                scanner.nextLine();
                String victim = getValidStringInput("Victim Name : ");
                filter = "WHERE victim_name LIKE '%" + victim + "%'";
                errorMsg = "No crimes found for victim: " + victim;
                break;
            case 5:
                filter = "";
                errorMsg = "No crimes available currently.";
                scanner.nextLine();
                break;
            default:
                System.out.println("Invalid choice.");
                return;
        }
        boolean showDetails = false;
        String ans;
        while(true){
            System.out.print("Do you want to see detailed Suspect/Victim/Criminal info? (yes/no): ");
            ans = scanner.nextLine().trim().toLowerCase();
            if(ans.equals("yes") || ans.equals("no")){
                break;
            }
            else{
                System.out.println("Enter valid input!");
            }
        }
        if(ans.equals("yes")){
            showDetails = true;
        }
        String query = "SELECT * FROM crimerecords join users on users.user_id=crimerecords.officer_id " + filter ;
        try{
            Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query);

            boolean found = false;
            System.out.println("\n================================= CRIME RECORDS ======================================");
            while (rs.next()) {
                found = true;
                System.out.println("------------------------------------------------------------------------------------");
                int crimeId = rs.getInt("crime_id");
                System.out.println("Crime ID   : " + crimeId);
                System.out.println("Type       : " + rs.getString("type"));
                System.out.println("Date       : " + rs.getString("date"));
                System.out.println("Location   : " + rs.getString("location"));
                String status = rs.getString("status");
                System.out.println("Status     : " +status);
                System.out.println("Suspects   : " + rs.getString("suspect_name"));
                System.out.println("Victims    : " + rs.getString("victim_name"));
                System.out.println("Officer    : "+rs.getString("fullname"));
                if (showDetails) {
                    String suspects = rs.getString("suspect_name");
                    if (suspects != null && !suspects.isEmpty()) {
                        String[] suspectList = suspects.split(",");
                        System.out.println("\n-----> Suspects Details:");
                        for (String s : suspectList) {
                            s = s.trim();
                            try{
                                PreparedStatement ps2 = conn.prepareStatement("SELECT * FROM suspectinfo WHERE suspect_name = ?");
                                ps2.setString(1, s);
                                try (ResultSet rsSus = ps2.executeQuery()) {
                                    if (rsSus.next()) {
                                        System.out.println("    - Name: " + rsSus.getString("suspect_name"));
                                        System.out.println("      Age: " + rsSus.getInt("age"));
                                        System.out.println("      Address: " + rsSus.getString("address"));
                                        System.out.println("      Mobile: " + rsSus.getString("mobile"));
                                        System.out.println("      History: " + rsSus.getString("criminal_history"));
                                        System.out.println("      Associates: " + rsSus.getString("known_associates"));
                                    } else {
                                        System.out.println("    - " + s + " (basic info only)");
                                    }
                                }
                            } catch (Exception e) {
                                System.out.println("[Error] : "+e);
                            }
                        }
                    }
                    // Simple victims detail
                    String victims = rs.getString("victim_name");
                    if (victims != null && !victims.isEmpty()) {
                        String[] victimList = victims.split(",");
                        System.out.println("\n-----> Victims Details:");
                        for (String v : victimList) {
                            v = v.trim();
                            try{
                                PreparedStatement ps3 = conn.prepareStatement("SELECT * FROM victiminfo WHERE victim_name = ?");
                                ps3.setString(1, v);
                                try{
                                    ResultSet rsVic = ps3.executeQuery();
                                    if (rsVic.next()) {
                                        System.out.println("    - Name: " + rsVic.getString("victim_name"));
                                        System.out.println("      Age: " + rsVic.getInt("age"));
                                        System.out.println("      Address: " + rsVic.getString("address"));
                                        System.out.println("      Mobile: " + rsVic.getString("mobile"));
                                    } else {
                                        System.out.println("    - " + v + " (basic info only)");
                                    }
                                }catch (Exception e) {
                                    System.out.println("[Error] : "+e);
                                }
                            }catch (Exception e) {
                                System.out.println("[Error] : "+e);
                            }
                        }
                    }
                    if ("Closed".equalsIgnoreCase(status)) {
                        System.out.println("\n-----> Criminals Details:");
                        try{
                            PreparedStatement ps4 = conn.prepareStatement("SELECT * FROM criminals WHERE crime_id = ?");
                            ps4.setInt(1, crimeId);
                            try{
                                ResultSet rsCrim = ps4.executeQuery();
                                boolean crimFound = false;
                                while (rsCrim.next()) {
                                    crimFound = true;
                                    System.out.println("    - Name: " + rsCrim.getString("criminal_name"));
                                    System.out.println("      Age: " + rsCrim.getInt("age"));
                                    System.out.println("      Address: " + rsCrim.getString("address"));
                                    System.out.println("      Mobile: " + rsCrim.getString("mobile"));
                                    System.out.println("      Sentence: " + rsCrim.getString("sentence"));
                                }
                                if (!crimFound) {
                                    System.out.println("    (No criminals recorded yet for this closed case.)");
                                }
                            }catch (Exception e) {
                                System.out.println("[Error] : "+e);
                            }
                        }catch (Exception e) {
                            System.out.println("[Error] : "+e);
                        }
                    }
                }
            }
            if (!found) {
                System.out.println(errorMsg);
            } else {
                System.out.println("====================================================================================");
            }
        }catch (Exception e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
    }
    public void showCrimeStats(Connection conn) {
        try {
            while(true){
                System.out.println("\n=== Crime Statistics Menu ===");
                System.out.println("1. Overall Statistics");
                System.out.println("2. Statistics Between Date Range");
                System.out.println("3. Exit");
                int choice;
                while (true) {
                    choice = getIntInput("Choose Option (1 or 3): ");
                    if (choice == 1 || choice == 2 || choice==3) {
                        break;
                    } else {
                        System.out.println("Enter choice between 1 or 3 only!");
                    }
                }
                scanner.nextLine();

                switch (choice) {
                    case 1:
                        System.out.println("\n========== Overall Crime Statistics ==========\n");

                        Statement stmt = conn.createStatement();

                        ResultSet rs = stmt.executeQuery("SELECT COUNT(*) AS total FROM crimerecords");
                        if (rs.next()) System.out.println("-->Total Crimes: " + rs.getInt("total"));

                        rs = stmt.executeQuery("SELECT type, COUNT(*) as count FROM crimerecords GROUP BY type");
                        System.out.println("\n-->Crimes by Type :");
                        while (rs.next()) {
                            System.out.println(rs.getString("type") + " : " + rs.getInt("count"));
                        }

                        rs = stmt.executeQuery("SELECT location, COUNT(*) as count FROM crimerecords GROUP BY location ORDER BY count DESC LIMIT 3");
                        System.out.println("\n-->Top 3 Crime Locations:");
                        while (rs.next()) {
                            System.out.println(rs.getString("location") + " : " + rs.getInt("count"));
                        }
                        rs = stmt.executeQuery("SELECT * FROM crimerecords");
                        String yn1;
                        while (true) {
                            System.out.print("\nDo you want to generate report file for this? (Yes/No): ");
                            yn1 = scanner.nextLine().trim().toLowerCase();
                            if (yn1.equals("yes") || yn1.equals("no")) break;
                            else System.out.println("Enter valid input!");
                        }
                        if (yn1.equals("yes")) {
                            generateAndSaveCrimeReport(conn, "OverallReport", "OVERALL CRIME RECORD REPORT", rs);
                        }
                        break;

                    case 2:
                        System.out.println("\n========== Crime Stats Between Date Range ==========\n");
                        String start = getDate("Enter Start Date (YYYY-MM-DD): ");
                        String end = getDate("Enter End Date (YYYY-MM-DD): ");
                        while(true){
                            System.out.println("\n-- Date Range Options --");
                            System.out.println("1. All");
                            System.out.println("2. By Type");
                            System.out.println("3. By Location");
                            System.out.println("4. Exit");

                            int subChoice;
                            while (true) {
                                subChoice = getIntInput("Choose Option (1-3): ");
                                if (subChoice >= 1 && subChoice <= 4) {
                                    break;
                                } else {
                                    System.out.println("Enter choice between 1 to 4 only!");
                                }
                            }
                            scanner.nextLine();

                            switch (subChoice) {
                                case 1: // All
                                    String dateQuery = "SELECT COUNT(*) AS total FROM crimerecords WHERE date BETWEEN ? AND ?";
                                    try (PreparedStatement pstmt = conn.prepareStatement(dateQuery)) {
                                        pstmt.setString(1, start);
                                        pstmt.setString(2, end);
                                        ResultSet dateRs = pstmt.executeQuery();
                                        if (dateRs.next()) {
                                            System.out.println("\n-->Total Crimes from " + start + " to " + end + " : " + dateRs.getInt("total"));
                                        }
                                    }

                                    String typeQuery = "SELECT type, COUNT(*) as count FROM crimerecords WHERE date BETWEEN ? AND ? GROUP BY type";
                                    try{
                                        PreparedStatement pstmt = conn.prepareStatement(typeQuery);
                                        pstmt.setString(1, start);
                                        pstmt.setString(2, end);
                                        ResultSet typeRs = pstmt.executeQuery();
                                        System.out.println("\n-->Crimes by Type (in range):");
                                        boolean foundType = false;
                                        while (typeRs.next()) {
                                            foundType = true;
                                            System.out.println(typeRs.getString("type") + " : " + typeRs.getInt("count"));
                                        }
                                        if (!foundType) System.out.println("No crime types found in this range.");
                                    } catch (Exception e) {
                                        System.out.println("[Error] : "+e);
                                    }
                                    String locQuery = "SELECT location, COUNT(*) as count FROM crimerecords WHERE date BETWEEN ? AND ? GROUP BY location";
                                    try{
                                        PreparedStatement pstmt = conn.prepareStatement(locQuery);
                                        pstmt.setString(1, start);
                                        pstmt.setString(2, end);
                                        ResultSet locRs = pstmt.executeQuery();
                                        System.out.println("\n-->Crimes by Location (in range):");
                                        boolean foundLoc = false;
                                        while (locRs.next()) {
                                            foundLoc = true;
                                            System.out.println(locRs.getString("location") + " : " + locRs.getInt("count"));
                                        }
                                        if (!foundLoc) System.out.println("No crime locations found in this range.");
                                        String fullQuery = "SELECT * FROM crimerecords WHERE date BETWEEN ? AND ?";
                                        PreparedStatement psFile = conn.prepareStatement(fullQuery);
                                        psFile.setString(1, start);
                                        psFile.setString(2, end);
                                        ResultSet rsFile = psFile.executeQuery();
                                        String ynAll;
                                        while (true) {
                                            System.out.print("\nDo you want to generate report file for this? (Yes/No): ");
                                            ynAll = scanner.nextLine().trim().toLowerCase();
                                            if (ynAll.equals("yes") || ynAll.equals("no")) break;
                                            else System.out.println("Enter valid input!");
                                        }
                                        if (ynAll.equals("yes")) {
                                            generateAndSaveCrimeReport(conn, "DateRangeReport",
                                                    "CRIME REPORT (" + start + " TO " + end + ")", rsFile);                                        }
                                    } catch (Exception e) {
                                        System.out.println("[Error] : "+e);
                                    }
                                    break;

                                case 2: // By Type
                                    String typeInput = getValidStringInput("Enter Crime Type: ");
                                    String typeFilter = "SELECT COUNT(*) as count FROM crimerecords WHERE type = ? AND date BETWEEN ? AND ?";
                                    try{
                                        PreparedStatement pstmt = conn.prepareStatement(typeFilter);
                                        pstmt.setString(1, typeInput);
                                        pstmt.setString(2, start);
                                        pstmt.setString(3, end);
                                        ResultSet rsType = pstmt.executeQuery();
                                        if (rsType.next() && rsType.getInt("count") > 0) {
                                            System.out.println("\n-->Total Crimes of type '" + typeInput + "' between " + start + " and " + end + ": " + rsType.getInt("count"));
                                        } else {
                                            System.out.println("\n-->No crimes of type '" + typeInput + "' found in this range.");
                                        }

                                        String typefilter = "SELECT * FROM crimerecords WHERE type = ? AND date BETWEEN ? AND ?";
                                        PreparedStatement psFile = conn.prepareStatement(typefilter);
                                        psFile.setString(1, typeInput);
                                        psFile.setString(2, start);
                                        psFile.setString(3, end);
                                        ResultSet rsFile = psFile.executeQuery();

                                        // Ask for file
                                        String yn;
                                        while(true){
                                            System.out.print("\nDo you want to generate report file for this? (Yes/No): ");
                                            yn = scanner.nextLine().trim().toLowerCase();
                                            if(yn.equals("yes") || yn.equals("no")){
                                                break;
                                            }
                                            else{
                                                System.out.println("Enter valid input!");
                                            }
                                        }
                                        if (yn.equalsIgnoreCase("yes")) {
                                            generateAndSaveCrimeReport(conn, "TypeReport_" + typeInput, "CRIME REPORT BY TYPE: " + typeInput.toUpperCase(), rsFile);
                                        }
                                    } catch (Exception e) {
                                        System.out.println("[Error] : "+e);
                                    }
                                    break;

                                case 3: // By Location
                                    String locInput = getValidStringInput("Enter Crime Location: ");
                                    String locFilter = "SELECT COUNT(*) as count FROM crimerecords WHERE location = ? AND date BETWEEN ? AND ?";
                                    try{
                                        PreparedStatement pstmt = conn.prepareStatement(locFilter);
                                        pstmt.setString(1, locInput);
                                        pstmt.setString(2, start);
                                        pstmt.setString(3, end);
                                        ResultSet rsLoc = pstmt.executeQuery();
                                        if (rsLoc.next() && rsLoc.getInt("count") > 0) {
                                            System.out.println("\n-->Total Crimes at location '" + locInput + "' between " + start + " and " + end + ": " + rsLoc.getInt("count"));
                                        } else {
                                            System.out.println("\n-->No crimes at location '" + locInput + "' found in this range.");
                                        }
                                        pstmt.setString(1, locInput);
                                        pstmt.setString(2, start);
                                        pstmt.setString(3, end);
                                        rsLoc = pstmt.executeQuery();

                                        // Ask for file
                                        String locfilter = "SELECT * FROM crimerecords WHERE location = ? AND date BETWEEN ? AND ?";
                                        PreparedStatement psFile = conn.prepareStatement(locfilter);
                                        psFile.setString(1, locInput);
                                        psFile.setString(2, start);
                                        psFile.setString(3, end);
                                        ResultSet rsFile = psFile.executeQuery();

                                        String yn;
                                        while (true) {
                                            System.out.print("\nDo you want to generate report file for this? (Yes/No): ");
                                            yn = scanner.nextLine().trim().toLowerCase();
                                            if (yn.equals("yes") || yn.equals("no")) {
                                                break;
                                            } else {
                                                System.out.println("Enter valid input!");
                                            }
                                        }
                                        if (yn.equals("yes")) {
                                            generateAndSaveCrimeReport(conn, "LocationReport_" + locInput, "CRIME REPORT BY LOCATION: " + locInput.toUpperCase(), rsFile);
                                        }
                                    } catch (Exception e) {
                                        System.out.println("[Error] : "+e);
                                    }
                                    break;
                                case 4:
                                    break;

                                default:
                                    System.out.println("Invalid option. Please select 1 or 2.");
                                    break;
                            }
                            if(subChoice==4) break;
                        }
                }
                if(choice==3) break;
            }
        } catch (Exception e) {
            System.out.println("[ERROR] " + e.getMessage());
        }
    }
    public void generateAndSaveCrimeReport(Connection conn, String reportName, String title, ResultSet rs) throws Exception {

        String fileName = reportName + ".txt";
        String filePath = "Statistics_Reports/" + fileName;

        File dir = new File("Statistics_Reports");
        if (!dir.exists()) {
            dir.mkdir();
        }
        FileWriter writer = new FileWriter(filePath);
        String fileData = "";

        // Title
        String header = "============================================\n" +
                "        " + title + "\n" +
                "============================================\n\n";
        writer.write(header);
        fileData += header;

        while (rs.next()) {
            String record =
                    "Crime ID   : " + rs.getInt("crime_id") + "\n" +
                            "Date       : " + rs.getString("date") + "\n" +
                            "Location   : " + rs.getString("location") + "\n" +
                            "Type       : " + rs.getString("type") + "\n" +
                            "Status     : " + rs.getString("status") + "\n" +
                            "Description: " + rs.getString("description") + "\n" +
                            "Officer ID : " + rs.getInt("officer_id") + "\n" ;

            if (title.toUpperCase().contains("CRIMINAL DETAILS")) {
                record += "Criminal   : " + rs.getString("criminal_name") +
                        " | Age: " + rs.getInt("age") +
                        " | Address: " + rs.getString("address") +
                        " | Mobile: " + rs.getString("mobile") + "\n";
            }

            record+="--------------------------------------------\n\n";

            writer.write(record);
            fileData += record;
        }

        String footer = "============================================\n" +
                "          END OF REPORT\n" +
                "============================================\n";
        writer.write(footer);
        writer.close();

        fileData += footer;

        String insertQuery = "INSERT INTO exported_crimereports (file_name,file_data) VALUES (?,?)";
        try (PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
            pstmt.setString(1, fileName);
            pstmt.setString(2, fileData);
            pstmt.executeUpdate();
        }

        System.out.println("Crime Report generated and stored: " + fileName);
    }
    public void viewRecentCrimes() {
        System.out.println("\n--- Recent Crimes ---");
        if (recentCrimes.isEmpty()) {
            System.out.println("No crimes added recently.");
        } else {
            for (int i = 0; i < recentCrimes.size(); i++) {
                System.out.println((i + 1) + " - "+recentCrimes.get(i));
            }
        }
    }
    public void deleteCrime(Connection conn, String username) throws SQLException {
        int crimeId = getIntInput("Enter Crime ID to delete: ");
        scanner.nextLine();

        int userId = -1;
        try (PreparedStatement ps = conn.prepareStatement("SELECT user_id FROM users WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    userId = rs.getInt("user_id");
                }
            }
        }

        String selectQuery = "SELECT * FROM crimerecords WHERE crime_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(selectQuery)) {
            ps.setInt(1, crimeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("Crime ID not found.");
                    return;
                }

                int recordOfficerId = rs.getInt("officer_id");
                if (userId != recordOfficerId) {
                    System.out.println("Access Denied! Only the officer who filed this case can delete it.");
                    return;
                }

                // ----- Snapshot for Undo -----
                String type = rs.getString("type");
                String date = rs.getString("date");
                String location = rs.getString("location");
                String description = rs.getString("description");
                String suspectStr = rs.getString("suspect_name");
                String victimStr = rs.getString("victim_name");
                String status = rs.getString("status");

                String undoData = "DELETE : Crime ID : " + crimeId
                        + " | Type : " + type
                        + " | Date : " + date
                        + " | Location : " + location
                        + " | Description : " + description
                        + " | Suspect(s) : " + suspectStr
                        + " | Victim(s) : " + victimStr
                        + " | Status : " + status;

                if (suspectStr != null && !suspectStr.isEmpty()) {
                    String[] suspects = suspectStr.split(",");
                    for (String s : suspects) {
                        String suspectName = s.trim();
                        if (suspectName.isEmpty()) continue;

                        try (PreparedStatement psSuspect = conn.prepareStatement("SELECT * FROM suspectinfo WHERE suspect_name = ?")) {
                            psSuspect.setString(1, suspectName);
                            try (ResultSet rsSuspect = psSuspect.executeQuery()) {
                                if (rsSuspect.next()) {
                                    undoData += " :: Suspect(" + suspectName + ")"
                                            + " | Age : " + rsSuspect.getInt("age")
                                            + " | Address : " + rsSuspect.getString("address")
                                            + " | Mobile : " + rsSuspect.getString("mobile")
                                            + " | History : " + rsSuspect.getString("criminal_history")
                                            + " | Associates : " + rsSuspect.getString("known_associates");
                                }
                            }
                        }
                    }
                }

                if (victimStr != null && !victimStr.isEmpty()) {
                    String[] victims = victimStr.split(",");
                    for (String v : victims) {
                        String victimName = v.trim();
                        if (victimName.isEmpty()) continue;

                        try (PreparedStatement psVictim = conn.prepareStatement("SELECT * FROM victiminfo WHERE victim_name = ?")) {
                            psVictim.setString(1, victimName);
                            try (ResultSet rsVictim = psVictim.executeQuery()) {
                                if (rsVictim.next()) {
                                    undoData += " :: Victim(" + victimName + ")"
                                            + " | Age : " + rsVictim.getInt("age")
                                            + " | Address : " + rsVictim.getString("address")
                                            + " | Mobile : " + rsVictim.getString("mobile");
                                }
                            }
                        }
                    }
                }

                try (PreparedStatement psFIR = conn.prepareStatement("SELECT * FROM fir WHERE crime_id = ?")) {
                    psFIR.setInt(1, crimeId);
                    try (ResultSet rsFIR = psFIR.executeQuery()) {
                        if (rsFIR.next()) {
                            undoData += " :: FIR | Text : " + rsFIR.getString("fir_text")
                                    + " | Time : " + rsFIR.getTimestamp("generated_time")
                                    + " | Officer ID : " + rsFIR.getInt("officer_id");
                        }
                    }
                }
                if(status.equalsIgnoreCase("closed")){
                    try (PreparedStatement psCriminal = conn.prepareStatement("SELECT * FROM criminals WHERE crime_id = ?")) {
                        psCriminal.setInt(1, crimeId);
                        try (ResultSet rsCriminal = psCriminal.executeQuery()) {
                            while (rsCriminal.next()) {
                                undoData += " :: Criminal(" + rsCriminal.getString("name") + ")"
                                        + " | Age : " + rsCriminal.getInt("age")
                                        + " | Address : " + rsCriminal.getString("address")
                                        + " | Mobile : " + rsCriminal.getString("mobile")
                                        + " | ArrestDate : " + rsCriminal.getDate("arrest_date")
                                        + " | Status : " + rsCriminal.getString("status");
                            }
                        }
                    }
                }


                actionStack.push(undoData);


                try (PreparedStatement delFIR = conn.prepareStatement("DELETE FROM fir WHERE crime_id=?")) {
                    delFIR.setInt(1, crimeId);
                    delFIR.executeUpdate();
                }

                try (PreparedStatement delCriminals = conn.prepareStatement("DELETE FROM criminals WHERE crime_id=?")) {
                    delCriminals.setInt(1, crimeId);
                    delCriminals.executeUpdate();
                }

                try (PreparedStatement delCrime = conn.prepareStatement("DELETE FROM crimerecords WHERE crime_id=?")) {
                    delCrime.setInt(1, crimeId);
                    delCrime.executeUpdate();
                }

                System.out.println("Crime record and all linked data deleted successfully.");

            }
        }
    }
    public String checkMobileNo() {
        boolean b = true;
        String mobile_no = "";
        while (b) {
            mobile_no = scanner.next();
            int count = 1;
            if (mobile_no.length() == 10) {
                if (mobile_no.charAt(0) != '0') {
                    for (int i = 0; i < 10; i++) {
                        if (mobile_no.charAt(i) >= '0' && mobile_no.charAt(i) <= '9') {
                            count = 0;
                        } else {
                            count = 1;
                            System.out.println("Enter valid mobile number!");
                            System.out.print("Mobile number: ");
                            break;
                        }
                    }
                    if (count == 0) b = false;
                } else {
                    System.out.println("Enter valid mobile number!");
                    System.out.print("Mobile number: ");
                }
            } else {
                System.out.println("Enter valid mobile number!");
                System.out.print("Mobile number: ");
            }
        }
        return mobile_no;
    }

    public String checkEmail() {
        boolean b = true;
        String email = "";
        while (b) {
            email = scanner.next();
            int index = email.indexOf("@");
            if (index != -1) {
                String domain = email.substring(index);
                if (domain.equals("@gmail.com") || domain.equals("@yahoo.com")) {
                    b = false;
                } else {
                    System.out.println("Invalid email domain! Please enter again!!");
                    System.out.print("Email: ");
                }
            } else {
                System.out.println("Invalid Email! Please enter again!");
                System.out.print("Email: ");
            }
        }
        return email;
    }

    public void registerFIR(Connection conn, String username) {
        try {
            int crimeId = getIntInput("Enter Crime ID to register FIR for: ");
            scanner.nextLine();

            // Check if crime exists
            String checkCrime = "SELECT crime_id FROM crimerecords WHERE crime_id = ?";
            try{
                PreparedStatement ps = conn.prepareStatement(checkCrime);
                ps.setInt(1, crimeId);
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) {
                    System.out.println("Crime ID not found.");
                    return;
                }
            }catch (Exception e) {
                System.out.println("[Error] : "+e);
            }

            // Get officer_id from username
            int officerId = -1;
            String getOfficer = "SELECT user_id FROM users WHERE username = ?";
            try {
                PreparedStatement ps = conn.prepareStatement(getOfficer);
                ps.setString(1, username);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    officerId = rs.getInt("user_id");
                }
            }catch (Exception e) {
                System.out.println("[Error] : "+e);
            }

            if (officerId == -1) {
                System.out.println("Officer/Admin not found in database.");
                return;
            }

            String complainant = getValidStringInput("Enter Complainant Name: ");
            String details = getValidStringInput("Enter Complaint Details: ");
            String dateFiled = getDate("Enter FIR Date (YYYY-MM-DD): ");

            String firText = "Complainant: " + complainant +
                    "\nDetails: " + details +
                    "\nDate Filed: " + dateFiled;

            // Insert FIR
            String insertFIR = "INSERT INTO fir (crime_id, officer_id, fir_text) VALUES (?, ?, ?)";
            try {
                PreparedStatement ps = conn.prepareStatement(insertFIR);
                ps.setInt(1, crimeId);
                ps.setInt(2, officerId);
                ps.setString(3, firText);
                ps.executeUpdate();
                System.out.println("FIR registered successfully.");
            }catch (Exception e) {
                System.out.println("[Error] : "+e);
            }
        } catch (Exception e) {
            System.out.println("Error registering FIR: " + e.getMessage());
        }
    }


    public void viewFIRs(Connection conn) {
        try {
            String sql = "SELECT f.fir_id, f.crime_id, c.type, f.officer_id, " +
                    "u.fullname AS officer_name, f.fir_text, f.generated_time " +
                    "FROM fir f " +
                    "JOIN crimerecords c ON f.crime_id = c.crime_id " +
                    "JOIN users u ON f.officer_id = u.user_id";

            try{
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery();
                System.out.println("========== All FIR Records ==========");
                while (rs.next()) {
                    System.out.println("FIR ID: " + rs.getInt("fir_id"));
                    System.out.println("Crime Type: " + rs.getString("type"));
                    System.out.println("Officer: " + rs.getString("officer_name"));
                    System.out.println("FIR Text:\n" + rs.getString("fir_text"));
                    System.out.println("Generated Time: " + rs.getTimestamp("generated_time"));
                    System.out.println("-----------------------------------");
                }
            } catch (Exception e) {
                System.out.println("[Error] : "+e);
            }
        } catch (Exception e) {
            System.out.println("Error viewing FIRs: " + e.getMessage());
        }
    }
}

class Admin {
    Scanner scanner = new Scanner(System.in);
    Methods methods;

    public Admin(Methods methods) {
        this.methods = methods;
    }
    public void adminPanel(Connection conn, String username) {
        while (true) {
            System.out.println("\n[Admin Panel]");
            System.out.println("\n--- Admin Menu ---");
            System.out.println("1. Give Feedback");
            System.out.println("2. View Feedback");
            System.out.println("3. View Crime Statistics");
            System.out.println("4. View Criminal Statistics");
            System.out.println("5. View Crimes");
            System.out.println("6. View Audit Logs");
            System.out.println("7. View Login Logs");
            System.out.println("8. Add User");
            System.out.println("9. Update User Info");
            System.out.println("10. View Users");
            System.out.println("11. Logout");

            int choice = methods.getIntInput("Enter choice: ");

            try {
                switch (choice) {
                    case 1:
                        methods.collectFeedback("Admin", username, conn);
                        break;
                    case 2:
                        viewFeedback();
                        break;
                    case 3:
                        methods.showCrimeStats(conn);
                        break;
                    case 4:
                        methods.viewCriminalStatistics(conn);
                        break;
                    case 5:
                        methods.viewCrimes(conn);
                        break;
                    case 6:
                        viewAuditLogs(conn);
                        break;
                    case 7:
                        viewLoginLogs(conn);
                        break;
                    case 8:
                        addUser(conn);
                        break;
                    case 9:
                        updateUser(conn);
                        break;
                    case 10:
                        viewUsers(conn);
                        break;
                    case 11:
                        System.out.println("Logging out from Admin panel.");
                        methods.logLoginTime(conn, username, "LOGOUT");
                        return;
                    default:
                        System.out.println("Invalid option.");
                        break;
                }
            } catch (Exception e) {
                System.out.println("[Error] " + e.getMessage());
            }
        }
    }
    private void viewUsers(Connection conn){
        String query = "SELECT * FROM users";
        try {
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);
            System.out.println("\n--- User List ---");
            while (rs.next()) {
                System.out.println("ID: " + rs.getInt("user_id")
                        + " | Username: " + rs.getString("username")
                        + " | Role: " + rs.getString("role")
                        + " | Name : "+rs.getString("fullname")
                        + " | Email : "+rs.getString("email")
                        + " | Mobile no : "+rs.getString("mobile")
                        + " | Address : "+rs.getString("address"));
            }
        } catch (Exception e) {
            System.out.println("[Error] : "+e);
        }
    }
    private void updateUser(Connection conn){
        int userId = methods.getIntInput("Enter User ID to update: ");

        // Check user exists
        String checkQuery = "SELECT * FROM users WHERE user_id = ?";
        try {
            PreparedStatement ps = conn.prepareStatement(checkQuery);
            ps.setInt(1, userId);
            try {
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) {
                    System.out.println("User ID not found.");
                    return;
                }

                // Current info
                String oldUsername = rs.getString("username");
                String oldRole = rs.getString("role");
                String oldMobile = rs.getString("mobile");

                System.out.println("\n--- Current User Details ---");
                System.out.println("User ID   : " + userId);
                System.out.println("Username  : " + oldUsername);
                System.out.println("Role      : " + oldRole);
                System.out.println("Mobile    : " + oldMobile);
                System.out.println("------------------------------\n");

                boolean updated = false;
                String username = oldUsername;
                String password = null;
                String role = oldRole;
                String mobile = oldMobile;

                while (true) {
                    System.out.println("\nWhich field do you want to update?");
                    System.out.println("1. Username");
                    System.out.println("2. Password");
                    System.out.println("3. Role");
                    System.out.println("4. Mobile");
                    System.out.println("5. Exit Update");
                    int choice = methods.getIntInput("Enter choice (1-5): ");
                    switch (choice) {
                        case 1:
                            System.out.print("Enter new username: ");
                            username = scanner.nextLine();
                            updated = true;
                            break;
                        case 2:
                            System.out.print("Enter new password: ");
                            password =  scanner.nextLine();
                            updated = true;
                            break;
                        case 3:
                            while (true) {
                                System.out.print("Enter new role (Admin / Officer): ");
                                String inputRole = scanner.nextLine().trim();
                                if (inputRole.equalsIgnoreCase("Admin") || inputRole.equalsIgnoreCase("Officer")) {
                                    role = inputRole;
                                    updated = true;
                                    break;
                                } else {
                                    System.out.println("Invalid role. Try again.");
                                }
                            }
                            break;
                        case 4:
                            mobile =  methods.checkMobileNo();
                            updated = true;
                            break;
                        case 5:
                            if (!updated) {
                                System.out.println("No changes made.");
                                return;
                            }
                            break;
                        default:
                            System.out.println("Invalid choice. Try again.");
                            continue;
                    }
                    if (choice == 5) break;
                }

                // Update DB
                String updateQuery;
                if (password != null) {
                    updateQuery = "UPDATE users SET username=?, password=?, role=?, mobile=? WHERE user_id=?";
                } else {
                    updateQuery = "UPDATE users SET username=?, role=?, mobile=? WHERE user_id=?";
                }

                try {
                    PreparedStatement psUpdate = conn.prepareStatement(updateQuery);
                    psUpdate.setString(1, username);
                    if (password != null) {
                        psUpdate.setString(2, password);
                        psUpdate.setString(3, role);
                        psUpdate.setString(4, mobile);
                        psUpdate.setInt(5, userId);
                    } else {
                        psUpdate.setString(2, role);
                        psUpdate.setString(3, mobile);
                        psUpdate.setInt(4, userId);
                    }

                    int rows = psUpdate.executeUpdate();
                    if (rows > 0) {
                        System.out.println("User updated successfully.");
                    } else {
                        System.out.println("Failed to update user.");
                    }
                } catch (Exception e) {
                    System.out.println("[Error] : "+e);
                }
            }catch (Exception e) {
                System.out.println("[Error] : "+e);
            }
        }catch (Exception e) {
            System.out.println("[Error] : "+e);
        }
    }

    private void viewFeedback() {
        System.out.println("\n========== All Feedback Records ==========");

        if ((methods.feedbackList).isEmpty()) {
            System.out.println("No feedback found.");
        } else {
            methods.feedbackList.display();
            System.out.println("\nTotal Feedbacks: " + methods.feedbackList.size());
        }
    }

    private void viewAuditLogs(Connection conn){
        String query = "SELECT * FROM audit_logs ORDER BY timestamp DESC";
        try{
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);
            System.out.println("\n--- Audit Logs ---");
            while (rs.next()) {
                System.out.printf("Log ID : %d | Action : %s | User ID : %d | Crime ID : %d | Time : %s\n",
                        rs.getInt("log_id"), rs.getString("action"), rs.getInt("user_id"),
                        rs.getInt("crime_id"), rs.getTimestamp("timestamp"));
            }
        } catch (SQLException e) {
            System.out.println("[Error] : "+e);
        }
    }
    private void viewLoginLogs(Connection conn) {
        System.out.println("\n--- Login Logs ---");
        String sql = "SELECT * FROM login_logs ORDER BY timestamp DESC";
        try{
            Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql);
            while (rs.next()) {
                int login_logout_id = rs.getInt("login_logout_id");
                int userId = rs.getInt("user_id");
                String action = rs.getString("action");
                Timestamp time = rs.getTimestamp("timestamp");
                System.out.printf("Login ID: %d | User ID: %d | Action :%s | Time: %s\n", login_logout_id, userId, action ,time.toString());
            }
        } catch (SQLException e) {
            System.out.println("[LOGIN_LOG VIEW ERROR] " + e.getMessage());
        }
    }
    private void addUser(Connection conn) {
        System.out.println("\n--- Add New User ---\n");
        System.out.print("Enter new username: ");
        String newUsername = scanner.nextLine();
        System.out.print("Enter password: ");
        String newPassword = scanner.nextLine();
        System.out.print("Enter role (Admin/Officer/Viewer): ");
        String role = scanner.nextLine();

        if (!role.equalsIgnoreCase("Admin") && !role.equalsIgnoreCase("Officer") && !role.equalsIgnoreCase("Viewer")) {
            System.out.println("Invalid role. Must be Admin, Officer, or Viewer.");
            return;
        }
        String fullname = methods.getValidStringInput("Full name : ");

        System.out.print("Mobile number: ");
        String mobile = methods.checkMobileNo();

        System.out.print("Email: ");
        String email = methods.checkEmail();

        System.out.print("Address: ");
        String address = scanner.nextLine();

        String sql = "INSERT INTO users (username, password, role, fullname, mobile, email, address) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try{
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, newUsername);
            stmt.setString(2, newPassword);
            stmt.setString(3, role);
            stmt.setString(4, fullname);
            stmt.setString(5, mobile);
            stmt.setString(6, email);
            stmt.setString(7, address);
            stmt.executeUpdate();
            System.out.println("User added successfully!");
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("Error: Username already exists.");
        } catch (SQLException e) {
            System.out.println("[USER_ADD ERROR] " + e.getMessage());
        }
    }
}

class Officer extends Admin{

    public Officer(Methods methods) {
        super(methods);
    }

    public void officerPanel(Connection conn, String username) {
        while (true) {
            System.out.println("\n[Officer Panel]");
            System.out.println("1. Add Crime");
            System.out.println("2. Update Crime");
            System.out.println("3. Delete Crime");
            System.out.println("4. Undo last action");
            System.out.println("5. Redo last action");
            System.out.println("6. View Crime Statistics");
            System.out.println("7. View Criminal Statistics");
            System.out.println("8. View Crimes");
            System.out.println("9. View Recently Added Crimes");
            System.out.println("10. View Recent Actions");
            System.out.println("11. Export Crime Report to File (by ID)");
            System.out.println("12. Register FIR");
            System.out.println("13. View FIRs");
            System.out.println("14. Give Feedback");
            System.out.println("15. Logout");

            int choice = methods.getIntInput("Enter choice: ");
            try {
                switch (choice) {
                    case 1:
                        methods.addCrime(conn, username);
                        break;
                    case 2:
                        methods.updateCrime(conn, username);
                        break;
                    case 3:
                        methods.deleteCrime(conn, username);
                        break;
                    case 4:
                        methods.undoLastAction(conn);
                        break;
                    case 5:
                        methods.redoLastAction(conn, username);
                        break;
                    case 6:
                        methods.showCrimeStats(conn);
                        break;
                    case 7:
                        methods.viewCriminalStatistics(conn);

                    case 8:
                        methods.viewCrimes(conn);
                        break;
                    case 9:
                        methods.viewRecentCrimes();
                        break;
                    case 10:
                        methods.viewRecentActions("Officer", username);
                        break;
                    case 11:
                        methods.exportCrimeReportById(conn);
                        break;
                    case 12:
                        methods.registerFIR(conn, username);
                        break;
                    case 13:
                        methods.viewFIRs(conn);
                        break;
                    case 14:
                        methods.collectFeedback("Officer", username, conn);
                        break;
                    case 15:
                        System.out.println("Logging out from Officer panel.");
                        methods.logLoginTime(conn, username, "LOGOUT");
                        methods.actionStack.clear();
                        methods.undoQueue.clear();
                        methods.recentCrimes.clear();
                        methods.recentUserActions.clear();
                        return;
                    default:
                        System.out.println("Invalid option.");
                        break;
                }
            } catch (Exception e) {
                System.out.println("[Error] " + e.getMessage());
            }
        }
    }
}

class Viewer extends Admin{

    public Viewer(Methods methods) {
        super(methods);
    }
    public void viewerPanel(Connection conn, String username) throws SQLException {
        while (true) {
            System.out.println("\n[Viewer Panel]");
            System.out.println("1. View Crimes");
            System.out.println("2. View Crime Statistics");
            System.out.println("3. Give Feedback");
            System.out.println("4. Logout");

            int choice = methods.getIntInput("Enter choice: ");

            try {
                switch (choice) {
                    case 1:
                        methods.viewCrimes(conn);
                        break;
                    case 2:
                        methods.showCrimeStats(conn);
                        break;
                    case 3:
                        methods.collectFeedback("Viewer", username, conn);
                        break;
                    case 4:
                        System.out.println("Logging out from Viewer panel.");
                        methods.logLoginTime(conn, username, "LOGOUT");
                        methods.actionStack.clear();
                        methods.undoQueue.clear();
                        methods.recentCrimes.clear();
                        methods.recentUserActions.clear();
                        return;
                    default:
                        System.out.println("Invalid choice. Please enter 1-4.");
                        break;
                }
            } catch (Exception e) {
                System.out.println("[Error] " + e.getMessage());
            }
        }
    }
}

class Stack{
    int top , n;
    String [] a;

    public Stack(int n) {
        this.n = n;
        this.top = -1 ;
        this.a = new String[n];
    }

    void push(String x)
    {
        if (top >= n -1 )
        {
            System.out.println("overflow");
        }
        else
        {
            top++;
            a[top] = x;
        }
    }
    String pop()
    {
        return a[top--];
    }

    boolean isEmpty(){
        if (top==-1){
            return true;
        }
        else{
            return false;
        }
    }
    void clear() {
        top = -1;
    }


    String get(int index) {
        if (index < 0 || index >= n) return null;
        return a[index];
    }

    int size() {
        return top + 1;
    }
}

class Queue {
    String arr[];
    int front, rear, capacity, count;

    Queue(int size) {
        arr = new String[size];
        capacity = size;
        front = 0;
        rear = -1;
        count = 0;
    }

    void enqueue(String item) {
        if (isFull()) return;
        rear = (rear + 1) % arr.length;
        arr[rear] = item;
        count++;
    }

    void dequeue() {
        if (isEmpty()) {
            return;
        }
        front = (front + 1) % arr.length;
        count--;
    }



    boolean isEmpty() {
        return count == 0;
    }

    boolean isFull() {
        return count == capacity;
    }

    int size() {
        return count;
    }
    void clear() {
        front = 0;
        rear = -1;
    }
}

class LinkedList {
    class Node {
        String data;
        Node next;
        Node(String data) {
            this.data = data;
            this.next = null;
        }
    }

    Node head;
    int size;

    LinkedList() {
        head = null;
        size = 0;
    }
    void addFirst(String data) {
        Node newNode = new Node(data);
        newNode.next = head;
        head = newNode;

        if (head == null) {
            head = newNode;
        }
    }
    void add(String data) {
        Node newNode = new Node(data);
        if (head == null) {
            head = newNode;
        } else {
            Node temp = head;
            while (temp.next != null) {
                temp = temp.next;
            }
            temp.next = newNode;
        }
        size++;
    }

    int size() {
        return size;
    }

    void clear() {
        Node temp = head;
        while (temp != null) {
            Node nextNode = temp.next;
            temp.next = null;
            temp = nextNode;
        }
        head = null;
        size = 0;
    }

    boolean isEmpty() {
        if(head == null){
            return true;
        }
        else{
            return false;
        }
    }
    void display() {
        Node current = head;
        while (current != null) {
            System.out.println(current.data);
            current = current.next;
        }
    }
}
