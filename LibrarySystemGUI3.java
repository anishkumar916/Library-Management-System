import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
class Book implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int id;
    private final String title;
    private final String author;
    private final String department;
    private int count;
    public Book(int id, String title, String author, String department) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.department = department;
        this.count = 0; 
    }
    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getDepartment() { return department; } 
    public int getCount() { return count; }
    public void addCopies(int num) { if (num>0) count += num; }
    public void removeCopies(int num) {
        if (num>0 && count >= num) {
            count -= num;
        }
    }

    public boolean borrowBook() {
        if (count > 0) {
            count--;
            return true;
        }
        return false;
    }
    public void returnBook() { count++; }
    @Override
    public String toString() {
        return id + " - " + title + " by " + author + " | Department: " + department + " | Available Copies: " + count;
    }
}
class User implements Serializable {
    private static final long serialVersionUID = 1L;
    protected final String name;
    protected final int userId;
    protected final String username;
    protected final String password;
    protected final String role;
    public User(String name, int userId, String username, String password, String role) {
        this.name = name;
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.role = role;
    }
    public String getName() { return name; }
    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getRole() { return role; }
    public void displayRole() { System.out.println("I am a general library user."); }
}
class Student extends User {
    private static final long serialVersionUID = 1L;
    private final ArrayList<Integer> borrowedBooks;
    public Student(String name, int userId, String username, String password) {
        super(name, userId, username, password, "Student");
        this.borrowedBooks = new ArrayList<>();
    }
    public ArrayList<Integer> getBorrowedBooks() { return borrowedBooks; }
    public void borrowBook(int bookId) { borrowedBooks.add(bookId); }
    public boolean returnBook(int bookId) { return borrowedBooks.remove((Integer) bookId); }
    public boolean hasBorrowedBook(int bookId) { return borrowedBooks.contains(bookId); }
    @Override
    public void displayRole() { System.out.println("I am a Student. I can borrow books from the library."); }
}
class Librarian extends User {
    private static final long serialVersionUID = 1L;
    public Librarian(String name, int userId, String username, String password) {
        super(name, userId, username, password, "Librarian");
    }
    @Override
    public void displayRole() { System.out.println("I am a Librarian. I manage the library."); }
}
class HistoryManager {
    private final ArrayList<String> entries = new ArrayList<>();
    private final String HISTORY_FILE;
    private final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    @SuppressWarnings("unchecked")
    public HistoryManager(String docsFolder) {
        HISTORY_FILE = docsFolder + File.separator + "library_history.dat";
        load();
    }
    @SuppressWarnings("unchecked")
    private void load() {
        File f = new File(HISTORY_FILE);
        if (!f.exists()) return;
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f))) {
            Object obj = ois.readObject();
            if (obj instanceof ArrayList) {
                ArrayList<String> loaded = (ArrayList<String>) obj;
                entries.clear();
                entries.addAll(loaded);
            }
        } catch (Exception e) {
            System.out.println("Could not load history: " + e.getMessage());
        }
    }
    private void save() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(HISTORY_FILE))) {
            oos.writeObject(entries);
        } catch (IOException e) {
            System.out.println("Could not save history: " + e.getMessage());
        }
    }
    public void addEntry(String actorRole, String actorName, String action, Book book) {
        String time = LocalDateTime.now().format(fmt);
        String title = (book != null) ? book.getTitle() : "N/A";
        String idStr = (book != null) ? String.valueOf(book.getId()) : "N/A";
        String entry = String.format("[%s] %s %s %s \"%s\" (ID: %s)",
                time, actorRole, actorName, action, title, idStr);
        synchronized (entries) {
            entries.add(entry);
            save();
        }
    }
    public void addCustomEntry(String text) {
        String time = LocalDateTime.now().format(fmt);
        String entry = String.format("[%s] %s", time, text);
        synchronized (entries) {
            entries.add(entry);
            save();
        }
    }
    public ArrayList<String> getEntriesNewestFirst() {
        synchronized (entries) {
            ArrayList<String> copy = new ArrayList<>(entries);
            Collections.reverse(copy);
            return copy;
        }
    }

    public void clear() {
        synchronized (entries) {
            entries.clear();
            save();
        }
    }
}
class Library {
    private final ArrayList<Book> books = new ArrayList<>();
    private final ArrayList<User> users = new ArrayList<>();
    private final String BOOKS_FILE;
    private final String USERS_FILE;
    private final String DOCS_FOLDER;
    private int nextUserId = 1;
    private int nextBookId = 1;
    @SuppressWarnings("unchecked")
    public Library() {
        String userHome = System.getProperty("user.home");
        DOCS_FOLDER = userHome + File.separator + "Documents" + File.separator + "LibraryApp";
        new File(DOCS_FOLDER).mkdirs();
        BOOKS_FILE = DOCS_FOLDER + File.separator + "library_books.dat";
        USERS_FILE = DOCS_FOLDER + File.separator + "library_users.dat";
        loadBooks();
        loadUsers();
        if (users.isEmpty()) {
            users.add(new Librarian("Admin", nextUserId++, "admin", "admin"));
            saveUsers();
        }
    }
    @SuppressWarnings("unchecked")
    private void loadBooks() {
        File f = new File(BOOKS_FILE);
        if (!f.exists()) return;
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f))) {
            Object obj = ois.readObject();
            if (obj instanceof ArrayList) {
                ArrayList<Book> loaded = (ArrayList<Book>) obj;
                books.clear();
                books.addAll(loaded);
                for (Book b : books) {
                    if (b.getId() >= nextBookId) nextBookId = b.getId() + 1;
                }
            }
        } catch (Exception e) {
            System.out.println("Error loading books: " + e.getMessage());
        }
    }
    @SuppressWarnings("unchecked")
    private void loadUsers() {
        File f = new File(USERS_FILE);
        if (!f.exists()) return;
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f))) {
            Object obj = ois.readObject();
            if (obj instanceof ArrayList) {
                ArrayList<User> loaded = (ArrayList<User>) obj;
                users.clear();
                users.addAll(loaded);
                for (User u : users) {
                    if (u.getUserId() >= nextUserId) nextUserId = u.getUserId() + 1;
                }
            }
        } catch (Exception e) {
            System.out.println("Error loading users: " + e.getMessage());
        }
    }
    private void saveBooks() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(BOOKS_FILE))) {
            oos.writeObject(books);
        } catch (IOException e) {
            System.out.println("Error saving books: " + e.getMessage());
        }
    }
    private void saveUsers() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(USERS_FILE))) {
            oos.writeObject(users);
        } catch (IOException e) {
            System.out.println("Error saving users: " + e.getMessage());
        }
    }
    public String getDocsFolder() { return DOCS_FOLDER; }

    public User authenticate(String username, String password) {
        for (User u : users) {
            if (u.getUsername().equals(username) && u.getPassword().equals(password)) return u;
        }
        return null;
    }
    public boolean usernameExists(String username) {
        for (User u : users) if (u.getUsername().equals(username)) return true;
        return false;
    }
    public void registerUser(String name, String username, String password, String role) {
        User newUser;
        if ("Librarian".equals(role)) newUser = new Librarian(name, nextUserId++, username, password);
        else newUser = new Student(name, nextUserId++, username, password);
        users.add(newUser);
        saveUsers();
    }
    public boolean addBookWithId(int id, String title, String author, String department, int copies) {
        if (findBook(id) != null) return false;
        Book b = new Book(id, title, author, department);
        b.addCopies(copies);
        books.add(b);
        if (id >= nextBookId) nextBookId = id + 1;
        saveBooks();
        return true;
    }
    public void addBookAuto(String title, String author, String department, int copies) {
        Book b = new Book(nextBookId++, title, author, department);
        b.addCopies(copies);
        books.add(b);
        saveBooks();
    }
    public void removeBook(int bookId) {
        books.removeIf(b -> b.getId() == bookId);
        saveBooks();
    }
    public ArrayList<Book> getBooks() { return new ArrayList<>(books); }
    public Book findBook(int id) {
        for (Book b : books) if (b.getId() == id) return b;
        return null;
    }
    public boolean borrowBook(int bookId, Student student) {
        if (student.hasBorrowedBook(bookId)) return false;
        Book b = findBook(bookId);
        if (b != null && b.borrowBook()) {
            student.borrowBook(bookId);
            saveBooks();
            saveUsers();
            return true;
        }
        return false;
    }
    public boolean returnBook(int bookId, Student student) {
        if (student.hasBorrowedBook(bookId)) {
            Book b = findBook(bookId);
            if (b != null) {
                b.returnBook();
                student.returnBook(bookId);
                saveBooks();
                saveUsers();
                return true;
            }
        }
        return false;
    }
    public Student getStudentByUsername(String username) {
        for (User u : users) {
            if (u instanceof Student && u.getUsername().equals(username)) return (Student) u;
        }
        return null;
    }
}
public class LibrarySystemGUI3 {
    private final Library library;
    private final HistoryManager historyManager;
    private JFrame mainFrame;
    private CardLayout cardLayout;
    private JPanel mainPanel;
    private User currentUser;
    private JTextField loginUsernameField;

    private JPasswordField loginPasswordField;
    private JTextField registerNameField;
    private JTextField registerUsernameField;
    private JPasswordField registerPasswordField;
    private JComboBox<String> roleComboBox;
    private JTable booksTable;
    private DefaultTableModel booksTableModel;
    private JTextField bookIdField;
    private JTextField bookTitleField;
    private JTextField bookAuthorField;
    private JComboBox<String> bookDepartmentField;
    private JTextField bookCopiesField;

    private JLabel librarianWelcomeLabel;
    private JTextField librarianSearchField;
    private JComboBox<String> librarianSearchType;
    private JButton historyButton;
    private JTable studentBooksTable;
    private DefaultTableModel studentBooksTableModel;
    private JLabel studentWelcomeLabel;
    private JTextField studentSearchField;
    private JComboBox<String> studentSearchType;
    
    private final String[] DEPARTMENTS = {"IT", "AIDS", "EEE", "CSE", "ECE", "MECH", "CIVIL", "MBA", "OTHER"};
    public LibrarySystemGUI3() {
        library = new Library();
        historyManager = new HistoryManager(library.getDocsFolder());
        initializeGUI();
    }

    private void initializeGUI() {
        mainFrame = new JFrame("Library Management System");
        mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        mainFrame.setSize(900, 650);
        mainFrame.setLocationRelativeTo(null);
        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);
        createLoginPanel();
        createRegisterPanel();
        createLibrarianPanel();
        createStudentPanel();
        mainFrame.add(mainPanel);
        cardLayout.show(mainPanel, "Login");
        mainFrame.setVisible(true);
    }

    private void createLoginPanel() {
        JPanel loginPanel = new JPanel(new BorderLayout());
        loginPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel("Library Management System", JLabel.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 26));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 30, 0));

        JPanel formPanel = new JPanel(new GridLayout(3, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 200, 20, 200));
        loginUsernameField = new JTextField();
        loginPasswordField = new JPasswordField();

        formPanel.add(new JLabel("Username:"));
        formPanel.add(loginUsernameField);
        formPanel.add(new JLabel("Password:"));
        formPanel.add(loginPasswordField);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton loginButton = new JButton("Login");
        JButton createAccount = new JButton("Create New Account");
        loginButton.addActionListener(e -> login());
        createAccount.addActionListener(e -> cardLayout.show(mainPanel, "Register"));

        buttonPanel.add(loginButton);
        buttonPanel.add(createAccount);

        loginPasswordField.addActionListener(e -> login());

        loginPanel.add(titleLabel, BorderLayout.NORTH);
        loginPanel.add(formPanel, BorderLayout.CENTER);
        loginPanel.add(buttonPanel, BorderLayout.SOUTH);

        mainPanel.add(loginPanel, "Login");
    }

    private void createRegisterPanel() {
        JPanel registerPanel = new JPanel(new BorderLayout());
        registerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel("Create New Account", JLabel.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 30, 0));

        JPanel formPanel = new JPanel(new GridLayout(5, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 150, 20, 150));

        registerNameField = new JTextField();
        registerUsernameField = new JTextField();
        registerPasswordField = new JPasswordField();
        roleComboBox = new JComboBox<>(new String[]{"Student", "Librarian"});

        formPanel.add(new JLabel("Full Name:"));
        formPanel.add(registerNameField);
        formPanel.add(new JLabel("Username:"));
        formPanel.add(registerUsernameField);
        formPanel.add(new JLabel("Password:"));
        formPanel.add(registerPasswordField);
        formPanel.add(new JLabel("Role:"));
        formPanel.add(roleComboBox);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton registerButton = new JButton("Register");
        JButton backButton = new JButton("Back to Login");
        registerButton.addActionListener(e -> register());
        backButton.addActionListener(e -> {
            clearRegisterFields();
            cardLayout.show(mainPanel, "Login");
        });

        buttonPanel.add(registerButton);
        buttonPanel.add(backButton);

        registerPanel.add(titleLabel, BorderLayout.NORTH);
        registerPanel.add(formPanel, BorderLayout.CENTER);
        registerPanel.add(buttonPanel, BorderLayout.SOUTH);

        mainPanel.add(registerPanel, "Register");
    }

    private void createLibrarianPanel() {
        JPanel librarianPanel = new JPanel(new BorderLayout());
        librarianPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel headerPanel = new JPanel(new BorderLayout());
        librarianWelcomeLabel = new JLabel("Welcome, Librarian!", JLabel.CENTER);
        librarianWelcomeLabel.setFont(new Font("Arial", Font.BOLD, 18));

        historyButton = new JButton("History");
        historyButton.addActionListener(e -> openHistoryDialog());

        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> logout());

        JPanel rightHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        rightHeader.add(historyButton);
        rightHeader.add(logoutButton);
        rightHeader.setOpaque(false);

        headerPanel.add(librarianWelcomeLabel, BorderLayout.CENTER);
        headerPanel.add(rightHeader, BorderLayout.EAST);

        String[] columns = {"ID", "Title", "Author", "Department", "Available Copies"};
        booksTableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        booksTable = new JTable(booksTableModel);
        JScrollPane tableScroll = new JScrollPane(booksTable);

        JPanel addBookPanel = new JPanel(new GridLayout(2, 8, 5, 5));
        addBookPanel.setBorder(BorderFactory.createTitledBorder("Add New Book (Librarian)"));
        bookIdField = new JTextField();
        bookTitleField = new JTextField();
        bookAuthorField = new JTextField();
        bookDepartmentField = new JComboBox<>(DEPARTMENTS);
        bookCopiesField = new JTextField();

        addBookPanel.add(new JLabel("Book ID (manual):"));
        addBookPanel.add(bookIdField);
        addBookPanel.add(new JLabel("Title:"));
        addBookPanel.add(bookTitleField);
        addBookPanel.add(new JLabel("Author:"));
        addBookPanel.add(bookAuthorField);
        addBookPanel.add(new JLabel("Department:"));
        addBookPanel.add(bookDepartmentField);
        addBookPanel.add(new JLabel("Copies:"));
        addBookPanel.add(bookCopiesField);

        JButton addBookBtn = new JButton("Add Book");
        JButton removeBookBtn = new JButton("Remove Selected");
        JButton refreshBtn = new JButton("Refresh");

        addBookBtn.addActionListener(e -> addBook());
        removeBookBtn.addActionListener(e -> removeBook());
        refreshBtn.addActionListener(e -> refreshBooksTable(null));

        JPanel btnPanel = new JPanel(new FlowLayout());
        btnPanel.add(addBookBtn);
        btnPanel.add(removeBookBtn);
        btnPanel.add(refreshBtn);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        librarianSearchField = new JTextField(20);
        librarianSearchType = new JComboBox<>(new String[]{"ID", "Title", "Department"});
        JButton searchBtn = new JButton("Search");
        JButton clearSearchBtn = new JButton("Clear");

        searchBtn.addActionListener(e -> {
            String term = librarianSearchField.getText().trim();
            String type = (String) librarianSearchType.getSelectedItem();
            if ("ID".equals(type) && !term.isEmpty()) refreshBooksTable("ID:" + term);
            else refreshBooksTable(type + ":" + term);
        });

        clearSearchBtn.addActionListener(e -> {
            librarianSearchField.setText("");
            refreshBooksTable(null);
        });

        searchPanel.add(new JLabel("Search by:"));
        searchPanel.add(librarianSearchType);
        searchPanel.add(librarianSearchField);
        searchPanel.add(searchBtn);
        searchPanel.add(clearSearchBtn);

        JPanel controlPanel = new JPanel(new BorderLayout());
        controlPanel.add(addBookPanel, BorderLayout.NORTH);
        controlPanel.add(btnPanel, BorderLayout.CENTER);
        controlPanel.add(searchPanel, BorderLayout.SOUTH);

        librarianPanel.add(headerPanel, BorderLayout.NORTH);
        librarianPanel.add(tableScroll, BorderLayout.CENTER);
        librarianPanel.add(controlPanel, BorderLayout.SOUTH);

        mainPanel.add(librarianPanel, "Librarian");
    }

    private void createStudentPanel() {
        JPanel studentPanel = new JPanel(new BorderLayout());
        studentPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel headerPanel = new JPanel(new BorderLayout());
        studentWelcomeLabel = new JLabel("Welcome, Student!", JLabel.CENTER);
        studentWelcomeLabel.setFont(new Font("Arial", Font.BOLD, 18));

        JButton historyBtn = new JButton("History");
        historyBtn.addActionListener(e -> openHistoryDialog());

        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> logout());

        JPanel rightHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        rightHeader.add(historyBtn);
        rightHeader.add(logoutButton);
        rightHeader.setOpaque(false);

        headerPanel.add(studentWelcomeLabel, BorderLayout.CENTER);
        headerPanel.add(rightHeader, BorderLayout.EAST);

        String[] columns = {"ID", "Title", "Author", "Department", "Available Copies", "Status"};
        studentBooksTableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        studentBooksTable = new JTable(studentBooksTableModel);
        JScrollPane tableScroll = new JScrollPane(studentBooksTable);

        JPanel actionPanel = new JPanel(new FlowLayout());
        JButton borrowBtn = new JButton("Borrow Selected Book");
        JButton returnBtn = new JButton("Return Selected Book");
        JButton refreshBtn = new JButton("Refresh");

        actionPanel.add(borrowBtn);
        actionPanel.add(returnBtn);
        actionPanel.add(refreshBtn);

        borrowBtn.addActionListener(e -> borrowBook());
        returnBtn.addActionListener(e -> returnBook());
        refreshBtn.addActionListener(e -> refreshStudentBooksTable(null));

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        studentSearchField = new JTextField(20);
        studentSearchType = new JComboBox<>(new String[]{"ID", "Title", "Department"});
        JButton searchBtn = new JButton("Search");
        JButton clearSearchBtn = new JButton("Clear");

        searchBtn.addActionListener(e -> {
            String term = studentSearchField.getText().trim();
            String type = (String) studentSearchType.getSelectedItem();
            if ("ID".equals(type) && !term.isEmpty()) refreshStudentBooksTable("ID:" + term);
            else refreshStudentBooksTable(type + ":" + term);
        });

        clearSearchBtn.addActionListener(e -> {
            studentSearchField.setText("");
            refreshStudentBooksTable(null);
        });

        searchPanel.add(new JLabel("Search by:"));
        searchPanel.add(studentSearchType);
        searchPanel.add(studentSearchField);
        searchPanel.add(searchBtn);
        searchPanel.add(clearSearchBtn);

        studentPanel.add(headerPanel, BorderLayout.NORTH);
        studentPanel.add(tableScroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(searchPanel, BorderLayout.NORTH);
        bottom.add(actionPanel, BorderLayout.SOUTH);

        studentPanel.add(bottom, BorderLayout.SOUTH);

        mainPanel.add(studentPanel, "Student");
    }

    private void login() {
        String username = loginUsernameField.getText().trim();
        String password = new String(loginPasswordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(mainFrame, "Please enter both username and password.");
            return;
        }

        currentUser = library.authenticate(username, password);
        if (currentUser != null) {
            clearLoginFields();
            if ("Librarian".equals(currentUser.getRole())) {
                librarianWelcomeLabel.setText("Welcome, " + currentUser.getName() + " (" + currentUser.getRole() + ")");
                // Ensure history button enabled for librarians
                if (historyButton != null) historyButton.setVisible(true);
                refreshBooksTable(null);
                cardLayout.show(mainPanel, "Librarian");
            } else {
                studentWelcomeLabel.setText("Welcome, " + currentUser.getName() + " (" + currentUser.getRole() + ")");
                refreshStudentBooksTable(null);
                cardLayout.show(mainPanel, "Student");
            }
        } else {
            JOptionPane.showMessageDialog(mainFrame, "Invalid username or password.");
        }
    }

    private void register() {
        String name = registerNameField.getText().trim();
        String username = registerUsernameField.getText().trim();
        String password = new String(registerPasswordField.getPassword());
        String role = (String) roleComboBox.getSelectedItem();

        if (name.isEmpty() || username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(mainFrame, "Please fill in all fields.");
            return;
        }
        if (library.usernameExists(username)) {
            JOptionPane.showMessageDialog(mainFrame, "Username already exists. Please choose another.");
            return;
        }

        library.registerUser(name, username, password, role);
        JOptionPane.showMessageDialog(mainFrame, "Registration successful! Please login.");
        clearRegisterFields();
        cardLayout.show(mainPanel, "Login");
    }

    private void addBook() {
        String idText = bookIdField.getText().trim();
        String title = bookTitleField.getText().trim();
        String author = bookAuthorField.getText().trim();
        String department = (String) bookDepartmentField.getSelectedItem();
        String copiesText = bookCopiesField.getText().trim();

        if (idText.isEmpty() || title.isEmpty() || author.isEmpty() || copiesText.isEmpty()) {
            JOptionPane.showMessageDialog(mainFrame, "Please fill in all fields (including Book ID)." );
            return;
        }

        int id;
        int copies;
        try {
            id = Integer.parseInt(idText);
            copies = Integer.parseInt(copiesText);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(mainFrame, "Please enter valid numeric values for Book ID and Copies.");
            return;
        }
        if (id <= 0) {
            JOptionPane.showMessageDialog(mainFrame, "Book ID must be positive.");
            return;
        }
        if (copies <= 0) {
            JOptionPane.showMessageDialog(mainFrame, "Copies must be positive.");
            return;
        }

        boolean added = library.addBookWithId(id, title, author, department, copies);
        if (!added) {
            JOptionPane.showMessageDialog(mainFrame, "A book with this ID already exists. Choose a different ID.");
            return;
        }
        
        if (currentUser != null) historyManager.addEntry("Librarian", currentUser.getName(), "added", library.findBook(id));
        JOptionPane.showMessageDialog(mainFrame, "Book added successfully!");
        clearBookFields();
        refreshBooksTable(null);
    }

    private void removeBook() {
        int sel = booksTable.getSelectedRow();
        if (sel == -1) {
            JOptionPane.showMessageDialog(mainFrame, "Please select a book to remove.");
            return;
        }
        int bookId = (int) booksTableModel.getValueAt(sel, 0);
        Book b = library.findBook(bookId);
        int confirm = JOptionPane.showConfirmDialog(mainFrame, "Are you sure you want to remove this book?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            library.removeBook(bookId);
            historyManager.addCustomEntry(String.format("Librarian %s removed \"%s\" (ID: %d)", currentUser != null ? currentUser.getName() : "N/A", b != null ? b.getTitle() : "N/A", bookId));
            JOptionPane.showMessageDialog(mainFrame, "Book removed.");
            refreshBooksTable(null);
        }
    }

    private void borrowBook() {
        int sel = studentBooksTable.getSelectedRow();
        if (sel == -1) {
            JOptionPane.showMessageDialog(mainFrame, "Please select a book to borrow.");
            return;
        }
        int bookId = (int) studentBooksTableModel.getValueAt(sel, 0);
        Student student = library.getStudentByUsername(currentUser.getUsername());
        if (student == null) {
            JOptionPane.showMessageDialog(mainFrame, "Student record not found.");
            return;
        }
        if (student.getBorrowedBooks().size() >= 3) {
            JOptionPane.showMessageDialog(mainFrame, "Borrow limit reached (3 books).");
            return;
        }
        
        if (student.hasBorrowedBook(bookId)) {
            JOptionPane.showMessageDialog(mainFrame, "You have already borrowed this book. Please return it first.");
            return;
        }

        if (library.borrowBook(bookId, student)) {
            Book b = library.findBook(bookId);
            historyManager.addEntry("Student", student.getName(), "borrowed", b);
            JOptionPane.showMessageDialog(mainFrame, "Book borrowed successfully!");
            refreshStudentBooksTable(null);
        } else {
            JOptionPane.showMessageDialog(mainFrame, "Cannot borrow book. No copies or not found.");
        }
    }

    private void returnBook() {
        int sel = studentBooksTable.getSelectedRow();
        if (sel == -1) {
            JOptionPane.showMessageDialog(mainFrame, "Please select a book to return.");
            return;
        }
        int bookId = (int) studentBooksTableModel.getValueAt(sel, 0);
        Student student = library.getStudentByUsername(currentUser.getUsername());
        if (student == null) {
            JOptionPane.showMessageDialog(mainFrame, "Student record not found.");
            return;
        }

        if (library.returnBook(bookId, student)) {
            Book b = library.findBook(bookId);
            historyManager.addEntry("Student", student.getName(), "returned", b);
            JOptionPane.showMessageDialog(mainFrame, "Book returned successfully!");
            refreshStudentBooksTable(null);
        } else {
            JOptionPane.showMessageDialog(mainFrame, "Cannot return book. You haven't borrowed it or it's not found.");
        }
    }

    private void refreshBooksTable(String filterStr) {
        booksTableModel.setRowCount(0);
        String filterType = null;
        String filterTerm = null;
        if (filterStr != null && !filterStr.isEmpty()) {
            int colon = filterStr.indexOf(':');
            if (colon > 0) {
                filterType = filterStr.substring(0, colon);
                filterTerm = filterStr.substring(colon + 1).trim().toLowerCase();
            }
        }
        for (Book b : library.getBooks()) {
            boolean show = true;
            if (filterType != null && filterTerm != null && !filterTerm.isEmpty()) {
                if ("ID".equalsIgnoreCase(filterType)) {
                    try {
                        int id = Integer.parseInt(filterTerm);
                        show = (b.getId() == id);
                    } catch (NumberFormatException e) { show = false; }
                } else if ("Title".equalsIgnoreCase(filterType)) {
                    show = b.getTitle().toLowerCase().contains(filterTerm);
                } else if ("Department".equalsIgnoreCase(filterType)) {
                    show = b.getDepartment().toLowerCase().contains(filterTerm);
                }
            }
            if (show) {
                booksTableModel.addRow(new Object[]{b.getId(), b.getTitle(), b.getAuthor(), b.getDepartment(), b.getCount()});
            }
        }
    }

    private void refreshStudentBooksTable(String filterStr) {
        studentBooksTableModel.setRowCount(0);
        Student student = library.getStudentByUsername(currentUser.getUsername());
        String filterType = null;
        String filterTerm = null;
        if (filterStr != null && !filterStr.isEmpty()) {
            int colon = filterStr.indexOf(':');
            if (colon > 0) {
                filterType = filterStr.substring(0, colon);
                filterTerm = filterStr.substring(colon + 1).trim().toLowerCase();
            }
        }
        for (Book b : library.getBooks()) {
            boolean show = true;
            if (filterType != null && filterTerm != null && !filterTerm.isEmpty()) {
                if ("ID".equalsIgnoreCase(filterType)) {
                    try {
                        int id = Integer.parseInt(filterTerm);
                        show = (b.getId() == id);
                    } catch (NumberFormatException e) { show = false; }
                } else if ("Title".equalsIgnoreCase(filterType)) {
                    show = b.getTitle().toLowerCase().contains(filterTerm);
                } else if ("Department".equalsIgnoreCase(filterType)) {
                    show = b.getDepartment().toLowerCase().contains(filterTerm);
                }
            }
            if (show) {
                String status = (student != null && student.hasBorrowedBook(b.getId())) ? "Borrowed" : "Available";
                studentBooksTableModel.addRow(new Object[]{b.getId(), b.getTitle(), b.getAuthor(), b.getDepartment(), b.getCount(), status});
            }
        }
    }

    private void openHistoryDialog() {
        JDialog dialog = new JDialog(mainFrame, "Activity History", true);
        dialog.setSize(700, 500);
        dialog.setLocationRelativeTo(mainFrame);

        JPanel p = new JPanel(new BorderLayout());
        JTextArea area = new JTextArea();
        area.setEditable(false);

        ArrayList<String> entries = historyManager.getEntriesNewestFirst();
        StringBuilder sb = new StringBuilder();
        for (String e : entries) sb.append(e).append("\n");
        area.setText(sb.toString());

        JScrollPane scroll = new JScrollPane(area);
        p.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        
        JButton clearBtn = new JButton("Clear History");
        clearBtn.addActionListener(e -> {
            int c = JOptionPane.showConfirmDialog(dialog, "Clear all history? This cannot be undone.", "Confirm", JOptionPane.YES_NO_OPTION);
            if (c == JOptionPane.YES_OPTION) {
                historyManager.clear();
                area.setText("");
            }
        });
        
        if (currentUser != null && "Librarian".equals(currentUser.getRole())) {
            bottom.add(clearBtn);
        }

        JButton closeBtn = new JButton("Close");
        closeBtn.addActionListener(e -> dialog.dispose());
        bottom.add(closeBtn);

        p.add(bottom, BorderLayout.SOUTH);
        dialog.add(p);
        dialog.setVisible(true);
    }

    private void logout() {
        currentUser = null;
        clearLoginFields();
        clearRegisterFields();
        clearBookFields();
        cardLayout.show(mainPanel, "Login");
    }

    private void clearLoginFields() {
        loginUsernameField.setText("");
        loginPasswordField.setText("");
    }

    private void clearRegisterFields() {
        registerNameField.setText("");
        registerUsernameField.setText("");
        registerPasswordField.setText("");
        roleComboBox.setSelectedIndex(0);
    }

    private void clearBookFields() {
        bookIdField.setText("");
        bookTitleField.setText("");
        bookAuthorField.setText("");
        bookDepartmentField.setSelectedIndex(0);
        bookCopiesField.setText("");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new LibrarySystemGUI3();
        });
    }
}
