
package gba_package;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.util.ArrayList;

public class GradebookApp extends JFrame {

    static class StudentGrade {
        private final String studentId;
        private String studentName;
        private double grade;

        public StudentGrade(String studentId, String studentName, double grade) {
            this.studentId = studentId;
            this.studentName = studentName;
            this.grade = grade;
        }

        public String getStudentId() {
            return studentId;
        }

        public String getStudentName() {
            return studentName;
        }

        public void setStudentName(String studentName) {
            this.studentName = studentName;
        }

        public double getGrade() {
            return grade;
        }

        public void setGrade(double grade) {
            this.grade = grade;
        }

        public String getLetterGrade() {
            if (grade >= 90) return "A";
            if (grade >= 80) return "B";
            if (grade >= 70) return "C";
            if (grade >= 60) return "D";
            return "F";
        }
    }

    private final ArrayList<StudentGrade> gradebook = new ArrayList<>();
    private final DefaultTableModel tableModel;
    private final JTable gradeTable;
    private final JTextField idField;
    private final JTextField nameField;
    private final JTextField gradeField;
    private final JLabel averageLabel;

    public GradebookApp() {
        setTitle("Teacher Gradebook CRUD");
        setSize(820, 460);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // Top input form
        JPanel formPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 10));
        formPanel.setBorder(BorderFactory.createTitledBorder("Student Details"));

        idField = new JTextField(8);
        nameField = new JTextField(16);
        gradeField = new JTextField(6);

        formPanel.add(new JLabel("ID:"));
        formPanel.add(idField);
        formPanel.add(new JLabel("Name:"));
        formPanel.add(nameField);
        formPanel.add(new JLabel("Grade (0-100):"));
        formPanel.add(gradeField);

        add(formPanel, BorderLayout.NORTH);

        // Center table
        String[] columns = {"Student ID", "Student Name", "Grade", "Letter"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        gradeTable = new JTable(tableModel);
        gradeTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        gradeTable.getSelectionModel().addListSelectionListener(e -> populateFieldsFromSelectedRow());

        add(new JScrollPane(gradeTable), BorderLayout.CENTER);

        // Bottom CRUD + CSV buttons + class average
        JPanel bottomPanel = new JPanel(new BorderLayout(10, 5));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton addButton = new JButton("Add");
        JButton updateButton = new JButton("Update");
        JButton deleteButton = new JButton("Delete");
        JButton clearButton = new JButton("Clear");
        JButton saveCsvButton = new JButton("Save CSV");
        JButton loadCsvButton = new JButton("Load CSV");

        addButton.addActionListener(e -> createGrade());
        updateButton.addActionListener(e -> updateGrade());
        deleteButton.addActionListener(e -> deleteGrade());
        clearButton.addActionListener(e -> clearFields());
        saveCsvButton.addActionListener(e -> saveToCsv());
        loadCsvButton.addActionListener(e -> loadFromCsv());

        buttonPanel.add(addButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(new JSeparator(SwingConstants.VERTICAL));
        buttonPanel.add(saveCsvButton);
        buttonPanel.add(loadCsvButton);

        averageLabel = new JLabel("Class Average: N/A");
        averageLabel.setFont(averageLabel.getFont().deriveFont(Font.BOLD));

        bottomPanel.add(buttonPanel, BorderLayout.WEST);
        bottomPanel.add(averageLabel, BorderLayout.EAST);

        add(bottomPanel, BorderLayout.SOUTH);

        // Starter records
        gradebook.add(new StudentGrade("S101", "Maya Lin", 92.5));
        gradebook.add(new StudentGrade("S102", "Liam Carter", 84.0));
        refreshTable();
    }

    // SAVE TO CSV
    private void saveToCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("grades.csv"));
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) return;

        File file = ensureCsvExtension(chooser.getSelectedFile());

        try (PrintWriter out = new PrintWriter(new FileWriter(file))) {
            out.println("studentId,studentName,grade");
            for (StudentGrade s : gradebook) {
                out.printf("%s,%s,%.2f%n",
                        escapeCsv(s.getStudentId()),
                        escapeCsv(s.getStudentName()),
                        s.getGrade());
            }
            JOptionPane.showMessageDialog(this,
                    "Saved " + gradebook.size() + " records to:\n" + file.getAbsolutePath(),
                    "CSV Saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            showError("Failed to save CSV: " + ex.getMessage());
        }
    }

    // LOAD FROM CSV
    private void loadFromCsv() {
        JFileChooser chooser = new JFileChooser();
        int result = chooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();
        ArrayList<StudentGrade> loaded = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNumber = 0;

            while ((line = br.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) continue;

                // Skip header row if present
                if (lineNumber == 1 && line.toLowerCase().startsWith("studentid,")) {
                    continue;
                }

                String[] parts = parseCsvLine(line);
                if (parts.length != 3) {
                    showError("Malformed row on line " + lineNumber + ".");
                    return;
                }

                String id = parts[0].trim();
                String name = parts[1].trim();
                double grade;

                try {
                    grade = Double.parseDouble(parts[2].trim());
                } catch (NumberFormatException nfe) {
                    showError("Invalid grade on line " + lineNumber + ": " + parts[2]);
                    return;
                }

                if (id.isEmpty() || name.isEmpty() || grade < 0.0 || grade > 100.0) {
                    showError("Invalid student data on line " + lineNumber + ".");
                    return;
                }

                loaded.add(new StudentGrade(id, name, grade));
            }

            gradebook.clear();
            gradebook.addAll(loaded);
            refreshTable();
            clearFields();

            JOptionPane.showMessageDialog(this,
                    "Loaded " + gradebook.size() + " records from:\n" + file.getAbsolutePath(),
                    "CSV Loaded", JOptionPane.INFORMATION_MESSAGE);

        } catch (IOException ex) {
            showError("Failed to load CSV: " + ex.getMessage());
        }
    }

    private File ensureCsvExtension(File file) {
        String name = file.getName().toLowerCase();
        if (!name.endsWith(".csv")) {
            return new File(file.getParentFile(), file.getName() + ".csv");
        }
        return file;
    }

    private String escapeCsv(String value) {
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n");
        String escaped = value.replace("\"", "\"\"");
        return needsQuotes ? "\"" + escaped + "\"" : escaped;
    }

    private String[] parseCsvLine(String line) {
        ArrayList<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }

    // CREATE
    private void createGrade() {
        String id = idField.getText().trim();
        String name = nameField.getText().trim();
        Double grade = parseGrade(gradeField.getText().trim());

        if (id.isEmpty() || name.isEmpty()) {
            showError("Student ID and Name cannot be empty.");
            return;
        }
        if (findById(id) != null) {
            showError("A student with ID '" + id + "' already exists.");
            return;
        }
        if (grade == null) return;

        gradebook.add(new StudentGrade(id, name, grade));
        refreshTable();
        clearFields();
    }

    // READ (refresh table & average)
    private void refreshTable() {
        tableModel.setRowCount(0);
        double sum = 0.0;

        for (StudentGrade s : gradebook) {
            tableModel.addRow(new Object[]{
                    s.getStudentId(),
                    s.getStudentName(),
                    String.format("%.2f", s.getGrade()),
                    s.getLetterGrade()
            });
            sum += s.getGrade();
        }

        if (gradebook.isEmpty()) {
            averageLabel.setText("Class Average: N/A");
        } else {
            averageLabel.setText(String.format("Class Average: %.2f", sum / gradebook.size()));
        }
    }

    // UPDATE
    private void updateGrade() {
        String id = idField.getText().trim();
        StudentGrade record = findById(id);

        if (record == null) {
            showError("Select a student row or enter an existing Student ID to update.");
            return;
        }

        String name = nameField.getText().trim();
        Double newGrade = parseGrade(gradeField.getText().trim());

        if (name.isEmpty()) {
            showError("Student Name cannot be empty.");
            return;
        }
        if (newGrade == null) return;

        record.setStudentName(name);
        record.setGrade(newGrade);
        refreshTable();
        clearFields();
    }

    // DELETE
    private void deleteGrade() {
        int selectedRow = gradeTable.getSelectedRow();
        String id = (selectedRow >= 0)
                ? tableModel.getValueAt(selectedRow, 0).toString()
                : idField.getText().trim();

        StudentGrade record = findById(id);
        if (record == null) {
            showError("Select a student row or enter an existing Student ID to delete.");
            return;
        }

        gradebook.remove(record);
        refreshTable();
        clearFields();
    }

    private void populateFieldsFromSelectedRow() {
        int row = gradeTable.getSelectedRow();
        if (row >= 0) {
            idField.setText(tableModel.getValueAt(row, 0).toString());
            nameField.setText(tableModel.getValueAt(row, 1).toString());
            gradeField.setText(tableModel.getValueAt(row, 2).toString());
        }
    }

    private void clearFields() {
        idField.setText("");
        nameField.setText("");
        gradeField.setText("");
        gradeTable.clearSelection();
    }

    private StudentGrade findById(String id) {
        for (StudentGrade s : gradebook) {
            if (s.getStudentId().equalsIgnoreCase(id)) {
                return s;
            }
        }
        return null;
    }

    private Double parseGrade(String text) {
        try {
            double val = Double.parseDouble(text);
            if (val < 0.0 || val > 100.0) {
                showError("Grade must be between 0 and 100.");
                return null;
            }
            return val;
        } catch (NumberFormatException ex) {
            showError("Enter a valid numeric grade (0 - 100).");
            return null;
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Input Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GradebookApp().setVisible(true));
    }
}