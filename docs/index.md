# Media Certificate Utility by MultiCoder
Welcome to the re-designed Media Certificate application designed for cross-platform. After several years, we have finally settled on a re-work of the old project into a more modern and cryptographically secure version. You can download the application from the releases tab on GitHub or SourceForge. Although if you are more security focused you can download the source and follow the developer setup guide to assist you in creating a truly private version.

## How to use the Application

This guide will help you get started with the app and how to use the MCF files.

1. Open the app, You will see a few fields that you need to fill out.
2. Fill the fields in with your information. Please note that I recommend a strong password.
3. Click create MCF, there will be a slight delay where the app looks like it's not responding. This is normal and is caused by the internal certificate generator creating a new RSA-4096 keypair.
4. You will then get a pop-up saying the creation was successful, You will also notice the Serial ID has now been populated with your certificates Serial ID.
5. I HIGHLY recommend you click save MCF before encrypting any files as the MCF only exists in RAM and not as a file yet. This means if you were to close the app before saving the MCF any encrypted file would be unrecoverable (not even I can help you there).
6. Once you have saved your MCF you can now encrypt files to your hearts content, and they are then only decryptable by your MCF.

## For more dedicated users
This section will guide you on how to build a version that only you and those you share the app with can use. Please note that already created MCF files will be incompatible. This can all be done without needing a dedicated IDE and can be done by a simple text editor and the command line.
You will need Java 25 JDK

1. Download and extract the source code into a folder.
2. Open the folder and navigate to src/main/java/org/multicoder/media_certificate/ui/
3. Create a new file called AppSecret.java
4. at the top paste "package org.multicoder.media_certificate.ui;"
5. next line paste "public class AppSecret {"
6. next line paste ' public static final String Secret = "***" replacing the stars with your own long sequence of characters'
7. next line just a "}" will finish the file.
8. save the file and go back to the main folder where you can see the build.gradle file.
9. open your command line and type "gradlew build"
10. let this run, and you will then see a new folder "build".
11. open build and navigate to distributions
12. you can either use the MediaCertificate-shadow-0.0.1 zip or tar for the final output.