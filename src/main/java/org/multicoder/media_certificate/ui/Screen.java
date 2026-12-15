package org.multicoder.media_certificate.ui;

import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;
import org.multicoder.media_certificate.format.SingleMediaCertificate;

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

    public FileChooser file_saver = new FileChooser();
    public FileChooser file_opener = new FileChooser();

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
        create_cert.setMinWidth(150);
        create_cert.setMinHeight(30);
        create_cert.setFont(primary);

    }
}
