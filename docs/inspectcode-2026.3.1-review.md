# InspectCode 2026.3.1 catalogue and override review

Tracks [issue #18](https://github.com/Soloplan/resharper-clt-plugin/issues/18). Generated with the official `JetBrains.ReSharper.GlobalTools` NuGet package, pinned to 2026.3.1. The tool reports `JetBrains Inspect Code 2026.3.1`; the catalogue records `ToolsVersion="263.0.20261202.121937"`.

```powershell
dotnet tool install JetBrains.ReSharper.GlobalTools --version 2026.3.1 --tool-path ./target/inspectcode
./target/inspectcode/jb.exe inspectcode -f=xml --dumpIssuesTypes --output=inspectcode_issue_definitions.xml --no-buildin-settings --no-updates
```

## Catalogue comparison

| | 2025.3.0.4 | 2026.3.1 |
| --- | ---: | ---: |
| XML IssueType entries | 3,074 | 3,256 |
| Distinct inspection IDs | 3,073 | 3,255 |

There are 258 added IDs, 76 removed IDs, and 391 changed definitions. The generated catalogue is preserved without filtering or editing. Both versions emit the generic `XAMLErrors` ID twice (ERROR and WARNING); both entries have empty descriptions and are excluded from rule registration.

Of the added IDs, 159 are C++ inspections excluded by the existing language predicates. Three generic diagnostic providers (`AsmDefErrors`, `AsmDefWarnings`, and `UnityErrors`) have empty descriptions and are also excluded. The other 96 additions are registered for C#. No new IDs match the VB.NET predicate. The full dump remains bundled for reproducibility; language filtering is unchanged.

## Override decisions

- Retain all 18 existing individual overrides. Each resolves to a registered rule, including the compiler ID `CSharpWarnings::CS1574,CS1584,CS1581,CS1580`, whose SonarQube key uses underscores. Keep that normalization unchanged.
- Correct optional override handling: omitted type or severity leaves the previous value intact. Previously every type-only category override also reset severity to MAJOR. HINT/DO_NOT_SHOW map to INFO, SUGGESTION to MINOR, WARNING to MAJOR, and ERROR to CRITICAL. Explicit per-rule severities still take precedence over categories. This intentionally changes default severities for existing rules affected by that bug.
- Add BUG overrides for `ConfusingCharAsArrayLength`, `ConfusingCharAsIndex`, `ImmutableArrayWithCollectionInitializer`, `ShortLivedHttpClient`, `UsingOnTaskInsteadOfDisposableResult`, and `ValueTupleHashCodeIgnoresElements`. These describe unintended indexing/allocation, runtime exceptions, resource misuse, or incomplete hashing and would otherwise inherit the broad CodeSmell-to-CODE_SMELL override. Retain their InspectCode-derived severities.
- Classify the no-effect unsafe modifier warning `CSharpWarnings::CS9377` as CODE_SMELL/MINOR.
- Map the new `UNITY_PERFORMANCE` category to CODE_SMELL, retaining its original severities. Explicitly classify five additional Unity API efficiency warnings and six redundant-code/attribute warnings as CODE_SMELL. Keep runtime misuse, Burst restrictions, invalid scene/resource references, and invalid Unity construction/signatures under the default BUG mapping for WARNING/ERROR. Do not blanket-map the mixed UNITY category.
- Other additions retain the existing category/default mapping. Style, redundancy, language suggestions, and best-practice inspections remain CODE_SMELL. The three Odin grouping warnings retain BUG/MAJOR because they describe invalid UI group configuration.
- New AsmDef/Unity generic categories are not registered because their descriptions are empty. CUDA additions are C++ and excluded. Existing NUnit, XUnit, and Spelling category overrides remain available for reports/extensions that supply those categories.

## Removed or regrouped inspections

41 removed IDs belong to C++ and were not registered by this plugin. The remaining 35 include `InvokeAsExtensionMethod`, the three `ReplaceWithOfType.*` inspections, and C#/VB culture-specific string inspections. The new catalogue consolidates the OfType suggestions, replaces the extension invocation inspection with extension-member variants, and replaces many culture-specific inspections with broader culture-sensitive invocation/comparer inspections. Users of affected profiles should review and enable the desired replacements. Removed IDs are not aliased speculatively; surviving IDs and repository keys are unchanged.

Most existing-definition changes add documentation links (369 WikiUrl changes across the complete catalogue). No existing category IDs changed. Among the C#/VB-relevant severity changes, `ConvertToExtensionBlock` becomes HINT, `CSharp14OverloadResolutionWithSpanBreakingChange` becomes DO_NOT_SHOW, and `SpecifyStringComparison` becomes WARNING. Their existing category mapping remains appropriate. Other non-C++ changes update descriptions and group the async-void inspections under a shared subcategory.

## Validation and release scope

- `mvn verify`: builds plugin version 1.3.3.202631 and runs eight regression tests against the existing SonarQube 7.9 API.
- Rule registration tests cover catalogue completeness, normalized key collisions, all individual override targets, new correctness and Unity mappings, optional severity preservation, existing explicit overrides, and C#/VB/C++ filtering.
- A real 2026.3.1 XML report from .NET 10 C# and VB.NET fixture projects is checked in under `src/test/resources/inspectcode-2026.3.1`. SensorContextTester verifies imports of new C# findings, an existing VB finding, quality-profile activation, and exact file/line/column locations. Fixture path separators are normalized for portability; source contents and issue offsets are preserved.
- The catalogue and generated report parse with the existing XML importer. SARIF support and the separately tracked SonarQube API upgrade (#17) are outside this update. No live SonarQube server deployment was performed.

References: [InspectCode documentation](https://www.jetbrains.com/help/resharper/InspectCode.html), [official NuGet package](https://www.nuget.org/packages/JetBrains.ReSharper.GlobalTools/2026.3.1).

## Every added non-C++ inspection

The table shows effective registration defaults after category and individual overrides. Rules are initially inactive and must be enabled in the quality profile. DO_NOT_SHOW remains selectable with INFO severity; InspectCode will only emit it if configured to do so.

| Inspection ID | InspectCode severity | SonarQube type / severity |
| --- | --- | --- |
| ArrangeAccessorsOrder | HINT | CODE_SMELL / INFO |
| ArrangeEmptyString | DO_NOT_SHOW | CODE_SMELL / INFO |
| AsmDefErrors | ERROR | Not registered (empty description) |
| AsmDefWarnings | WARNING | Not registered (empty description) |
| AsyncMethodWithoutAwait | SUGGESTION | CODE_SMELL / MINOR |
| AsyncVoidMethodWithoutAwait | SUGGESTION | CODE_SMELL / MINOR |
| CanUseHashCodeCombine | HINT | CODE_SMELL / INFO |
| ConfusingCharAsArrayLength | WARNING | BUG / MAJOR |
| ConfusingCharAsIndex | WARNING | BUG / MAJOR |
| ConvertFlagToLabeledBreakOrContinue | SUGGESTION | CODE_SMELL / MINOR |
| ConvertGotoToBreakOrContinue | SUGGESTION | CODE_SMELL / MINOR |
| CSharpWarnings::CS9377 | WARNING | CODE_SMELL / MINOR |
| DefaultStringComparerUsage | WARNING | CODE_SMELL / MAJOR |
| ImmutableArrayWithCollectionInitializer | ERROR | BUG / CRITICAL |
| InvocationIsCultureSensitive | WARNING | CODE_SMELL / MAJOR |
| InvokeAsExtensionMember | SUGGESTION | CODE_SMELL / MINOR |
| InvokeAsExtensionMemberFromSameClass | HINT | CODE_SMELL / INFO |
| MISMATCHED_ASMDEF_FILENAME | SUGGESTION | CODE_SMELL / MINOR |
| Odin.OdinMemberPresentInMultipleGroups | WARNING | BUG / MAJOR |
| Odin.OdinMemberWrongGroupingAttribute | WARNING | BUG / MAJOR |
| Odin.OdinUnknownGroupingPath | WARNING | BUG / MAJOR |
| RedundantCapacityArgument | WARNING | CODE_SMELL / MAJOR |
| RedundantEmptyWithElement | WARNING | CODE_SMELL / MAJOR |
| ReplaceWithOfType | SUGGESTION | CODE_SMELL / MINOR |
| ShortLivedHttpClient | WARNING | BUG / MAJOR |
| SimplifyTupleCreation | SUGGESTION | CODE_SMELL / MINOR |
| SingleWithIntoObjectCreation | HINT | CODE_SMELL / INFO |
| Unity.BurstAccessingManagedIndexer | WARNING | BUG / MAJOR |
| Unity.BurstAccessingManagedMethod | WARNING | BUG / MAJOR |
| Unity.BurstBoxingNotSupported | WARNING | BUG / MAJOR |
| Unity.BurstCreatingManagedType | WARNING | BUG / MAJOR |
| Unity.BurstDebugLogInvalidArgument | WARNING | BUG / MAJOR |
| Unity.BurstForeachNotSupported | WARNING | BUG / MAJOR |
| Unity.BurstFunctionSignatureContainsManagedTypes | WARNING | BUG / MAJOR |
| Unity.BurstLoadingManagedType | WARNING | BUG / MAJOR |
| Unity.BurstLoadingStaticNotReadonly | WARNING | BUG / MAJOR |
| Unity.BurstLocalStringVariableDeclaration | SUGGESTION | CODE_SMELL / MINOR |
| Unity.BurstSharedStaticCreate | WARNING | BUG / MAJOR |
| Unity.BurstStringFormatInvalidArgument | WARNING | BUG / MAJOR |
| Unity.BurstStringFormatInvalidFormat | WARNING | BUG / MAJOR |
| Unity.BurstTryNotSupported | WARNING | BUG / MAJOR |
| Unity.BurstTypeofExpression | WARNING | BUG / MAJOR |
| Unity.BurstWriteStaticField | WARNING | BUG / MAJOR |
| Unity.DuplicateEventFunction | WARNING | BUG / MAJOR |
| Unity.DuplicateShortcut | WARNING | BUG / MAJOR |
| Unity.Entities.AspectWrongFieldsType | ERROR | BUG / CRITICAL |
| Unity.Entities.InconsistentModifiersForDotsInheritor | ERROR | BUG / CRITICAL |
| Unity.Entities.MustBeStructForDotsInheritor | ERROR | BUG / CRITICAL |
| Unity.Entities.NotUpdatedComponentLookup | WARNING | BUG / MAJOR |
| Unity.Entities.SingletonMustBeRequested | WARNING | BUG / MAJOR |
| Unity.ExpectedComponent | WARNING | BUG / MAJOR |
| Unity.ExpectedScriptableObject | WARNING | BUG / MAJOR |
| Unity.ExplicitTagComparison | WARNING | CODE_SMELL / MAJOR |
| Unity.IncorrectMethodSignature | WARNING | BUG / MAJOR |
| Unity.IncorrectMethodSignatureInStringLiteral | WARNING | BUG / MAJOR |
| Unity.IncorrectMonoBehaviourInstantiation | WARNING | BUG / MAJOR |
| Unity.IncorrectScriptableObjectInstantiation | WARNING | BUG / MAJOR |
| Unity.InefficientMultidimensionalArrayUsage | WARNING | CODE_SMELL / MAJOR |
| Unity.InefficientMultiplicationOrder | WARNING | CODE_SMELL / MAJOR |
| Unity.InefficientPropertyAccess | DO_NOT_SHOW | CODE_SMELL / INFO |
| Unity.InstantiateWithoutParent | WARNING | CODE_SMELL / MAJOR |
| Unity.LoadSceneAmbiguousSceneName | WARNING | BUG / MAJOR |
| Unity.LoadSceneDisabledSceneName | WARNING | BUG / MAJOR |
| Unity.LoadSceneUnexistingScene | WARNING | BUG / MAJOR |
| Unity.LoadSceneUnknownSceneName | WARNING | BUG / MAJOR |
| Unity.LoadSceneWrongIndex | WARNING | BUG / MAJOR |
| Unity.NoNullCoalescing | DO_NOT_SHOW | CODE_SMELL / INFO |
| Unity.NoNullPatternMatching | DO_NOT_SHOW | CODE_SMELL / INFO |
| Unity.NoNullPropagation | DO_NOT_SHOW | CODE_SMELL / INFO |
| Unity.ParameterNotDerivedFromComponent | WARNING | BUG / MAJOR |
| Unity.PerformanceCriticalCodeCameraMain | HINT | CODE_SMELL / INFO |
| Unity.PerformanceCriticalCodeInvocation | HINT | CODE_SMELL / INFO |
| Unity.PerformanceCriticalCodeNullComparison | HINT | CODE_SMELL / INFO |
| Unity.PossibleMisapplicationOfAttributeToMultipleFields | WARNING | BUG / MAJOR |
| Unity.PreferAddressByIdToGraphicsParams | WARNING | CODE_SMELL / MAJOR |
| Unity.PreferGenericMethodOverload | WARNING | CODE_SMELL / MAJOR |
| Unity.PreferGuidReference | HINT | CODE_SMELL / INFO |
| Unity.PreferNonAllocApi | WARNING | CODE_SMELL / MAJOR |
| Unity.PropertyDrawerOnGUIBase | WARNING | BUG / MAJOR |
| Unity.RedundantAttributeOnTarget | WARNING | CODE_SMELL / MAJOR |
| Unity.RedundantEventFunction | WARNING | CODE_SMELL / MAJOR |
| Unity.RedundantFormerlySerializedAsAttribute | WARNING | CODE_SMELL / MAJOR |
| Unity.RedundantHideInInspectorAttribute | WARNING | CODE_SMELL / MAJOR |
| Unity.RedundantInitializeOnLoadAttribute | WARNING | CODE_SMELL / MAJOR |
| Unity.RedundantSerializeFieldAttribute | WARNING | CODE_SMELL / MAJOR |
| Unity.SharedStaticUnmanagedType | WARNING | BUG / MAJOR |
| Unity.UnknownAnimatorStateName | WARNING | BUG / MAJOR |
| Unity.UnknownInputAxes | WARNING | BUG / MAJOR |
| Unity.UnknownLayer | WARNING | BUG / MAJOR |
| Unity.UnknownResource | WARNING | BUG / MAJOR |
| Unity.UnknownTag | WARNING | BUG / MAJOR |
| Unity.UnresolvedComponentOrScriptableObject | WARNING | BUG / MAJOR |
| UnityErrors | ERROR | Not registered (empty description) |
| UnusedUnionCase.Global | SUGGESTION | CODE_SMELL / MINOR |
| UnusedUnionCase.Local | WARNING | CODE_SMELL / MAJOR |
| UseArgumentExceptionThrowIfMethod | DO_NOT_SHOW | CODE_SMELL / INFO |
| UseSpreadElement | SUGGESTION | CODE_SMELL / MINOR |
| UsingOnTaskInsteadOfDisposableResult | WARNING | BUG / MAJOR |
| ValueTupleHashCodeIgnoresElements | WARNING | BUG / MAJOR |
