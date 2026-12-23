package com.soloplan.oss.sonarqube.plugin.resharper.clt.sensors;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.sonar.api.batch.fs.InputFile;
import org.sonar.api.batch.fs.internal.TestInputFileBuilder;
import org.sonar.api.batch.rule.internal.ActiveRulesBuilder;
import org.sonar.api.batch.rule.internal.NewActiveRule;
import org.sonar.api.batch.sensor.internal.SensorContextTester;
import org.sonar.api.batch.sensor.issue.Issue;
import org.sonar.api.config.internal.MapSettings;
import org.sonar.api.rule.RuleKey;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

public class InspectCodeReportImportTest {
  @Rule
  public TemporaryFolder temporaryFolder = new TemporaryFolder();

  @Test
  public void importsAllRedundantUsingFindingsIncludingTheOffsetOnlyFinding() throws Exception {
    SensorContextTester context = contextFor("CSharpFixture", "cs", "CSharpFixture/Class1.cs",
        "resharper-clt-cs", "RedundantUsingDirective");

    new CSharpSensor().execute(context);

    List<Issue> issues = context.allIssues().stream()
        .sorted(Comparator.comparingInt(issue -> issue.primaryLocation().textRange().start().line()))
        .collect(Collectors.toList());
    assertEquals(3, issues.size());
    int[] lines = {1, 3, 4};
    int[] endColumns = {13, 22, 29};
    for (int index = 0; index < issues.size(); index++) {
      Issue issue = issues.get(index);
      assertLocation(issue, "CSharpFixture/Class1.cs", lines[index]);
      assertEquals(lines[index], issue.primaryLocation().textRange().end().line());
      assertEquals(0, issue.primaryLocation().textRange().start().lineOffset());
      assertEquals(endColumns[index], issue.primaryLocation().textRange().end().lineOffset());
    }
  }

  @Test
  public void usesOffsetsEvenWhenTheExplicitLineIsInvalid() throws Exception {
    for (String line : new String[] {"0", "-1", "99999", "invalid"}) {
      SensorContextTester context = contextForIssue("Offset=\"0-13\" Line=\"" + line + "\"");

      new CSharpSensor().execute(context);

      assertEquals(1, context.allIssues().size());
      Issue issue = context.allIssues().iterator().next();
      assertLocation(issue, "CSharpFixture/Class1.cs", 1);
      assertEquals(0, issue.primaryLocation().textRange().start().lineOffset());
      assertEquals(13, issue.primaryLocation().textRange().end().lineOffset());
    }
  }

  @Test
  public void fallsBackToAnExplicitValidLineForUnusableOffsets() throws Exception {
    for (String offset : new String[] {"", "Offset=\"invalid\"", "Offset=\"0-99999\"",
        "Offset=\"13-0\"", "Offset=\"13-13\""}) {
      SensorContextTester context = contextForIssue(offset + " Line=\"3\"");

      new CSharpSensor().execute(context);

      assertEquals(1, context.allIssues().size());
      Issue issue = context.allIssues().iterator().next();
      assertLocation(issue, "CSharpFixture/Class1.cs", 3);
      assertEquals(3, issue.primaryLocation().textRange().end().line());
      assertEquals(0, issue.primaryLocation().textRange().start().lineOffset());
      assertEquals(22, issue.primaryLocation().textRange().end().lineOffset());
    }
  }

  @Test
  public void skipsUnusableOffsetsWithoutAnExplicitValidLine() throws Exception {
    for (String offset : new String[] {"", "Offset=\"invalid\"", "Offset=\"0-99999\"",
        "Offset=\"13-0\"", "Offset=\"13-13\""}) {
      for (String line : new String[] {"", "Line=\"0\"", "Line=\"-1\"", "Line=\"99999\""}) {
        SensorContextTester context = contextForIssue(offset + " " + line);

        new CSharpSensor().execute(context);

        assertTrue("Unexpected location for " + offset + " " + line, context.allIssues().isEmpty());
      }
    }
  }

  private SensorContextTester contextForIssue(String locationAttributes) throws Exception {
    File report = temporaryFolder.newFile();
    String xml = "<Report><IssueTypes><IssueType Id=\"RedundantUsingDirective\" "
        + "Description=\"Redundant using directive\" Severity=\"WARNING\" /></IssueTypes>"
        + "<Issues><Project Name=\"CSharpFixture\"><Issue TypeId=\"RedundantUsingDirective\" "
        + "File=\"CSharpFixture/Class1.cs\" Message=\"Redundant using directive\" "
        + locationAttributes + " /></Project></Issues></Report>";
    Files.write(report.toPath(), xml.getBytes(StandardCharsets.UTF_8));
    return contextFor(report, "CSharpFixture", "cs", "CSharpFixture/Class1.cs",
        "resharper-clt-cs", "RedundantUsingDirective");
  }

  @Test
  public void importsNewCSharpFindingsWithTheirFileLocations() throws Exception {
    SensorContextTester context = contextFor("CSharpFixture", "cs", "CSharpFixture/Class1.cs",
        "resharper-clt-cs", "ShortLivedHttpClient", "ImmutableArrayWithCollectionInitializer",
        "UsingOnTaskInsteadOfDisposableResult");

    new CSharpSensor().execute(context);

    Map<String, Issue> issues = context.allIssues().stream()
        .collect(Collectors.toMap(issue -> issue.ruleKey().rule(), issue -> issue));
    assertEquals(3, issues.size());
    assertLocation(issues.get("ShortLivedHttpClient"), "CSharpFixture/Class1.cs", 12);
    assertLocation(issues.get("ImmutableArrayWithCollectionInitializer"), "CSharpFixture/Class1.cs", 18);
    assertLocation(issues.get("UsingOnTaskInsteadOfDisposableResult"), "CSharpFixture/Class1.cs", 28);
    assertEquals(27, issues.get("ShortLivedHttpClient").primaryLocation().textRange().start().lineOffset());
    assertEquals(41, issues.get("ShortLivedHttpClient").primaryLocation().textRange().end().lineOffset());
  }

  @Test
  public void importsVisualBasicFindingsFromTheSameReport() throws Exception {
    SensorContextTester context = contextFor("VisualBasicFixture", "vbnet", "VisualBasicFixture/Class1.vb",
        "resharper-clt-vbnet", "RedundantMeQualifier");

    new VBNetSensor().execute(context);

    assertEquals(1, context.allIssues().size());
    Issue issue = context.allIssues().iterator().next();
    assertEquals(RuleKey.of("resharper-clt-vbnet", "RedundantMeQualifier"), issue.ruleKey());
    assertLocation(issue, "VisualBasicFixture/Class1.vb", 4);
  }

  @Test
  public void onlyImportsActivatedRulesForTheCurrentProject() throws Exception {
    SensorContextTester context = contextFor("CSharpFixture", "cs", "CSharpFixture/Class1.cs",
        "resharper-clt-cs", "ShortLivedHttpClient");

    new CSharpSensor().execute(context);

    assertEquals(1, context.allIssues().size());
    assertEquals("ShortLivedHttpClient", context.allIssues().iterator().next().ruleKey().rule());
  }

  private static SensorContextTester contextFor(String project, String language, String relativePath,
                                               String repository, String... ruleIds) throws Exception {
    File report = new File(InspectCodeReportImportTest.class.getResource("/inspectcode-2026.3.1/report.xml").toURI());
    return contextFor(report, project, language, relativePath, repository, ruleIds);
  }

  private static SensorContextTester contextFor(File report, String project, String language, String relativePath,
                                               String repository, String... ruleIds) throws Exception {
    File baseDir = new File(InspectCodeReportImportTest.class.getResource("/inspectcode-2026.3.1/report.xml").toURI())
        .getParentFile();
    String contents = new String(Files.readAllBytes(new File(baseDir, relativePath).toPath()), StandardCharsets.UTF_8);
    InputFile input = new TestInputFileBuilder("module", relativePath)
        .setModuleBaseDir(baseDir.toPath())
        .setLanguage(language)
        .setType(InputFile.Type.MAIN)
        .setCharset(StandardCharsets.UTF_8)
        .setContents(contents)
        .build();
    SensorContextTester context = SensorContextTester.create(baseDir);
    context.fileSystem().add(input);
    context.setSettings(new MapSettings()
        .setProperty("resharper.clt.cs.reportPath", report.getAbsolutePath())
        .setProperty("resharper.clt.vbnet.reportPath", report.getAbsolutePath())
        .setProperty("resharper.clt.solutionFile", "InspectCodeFixture.sln")
        .setProperty("sonar.projectName", project)
        .setProperty("user.dir", baseDir.getAbsolutePath()));
    ActiveRulesBuilder rules = new ActiveRulesBuilder();
    for (String id : ruleIds) {
      rules.addRule(new NewActiveRule.Builder().setRuleKey(RuleKey.of(repository, id))
          .setLanguage(language).setSeverity("MAJOR").build());
    }
    context.setActiveRules(rules.build());
    return context;
  }

  private static void assertLocation(Issue issue, String relativePath, int line) {
    assertNotNull(issue);
    assertTrue(issue.primaryLocation().inputComponent().key().endsWith(":" + relativePath));
    assertEquals(line, issue.primaryLocation().textRange().start().line());
  }
}
