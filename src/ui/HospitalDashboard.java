/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package ui;

/**
 *
 * @author huzai
 */
import dsa.CircularQueue;
import model.patient;
import ai.SymptomAnalyzer;
import dsa.ClinicManager;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

public class HospitalDashboard extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(HospitalDashboard.class.getName());
private final ClinicManager clinicManager = new ClinicManager();
private DefaultTableModel tableModel;
 
public HospitalDashboard() {
    initComponents();

    // Top 4 Stat Badges
    makeRoundedLabel(lblTotalWaiting, new java.awt.Color(2, 132, 199), java.awt.Color.WHITE);
    makeRoundedLabel(lblCardioCount, new java.awt.Color(30, 41, 59), java.awt.Color.WHITE);
    makeRoundedLabel(lblEmergencyCount, new java.awt.Color(220, 38, 38), java.awt.Color.WHITE);
    makeRoundedLabel(lblServedCount, new java.awt.Color(5, 150, 105), java.awt.Color.WHITE);

    // AI Preview Badge & Now Serving Banner
    makeRoundedLabel(lblAiPreview, new java.awt.Color(224, 242, 254), new java.awt.Color(3, 105, 161));
    makeRoundedLabel(lblNowServing, new java.awt.Color(6, 78, 59), java.awt.Color.WHITE);

    // Rounded Text Fields
makeRoundedTextField(txtName);
makeRoundedTextField(txtAge);
makeRoundedTextField(txtSearchToken);
//rounded panels
makeRoundedPanel(pnlDoctorConsole);
    makeRoundedPanel(pnlPatient);
    makeRoundedPanel(pnlActiveQueue);
    setupTable();
    loadSampleData();
    updateLiveAiPreview();
    refreshDashboard();

    // Medium fixed size aur center alignment (aakhir mein rakhein)
    setSize(1080, 680);
    setResizable(false);
    setLocationRelativeTo(null);
}
    private void setupTable() {
    String[] columns = {"Token", "Patient Name", "Age", "Department", "Est. Wait", "Priority"};
    tableModel = new DefaultTableModel(columns, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    queueTable.setModel(tableModel);
    queueTable.setRowHeight(30);

    // Emergency rows ko red highlight karne ke liye
    queueTable.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            java.awt.Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String priority = table.getValueAt(row, 5).toString();
            if ("EMERGENCY".equals(priority)) {
                c.setBackground(new java.awt.Color(254, 226, 226));
                c.setForeground(new java.awt.Color(153, 27, 27));
            } else {
                c.setBackground(java.awt.Color.WHITE);
                c.setForeground(java.awt.Color.BLACK);
            }
            return c;
        }
    });
}

private void updateLiveAiPreview() {
    ai.SymptomAnalyzer.TriageResult res = clinicManager.previewTriage(txtSymptoms.getText());
    if (res.isEmergency) {
        lblAiPreview.setText(res.department + " (EMERGENCY)");
        makeRoundedLabel(lblAiPreview, new java.awt.Color(254, 226, 226), new java.awt.Color(220, 38, 38));
    } else {
        lblAiPreview.setText(res.department + " (Normal)");
        makeRoundedLabel(lblAiPreview, new java.awt.Color(224, 242, 254), new java.awt.Color(3, 105, 161));
    }
}
private void handleRegisterPatient() {
    String name = txtName.getText().trim();
    String ageText = txtAge.getText().trim();
    String symptoms = txtSymptoms.getText().trim();

    if (name.isEmpty() || ageText.isEmpty() || symptoms.isEmpty()) {
        JOptionPane.showMessageDialog(this, "Please fill all fields!");
        return;
    }

    int age = 0;
try {
    age = Integer.parseInt(ageText);
    if (age <= 0 || age > 120) {
        throw new NumberFormatException();
    }
} catch (NumberFormatException ex) {
    JOptionPane.showMessageDialog(
        this,
        "Please enter a valid numeric age (1 - 120).",
        "Invalid Age",
        JOptionPane.ERROR_MESSAGE
    );
    return;
}

    model.patient p = clinicManager.registerPatient(name, age, symptoms);
    if (p == null) {
        JOptionPane.showMessageDialog(this, "Queue is FULL!");
        return;
    }

    txtName.setText("");
    txtAge.setText("");
    txtSymptoms.setText("");
    refreshDashboard();

    JOptionPane.showMessageDialog(this,
            "Token: " + p.getToken() + "\nDepartment: " + p.getDepartment() +
            "\nPriority: " + (p.isEmergency() ? "EMERGENCY" : "NORMAL") +
            "\nEst. Wait: " + p.getEstWaitMinutes() + " mins");
}

private void handleCallNext() {
    String dept = cmbCallDept.getSelectedItem().toString().trim();
    
    // Ab space ho ya na ho, dono cases mein global priority chalegi
    model.patient next = dept.startsWith("All")
            ? clinicManager.callNextGlobal()
            : clinicManager.callNextPatient(dept);

    if (next == null) {
        JOptionPane.showMessageDialog(this, "No patients waiting in " + dept);
        return;
    }

    lblNowServing.setText("NOW SERVING: " + next.getToken() + " — " + next.getName() + " (" + next.getDepartment() + ")");
    refreshDashboard();
}

private void handleSearchToken() {
    String token = txtSearchToken.getText().trim();
    model.patient found = clinicManager.searchByToken(token);
    if (found == null) {
        JOptionPane.showMessageDialog(this, "Token not found in active queues.");
    } else {
        JOptionPane.showMessageDialog(this,
                "Token: " + found.getToken() + "\nName: " + found.getName() +
                "\nDept: " + found.getDepartment() + "\nEst. Wait: " + found.getEstWaitMinutes() + " mins");
    }
}

private void refreshDashboard() {
    tableModel.setRowCount(0);
    String filter = cmbFilterDept.getSelectedItem().toString();
    for (model.patient p : clinicManager.getQueueSnapshot(filter)) {
        tableModel.addRow(new Object[]{
            p.getToken(), p.getName(), p.getAge(), p.getDepartment(),
            p.isEmergency() ? "Immediate" : p.getEstWaitMinutes() + " mins",
            p.isEmergency() ? "EMERGENCY" : "NORMAL"
        });
    }
  lblTotalWaiting.setText("Total Waiting: " + clinicManager.getTotalWaitingCount());
lblCardioCount.setText("Cardiology: " + clinicManager.getDepartmentWaitingCount("Cardiology"));
lblEmergencyCount.setText("Emergency: " + clinicManager.getEmergencyWaitingCount());
lblServedCount.setText("Treated: " + clinicManager.getTotalServedCount());
}

private void loadSampleData() {
      clinicManager.registerPatient("Bilal Raza", 34, "fracture");
    clinicManager.registerPatient("Sarah Ahmed", 29, "mild fever and headache");
    clinicManager.registerPatient("Ali Khan", 45, "severe chest pain and bp");
  
}
private void makeRoundedLabel(javax.swing.JLabel label, java.awt.Color bgColor, java.awt.Color textColor) {
    label.setOpaque(false);
    label.setForeground(textColor);
    label.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
    label.setBorder(new javax.swing.border.EmptyBorder(5, 8, 5, 8)); // Padding thodi kam ki taake text na kate
    label.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 13));

    label.setUI(new javax.swing.plaf.basic.BasicLabelUI() {
        @Override
        public void paint(java.awt.Graphics g, javax.swing.JComponent c) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bgColor);
            g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 16, 16);
            g2.dispose();
            super.paint(g, c);
        }
    });
}
private void makeRoundedPanel(javax.swing.JPanel panel) {
    panel.setOpaque(false);
    panel.setUI(new javax.swing.plaf.basic.BasicPanelUI() {
        @Override
        public void paint(java.awt.Graphics g, javax.swing.JComponent c) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(java.awt.Color.WHITE);
            g2.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 22, 22);
            g2.setColor(new java.awt.Color(226, 232, 240));
            g2.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 22, 22);
            g2.dispose();
            super.paint(g, c);
        }
    });
}
private void makeRoundedTextField(javax.swing.JTextField field) {
    field.setOpaque(false); // Default square box background hatane ke liye
    field.setBorder(new javax.swing.border.EmptyBorder(6, 12, 6, 12)); // Andar text ki padding
    field.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 13));

    field.setUI(new javax.swing.plaf.basic.BasicTextFieldUI() {
        @Override
        protected void paintSafely(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);

            // White rounded background
            g2.setColor(java.awt.Color.WHITE);
            g2.fillRoundRect(0, 0, field.getWidth() - 1, field.getHeight() - 1, 14, 14);

            // Border color (focus hone par blue, normal par light gray)
            if (field.hasFocus()) {
                g2.setColor(new java.awt.Color(2, 132, 199)); // Teal-Blue focus border
                g2.setStroke(new java.awt.BasicStroke(1.5f));
            } else {
                g2.setColor(new java.awt.Color(203, 213, 225)); // Soft Gray border
            }
            g2.drawRoundRect(0, 0, field.getWidth() - 1, field.getHeight() - 1, 14, 14);
            g2.dispose();

            super.paintSafely(g);
        }
    });

    // Focus change par border color foran refresh karne ke liye
    field.addFocusListener(new java.awt.event.FocusAdapter() {
        @Override
        public void focusGained(java.awt.event.FocusEvent e) {
            field.repaint();
        }
        @Override
        public void focusLost(java.awt.event.FocusEvent e) {
            field.repaint();
        }
    });
}

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel2 = new javax.swing.JPanel();
        lblTotalWaiting = new javax.swing.JLabel();
        lblCardioCount = new javax.swing.JLabel();
        lblEmergencyCount = new javax.swing.JLabel();
        lblServedCount = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        jPanel1 = new javax.swing.JPanel();
        pnlPatient = new javax.swing.JPanel();
        txtName = new javax.swing.JTextField();
        txtAge = new javax.swing.JTextField();
        lblName = new javax.swing.JLabel();
        lblAge = new javax.swing.JLabel();
        lblSymptoms = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        txtSymptoms = new javax.swing.JTextArea();
        lblAiPreview = new javax.swing.JLabel();
        btnEnqueue = new javax.swing.JButton();
        jLabel4 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        pnlActiveQueue = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        cmbFilterDept = new javax.swing.JComboBox<>();
        jScrollPane2 = new javax.swing.JScrollPane();
        queueTable = new javax.swing.JTable();
        pnlDoctorConsole = new javax.swing.JPanel();
        lblNowServing = new javax.swing.JLabel();
        cmbCallDept = new javax.swing.JComboBox<>();
        btnCallNext = new javax.swing.JButton();
        txtSearchToken = new javax.swing.JTextField();
        btnSearch = new javax.swing.JButton();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setResizable(false);

        jPanel2.setBackground(new java.awt.Color(5, 93, 225));

        lblTotalWaiting.setBackground(new java.awt.Color(204, 204, 204));
        lblTotalWaiting.setFont(new java.awt.Font("Trebuchet MS", 1, 14)); // NOI18N
        lblTotalWaiting.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/hourglass.png"))); // NOI18N
        lblTotalWaiting.setText("Total Waiting :");
        lblTotalWaiting.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        lblTotalWaiting.setOpaque(true);

        lblCardioCount.setBackground(new java.awt.Color(204, 204, 204));
        lblCardioCount.setFont(new java.awt.Font("Trebuchet MS", 1, 14)); // NOI18N
        lblCardioCount.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/resized (1).png"))); // NOI18N
        lblCardioCount.setText("Cardiology :");
        lblCardioCount.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        lblCardioCount.setOpaque(true);

        lblEmergencyCount.setBackground(new java.awt.Color(204, 204, 204));
        lblEmergencyCount.setFont(new java.awt.Font("Trebuchet MS", 1, 14)); // NOI18N
        lblEmergencyCount.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/resized (2).png"))); // NOI18N
        lblEmergencyCount.setText("Emergency :");
        lblEmergencyCount.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        lblEmergencyCount.setOpaque(true);

        lblServedCount.setBackground(new java.awt.Color(204, 204, 204));
        lblServedCount.setFont(new java.awt.Font("Trebuchet MS", 1, 14)); // NOI18N
        lblServedCount.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/band-aid.png"))); // NOI18N
        lblServedCount.setText("Treated :");
        lblServedCount.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        lblServedCount.setOpaque(true);

        jLabel7.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/bria-rmbg3-cutout (3).png"))); // NOI18N

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(jLabel7, javax.swing.GroupLayout.PREFERRED_SIZE, 415, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblTotalWaiting)
                .addGap(40, 40, 40)
                .addComponent(lblCardioCount)
                .addGap(34, 34, 34)
                .addComponent(lblEmergencyCount)
                .addGap(40, 40, 40)
                .addComponent(lblServedCount)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap(19, Short.MAX_VALUE)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                        .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(lblTotalWaiting)
                            .addComponent(lblCardioCount)
                            .addComponent(lblEmergencyCount)
                            .addComponent(lblServedCount))
                        .addContainerGap())
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                        .addComponent(jLabel7)
                        .addGap(14, 14, 14))))
        );

        jPanel1.setBackground(new java.awt.Color(230, 236, 243));
        jPanel1.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        jPanel1.setPreferredSize(new java.awt.Dimension(1080, 680));

        pnlPatient.setBackground(new java.awt.Color(255, 255, 255));
        pnlPatient.setOpaque(false);

        txtName.addActionListener(this::txtNameActionPerformed);

        txtAge.addActionListener(this::txtAgeActionPerformed);

        lblName.setFont(new java.awt.Font("Yu Gothic", 1, 14)); // NOI18N
        lblName.setText("Full Name:");

        lblAge.setFont(new java.awt.Font("Yu Gothic", 1, 14)); // NOI18N
        lblAge.setText("Age:");

        lblSymptoms.setFont(new java.awt.Font("Yu Gothic", 1, 14)); // NOI18N
        lblSymptoms.setText("Symptoms Description:");

        txtSymptoms.setColumns(20);
        txtSymptoms.setRows(5);
        txtSymptoms.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                txtSymptomsKeyReleased(evt);
            }
        });
        jScrollPane1.setViewportView(txtSymptoms);

        lblAiPreview.setFont(new java.awt.Font("Adobe Gothic Std B", 1, 14)); // NOI18N
        lblAiPreview.setText("General (Normal Priority)");
        lblAiPreview.setVerticalAlignment(javax.swing.SwingConstants.BOTTOM);
        lblAiPreview.setOpaque(true);

        btnEnqueue.setBackground(new java.awt.Color(2, 132, 199));
        btnEnqueue.setFont(new java.awt.Font("sansserif", 1, 18)); // NOI18N
        btnEnqueue.setForeground(new java.awt.Color(255, 255, 255));
        btnEnqueue.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/paper.png"))); // NOI18N
        btnEnqueue.setText("Generate Token & Enqueue");
        btnEnqueue.addActionListener(this::btnEnqueueActionPerformed);

        jLabel4.setFont(new java.awt.Font("Arial", 1, 15)); // NOI18N
        jLabel4.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/ai-technology (1).png"))); // NOI18N
        jLabel4.setText("AI Suggested Department:");

        jLabel3.setFont(new java.awt.Font("Myriad Pro", 1, 24)); // NOI18N
        jLabel3.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/person.png"))); // NOI18N
        jLabel3.setText("New Patient & AI Triage");

        javax.swing.GroupLayout pnlPatientLayout = new javax.swing.GroupLayout(pnlPatient);
        pnlPatient.setLayout(pnlPatientLayout);
        pnlPatientLayout.setHorizontalGroup(
            pnlPatientLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPatientLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(btnEnqueue, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
            .addGroup(pnlPatientLayout.createSequentialGroup()
                .addGap(17, 17, 17)
                .addGroup(pnlPatientLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel3, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlPatientLayout.createSequentialGroup()
                        .addComponent(jScrollPane1)
                        .addGap(23, 23, 23))
                    .addGroup(pnlPatientLayout.createSequentialGroup()
                        .addGroup(pnlPatientLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(pnlPatientLayout.createSequentialGroup()
                                .addGroup(pnlPatientLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(txtName, javax.swing.GroupLayout.PREFERRED_SIZE, 175, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(lblName, javax.swing.GroupLayout.PREFERRED_SIZE, 77, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(pnlPatientLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(lblAge, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(txtAge, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addComponent(jLabel4))
                        .addContainerGap(36, Short.MAX_VALUE))
                    .addGroup(pnlPatientLayout.createSequentialGroup()
                        .addGroup(pnlPatientLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblSymptoms)
                            .addComponent(lblAiPreview, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(0, 121, Short.MAX_VALUE))))
        );
        pnlPatientLayout.setVerticalGroup(
            pnlPatientLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPatientLayout.createSequentialGroup()
                .addGap(21, 21, 21)
                .addComponent(jLabel3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlPatientLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblAge)
                    .addComponent(lblName, javax.swing.GroupLayout.PREFERRED_SIZE, 24, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlPatientLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtAge, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(33, 33, 33)
                .addComponent(lblSymptoms)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(16, 16, 16)
                .addComponent(lblAiPreview)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(btnEnqueue, javax.swing.GroupLayout.PREFERRED_SIZE, 41, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(52, 52, 52))
        );

        pnlActiveQueue.setBackground(new java.awt.Color(255, 255, 255));
        pnlActiveQueue.setOpaque(false);

        jLabel1.setFont(new java.awt.Font("Myriad Pro", 1, 18)); // NOI18N
        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/queue.png"))); // NOI18N
        jLabel1.setText("Active Queue Monitor:");

        cmbFilterDept.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        cmbFilterDept.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All", "Cardiology", "Orthopedics", "ENT", "General" }));
        cmbFilterDept.addActionListener(this::cmbFilterDeptActionPerformed);

        queueTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Token", "Patient", "Dept", "Est. Wait", "Status"
            }
        ));
        jScrollPane2.setViewportView(queueTable);

        javax.swing.GroupLayout pnlActiveQueueLayout = new javax.swing.GroupLayout(pnlActiveQueue);
        pnlActiveQueue.setLayout(pnlActiveQueueLayout);
        pnlActiveQueueLayout.setHorizontalGroup(
            pnlActiveQueueLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlActiveQueueLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(pnlActiveQueueLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlActiveQueueLayout.createSequentialGroup()
                        .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(15, Short.MAX_VALUE))
                    .addGroup(pnlActiveQueueLayout.createSequentialGroup()
                        .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 230, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(cmbFilterDept, javax.swing.GroupLayout.PREFERRED_SIZE, 164, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(42, 42, 42))))
        );
        pnlActiveQueueLayout.setVerticalGroup(
            pnlActiveQueueLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlActiveQueueLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(pnlActiveQueueLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(cmbFilterDept, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 212, Short.MAX_VALUE)
                .addContainerGap())
        );

        pnlDoctorConsole.setBackground(new java.awt.Color(255, 255, 255));

        lblNowServing.setBackground(new java.awt.Color(6, 78, 59));
        lblNowServing.setFont(new java.awt.Font("sansserif", 1, 15)); // NOI18N
        lblNowServing.setForeground(new java.awt.Color(255, 255, 255));
        lblNowServing.setText(" NOW SERVING: None");
        lblNowServing.setOpaque(true);

        cmbCallDept.setFont(new java.awt.Font("Myriad Hebrew", 1, 15)); // NOI18N
        cmbCallDept.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All(Priority)", "Cardiology", "Orthopedics", "ENT", "General" }));
        cmbCallDept.addActionListener(this::cmbCallDeptActionPerformed);

        btnCallNext.setBackground(new java.awt.Color(6, 78, 59));
        btnCallNext.setFont(new java.awt.Font("sansserif", 1, 15)); // NOI18N
        btnCallNext.setForeground(new java.awt.Color(255, 255, 255));
        btnCallNext.setText("Call Next Patient");
        btnCallNext.addActionListener(this::btnCallNextActionPerformed);

        txtSearchToken.addActionListener(this::txtSearchTokenActionPerformed);

        btnSearch.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        btnSearch.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/search (1).png"))); // NOI18N
        btnSearch.setText("Search");
        btnSearch.addActionListener(this::btnSearchActionPerformed);

        jLabel5.setFont(new java.awt.Font("Myriad Hebrew", 1, 14)); // NOI18N
        jLabel5.setText("Token Search:");

        jLabel6.setFont(new java.awt.Font("Myriad Pro", 1, 18)); // NOI18N
        jLabel6.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/doctor-consultation.png"))); // NOI18N
        jLabel6.setText("Doctor Serving Console:");
        jLabel6.setVerticalAlignment(javax.swing.SwingConstants.BOTTOM);

        javax.swing.GroupLayout pnlDoctorConsoleLayout = new javax.swing.GroupLayout(pnlDoctorConsole);
        pnlDoctorConsole.setLayout(pnlDoctorConsoleLayout);
        pnlDoctorConsoleLayout.setHorizontalGroup(
            pnlDoctorConsoleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlDoctorConsoleLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlDoctorConsoleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlDoctorConsoleLayout.createSequentialGroup()
                        .addGroup(pnlDoctorConsoleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(pnlDoctorConsoleLayout.createSequentialGroup()
                                .addGroup(pnlDoctorConsoleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(cmbCallDept, javax.swing.GroupLayout.PREFERRED_SIZE, 184, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(txtSearchToken, javax.swing.GroupLayout.PREFERRED_SIZE, 151, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 93, Short.MAX_VALUE)
                                .addGroup(pnlDoctorConsoleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(btnSearch, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(btnCallNext, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addComponent(lblNowServing, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGap(24, 24, 24))
                    .addGroup(pnlDoctorConsoleLayout.createSequentialGroup()
                        .addGroup(pnlDoctorConsoleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel5)
                            .addComponent(jLabel6, javax.swing.GroupLayout.PREFERRED_SIZE, 242, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))))
        );
        pnlDoctorConsoleLayout.setVerticalGroup(
            pnlDoctorConsoleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlDoctorConsoleLayout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(jLabel6)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblNowServing, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlDoctorConsoleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(cmbCallDept)
                    .addComponent(btnCallNext, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(18, 18, 18)
                .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 22, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlDoctorConsoleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtSearchToken, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSearch, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(63, 63, 63)
                .addComponent(pnlPatient, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(71, 71, 71)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(pnlDoctorConsole, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlActiveQueue, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(123, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(pnlPatient, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(pnlActiveQueue, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)
                        .addComponent(pnlDoctorConsole, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(160, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel2, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, 0)
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, 654, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void txtAgeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtAgeActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtAgeActionPerformed

    private void txtNameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtNameActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtNameActionPerformed

    private void btnEnqueueActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEnqueueActionPerformed
        // TODO add your handling code here:
        handleRegisterPatient();
    }//GEN-LAST:event_btnEnqueueActionPerformed

    private void btnCallNextActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCallNextActionPerformed
        // TODO add your handling code here:
        handleCallNext();
    }//GEN-LAST:event_btnCallNextActionPerformed

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        // TODO add your handling code here:
        handleSearchToken();
    }//GEN-LAST:event_btnSearchActionPerformed

    private void cmbFilterDeptActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbFilterDeptActionPerformed
        // TODO add your handling code here:
        refreshDashboard();
    }//GEN-LAST:event_cmbFilterDeptActionPerformed

    private void txtSymptomsKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtSymptomsKeyReleased
        // TODO add your handling code here:
        updateLiveAiPreview();
    }//GEN-LAST:event_txtSymptomsKeyReleased

    private void cmbCallDeptActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbCallDeptActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_cmbCallDeptActionPerformed

    private void txtSearchTokenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchTokenActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtSearchTokenActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
   try {
    for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
        if ("Nimbus".equals(info.getName())) {
            javax.swing.UIManager.setLookAndFeel(info.getClassName());
            break;
        }
    }
} catch (Exception ex) {
    ex.printStackTrace();
}

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new HospitalDashboard().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCallNext;
    private javax.swing.JButton btnEnqueue;
    private javax.swing.JButton btnSearch;
    private javax.swing.JComboBox<String> cmbCallDept;
    private javax.swing.JComboBox<String> cmbFilterDept;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JLabel lblAge;
    private javax.swing.JLabel lblAiPreview;
    private javax.swing.JLabel lblCardioCount;
    private javax.swing.JLabel lblEmergencyCount;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblNowServing;
    private javax.swing.JLabel lblServedCount;
    private javax.swing.JLabel lblSymptoms;
    private javax.swing.JLabel lblTotalWaiting;
    private javax.swing.JPanel pnlActiveQueue;
    private javax.swing.JPanel pnlDoctorConsole;
    private javax.swing.JPanel pnlPatient;
    private javax.swing.JTable queueTable;
    private javax.swing.JTextField txtAge;
    private javax.swing.JTextField txtName;
    private javax.swing.JTextField txtSearchToken;
    private javax.swing.JTextArea txtSymptoms;
    // End of variables declaration//GEN-END:variables
}
