package com.soloplan.oss.sonarqube.plugin.resharper.clt.rules;

import org.junit.BeforeClass;
import org.junit.Test;
import org.sonar.api.config.internal.MapSettings;
import org.sonar.api.rules.RuleType;
import org.sonar.api.server.rule.RulesDefinition;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

public class InspectCodeRulesDefinitionTest {
  private static RulesDefinition.Repository csharp;
  private static RulesDefinition.Repository vbnet;

  @BeforeClass
  public static void registerRules() {
    RulesDefinition.Context context = new RulesDefinition.Context();
    new CSharpRulesDefinition(new MapSettings().asConfig()).define(context);
    new VBNetRulesDefinition(new MapSettings().asConfig()).define(context);
    csharp = context.repository("resharper-clt-cs");
    vbnet = context.repository("resharper-clt-vbnet");
  }

  @Test
  public void registeredRuleNamesFitSonarQubeDatabaseColumn() {
    for (RulesDefinition.Repository repository : new RulesDefinition.Repository[] {csharp, vbnet}) {
      for (RulesDefinition.Rule rule : repository.rules()) {
        int bytes = rule.name().getBytes(StandardCharsets.UTF_8).length;
        assertTrue(rule.key() + " uses " + bytes + " bytes", bytes <= 200);
      }
    }
  }

  @Test
  public void longUnityNamesKeepTheSpecificTitleAndFullDescription() {
    String prefix = "Possible unintended bypass of lifetime check of underlying Unity engine object: ";
    for (String id : new String[] {"Unity.NoNullCoalescing", "Unity.NoNullPropagation", "Unity.NoNullPatternMatching"}) {
      RulesDefinition.Rule rule = csharp.rule(id);
      assertNotNull(id, rule);
      assertTrue(id, rule.name().endsWith("on the underlying Unity engine object"));
      assertTrue(id, rule.htmlDescription().startsWith(prefix + rule.name() + "<br"));
    }
  }

  @Test
  public void ruleNameLimitPreservesExactFitsAndWholeUnicodeCharacters() {
    String prefix = new String(new char[196]).replace('\0', 'a');
    String exactFit = prefix + "\uD83D\uDE00";
    assertEquals(exactFit, BaseRulesDefinition.ruleNameForRegistration(exactFit, null));
    assertEquals(prefix + "...", BaseRulesDefinition.ruleNameForRegistration(exactFit + "x", null));
    assertEquals("Group: Short title", BaseRulesDefinition.ruleNameForRegistration("Group: Short title", "Group"));
  }

  @Test
  public void registersNewCorrectnessInspectionsAsBugs() {
    for (String id : new String[] {"ConfusingCharAsArrayLength", "ConfusingCharAsIndex", "ShortLivedHttpClient",
        "UsingOnTaskInsteadOfDisposableResult", "ValueTupleHashCodeIgnoresElements"}) {
      assertRule(id, RuleType.BUG, "MAJOR");
    }
    // A type-only override must retain ERROR -> CRITICAL, rather than silently resetting to MAJOR.
    assertRule("ImmutableArrayWithCollectionInitializer", RuleType.BUG, "CRITICAL");
  }

  @Test
  public void preservesSeverityWhenOnlyCategoryOrRuleTypeIsOverridden() {
    assertRule("CanUseHashCodeCombine", RuleType.CODE_SMELL, "INFO");
    assertRule("SimplifyTupleCreation", RuleType.CODE_SMELL, "MINOR");
    assertRule("DefaultStringComparerUsage", RuleType.CODE_SMELL, "MAJOR");
    assertRule("Unity.PerformanceCriticalCodeInvocation", RuleType.CODE_SMELL, "INFO");
    assertRule("Unity.InefficientMultidimensionalArrayUsage", RuleType.CODE_SMELL, "MAJOR");
    assertRule("Unity.RedundantSerializeFieldAttribute", RuleType.CODE_SMELL, "MAJOR");
    assertRule("Unity.BurstAccessingManagedMethod", RuleType.BUG, "MAJOR");
  }

  @Test
  public void retainsExplicitOverridesAndNormalizedCompilerRuleKeys() {
    assertRule("PossibleNullReferenceException", RuleType.BUG, "MAJOR");
    assertRule("PossibleMultipleEnumeration", RuleType.CODE_SMELL, "CRITICAL");
    assertRule("RedundantUsingDirective", RuleType.CODE_SMELL, "MINOR");
    assertRule("CSharpWarnings::CS1574_CS1584_CS1581_CS1580", RuleType.CODE_SMELL, "MINOR");
    assertRule("CSharpWarnings::CS9377", RuleType.CODE_SMELL, "MINOR");
  }

  @Test
  public void keepsLanguageFiltersAndSkipsEmptyGenericDiagnosticTypes() {
    assertNotNull(vbnet.rule("RedundantMeQualifier"));
    assertNull(csharp.rule("RedundantMeQualifier"));
    assertNull(vbnet.rule("ShortLivedHttpClient"));
    assertNull(csharp.rule("CppClangTidyBugproneCommandProcessor"));
    assertNull(csharp.rule("AsmDefErrors"));
    assertNull(csharp.rule("UnityErrors"));
    assertNull(csharp.rule("InvokeAsExtensionMethod"));
    assertNotNull(csharp.rule("InvokeAsExtensionMember"));
  }

  @Test
  public void catalogueIsCompleteAndEveryIndividualOverrideMatchesARegisteredRule() throws Exception {
    String resource = "/com/jetbrains/resharper/inspectcode/";
    try (InputStream input = getClass().getResourceAsStream(resource + "inspectcode_issue_definitions.xml")) {
      Element report = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(input).getDocumentElement();
      assertEquals("263.0.20261202.121937", report.getAttribute("ToolsVersion"));
      NodeList issueTypes = report.getElementsByTagName("IssueType");
      assertEquals(3256, issueTypes.getLength());
      Set<String> keys = new HashSet<>();
      for (int i = 0; i < issueTypes.getLength(); i++) {
        String key = ((Element) issueTypes.item(i)).getAttribute("Id").replace(',', '_');
        if (!keys.add(key)) {
          // InspectCode emits this generic diagnostic twice with different severities. Both have no description and are filtered out.
          assertEquals("XAMLErrors", key);
          assertEquals("", ((Element) issueTypes.item(i)).getAttribute("Description"));
        }
      }
      assertEquals(3255, keys.size());
    }
    try (InputStream input = getClass().getResourceAsStream(resource + "sonarqube_rule_overrides.xml")) {
      NodeList overrides = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(input)
          .getElementsByTagName("SonarRuleOverride");
      for (int i = 0; i < overrides.getLength(); i++) {
        String key = ((Element) overrides.item(i)).getAttribute("SonarRuleKey");
        assertNotNull("Stale rule override: " + key, csharp.rule(key));
      }
    }
  }

  private static void assertRule(String id, RuleType type, String severity) {
    RulesDefinition.Rule rule = csharp.rule(id);
    assertNotNull(id, rule);
    assertEquals(id, type, rule.type());
    assertEquals(id, severity, rule.severity());
  }
}
