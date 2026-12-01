package org.apache.camel.kit.packs.fuse;

import org.apache.camel.kit.graph.ProjectGraph;
import org.apache.camel.kit.graph.RuntimeDetector;
import org.apache.camel.kit.graph.adapter.camel.CamelGraphAdapter;
import org.apache.camel.kit.graph.model.GraphTypeAdapter;
import org.apache.camel.kit.graph.parser.JavaGraphParser;
import org.apache.camel.kit.graph.parser.MigrationParser;
import org.apache.camel.kit.graph.parser.XmlRouteParser;
import org.apache.camel.kit.packs.MigrationPack;

import java.util.List;
import java.util.Optional;

/**
 * Fuse migration pack - handles JBoss Fuse 6.x and 7.x to modern Camel 4.x migrations.
 *
 * This pack is responsible for:
 * - Detecting JBoss Fuse 6.x and 7.x projects
 * - Migrating to Camel 4.x with YAML DSL
 * - Handling Red Hat-specific components and configurations
 * - Dealing with Fuse-specific dependencies (redhat-/fuse- version qualifiers)
 *
 * Separated from Camel upgrade pack per Issue #200.
 * Each version (6.x and 7.x) needs separate testing.
 */
public class FuseMigrationPack implements MigrationPack {

    private final CamelGraphAdapter graphAdapter = new CamelGraphAdapter();

    @Override
    public String packId() {
        return "fuse";
    }

    @Override
    public String displayName() {
        return "JBoss Fuse Migration (6.x/7.x → Camel 4.x)";
    }

    @Override
    public List<String> supportedVersions() {
        // Separate testing required for each version per Issue #200
        return List.of("6.x", "7.x");
    }

    @Override
    public double detectSource(ProjectGraph graph) {
        // Check for Fuse-specific indicators
        double confidence = 0.0;

        // Check for redhat-fuse BOM
        String bomVersion = RuntimeDetector.findArtifactVersion(graph, "org.jboss.redhat-fuse", "fuse-springboot-bom");
        if (bomVersion != null) {
            confidence += 0.5;
        }

        // Check for redhat- or fuse- version qualifiers in Camel dependencies
        String camelVersion = RuntimeDetector.findArtifactVersion(graph, "org.apache.camel", "camel-core");
        if (camelVersion == null) {
            camelVersion = RuntimeDetector.findMavenProperty(graph, "camel.version");
        }

        if (camelVersion != null) {
            if (camelVersion.contains("redhat") || camelVersion.contains("fuse")) {
                confidence += 0.5;
            }
        }

        // Check for fabric8 Fuse dependencies
        String fabric8Version = RuntimeDetector.findArtifactVersion(graph, "io.fabric8", "fabric8-maven-plugin");
        if (fabric8Version != null && fabric8Version.contains("fuse")) {
            confidence += 0.3;
        }

        return Math.min(confidence, 1.0);
    }

    @Override
    public GraphTypeAdapter getGraphAdapter() {
        // Fuse uses same graph structure as Camel
        return graphAdapter;
    }

    @Override
    public List<MigrationParser> getParsers() {
        return List.of(
                new XmlRouteParser(),
                new JavaGraphParser()
        );
    }

    @Override
    public List<String> getMigrationGuides() {
        return List.of(
                "skills/camel-migrate/guides/fuse-6x-migration.md",
                "skills/camel-migrate/guides/fuse-7x-migration.md",
                "skills/camel-migrate/guides/fuse-to-camel4.md",
                "skills/camel-migrate/guides/fuse-redhat-components.md"
        );
    }

    @Override
    public boolean enabledByDefault() {
        return false;
    }

    @Override
    public Optional<String> detectVersion(ProjectGraph graph) {
        String camelVersion = RuntimeDetector.findArtifactVersion(graph, "org.apache.camel", "camel-core");
        if (camelVersion == null) {
            camelVersion = RuntimeDetector.findMavenProperty(graph, "camel.version");
        }

        if (camelVersion != null && (camelVersion.contains("redhat") || camelVersion.contains("fuse"))) {
            // Try to determine Fuse major version
            // Fuse 6.x typically uses Camel 2.x
            // Fuse 7.x typically uses Camel 2.21+ or 2.23+
            if (camelVersion.startsWith("2.17") || camelVersion.startsWith("2.18")) {
                return Optional.of("6.x");
            } else if (camelVersion.startsWith("2.21") || camelVersion.startsWith("2.23")) {
                return Optional.of("7.x");
            }
        }

        // Check BOM version
        String bomVersion = RuntimeDetector.findMavenProperty(graph, "fuse.version");
        if (bomVersion != null) {
            if (bomVersion.startsWith("6.")) {
                return Optional.of("6.x");
            } else if (bomVersion.startsWith("7.")) {
                return Optional.of("7.x");
            }
        }

        return Optional.empty();
    }
}
