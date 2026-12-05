package org.multicoder.media_certificate;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import java.security.Security;

public class Entrypoint {
    public static Logger LOG = LogManager.getLogger("Media Certificate");

    static void main(String[] args) {
        while(!LOG.isInfoEnabled()){System.out.println("Waiting For Logger");}
        LOG.info("Starting Media Certificate");
        LOG.info("Registering Security Provider");
        Security.addProvider(new BouncyCastleProvider());
        LOG.info("Security Provider Registered");
        LOG.info("Work In Progress");
        /*
            TODO: Design Certificate Format.
            TODO: Design UI.
            TODO: Publish Source Code.
            TODO: Create Wiki/Help Information.
         */
    }
}
