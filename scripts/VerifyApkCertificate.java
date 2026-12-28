import com.android.apksig.ApkVerifier;
import java.io.File;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.security.cert.X509Certificate;

// Verify the APK with Android's verifier and compare the actual certificate bytes.
class VerifyApkCertificate {
    public static void main(String[] args) throws Exception {
        ApkVerifier.Result result = new ApkVerifier.Builder(new File(args[0])).build().verify();
        if (!result.isVerified()) throw new IllegalStateException("APK signature verification failed");
        List<X509Certificate> certificates = result.getSignerCertificates();
        if (certificates.size() != 1) throw new IllegalStateException("Expected precisely one APK signer");
        String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(certificates.get(0).getEncoded()));
        System.out.println("APK signing certificate SHA-256: " + actual);
        if (!actual.equalsIgnoreCase(args[1])) {
            throw new IllegalStateException("APK certificate does not match the persistent test key");
        }
    }
}
