package com.soloplan.oss.sonarqube.plugin.resharper.clt.sensors;

import org.junit.Test;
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
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

public class InspectCodeReportImportTest {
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
    File baseDir = report.getParentFile();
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
