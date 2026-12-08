package org.multicoder.media_certificate.ui;

import org.bson.BsonDocument;
import org.jdesktop.swingx.JXDatePicker;
import org.jdesktop.swingx.JXFrame;
import org.multicoder.media_certificate.Entrypoint;
import org.multicoder.media_certificate.format.SingleMediaCertificate;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.text.DateFormat;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public class MainScreen extends JXFrame implements ActionListener {
    SingleMediaCertificate certificate;
    final Font main = new Font("Arial",Font.PLAIN,20);
    // Menu
    JMenuBar bar = new JMenuBar();
    JMenu file = new JMenu("File");
    JMenuItem file_open = new JMenuItem("Open MCF");
    JMenuItem file_save = new JMenuItem("Save MCF");
    JMenuItem file_create = new JMenuItem("Create MCF");
    JMenuItem file_encrypt = new JMenuItem("Encrypt File");
    JMenuItem file_decrypt = new JMenuItem("Decrypt File");

    // Certificate Labels
    JLabel nameLabel = new JLabel("Name");
    JLabel passwordLabel = new JLabel("Password");
    JLabel expiryLabel = new JLabel("Expiry Date");
    JLabel serialIDLabel = new JLabel("Serial ID");
    // Certificate Input Fields
    JPasswordField password = new JPasswordField();
    JTextField name = new JTextField();
    JXDatePicker expiry = new JXDatePicker();
    JLabel serialID = new JLabel("00000000-0000-0000-0000-000000000000");
    // Extra fields
    JCheckBox showHidePassword = new JCheckBox("show password");
    JFileChooser saver = new JFileChooser("./");
    JFileChooser loader = new JFileChooser("./");
    JFileChooser opener = new JFileChooser("./");

    public MainScreen() {
        super("Media Certificate");
        Dimension dim = Toolkit.getDefaultToolkit().getScreenSize();
        int X = (dim.width / 3);
        int Y = (dim.height / 4);
        setLocation(X,Y);
        setSize(600,400);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(null);
        setResizable(false);
        setFont(main);
        // Menu Bar
        bar.setFont(main);
        file.setFont(main);
        file_open.setFont(main);
        file_save.setFont(main);
        file_create.setFont(main);
        file_encrypt.setFont(main);
        file_decrypt.setFont(main);
        setJMenuBar(bar);
        file.add(file_open);
        file.add(file_save);
        file.add(file_create);
        file.add(file_encrypt);
        file.add(file_decrypt);
        file_open.addActionListener(this);
        file_save.addActionListener(this);
        file_create.addActionListener(this);
        file_encrypt.addActionListener(this);
        file_decrypt.addActionListener(this);
        bar.add(file);

        //  Certificate labels
        passwordLabel.setBounds(10,90,100,30);
        passwordLabel.setFont(main);
        nameLabel.setBounds(10,10,150,30);
        nameLabel.setFont(main);
        expiryLabel.setBounds(10,50,150,30);
        expiryLabel.setFont(main);
        serialIDLabel.setBounds(10,130,100,30);
        serialIDLabel.setFont(main);
        // Certificate inputs
        password.setBounds(120,90,150,30);
        password.setFont(main);
        password.setEchoChar('*');
        name.setBounds(120,10,150,30);
        name.setFont(main);
        expiry.setBounds(120, 50,150,30);
        expiry.setFont(main);
        expiry.setFormats("dd/MM/yyyy");
        serialID.setBounds(120,130,400,30);
        serialID.setFont(main);
        // Extra fields
        showHidePassword.setBounds(270,90,200,30);
        showHidePassword.setFont(main);
        showHidePassword.addActionListener(this);
        saver.setFileFilter(new FileNameExtensionFilter("Media Certificate Files","MCF"));
        loader.setFileFilter(new FileNameExtensionFilter("Media Certificate Files","MCF"));

        // Add labels
        add(passwordLabel);
        add(nameLabel);
        add(expiryLabel);
        add(serialIDLabel);
        // Add inputs
        add(password);
        add(name);
        add(expiry);
        add(serialID);
        // Add Extra fields
        add(showHidePassword);
        setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if(e.getSource() == showHidePassword){
            if(showHidePassword.isSelected()){
                password.setEchoChar('\u0000');
            }else {
                password.setEchoChar('*');
            }
        }
        else if(e.getSource() == file_create){
            if(password.getPassword().length == 0){
                JOptionPane.showMessageDialog(this,"No Password Entered. Media Certificate Creation Unsuccessful.");
            }
            LocalDateTime expiryDate = LocalDateTime.parse(DateFormat.getInstance().format(expiry.getDate()), DateTimeFormatter.ofPattern("dd/MM/yyyy, HH:mm"));
            certificate = new SingleMediaCertificate(name.getText(), expiryDate,password.getPassword(),AppSecret.Secret.toCharArray());
            serialID.setText(certificate.SerialID.toString());
            JOptionPane.showMessageDialog(this,"Media Certificate Creation Successful.");
        }
        else if(e.getSource() == file_save){
            if(saver.showDialog(this,"Save") == JFileChooser.APPROVE_OPTION){
                try{
                    String filename = saver.getSelectedFile().getAbsolutePath();
                    BsonDocument doc = SingleMediaCertificate.Serialization.Serialize(certificate);
                    FileOutputStream fos = new FileOutputStream(filename);
                    fos.write(doc.toJson().getBytes(StandardCharsets.UTF_8));
                    fos.flush();
                    fos.close();
                    doc.clear();
                    JOptionPane.showMessageDialog(this,"Saved MCF to: " + filename);
                } catch (Exception ex) {
                    Entrypoint.LOG.error("Error Saving MCF, ",e);
                    throw new RuntimeException(ex);
                }

            }
        }else if(e.getSource() == file_open){
            if(password.getPassword().length == 0){
                JOptionPane.showMessageDialog(this,"No Password Entered, Failed to Read MCF File");
            }
            else {
                if(loader.showDialog(this,"Load") == JFileChooser.APPROVE_OPTION){
                    try{
                        String filename = loader.getSelectedFile().getAbsolutePath();
                        certificate = SingleMediaCertificate.Serialization.Deserialize(BsonDocument.parse(new String(new FileInputStream(filename).readAllBytes())),password.getPassword(),AppSecret.Secret.toCharArray());
                        name.setText(certificate.Name);
                        expiry.setDate(Timestamp.from(certificate.Expiry.toInstant(ZoneOffset.UTC)));
                        serialID.setText(certificate.SerialID.toString());
                        JOptionPane.showMessageDialog(this,"Successfully Read MCF File");
                    } catch (Exception ex) {
                        Entrypoint.LOG.error("Error Reading MCF, ",e);
                        throw new RuntimeException(ex);
                    }
                }
            }
        } else if (e.getSource() == file_encrypt) {
            if(certificate != null){
                opener.setFileFilter(null);
                if(opener.showDialog(this,"Open") == JFileChooser.APPROVE_OPTION){
                    String filename = opener.getSelectedFile().getAbsolutePath();
                    certificate.LockFile(filename);
                    JOptionPane.showMessageDialog(this,"Successfully Encrypted File\nUsing MCF: " + certificate.SerialID.toString());
                }
            }
        } else if (e.getSource() == file_decrypt) {
            if(certificate != null) {
                opener.setFileFilter(new FileNameExtensionFilter("Encrypted Data Files","EDF"));
                if (opener.showDialog(this, "Open") == JFileChooser.APPROVE_OPTION) {
                    String filename = opener.getSelectedFile().getAbsolutePath();
                    certificate.UnlockFile(filename);
                    JOptionPane.showMessageDialog(this,"Successfully Decrypted File\nUsing MCF: " + certificate.SerialID.toString());
                }
            }
        }
    }
}
