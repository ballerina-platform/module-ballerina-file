/*
 * Copyright (c) 2025, WSO2 LLC. (http://www.wso2.org)
 *
 * WSO2 LLC. licenses this file to you under the Apache License,
 * Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package io.ballerina.stdlib.file.compiler.staticcodeanalyzer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.ballerina.projects.Project;
import io.ballerina.projects.ProjectEnvironmentBuilder;
import io.ballerina.projects.directory.BuildProject;
import io.ballerina.projects.environment.Environment;
import io.ballerina.projects.environment.EnvironmentBuilder;
import io.ballerina.scan.Issue;
import io.ballerina.scan.Rule;
import io.ballerina.scan.Source;
import io.ballerina.scan.test.Assertions;
import io.ballerina.scan.test.TestOptions;
import io.ballerina.scan.test.TestRunner;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static io.ballerina.scan.RuleKind.VULNERABILITY;
import static java.nio.charset.StandardCharsets.UTF_8;

public class StaticCodeAnalyzerTest {
    private static final Path RESOURCE_PACKAGES_DIRECTORY = Paths
            .get("src", "test", "resources", "static_code_analyzer", "ballerina_packages").toAbsolutePath();
    private static final Path EXPECTED_OUTPUT_DIRECTORY = Paths
            .get("src", "test", "resources", "static_code_analyzer", "expected_output").toAbsolutePath();
    private static final Path JSON_RULES_FILE_PATH = Paths
            .get("../", "compiler-plugin", "src", "main", "resources", "rules.json").toAbsolutePath();
    private static final Path DISTRIBUTION_PATH = Paths.get("../", "target", "ballerina-runtime");
    private static final String MODULE_BALLERINA_FilE = "module-ballerina-file";
    private static final String FILE_NAME = "fileName";
    private static final String FILE_PATH = "filePath";

    @Test
    public void validateRulesJson() throws IOException {
        JsonNode rulesArray = new ObjectMapper().readTree(Files.readString(JSON_RULES_FILE_PATH));
        Assert.assertEquals(rulesArray.size(), FileRule.values().length);
        for (FileRule rule : FileRule.values()) {
            JsonNode ruleNode = findRuleById(rulesArray, rule.getId());
            Assert.assertNotNull(ruleNode, "Rule with id " + rule.getId() + " not found in rules.json");
            Assert.assertEquals(ruleNode.get("kind").asText(), VULNERABILITY.toString());
            validateEnrichedRuleMetadata(ruleNode);
        }
    }

    private void validateEnrichedRuleMetadata(JsonNode ruleNode) {
        assertNonBlankText(ruleNode, "name");
        assertNonBlankText(ruleNode, "description");
        assertNonBlankText(ruleNode, "severity");
        assertNonBlankText(ruleNode, "fullDescription");
        assertNonBlankText(ruleNode, "message");
        assertNonBlankText(ruleNode, "hint");
        assertNonBlankText(ruleNode, "remediationEffort");

        JsonNode tags = ruleNode.get("tags");
        Assert.assertTrue(tags != null && tags.isArray() && !tags.isEmpty(), "tags should be a non-empty array");

        JsonNode standards = ruleNode.get("standards");
        Assert.assertTrue(standards != null && standards.isObject() && !standards.isEmpty(),
                "standards should be a non-empty object");
    }

    private void assertNonBlankText(JsonNode ruleNode, String field) {
        JsonNode fieldNode = ruleNode.get(field);
        Assert.assertTrue(fieldNode != null && fieldNode.isTextual() && !fieldNode.asText().isBlank(),
                field + " should be a non-blank string");
    }

    private JsonNode findRuleById(JsonNode rulesArray, int id) {
        for (JsonNode ruleNode : rulesArray) {
            if (ruleNode.get("id").asInt() == id) {
                return ruleNode;
            }
        }
        return null;
    }

    @Test
    public void testStaticCodeRulesWithAPI() throws IOException {
        ByteArrayOutputStream console = new ByteArrayOutputStream();
        PrintStream printStream = new PrintStream(console, true, UTF_8);

        for (FileRule rule : FileRule.values()) {
            testIndividualRule(rule, console, printStream);
        }
    }

    @Test
    public void testCompliantPathValidationDoesNotTriggerPathInjection() throws IOException {
        ByteArrayOutputStream console = new ByteArrayOutputStream();
        PrintStream printStream = new PrintStream(console, true, UTF_8);

        Path targetPackagePath = RESOURCE_PACKAGES_DIRECTORY.resolve("rule2_compliant");
        TestRunner testRunner = setupTestRunner(targetPackagePath, printStream);
        testRunner.performScan();

        boolean hasPathInjectionIssue = testRunner.getIssues().stream()
                .anyMatch(issue -> "ballerina/file:2".equals(issue.rule().id()));
        Assert.assertFalse(hasPathInjectionIssue,
                "canonicalizing/validating the path before use should not be flagged as path injection");
    }

    private void testIndividualRule(FileRule rule, ByteArrayOutputStream console, PrintStream printStream)
            throws IOException {
        String targetPackageName = "rule" + rule.getId();
        Path targetPackagePath = RESOURCE_PACKAGES_DIRECTORY.resolve(targetPackageName);

        TestRunner testRunner = setupTestRunner(targetPackagePath, printStream);
        testRunner.performScan();

        validateRules(testRunner.getRules(), new ObjectMapper().readTree(Files.readString(JSON_RULES_FILE_PATH)));
        validateIssues(rule, testRunner.getIssues());
        validateOutput(console, targetPackageName);

        console.reset();
    }

    private TestRunner setupTestRunner(Path targetPackagePath, PrintStream printStream) throws IOException {
        lockDependencies(targetPackagePath);
        Project project = BuildProject.load(getEnvironmentBuilder(), targetPackagePath);
        TestOptions options = TestOptions.builder(project).setOutputStream(printStream).build();
        return new TestRunner(options);
    }

    // The scan tool refuses a package whose dependencies are not locked in Dependencies.toml
    private static void lockDependencies(Path packagePath) throws IOException {
        Files.deleteIfExists(packagePath.resolve("Dependencies.toml"));
        Project project = BuildProject.load(getEnvironmentBuilder(), packagePath);
        project.currentPackage().getResolution();
        project.save();
    }

    private void validateRules(List<Rule> rules, JsonNode rulesArray) {
        for (FileRule rule : FileRule.values()) {
            JsonNode ruleNode = findRuleById(rulesArray, rule.getId());
            Assert.assertNotNull(ruleNode, "Rule with id " + rule.getId() + " not found in rules.json");
            Assertions.assertRule(rules, "ballerina/file:" + rule.getId(), ruleNode.get("description").asText(),
                    VULNERABILITY);
        }
    }

    private void validateIssues(FileRule rule, List<Issue> issues) {
        switch (rule) {
            case AVOID_INSECURE_DIRECTORY_ACCESS:
                Assert.assertEquals(issues.size(), 2);
                Assertions.assertIssue(issues, 0, "ballerina/file:1", "main.bal",
                        21, 21, Source.BUILT_IN);
                Assertions.assertIssue(issues, 1, "ballerina/file:2", "main.bal",
                        22, 22, Source.BUILT_IN);
                break;
            case AVOID_PATH_INJECTION:
                Assert.assertEquals(issues.size(), 2);
                Assertions.assertIssue(issues, 0, "ballerina/file:2", "main.bal",
                        21, 21, Source.BUILT_IN);
                // The path is longer than the scan tool quotes, so the issue gets the hint of the rule
                Assertions.assertIssue(issues, 1, "ballerina/file:2", "main.bal",
                        32, 32, Source.BUILT_IN);
                break;
            default:
                Assert.fail("Unhandled rule in validateIssues: " + rule);
                break;
        }
    }

    private void validateOutput(ByteArrayOutputStream console, String targetPackageName) throws IOException {
        String output = console.toString(UTF_8);
        String jsonOutput = extractJson(output);
        String expectedOutput = Files.readString(EXPECTED_OUTPUT_DIRECTORY.resolve(targetPackageName + ".json"));
        assertJsonEqual(jsonOutput, expectedOutput);
    }

    private static ProjectEnvironmentBuilder getEnvironmentBuilder() {
        Environment environment = EnvironmentBuilder.getBuilder().setBallerinaHome(DISTRIBUTION_PATH).build();
        return ProjectEnvironmentBuilder.getBuilder(environment);
    }

    private String extractJson(String consoleOutput) {
        int startIndex = consoleOutput.indexOf("[");
        int endIndex = consoleOutput.lastIndexOf("]");
        if (startIndex == -1 || endIndex == -1) {
            return "";
        }
        return consoleOutput.substring(startIndex, endIndex + 1);
    }

    private void assertJsonEqual(String actual, String expected) {
        Assert.assertEquals(normalizeString(actual), normalizeString(expected));
    }

    // Compares the parsed issues, with / in each fileName and filePath, and filePath cut to start at the last
    // repository directory, as CI checks out into module-ballerina-file/module-ballerina-file
    private static String normalizeString(String json) {
        try {
            ObjectMapper mapper = new ObjectMapper().configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
            JsonNode node = mapper.readTree(json);
            for (JsonNode issue : node) {
                if (!(issue instanceof ObjectNode issueObject)) {
                    continue;
                }
                if (issue.hasNonNull(FILE_NAME)) {
                    issueObject.put(FILE_NAME, issue.get(FILE_NAME).asText().replace('\\', '/'));
                }
                if (issue.hasNonNull(FILE_PATH)) {
                    String filePath = issue.get(FILE_PATH).asText().replace('\\', '/');
                    int start = filePath.lastIndexOf(MODULE_BALLERINA_FilE);
                    issueObject.put(FILE_PATH, start < 0 ? filePath : filePath.substring(start));
                }
            }
            return mapper.writeValueAsString(node);
        } catch (JsonProcessingException  ignore) {
            return json;
        }
    }
}
