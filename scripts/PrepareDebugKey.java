import java.io.File;
import java.io.FileOutputStream;
import java.security.KeyStore;

// Accept a single test key from Windows PFX or keytool, independent of its alias.
class PrepareDebugKey {
    public static void main(String[] args) throws Exception {
        char[] password = "android".toCharArray();
        KeyStore input = KeyStore.getInstance(new File(args[0]), password);
        if (input.size() != 1) throw new IllegalArgumentException("Expected one test key");
        String alias = input.aliases().nextElement();
        if (!input.isKeyEntry(alias)) throw new IllegalArgumentException("Missing private key");
        KeyStore output = KeyStore.getInstance("JKS");
        output.load(null, password);
        output.setKeyEntry("androiddebugkey", input.getKey(alias, password),
                password, input.getCertificateChain(alias));
        try (FileOutputStream stream = new FileOutputStream(args[1])) {
            output.store(stream, password);
        }
    }
}
