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
import java.util.Objects;

public class MainScreen extends JXFrame implements ActionListener {
    SingleMediaCertificate certificate;
    final Font main = new Font("Arial",Font.PLAIN,20);
    final ImageIcon logo = new ImageIcon(Objects.requireNonNull(this.getClass().getClassLoader().getResource("logo-small.png")));    // Menu
    JButton create_cert = new JButton("Create MCF");
    JButton open_cert = new JButton("Open MCF");
    JButton save_cert = new JButton("Save MCF");
    JButton encrypt_file = new JButton("Encrypt File");
    JButton decrypt_file = new JButton("Decrypt File");
    JLabel nameLabel = new JLabel("Name");
    JLabel passwordLabel = new JLabel("Password");
    JLabel expiryLabel = new JLabel("Expiry Date");
    JLabel serialIDLabel = new JLabel("Serial ID");
    JPasswordField password = new JPasswordField();
    JTextField name = new JTextField();
    JXDatePicker expiry = new JXDatePicker();
    JLabel serialID = new JLabel("00000000-0000-0000-0000-000000000000");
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
        setIconImage(logo.getImage());
        create_cert.setFont(main);
        open_cert.setFont(main);
        save_cert.setFont(main);
        encrypt_file.setFont(main);
        decrypt_file.setFont(main);
        create_cert.setBounds(10,240,150,30);
        save_cert.setBounds(10,280,150,30);
        open_cert.setBounds(10,320,150,30);
        encrypt_file.setBounds(250,240,150,30);
        decrypt_file.setBounds(250,280,150,30);
        create_cert.addActionListener(this);
        open_cert.addActionListener(this);
        save_cert.addActionListener(this);
        encrypt_file.addActionListener(this);
        decrypt_file.addActionListener(this);
        passwordLabel.setBounds(10,90,100,30);
        passwordLabel.setFont(main);
        nameLabel.setBounds(10,10,150,30);
        nameLabel.setFont(main);
        expiryLabel.setBounds(10,50,150,30);
        expiryLabel.setFont(main);
        serialIDLabel.setBounds(10,130,100,30);
        serialIDLabel.setFont(main);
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
        showHidePassword.setBounds(270,90,200,30);
        showHidePassword.setFont(main);
        showHidePassword.addActionListener(this);
        saver.setFileFilter(new FileNameExtensionFilter("Media Certificate Files","MCF"));
        loader.setFileFilter(new FileNameExtensionFilter("Media Certificate Files","MCF"));

        // Add Controls
        add(passwordLabel);
        add(nameLabel);
        add(expiryLabel);
        add(serialIDLabel);
        add(password);
        add(name);
        add(expiry);
        add(serialID);
        add(showHidePassword);
        add(create_cert);
        add(save_cert);
        add(open_cert);
        add(encrypt_file);
        add(decrypt_file);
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
        else if(e.getSource() == create_cert){
            if(password.getPassword().length == 0){
                JOptionPane.showMessageDialog(this,"No Password Entered. Media Certificate Creation Unsuccessful.");
            }
            LocalDateTime expiryDate = LocalDateTime.parse(DateFormat.getInstance().format(expiry.getDate()), DateTimeFormatter.ofPattern("dd/MM/yyyy, HH:mm"));
            if(expiryDate.isBefore(LocalDateTime.now())){
                JOptionPane.showMessageDialog(this,"Cannot set expiry to a date before now");
                return;
            }
            certificate = new SingleMediaCertificate(name.getText(), expiryDate,password.getPassword(),AppSecret.Secret.toCharArray());
            serialID.setText(certificate.SerialID.toString());
            JOptionPane.showMessageDialog(this,"Media Certificate Creation Successful.");
        }
        else if(e.getSource() == save_cert){
            if(saver.showDialog(this,"Save") == JFileChooser.APPROVE_OPTION){
                try{
                    String filename = saver.getSelectedFile().getAbsolutePath();
                    if(!filename.endsWith(".MCF")) filename += ".MCF";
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
        }else if(e.getSource() == open_cert){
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
                        if(certificate.Expiry.isBefore(LocalDateTime.now())){
                            JOptionPane.showMessageDialog(this,"Certificate Expired, Encryption Option Disabled");
                            encrypt_file.setEnabled(false);
                        }else{
                            encrypt_file.setEnabled(true);
                        }
                        JOptionPane.showMessageDialog(this,"Successfully Read MCF File");
                    } catch (Exception ex) {
                        Entrypoint.LOG.error("Error Reading MCF, ",e);
                        throw new RuntimeException(ex);
                    }
                }
            }
        } else if (e.getSource() == encrypt_file) {
            if(certificate != null){
                opener.setFileFilter(null);
                if(opener.showDialog(this,"Open") == JFileChooser.APPROVE_OPTION){
                    String filename = opener.getSelectedFile().getAbsolutePath();
                    opener.setFileFilter(new FileNameExtensionFilter("Encrypted Data Files","EDF"));
                    if(opener.showDialog(this,"Save") == JFileChooser.APPROVE_OPTION){
                        String result = opener.getSelectedFile().getAbsolutePath();
                        if(!result.endsWith(".EDF")) result += ".EDF";
                        certificate.LockFile(filename,result);
                        JOptionPane.showMessageDialog(this,"Successfully Encrypted File\nUsing MCF: " + certificate.SerialID.toString());
                    }
                }
            }
        } else if (e.getSource() == decrypt_file) {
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
