package org.multicoder.media_certificate;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.multicoder.media_certificate.ui.Screen;

import javax.swing.*;
import java.security.Security;
import java.util.Objects;

@SuppressWarnings("unused")
public class Launcher{
    public static Logger LOG = LogManager.getLogger("Media Certificate");
    static void main(String[] args) {
        Application.launch(Runner.class,args);
    }


    public static class Runner extends Application{

        @Override
        public void start(Stage primaryStage){
            LOG.info("Starting Media Certificate");
            LOG.info("Registering Security Provider");
            Security.addProvider(new BouncyCastleProvider());
            LOG.info("Security Provider Registered");
            LOG.info("Loading Screen");
            primaryStage.getIcons().add(new Image(Objects.requireNonNull(this.getClass().getClassLoader().getResource("logo-small.png")).toString()));
            primaryStage.setTitle("Media Certificate");
            primaryStage.setScene(new Scene(new Screen()));
            primaryStage.show();
        }
    }
}
