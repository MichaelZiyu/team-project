package style;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.puppycrawl.tools.checkstyle.Checker;
import com.puppycrawl.tools.checkstyle.ConfigurationLoader;
import com.puppycrawl.tools.checkstyle.PropertiesExpander;
import com.puppycrawl.tools.checkstyle.api.AuditEvent;
import com.puppycrawl.tools.checkstyle.api.AuditListener;
import com.puppycrawl.tools.checkstyle.api.CheckstyleException;
import com.puppycrawl.tools.checkstyle.api.Configuration;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Checks every Java source file, the game's and its tests', against Google Java Style, as
 * Checkstyle's own google_checks.xml describes it. Any finding at all fails the test.
 */
class GoogleCheckstyleTest {

  /** The Google Java Style configuration that ships inside Checkstyle. */
  private static final String GOOGLE_CHECKS = "google_checks.xml";

  private static final List<Path> SOURCE_ROOTS =
      List.of(Path.of("src", "main", "java"), Path.of("src", "test", "java"));

  @Test
  void everySourceFileFollowsGoogleJavaStyle() throws CheckstyleException, IOException {
    List<File> files = javaFiles();
    assertFalse(files.isEmpty(), "no Java files found under " + SOURCE_ROOTS);

    List<String> findings = check(files);

    assertTrue(findings.isEmpty(),
        findings.size() + " Google Java Style violations:\n" + String.join("\n", findings));
  }

  /** Returns every Java file under the source folders, leaving out the server's node_modules. */
  private static List<File> javaFiles() throws IOException {
    List<File> files = new ArrayList<>();
    for (Path root : SOURCE_ROOTS) {
      try (Stream<Path> paths = Files.walk(root)) {
        paths.filter(path -> path.toString().endsWith(".java"))
            .filter(path -> !path.toString().contains("node_modules"))
            .map(Path::toFile)
            .forEach(files::add);
      }
    }
    return files;
  }

  /** Runs Checkstyle with Google's checks over the files, returning what it found. */
  private static List<String> check(List<File> files) throws CheckstyleException {
    Configuration configuration = ConfigurationLoader.loadConfiguration(
        GOOGLE_CHECKS, new PropertiesExpander(new Properties()));
    List<String> findings = new ArrayList<>();
    Checker checker = new Checker();
    try {
      checker.setModuleClassLoader(Checker.class.getClassLoader());
      checker.configure(configuration);
      checker.addListener(new FindingCollector(findings));
      checker.process(files);
    } finally {
      checker.destroy();
    }
    return findings;
  }

  /** Writes down each violation, warnings included, as file:line:column: message [check]. */
  private record FindingCollector(List<String> findings) implements AuditListener {

    @Override
    public void addError(AuditEvent event) {
      String check = event.getSourceName();
      findings.add(event.getFileName() + ":" + event.getLine() + ":" + event.getColumn() + ": "
          + event.getMessage() + " [" + check.substring(check.lastIndexOf('.') + 1) + "]");
    }

    @Override
    public void addException(AuditEvent event, Throwable throwable) {
      findings.add(event.getFileName() + ": Checkstyle could not check it: " + throwable);
    }

    @Override
    public void auditStarted(AuditEvent event) {}

    @Override
    public void auditFinished(AuditEvent event) {}

    @Override
    public void fileStarted(AuditEvent event) {}

    @Override
    public void fileFinished(AuditEvent event) {}
  }
}
