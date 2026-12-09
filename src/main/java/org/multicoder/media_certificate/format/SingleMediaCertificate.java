package org.multicoder.media_certificate.format;

import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bson.BsonBinary;
import org.bson.BsonDocument;
import org.jspecify.annotations.NonNull;
import org.multicoder.media_certificate.Entrypoint;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

@SuppressWarnings("all")
public class SingleMediaCertificate {
    private final KeyStore Keystore;
    public final String Name;
    private final char[] Password;
    private final char[] AppSecret;
    private final char[] GeneratedSecret;
    public final UUID SerialID;
    public final LocalDateTime Expiry;
    private final byte[] Signing;
    private final byte[] Key_1;
    private final byte[] Key_2;
    private final byte[] Key_3;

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
            Entrypoint.LOG.error("Error Creating New Single Media Certificate",e);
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
            f.delete();
        } catch (Exception e) {
            Entrypoint.LOG.error("Error locking file, ",e);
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
            f.delete();
        } catch (Exception e) {
            Entrypoint.LOG.error("Error unlocking file, ",e);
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
                Entrypoint.LOG.error("Error serializing SingleMediaCertificate",e);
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
                Entrypoint.LOG.error("Error Deserializing SingleMediaCertificate",e);
                throw new RuntimeException(e);
            }
        }
    }

    public static class SecurityOperations{

        /// Hashes the input using SHA3-512 and returns the result
        /// @param input The value to be hashed.
        /// @return the resulting hash
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static byte[] HashInput(@NonNull String input){
            try{
                MessageDigest md = MessageDigest.getInstance("SHA3-512");
                return md.digest(input.getBytes());
            }
            catch(Exception e){
                Entrypoint.LOG.error("Error Hashing Input",e);
                throw new RuntimeException(e);
            }
        }

        /// Encrypts the data using AES/GCM with the supplied key.
        /// @param Key_data The AES Key.
        /// @param value The data to be encrypted.
        /// @return The encrypted data (With GCM parameter prepended).
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static byte[] CipherData(byte @NonNull[] Key_data, @NonNull String value){
            try{
                SecureRandom srng = new SecureRandom();
                srng.setSeed(srng.generateSeed(256));
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                byte[] IV = new byte[16];
                srng.nextBytes(IV);
                GCMParameterSpec spec = new GCMParameterSpec(128, IV);
                SecretKeySpec key = new SecretKeySpec(Key_data,"AES");
                cipher.init(Cipher.ENCRYPT_MODE,key,spec);
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                buffer.write(IV);
                buffer.write(cipher.doFinal(value.getBytes(StandardCharsets.UTF_8)));
                return buffer.toByteArray();
            }
            catch(Exception e){
                Entrypoint.LOG.error("Error Encrypting Data",e);
                throw new RuntimeException(e);
            }
        }

        /// Decrypts the value using AES/GCM with the supplied key.
        /// @param Key_data The AES key.
        /// @param value The encrypted data with the prepended GCM parameter.
        /// @return The decrypted result.
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static String DecipherData(byte @NonNull[] Key_data, byte[] value){
            try{
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                GCMParameterSpec spec = new GCMParameterSpec(128, Arrays.copyOfRange(value,0,16));
                SecretKeySpec key = new SecretKeySpec(Arrays.copyOfRange(Key_data,0,32),"AES");
                cipher.init(Cipher.DECRYPT_MODE,key,spec);
                return new String(cipher.doFinal(Arrays.copyOfRange(value,16,value.length)));
            }
            catch(Exception e){
                Entrypoint.LOG.error("Error Encrypting Data",e);
                throw new RuntimeException(e);
            }
        }

        /// Encrypts the AES key 1 using RSA-4096 and the certificate from the keystore.
        /// @param Key_data AES Key 1.
        /// @param keyStore The certificate store.
        /// @return The encrypted AES Key 1.
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static byte[] SecureKeyData1(byte @NonNull[] Key_data, @NonNull KeyStore keyStore){
            try{
                Cipher cipher1 = Cipher.getInstance("RSA/ECB/OAEPWithSHA3-256AndMGF1Padding");
                cipher1.init(Cipher.ENCRYPT_MODE,keyStore.getCertificate("MediaCertificate-1"));
                return cipher1.doFinal(Key_data);
            }
            catch(Exception e){
                Entrypoint.LOG.error("Error Securing Key Data",e);
                throw new RuntimeException(e);
            }
        }

        /// Decrypts the AES Key 1 using RSA-4096 and the private key in the keystore
        /// @param Key_data The encrypted AES Key 1.
        /// @param keyStore The certificate Keystore.
        /// @param Secret The generated secret, used as the password for the private key.
        /// @return The decrypted AES Key 1.
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static byte[] UnlockKeyData1(byte @NonNull[] Key_data, @NonNull KeyStore keyStore,char[] Secret){
            try{
                Cipher cipher1 = Cipher.getInstance("RSA/ECB/OAEPWithSHA3-256AndMGF1Padding");
                cipher1.init(Cipher.DECRYPT_MODE,keyStore.getKey("MediaCertificate-1-Pri",Secret));
                return cipher1.doFinal(Key_data);
            }
            catch(Exception e){
                Entrypoint.LOG.error("Error Securing Key Data",e);
                throw new RuntimeException(e);
            }
        }

        /// Encrypts the AES key 2 using RSA-4096 and the certificate from the keystore.
        /// @param Key_data AES Key 2.
        /// @param keyStore The certificate store.
        /// @return The encrypted AES Key 2.
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static byte[] SecureKeyData2(byte @NonNull[] Key_data, @NonNull KeyStore keyStore){
            try{
                Cipher cipher2 = Cipher.getInstance("RSA/ECB/OAEPWithSHA3-256AndMGF1Padding");
                cipher2.init(Cipher.ENCRYPT_MODE,keyStore.getCertificate("MediaCertificate-2"));
                return cipher2.doFinal(Key_data);
            }
            catch(Exception e){
                Entrypoint.LOG.error("Error Securing Key Data",e);
                throw new RuntimeException(e);
            }
        }

        /// Decrypts the AES Key 2 using RSA-4096 and the private key in the keystore
        /// @param Key_data The encrypted AES Key 2.
        /// @param keyStore The certificate Keystore.
        /// @param Secret The generated secret, used as the password for the private key.
        /// @return The decrypted AES Key 2.
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static byte[] UnlockKeyData2(byte @NonNull[] Key_data, @NonNull KeyStore keyStore,char[] Secret){
            try{
                Cipher cipher2 = Cipher.getInstance("RSA/ECB/OAEPWithSHA3-256AndMGF1Padding");
                cipher2.init(Cipher.DECRYPT_MODE,keyStore.getKey("MediaCertificate-2-Pri",Secret));
                return cipher2.doFinal(Key_data);
            }
            catch(Exception e){
                Entrypoint.LOG.error("Error Securing Key Data",e);
                throw new RuntimeException(e);
            }
        }

        /// Encrypts the AES key 3 using RSA-4096 and the certificate from the keystore.
        /// @param Key_data AES Key 3.
        /// @param keyStore The certificate store.
        /// @return The encrypted AES Key 3.
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static byte[] SecureKeyData3(byte @NonNull[] Key_data, @NonNull KeyStore keyStore){
            try{
                Cipher cipher3 = Cipher.getInstance("RSA/ECB/OAEPWithSHA3-256AndMGF1Padding");
                cipher3.init(Cipher.ENCRYPT_MODE,keyStore.getCertificate("MediaCertificate-3"));
                return cipher3.doFinal(Key_data);
            }
            catch(Exception e){
                Entrypoint.LOG.error("Error Securing Key Data",e);
                throw new RuntimeException(e);
            }
        }

        /// Decrypts the AES Key 3 using RSA-4096 and the private key in the keystore
        /// @param Key_data The encrypted AES Key 3.
        /// @param keyStore The certificate Keystore.
        /// @param Secret The generated secret, used as the password for the private key.
        /// @return The decrypted AES Key 3.
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static byte[] UnlockKeyData3(byte @NonNull[] Key_data, @NonNull KeyStore keyStore,char[] Secret){
            try{
                Cipher cipher3 = Cipher.getInstance("RSA/ECB/OAEPWithSHA3-256AndMGF1Padding");
                cipher3.init(Cipher.DECRYPT_MODE,keyStore.getKey("MediaCertificate-3-Pri",Secret));
                return cipher3.doFinal(Key_data);
            }
            catch(Exception e){
                Entrypoint.LOG.error("Error Securing Key Data",e);
                throw new RuntimeException(e);
            }
        }

        /// Encrypts the "signing" key using RSA-4096 and the certificate from the Keystore.
        /// @param Key_data The "Signing" Key.
        /// @param keyStore The certificates Keystore.
        /// @return The encrypted "Signing" Key.
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static byte[] SecureKeyData(byte @NonNull[] Key_data, @NonNull KeyStore keyStore){
            try{
                Cipher cipher1 = Cipher.getInstance("RSA/ECB/OAEPWithSHA3-256AndMGF1Padding");
                cipher1.init(Cipher.ENCRYPT_MODE,keyStore.getCertificate("MediaCertificate"));
                return cipher1.doFinal(Key_data);
            }
            catch(Exception e){
                Entrypoint.LOG.error("Error Securing Key Data",e);
                throw new RuntimeException(e);
            }
        }

        /// Decrypts the "Signing" Key using RSA-4096 and the private key in the keystore.
        /// @param Key_data The encrypted "Signing" Key.
        /// @param keyStore The certificates Keystore.
        /// @param Secret The generated secret, used as a password for the Keystore.
        /// @return The decrypted "Signing" Key.
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static byte[] UnlockKeyData(byte @NonNull[] Key_data, @NonNull KeyStore keyStore,char[] Secret){
            try{
                Cipher cipher1 = Cipher.getInstance("RSA/ECB/OAEPWithSHA3-256AndMGF1Padding");
                cipher1.init(Cipher.DECRYPT_MODE,keyStore.getKey("MediaCertificate-Pri",Secret));
                return cipher1.doFinal(Key_data);
            }
            catch(Exception e){
                Entrypoint.LOG.error("Error Unlocking Key Data",e);
                throw new RuntimeException(e);
            }
        }

        /// Generates a 32 character secret using the Certificates password and an Application secret making use of PBKDF2.
        /// @param Password The user's password.
        /// @param AppSecret The application's secret.
        /// @return The generated secret.
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static char[] GenerateSecret( char @NonNull[] Password,char @NonNull[] AppSecret){
            try{
                SecretKeyFactory factoryBC = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA3-256", "BC");
                SecretKey key = factoryBC.generateSecret(new PBEKeySpec(Password,new String(AppSecret).getBytes(StandardCharsets.UTF_8),1000,256));
                return Base64.getEncoder().encodeToString(key.getEncoded()).toCharArray();
            }
            catch(Exception e){
                Entrypoint.LOG.error("Error Generating Secret",e);
                throw new RuntimeException(e);
            }
        }

        /// Generates the certificate and private key that encrypts & decrypts the "Signing" Key data.
        /// @param Generated The generated secret, used as a password for the private key.
        /// @param Keystore The certificates keystore.
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static void GenerateSigningCert(char @NonNull[] Generated,@NonNull KeyStore Keystore){
            try{
                KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
                kpg.initialize(4096);
                KeyPair kp = kpg.generateKeyPair();
                X500Name name = new X500Name("CN=Media Certificate Signing");
                BigInteger serialnum = new BigInteger(String.valueOf(System.currentTimeMillis()));
                Date date = new Date();
                ContentSigner signer = new JcaContentSignerBuilder("SHA512withRSA").build(kp.getPrivate());
                X509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(name,serialnum,date,date,name,kp.getPublic());
                X509Certificate cert = new JcaX509CertificateConverter().setProvider("BC").getCertificate(builder.build(signer));
                Keystore.setCertificateEntry("MediaCertificate",cert);
                Keystore.setKeyEntry("MediaCertificate-Pri",kp.getPrivate(),Generated,new Certificate[] {cert});
            } catch (Exception e) {
                Entrypoint.LOG.error("Error Generating Signing Certificate",e);
                throw new RuntimeException(e);
            }
        }

        /// Generates the certificates and private keys that secure Keys 1,2 and 3.
        /// @param Generated The generated secret, used as a password for the private keys.
        /// @param Keystore The certificates keystore.
        /// @throws RuntimeException should there be an issue, Check the log info for more details.
        public static void GenerateCerts(char @NonNull[] Generated,@NonNull KeyStore Keystore){
            try{
                KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
                kpg.initialize(4096);
                KeyPair kp1 = kpg.generateKeyPair();
                kpg.initialize(4096);
                KeyPair kp2 = kpg.generateKeyPair();
                kpg.initialize(4096);
                KeyPair kp3 = kpg.generateKeyPair();
                X500Name name = new X500Name("CN=Media Certificate Signing");
                BigInteger serialnum1 = new BigInteger(String.valueOf(System.currentTimeMillis()));
                BigInteger serialnum2 = new BigInteger(String.valueOf(System.currentTimeMillis() + 256));
                BigInteger serialnum3 = new BigInteger(String.valueOf(System.currentTimeMillis() + 512));
                Date date = new Date();
                ContentSigner signer1 = new JcaContentSignerBuilder("SHA512withRSA").build(kp1.getPrivate());
                X509v3CertificateBuilder builder1 = new JcaX509v3CertificateBuilder(name,serialnum1,date,date,name,kp1.getPublic());
                X509Certificate cert1 = new JcaX509CertificateConverter().setProvider("BC").getCertificate(builder1.build(signer1));
                ContentSigner signer2 = new JcaContentSignerBuilder("SHA512withRSA").build(kp2.getPrivate());
                X509v3CertificateBuilder builder2 = new JcaX509v3CertificateBuilder(name,serialnum2,date,date,name,kp2.getPublic());
                X509Certificate cert2 = new JcaX509CertificateConverter().setProvider("BC").getCertificate(builder2.build(signer2));
                ContentSigner signer3 = new JcaContentSignerBuilder("SHA512withRSA").build(kp3.getPrivate());
                X509v3CertificateBuilder builder3 = new JcaX509v3CertificateBuilder(name,serialnum3,date,date,name,kp3.getPublic());
                X509Certificate cert3 = new JcaX509CertificateConverter().setProvider("BC").getCertificate(builder3.build(signer3));
                Keystore.setCertificateEntry("MediaCertificate-1",cert1);
                Keystore.setCertificateEntry("MediaCertificate-2",cert2);
                Keystore.setCertificateEntry("MediaCertificate-3",cert3);
                Keystore.setKeyEntry("MediaCertificate-1-Pri",kp1.getPrivate(),Generated,new Certificate[] {cert1});
                Keystore.setKeyEntry("MediaCertificate-2-Pri",kp2.getPrivate(),Generated,new Certificate[] {cert2});
                Keystore.setKeyEntry("MediaCertificate-3-Pri",kp3.getPrivate(),Generated,new Certificate[] {cert3});

            } catch (Exception e) {
                Entrypoint.LOG.error("Error Generating Signing Certificate",e);
                throw new RuntimeException(e);
            }
        }
        public static byte[] EncryptContent(byte[] Content,SingleMediaCertificate certificate){
            try{
                SecureRandom srng = new SecureRandom();
                srng.setSeed(srng.generateSeed(256));
                Cipher cipher1 = Cipher.getInstance("AES/GCM/NoPadding");
                Cipher cipher2 = Cipher.getInstance("AES/GCM/NoPadding");
                Cipher cipher3 = Cipher.getInstance("AES/GCM/NoPadding");
                byte[] IV1 = new byte[16];
                byte[] IV2 = new byte[16];
                byte[] IV3 = new byte[16];
                SecretKeySpec cipher1spec = new SecretKeySpec(certificate.Key_1,"AES");
                SecretKeySpec cipher2spec = new SecretKeySpec(certificate.Key_2,"AES");
                SecretKeySpec cipher3spec = new SecretKeySpec(certificate.Key_3,"AES");
                srng.nextBytes(IV1);
                srng.reseed();
                srng.nextBytes(IV2);
                srng.reseed();
                srng.nextBytes(IV3);
                GCMParameterSpec cipher1param = new GCMParameterSpec(128,IV1);
                GCMParameterSpec cipher2param = new GCMParameterSpec(128,IV2);
                GCMParameterSpec cipher3param = new GCMParameterSpec(128,IV3);
                cipher1.init(Cipher.ENCRYPT_MODE,cipher1spec,cipher1param);
                cipher2.init(Cipher.ENCRYPT_MODE,cipher2spec,cipher2param);
                cipher3.init(Cipher.ENCRYPT_MODE,cipher3spec,cipher3param);
                ByteArrayOutputStream stream1 = new ByteArrayOutputStream();
                stream1.write(IV1);
                stream1.write(cipher1.doFinal(Content));
                ByteArrayOutputStream stream2 = new ByteArrayOutputStream();
                stream2.write(IV2);
                stream2.write(cipher2.doFinal(stream1.toByteArray()));
                ByteArrayOutputStream stream3 = new ByteArrayOutputStream();
                stream3.write(IV3);
                stream3.write(cipher3.doFinal(stream2.toByteArray()));
                return stream3.toByteArray();
            } catch (Exception e) {
                Entrypoint.LOG.error("Error encrypting data, ",e);
                throw new RuntimeException(e);
            }
        }
        public static byte[] DecryptContent(byte[] Content,SingleMediaCertificate certificate) {
            try {
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                byte[] GCM = Arrays.copyOfRange(Content,0,16);
                byte[] Data = Arrays.copyOfRange(Content,16,Content.length);
                GCMParameterSpec gcm = new GCMParameterSpec(128,GCM);
                SecretKeySpec key = new SecretKeySpec(certificate.Key_3,"AES");
                cipher.init(Cipher.DECRYPT_MODE,key,gcm);
                Data = cipher.doFinal(Data);
                GCM = Arrays.copyOfRange(Data,0,16);
                Data = Arrays.copyOfRange(Data,16,Data.length);
                gcm = new GCMParameterSpec(128,GCM);
                key = new SecretKeySpec(certificate.Key_2,"AES");
                cipher.init(Cipher.DECRYPT_MODE,key,gcm);
                Data = cipher.doFinal(Data);
                GCM = Arrays.copyOfRange(Data,0,16);
                Data = Arrays.copyOfRange(Data,16,Data.length);
                gcm = new GCMParameterSpec(128,GCM);
                key = new SecretKeySpec(certificate.Key_1,"AES");
                cipher.init(Cipher.DECRYPT_MODE,key,gcm);
                Data = cipher.doFinal(Data);
                return Data;
            } catch (Exception e) {
                Entrypoint.LOG.error("Error decrypting data, ",e);
                throw new RuntimeException(e);
            }
        }
    }
}
