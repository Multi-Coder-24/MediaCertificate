package org.multicoder.media_certificate.ui;

import javafx.collections.ObservableList;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;
import org.bson.BsonDocument;
import org.multicoder.media_certificate.Launcher;
import org.multicoder.media_certificate.format.SingleMediaCertificate;

import javax.swing.*;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.chrono.Chronology;
import java.util.Locale;
import java.util.Objects;

@SuppressWarnings("all")
public class Screen extends Pane {
    SingleMediaCertificate certificate;
    final Font primary = new Font("Arial",20);
    //  Buttons
    public Button create_cert = new Button("Create MCF");
    public Button open_cert = new Button("Open MCF");
    public Button encrypt_file = new Button("Encrypt File");
    public Button decrypt_file = new Button("Decrypt File");

    //  Fields
    public PasswordField password_field = new PasswordField();
    public DatePicker expiry_field = new DatePicker();
    public TextField name_field = new TextField();
    public Label serial_id_field = new Label("00000000-0000-0000-0000-000000000000");
    //  Labels
    public Label password_field_label = new Label("Password");
    public Label expiry_field_label = new Label("Expiry");
    public Label name_field_label = new Label("Name");
    public Label serial_id_field_label = new Label("Serial ID");
    //  Extra

    public FileChooser fileChooser = new FileChooser();

    public Screen(){
        setMinWidth(600);
        setMinHeight(400);
        setNeedsLayout(false);

        setupNodes();
        setupEvents();
        addNodes();
    }

    private void addNodes() {
        ObservableList<Node> nodes = getChildren();
        nodes.add(create_cert);
        nodes.add(open_cert);
        nodes.add(encrypt_file);
        nodes.add(decrypt_file);
        nodes.add(password_field);
        nodes.add(password_field_label);
        nodes.add(name_field);
        nodes.add(name_field_label);
        nodes.add(expiry_field);
        nodes.add(expiry_field_label);
        nodes.add(serial_id_field);
        nodes.add(serial_id_field_label);
    }

    private void setupEvents() {
        create_cert.setOnMouseClicked(this::OnEvent);
        open_cert.setOnMouseClicked(this::OnEvent);
        encrypt_file.setOnMouseClicked(this::OnEvent);
        decrypt_file.setOnMouseClicked(this::OnEvent);
    }

    private void OnEvent(Event event) {
        try{
            if(event.getTarget() == create_cert){
                if(!Objects.isNull(password_field.getText()) && !Objects.equals(password_field.getText(), "")){
                    if(Objects.isNull(expiry_field.getValue()) || expiry_field.getValue().isBefore(LocalDate.now())){
                        JOptionPane.showMessageDialog(null,"Cannot Set Expiry Date To Before Now","Error Creating MCF",JOptionPane.ERROR_MESSAGE);
                        event.consume();
                    }
                    else{
                        if(Objects.equals(name_field.getText(),"")){
                            JOptionPane.showMessageDialog(null,"Name Cannot Be Empty","Error Creating MCF",JOptionPane.ERROR_MESSAGE);
                            event.consume();
                        }else {
                            String name = name_field.getText();
                            LocalDate date = expiry_field.getValue();
                            char[] Password = password_field.getText().toCharArray();
                            Launcher.LOG.info("Generating Certificate");
                            certificate = new SingleMediaCertificate(name,date.atStartOfDay(),Password,AppSecret.Secret.toCharArray());
                            Launcher.LOG.info("Generated Certificate With ID: " + certificate.SerialID);
                            JOptionPane.showMessageDialog(null,"Successfully Created MCF","MCF Created",JOptionPane.INFORMATION_MESSAGE);
                            serial_id_field.setText(certificate.SerialID.toString());
                            fileChooser.setTitle("Choose Where To Save MCF");
                            File selected = fileChooser.showSaveDialog(this.getScene().getWindow());
                            String file = selected.getAbsolutePath();
                            if(!file.endsWith(".MCF")) file += ".MCF";
                            BsonDocument doc = SingleMediaCertificate.Serialization.Serialize(certificate);
                            FileOutputStream fos = new FileOutputStream(file);
                            fos.write(doc.toJson().getBytes(StandardCharsets.UTF_8));
                            fos.flush();
                            fos.close();
                            doc.clear();
                            JOptionPane.showMessageDialog(null,"Successfully Saved MCF to\n" + file,"MCF Created",JOptionPane.INFORMATION_MESSAGE);
                            event.consume();
                        }
                    }
                    event.consume();
                }
                else{
                    JOptionPane.showMessageDialog(null,"Password is empty","Error Creating MCF",JOptionPane.ERROR_MESSAGE);
                    event.consume();
                }
                event.consume();
            }else if(event.getTarget() == open_cert){
                if(Objects.isNull(password_field.getText()) || Objects.equals(password_field.getText(), ""))JOptionPane.showMessageDialog(null,"Password is empty","Error Opening MCF",JOptionPane.ERROR_MESSAGE);
                else{
                    fileChooser.setTitle("Choose Your MCF File");
                    String file = fileChooser.showOpenDialog(this.getScene().getWindow()).getAbsolutePath();
                    certificate = SingleMediaCertificate.Serialization.Deserialize(BsonDocument.parse(new String(new FileInputStream(file).readAllBytes())),password_field.getText().toCharArray(),AppSecret.Secret.toCharArray());
                    name_field.setText(certificate.Name);
                    expiry_field.setValue(certificate.Expiry.toLocalDate());
                    serial_id_field.setText(certificate.SerialID.toString());
                    if(certificate.Expiry.isBefore(LocalDateTime.now())){
                        JOptionPane.showMessageDialog(null,"Certificate Expired, Encryption Option Disabled","Certificate Reader",JOptionPane.WARNING_MESSAGE);
                        encrypt_file.setDisable(true);
                    }
                    else {
                        encrypt_file.setDisable(false);
                        JOptionPane.showMessageDialog(null,"Successfully Read MCF File","Certificate Reader",JOptionPane.INFORMATION_MESSAGE);
                    }
                }
                event.consume();
            }else if(event.getTarget() == encrypt_file){
                fileChooser.setTitle("Choose The File To Encrypt");
                String file = fileChooser.showOpenDialog(this.getScene().getWindow()).getAbsolutePath();
                fileChooser.setTitle("Choose Where To Save The Encrypted File");
                String file2 = fileChooser.showSaveDialog(this.getScene().getWindow()).getAbsolutePath();
                if(!file2.endsWith(".EDF"))file2 += ".EDF";
                certificate.LockFile(file,file2);
                event.consume();
            }else if(event.getTarget() == decrypt_file) {
                fileChooser.setTitle("Choose The File To Decrypt");
                String file = fileChooser.showOpenDialog(this.getScene().getWindow()).getAbsolutePath();
                certificate.UnlockFile(file);
            }
            event.consume();
        } catch (Exception e) {
            Launcher.LOG.error("Exception Handling Event, ",e);
            throw new RuntimeException(e);
        }
    }

    private void setupNodes() {
        create_cert.setLayoutX(10);
        create_cert.setLayoutY(240);
        create_cert.setMinSize(150,30);
        create_cert.setFont(primary);
        open_cert.setLayoutX(10);
        open_cert.setLayoutY(280);
        open_cert.setMinSize(150,30);
        open_cert.setFont(primary);
        encrypt_file.setLayoutX(250);
        encrypt_file.setLayoutY(240);
        encrypt_file.setMinSize(150,30);
        encrypt_file.setFont(primary);
        decrypt_file.setLayoutX(250);
        decrypt_file.setLayoutY(280);
        decrypt_file.setMinSize(150,30);
        decrypt_file.setFont(primary);
        password_field_label.setLayoutX(10);
        password_field_label.setLayoutY(90);
        password_field_label.setMinSize(100,30);
        password_field_label.setFont(primary);
        name_field_label.setLayoutX(10);
        name_field_label.setLayoutY(10);
        name_field_label.setMinSize(100,30);
        name_field_label.setFont(primary);
        expiry_field_label.setLayoutX(10);
        expiry_field_label.setLayoutY(50);
        expiry_field_label.setMinSize(100,30);
        expiry_field_label.setFont(primary);
        serial_id_field_label.setLayoutX(10);
        serial_id_field_label.setLayoutY(130);
        serial_id_field_label.setMinSize(100,30);
        serial_id_field_label.setFont(primary);
        password_field.setLayoutX(120);
        password_field.setLayoutY(90);
        password_field.setMinSize(150,30);
        password_field.setFont(primary);
        name_field.setLayoutX(120);
        name_field.setLayoutY(10);
        name_field.setMinSize(150,30);
        name_field.setFont(primary);
        expiry_field.setLayoutX(120);
        expiry_field.setLayoutY(50);
        expiry_field.setMinSize(150,30);
        expiry_field.setChronology(Chronology.ofLocale(Locale.getDefault()));
        expiry_field.setValue(LocalDate.now());
        serial_id_field.setLayoutX(120);
        serial_id_field.setLayoutY(130);
        serial_id_field.setMinSize(400,30);
        serial_id_field.setFont(primary);

    }
}
