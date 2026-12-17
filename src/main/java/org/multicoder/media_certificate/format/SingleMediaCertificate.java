package org.multicoder.media_certificate.format;

import org.bson.BsonBinary;
import org.bson.BsonDocument;
import org.jspecify.annotations.NonNull;
import org.multicoder.media_certificate.Launcher;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;


public class SingleMediaCertificate {
    private final KeyStore Keystore;
    public final String Name;
    private final char[] Password;
    private final char[] AppSecret;
    private final char[] GeneratedSecret;
    public final UUID SerialID;
    public final LocalDateTime Expiry;
    private final byte[] Signing;
    final byte[] Key_1;
    final byte[] Key_2;
    final byte[] Key_3;

    /// Generates A new Single Media Certificate using the provided information.
    /// @param name The name for the Media Certificate.
    /// @param expiry The Expiry date for the Media Certificate.
    /// @param password The user's password.
    /// @param appSecret The Application's own secret
    public SingleMediaCertificate(String name,LocalDateTime expiry,char[] password,char[] appSecret) {
        try{
            this.Name = name;
            this.Expiry = expiry;
            this.Password = password;
            this.AppSecret = appSecret;
            this.GeneratedSecret = SecurityOperations.GenerateSecret(this.Password,this.AppSecret);
            this.SerialID = UUID.randomUUID();
            this.Keystore = KeyStore.getInstance("PKCS12");
            this.Keystore.load(null,this.GeneratedSecret);
            SecurityOperations.GenerateSigningCert(this.GeneratedSecret,this.Keystore);
            SecurityOperations.GenerateCerts(this.GeneratedSecret,this.Keystore);
            SecureRandom random = new SecureRandom();
            this.Signing = new byte[32];
            this.Key_1 = new byte[32];
            this.Key_2 = new byte[32];
            this.Key_3 = new byte[32];
            random.setSeed(random.generateSeed(256));
            random.nextBytes(this.Signing);
            random.reseed();
            random.nextBytes(this.Key_1);
            random.reseed();
            random.nextBytes(this.Key_2);
            random.reseed();
            random.nextBytes(this.Key_3);
        }
        catch(Exception e){
            Launcher.LOG.error("Error Creating New Single Media Certificate",e);
            throw new RuntimeException(e);
        }

    }

    /// Creates the Single Media Certificate used by {@link Serialization}
    /// @param keystore The decoded Keystore.
    /// @param name The decoded Name.
    /// @param serialID The decoded Serial ID
    /// @param expiry The decoded Expiry Date.
    /// @param password The provided Password.
    /// @param appSecret The provided Application Secret.
    /// @param generated The provided Generated Secret.
    /// @param signingData The decoded Key info for the {@link Serialization} functions.
    /// @param key1 The decoded key info for key 1.
    /// @param key2 The decoded key info for key 2.
    /// @param key3 The decoded key info for key 3.
    private SingleMediaCertificate(KeyStore keystore, String name, UUID serialID, LocalDateTime expiry, char[] password, char[] appSecret, char[] generated, byte[] signingData, byte[] key1, byte[] key2, byte[] key3) {
        Keystore = keystore;
        Name = name;
        SerialID = serialID;
        Expiry = expiry;
        Password = password;
        AppSecret = appSecret;
        GeneratedSecret = generated;
        Signing = signingData;
        Key_1 = key1;
        Key_2 = key2;
        Key_3 = key3;
    }


    public void LockFile(String filename,String output){
        try{
            FileInputStream fis = new FileInputStream(filename);
            byte[] data = fis.readAllBytes();
            fis.close();
            data = SecurityOperations.EncryptContent(data,this);
            ZipEntry location = new ZipEntry("location.txt");
            ZipEntry content = new ZipEntry("content.bin");
            ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(output));
            zip.putNextEntry(location);
            zip.write(filename.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(content);
            zip.write(data);
            zip.closeEntry();
            zip.flush();
            zip.close();
            File f = new File(filename);
            boolean ignored = f.delete();
        } catch (Exception e) {
            Launcher.LOG.error("Error locking file, ",e);
            throw new RuntimeException(e);
        }
    }
    public void UnlockFile(String filename){
        try{
            ZipFile zip = new ZipFile(filename);
            String output = new String(zip.getInputStream(zip.getEntry("location.txt")).readAllBytes());
            byte[] content = zip.getInputStream(zip.getEntry("content.bin")).readAllBytes();
            content = SecurityOperations.DecryptContent(content,this);
            FileOutputStream fos = new FileOutputStream(output);
            zip.close();
            fos.write(content);
            fos.flush();
            fos.flush();
            File f = new File(filename);
            boolean ignored = f.delete();
        } catch (Exception e) {
            Launcher.LOG.error("Error unlocking file, ",e);
            throw new RuntimeException(e);
        }

    }


    public static class Serialization{
        /// Converts the {@link SingleMediaCertificate} into it's encrypted {@link BsonDocument}
        /// @param certificate The provided certificate.
        /// @return The encrypted Bson
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static BsonDocument Serialize(@NonNull SingleMediaCertificate certificate){
            try{
                BsonDocument result = new BsonDocument();
                ByteArrayOutputStream stream = new ByteArrayOutputStream();
                certificate.Keystore.store(stream,certificate.GeneratedSecret);
                result.put("keystore",new BsonBinary(stream.toByteArray()));
                stream.close();
                result.put("password",new BsonBinary(Objects.requireNonNull(SecurityOperations.HashInput(new String(certificate.Password)))));
                result.put("name",new BsonBinary(Objects.requireNonNull(SecurityOperations.CipherData(certificate.Signing, certificate.Name))));
                result.put("expiry",new BsonBinary(Objects.requireNonNull(SecurityOperations.CipherData(certificate.Signing, certificate.Expiry.format(DateTimeFormatter.ISO_DATE_TIME)))));
                result.put("serial_id",new BsonBinary(Objects.requireNonNull(SecurityOperations.CipherData(certificate.Signing, certificate.SerialID.toString()))));
                result.put("Signing",new BsonBinary(Objects.requireNonNull(SecurityOperations.SecureKeyData(certificate.Signing, certificate.Keystore))));
                BsonDocument secretData = new BsonDocument();
                secretData.put("key_1",new BsonBinary(Objects.requireNonNull(SecurityOperations.SecureKeyData1(certificate.Key_1, certificate.Keystore))));
                secretData.put("key_2",new BsonBinary(Objects.requireNonNull(SecurityOperations.SecureKeyData2(certificate.Key_2, certificate.Keystore))));
                secretData.put("key_3",new BsonBinary(Objects.requireNonNull(SecurityOperations.SecureKeyData3(certificate.Key_3, certificate.Keystore))));
                result.put("secretData",secretData);
                return result;
            }
            catch(Exception e){
                Launcher.LOG.error("Error serializing SingleMediaCertificate",e);
                throw new RuntimeException(e);
            }
        }

        /// Tries to read the {@link SingleMediaCertificate} from the {@link BsonDocument}
        /// @param document The encrypted Bson.
        /// @param Password The user's Password.
        /// @param AppSecret The Application Secret.
        /// @return The Media Certificate using a private constructor.
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static SingleMediaCertificate Deserialize(@NonNull BsonDocument document,char[] Password,char[] AppSecret){
            try{
                byte[] Hash = document.getBinary("password").getData();
                if(!Arrays.equals(Hash, SecurityOperations.HashInput(new String(Password)))){throw new Exception("Invalid Password");}
                char[] Generated = SecurityOperations.GenerateSecret(Password,AppSecret);
                KeyStore Keystore = KeyStore.getInstance("PKCS12");
                Keystore.load(new ByteArrayInputStream(document.getBinary("keystore").getData()), Generated);
                byte[] SigningData = document.getBinary("Signing").getData();
                SigningData = SecurityOperations.UnlockKeyData(SigningData,Keystore,Generated);
                String Name = SecurityOperations.DecipherData(Objects.requireNonNull(SigningData),document.getBinary("name").getData());
                UUID SerialID = UUID.fromString(Objects.requireNonNull(SecurityOperations.DecipherData(Objects.requireNonNull(SigningData), document.getBinary("serial_id").getData())));
                LocalDateTime Expiry = LocalDateTime.parse(Objects.requireNonNull(SecurityOperations.DecipherData(Objects.requireNonNull(SigningData), document.getBinary("expiry").getData())),DateTimeFormatter.ISO_DATE_TIME);
                BsonDocument SecretData = document.getDocument("secretData");
                byte[] Key_1 = SecurityOperations.UnlockKeyData1(SecretData.getBinary("key_1").getData(),Keystore,Generated);
                byte[] Key_2 = SecurityOperations.UnlockKeyData2(SecretData.getBinary("key_2").getData(),Keystore,Generated);
                byte[] Key_3 = SecurityOperations.UnlockKeyData3(SecretData.getBinary("key_3").getData(),Keystore,Generated);
                return new SingleMediaCertificate(Keystore,Name,SerialID,Expiry,Password,AppSecret,Generated,SigningData,Key_1,Key_2,Key_3);
            }
            catch(Exception e){
                Launcher.LOG.error("Error Deserializing SingleMediaCertificate",e);
                throw new RuntimeException(e);
            }
        }
    }
}
