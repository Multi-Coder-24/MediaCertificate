package org.multicoder.media_certificate.ui;

import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;
import org.multicoder.media_certificate.format.SingleMediaCertificate;

import java.time.chrono.Chronology;
import java.util.Locale;

@SuppressWarnings("unused")
public class Screen extends Pane {
    SingleMediaCertificate certificate;
    final Font primary = new Font("Arial",20);
    //  Buttons
    public Button create_cert = new Button("Create MCF");
    public Button open_cert = new Button("Open MCF");
    public Button save_cert = new Button("Save MCF");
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
    public CheckBox show_password = new CheckBox("Show Password");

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
        nodes.add(save_cert);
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
        nodes.add(show_password);
    }

    private void setupEvents() {

    }

    private void setupNodes() {
        create_cert.setLayoutX(10);
        create_cert.setLayoutY(240);
        create_cert.setMinSize(150,30);
        create_cert.setFont(primary);
        save_cert.setLayoutX(10);
        save_cert.setLayoutY(280);
        save_cert.setMinSize(150,30);
        save_cert.setFont(primary);
        open_cert.setLayoutX(10);
        open_cert.setLayoutY(320);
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
        serial_id_field.setLayoutX(120);
        serial_id_field.setLayoutY(130);
        serial_id_field.setMinSize(400,30);
        serial_id_field.setFont(primary);
        show_password.setLayoutX(380);
        show_password.setLayoutY(90);
        show_password.setMinSize(200,30);
        show_password.setFont(primary);

    }
}
